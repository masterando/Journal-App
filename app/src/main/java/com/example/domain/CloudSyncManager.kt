package com.example.domain

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Immutable
data class CloudSyncMetadata(
    val exists: Boolean = false,
    val updatedAtMillis: Long = 0L,
    val tradeCount: Int = 0,
    val deviceName: String = ""
)

@Immutable
data class CloudBackupPreview(
    val payloadJson: String = "",
    val updatedAtMillis: Long = 0L,
    val tradeCount: Int = 0,
    val deviceName: String = ""
)

sealed class CloudSyncUiState {
    data object Idle : CloudSyncUiState()
    data object Syncing : CloudSyncUiState()
    data class Success(val lastSyncedMillis: Long) : CloudSyncUiState()
    data class Error(val message: String) : CloudSyncUiState()
}

object CloudSyncManager {
    private const val TAG = "CloudSync"
    private const val ERROR_LOG_TAG = "FirestoreError"
    private const val COLLECTION_USERS = "users"
    private const val COLLECTION_SYNC_STATE = "sync_state"
    private const val DOC_LATEST = "latest"
    private const val MAX_PAYLOAD_BYTES = 950_000
    private const val MAX_TRADE_COUNT = 100_000
    private const val MAX_DEVICE_NAME_LENGTH = 120

    private enum class OperationType(val wireValue: String) {
        CREATE("create"),
        UPDATE("update"),
        DELETE("delete"),
        LIST("list"),
        GET("get"),
        WRITE("write")
    }

    fun isFirebaseConfigured(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context.applicationContext).isNotEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to inspect FirebaseApp initialization: ${e.message}")
            false
        }
    }

    private fun getFirestoreOrNull(context: Context): FirebaseFirestore? {
        val appContext = context.applicationContext
        if (!isFirebaseConfigured(appContext)) return null
        return try {
            val databaseId = appContext.getString(R.string.firestore_database_id).trim()
            if (databaseId.isEmpty()) {
                Log.e(TAG, "Missing firestore_database_id string resource.")
                null
            } else {
                FirebaseFirestore.getInstance(databaseId)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize named Firestore instance: ${e.message}", e)
            null
        }
    }

    private fun buildDeviceName(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        val combined = when {
            manufacturer.isBlank() && model.isBlank() -> "Android Device"
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model".trim()
        }
        return combined.take(MAX_DEVICE_NAME_LENGTH)
    }

    private fun snapshotPath(uid: String): String =
        "$COLLECTION_USERS/$uid/$COLLECTION_SYNC_STATE/$DOC_LATEST"

    suspend fun pushSnapshot(
        context: Context,
        uid: String,
        payloadJson: String,
        tradeCount: Int
    ): Result<Long> = withContext(Dispatchers.IO) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Sign in with Google before syncing to cloud."))
        }
        val firestore = getFirestoreOrNull(context)
            ?: return@withContext Result.failure(
                IllegalStateException("Cloud sync is unavailable (Firebase is not configured).")
            )

        if (payloadJson.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Journal snapshot is empty."))
        }
        val payloadSizeBytes = payloadJson.toByteArray(Charsets.UTF_8).size
        if (payloadSizeBytes > MAX_PAYLOAD_BYTES) {
            return@withContext Result.failure(
                IllegalStateException("Journal snapshot exceeds the 950 KB cloud sync size limit. Use ZIP backup for large archives.")
            )
        }

        val path = snapshotPath(cleanUid)
        val nowMillis = System.currentTimeMillis().coerceAtLeast(0L)
        val safeTradeCount = tradeCount.coerceIn(0, MAX_TRADE_COUNT)
        val documentData = hashMapOf<String, Any>(
            "payloadJson" to payloadJson,
            "updatedAtMillis" to nowMillis,
            "tradeCount" to safeTradeCount,
            "deviceName" to buildDeviceName(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            firestore
                .collection(COLLECTION_USERS)
                .document(cleanUid)
                .collection(COLLECTION_SYNC_STATE)
                .document(DOC_LATEST)
                .set(documentData)
                .awaitTask()
            Result.success(nowMillis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(context, e, OperationType.WRITE, path)
            Result.failure(IllegalStateException(toFriendlyMessage(e, "Failed to upload cloud backup.")))
        }
    }

    suspend fun fetchCloudMetadata(
        context: Context,
        uid: String
    ): Result<CloudSyncMetadata> = withContext(Dispatchers.IO) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Not signed in."))
        }
        val firestore = getFirestoreOrNull(context)
            ?: return@withContext Result.failure(
                IllegalStateException("Cloud sync is unavailable (Firebase is not configured).")
            )

        val path = snapshotPath(cleanUid)
        try {
            val snapshot = firestore
                .collection(COLLECTION_USERS)
                .document(cleanUid)
                .collection(COLLECTION_SYNC_STATE)
                .document(DOC_LATEST)
                .get()
                .awaitTask()

            if (!snapshot.exists()) {
                return@withContext Result.success(CloudSyncMetadata(exists = false))
            }

            val data = snapshot.data.orEmpty()
            val updatedAtMillis = (data["updatedAtMillis"] as? Number)?.toLong()
                ?: snapshot.getTimestamp("updatedAt")?.toDate()?.time
                ?: 0L
            val tradeCount = (data["tradeCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val deviceName = (data["deviceName"] as? String)?.trim().orEmpty()

            Result.success(
                CloudSyncMetadata(
                    exists = true,
                    updatedAtMillis = updatedAtMillis,
                    tradeCount = tradeCount,
                    deviceName = deviceName
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(context, e, OperationType.GET, path)
            Result.failure(IllegalStateException(toFriendlyMessage(e, "Failed to check cloud backup.")))
        }
    }

    suspend fun pullSnapshot(
        context: Context,
        uid: String
    ): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Sign in with Google before restoring from cloud."))
        }
        val firestore = getFirestoreOrNull(context)
            ?: return@withContext Result.failure(
                IllegalStateException("Cloud sync is unavailable (Firebase is not configured).")
            )

        val path = snapshotPath(cleanUid)
        try {
            val snapshot = firestore
                .collection(COLLECTION_USERS)
                .document(cleanUid)
                .collection(COLLECTION_SYNC_STATE)
                .document(DOC_LATEST)
                .get()
                .awaitTask()

            if (!snapshot.exists()) {
                return@withContext Result.failure(IllegalStateException("No cloud backup found for this account."))
            }

            val data = snapshot.data.orEmpty()
            val payloadJson = (data["payloadJson"] as? String)?.trim().orEmpty()
            if (payloadJson.length < 2) {
                return@withContext Result.failure(IllegalStateException("Cloud backup payload is empty or corrupted."))
            }
            val updatedAtMillis = (data["updatedAtMillis"] as? Number)?.toLong()
                ?: snapshot.getTimestamp("updatedAt")?.toDate()?.time
                ?: System.currentTimeMillis()

            Result.success(payloadJson to updatedAtMillis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(context, e, OperationType.GET, path)
            Result.failure(IllegalStateException(toFriendlyMessage(e, "Failed to download cloud backup.")))
        }
    }

    fun observeCloudSync(
        context: Context,
        uid: String,
        onRemoteSnapshot: (CloudBackupPreview) -> Unit
    ): ListenerRegistration {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            return ListenerRegistration { }
        }
        val firestore = getFirestoreOrNull(context)
            ?: return ListenerRegistration { }

        val path = snapshotPath(cleanUid)
        return firestore
            .collection(COLLECTION_USERS)
            .document(cleanUid)
            .collection(COLLECTION_SYNC_STATE)
            .document(DOC_LATEST)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(context, error, OperationType.GET, path)
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) return@addSnapshotListener
                if (snapshot.metadata.hasPendingWrites() || snapshot.metadata.isFromCache) return@addSnapshotListener

                val data = snapshot.data.orEmpty()
                val payloadJson = (data["payloadJson"] as? String)?.trim().orEmpty()
                if (payloadJson.length < 2) return@addSnapshotListener

                val updatedAtMillis = (data["updatedAtMillis"] as? Number)?.toLong()
                    ?: snapshot.getTimestamp("updatedAt", ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                    ?: 0L
                val tradeCount = (data["tradeCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                val deviceName = (data["deviceName"] as? String)?.trim().orEmpty()

                onRemoteSnapshot(
                    CloudBackupPreview(
                        payloadJson = payloadJson,
                        updatedAtMillis = updatedAtMillis,
                        tradeCount = tradeCount,
                        deviceName = deviceName
                    )
                )
            }
    }

    private fun handleFirestoreError(
        context: Context,
        exception: Throwable,
        operationType: OperationType,
        path: String
    ) {
        val currentUser = if (isFirebaseConfigured(context)) {
            try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        val providerArray = JSONArray()
        currentUser?.providerData?.forEach { info ->
            providerArray.put(
                JSONObject().apply {
                    put("providerId", info.providerId)
                    put("displayName", info.displayName ?: JSONObject.NULL)
                    put("email", info.email ?: JSONObject.NULL)
                    put("photoUrl", info.photoUrl?.toString() ?: JSONObject.NULL)
                }
            )
        }

        val authInfo = JSONObject().apply {
            put("userId", currentUser?.uid ?: JSONObject.NULL)
            put("email", currentUser?.email ?: JSONObject.NULL)
            put("emailVerified", currentUser?.isEmailVerified ?: false)
            put("isAnonymous", currentUser?.isAnonymous ?: false)
            put("tenantId", currentUser?.tenantId ?: JSONObject.NULL)
            put("providerInfo", providerArray)
        }

        val errorJson = JSONObject().apply {
            put("error", exception.message ?: exception.toString())
            put("operationType", operationType.wireValue)
            put("path", path)
            put("authInfo", authInfo)
        }

        Log.e(ERROR_LOG_TAG, errorJson.toString(), exception)
    }

    private fun toFriendlyMessage(e: Throwable, fallback: String): String {
        val firestoreEx = e as? FirebaseFirestoreException
        return when (firestoreEx?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Cloud sync permission denied. Please sign in again."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "You appear to be offline. Changes are saved locally and will sync when back online."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "Cloud sync quota reached for now. Try again later."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Your Google session expired. Sign in again to sync."
            else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        }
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
