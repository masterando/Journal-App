package com.example.domain

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Immutable
data class AuthUserState(
    val isSignedIn: Boolean = false,
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null
)

object GoogleAuthManager {
    private const val TAG = "Auth"

    fun isFirebaseConfigured(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context.applicationContext).isNotEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to inspect FirebaseApp initialization: ${e.message}")
            false
        }
    }

    fun currentUserState(context: Context): AuthUserState {
        if (!isFirebaseConfigured(context)) return AuthUserState()
        return try {
            Firebase.auth.currentUser.toAuthUserState()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read current Firebase user: ${e.message}")
            AuthUserState()
        }
    }

    fun observeAuthState(context: Context): Flow<AuthUserState> = callbackFlow {
        if (!isFirebaseConfigured(context)) {
            trySend(AuthUserState())
            awaitClose {}
            return@callbackFlow
        }

        val auth = try {
            Firebase.auth
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseAuth unavailable: ${e.message}")
            trySend(AuthUserState())
            awaitClose {}
            return@callbackFlow
        }

        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser.toAuthUserState())
        }
        trySend(auth.currentUser.toAuthUserState())
        auth.addAuthStateListener(listener)

        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUserState> {
        if (!isFirebaseConfigured(activityContext)) {
            return Result.failure(
                IllegalStateException("Firebase is not configured yet. Add google-services.json to enable Google Sign-In.")
            )
        }

        val webClientId = resolveWebClientId(activityContext)
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException("Google Sign-In is not configured (missing Web Client ID).")
            )
        }

        val credentialManager = CredentialManager.create(activityContext)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val credentialContext = (activityContext as? Activity) ?: activityContext
            val response = credentialManager.getCredential(
                context = credentialContext,
                request = request
            )
            val credential = response.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return Result.failure(IllegalStateException("Unexpected Google credential response."))
            }

            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).awaitTask()
            val signedInUser = (authResult.user ?: Firebase.auth.currentUser).toAuthUserState()

            if (signedInUser.isSignedIn) {
                Result.success(signedInUser)
            } else {
                Result.failure(IllegalStateException("Google Sign-In did not return a user session."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            Result.failure(IllegalStateException("Sign-in was cancelled. Select a Google account to continue."))
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credentials available on device: ${e.message}", e)
            Result.failure(IllegalStateException("No Google account found on this device."))
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Failed to parse Google ID token", e)
            Result.failure(IllegalStateException("Unable to verify Google account token."))
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "Network error during Google Sign-In: ${e.message}", e)
            Result.failure(IllegalStateException("You appear to be offline. Check your internet connection and retry."))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager sign-in failed: ${e.message}", e)
            Result.failure(IllegalStateException(e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: "Google Sign-In failed. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during Google Sign-In", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Google Sign-In failed."))
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state on sign-out: ${e.message}")
            } finally {
                if (isFirebaseConfigured(context)) {
                    try {
                        Firebase.auth.signOut()
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to sign out of FirebaseAuth: ${e.message}")
                    }
                }
            }
        }
    }

    private fun resolveWebClientId(context: Context): String {
        val fromResources = try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (_: Exception) {
            ""
        }
        if (fromResources.isNotBlank() && !fromResources.equals("YOUR_WEB_CLIENT_ID", ignoreCase = true)) {
            return fromResources
        }
        val fromBuildConfig = try {
            val field = BuildConfig::class.java.getDeclaredField("GOOGLE_WEB_CLIENT_ID")
            (field.get(null) as? String)?.trim().orEmpty()
        } catch (_: Exception) {
            ""
        }
        if (fromBuildConfig.isNotBlank() && !fromBuildConfig.equals("YOUR_WEB_CLIENT_ID", ignoreCase = true)) {
            return fromBuildConfig
        }
        return ""
    }

    private fun FirebaseUser?.toAuthUserState(): AuthUserState {
        val user = this ?: return AuthUserState()
        return AuthUserState(
            isSignedIn = true,
            uid = user.uid,
            displayName = user.displayName?.trim().orEmpty(),
            email = user.email?.trim().orEmpty(),
            photoUrl = user.photoUrl?.toString()?.takeIf { it.isNotBlank() }
        )
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { error ->
            if (cont.isActive) cont.resumeWithException(error)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }
}
