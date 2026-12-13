package com.example

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.MarketType
import com.example.data.TradeEntity
import com.example.data.TradeStatus
import com.example.domain.CloudSyncMetadata
import com.example.domain.LivePriceService
import kotlinx.coroutines.delay
import com.example.ui.AiReviewUiState
import com.example.ui.Formatters
import com.example.ui.JournalViewModel
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalPrivacyMode
import com.example.ui.MainTab
import com.example.ui.mainTabLabel
import com.example.ui.marketTypeLabel
import com.example.ui.str
import com.example.ui.strFmt
import com.example.ui.tr
import com.example.ui.components.ChartLightboxDialog
import com.example.ui.components.ClearFocusOnKeyboardDismiss
import com.example.ui.components.JournalBrandLogo
import com.example.ui.components.ManageCapitalDialog
import com.example.ui.components.clearFocusOnTapOutside
import com.example.ui.components.PartialExitDialog
import com.example.ui.components.PortfolioAiCoachFullScreenDialog
import com.example.ui.components.QuickCloseTradeDialog
import com.example.ui.components.QuickTradeEntryDialog
import com.example.ui.components.SingleTradeAiReviewDialog
import com.example.ui.components.TabNavIcon
import com.example.ui.components.TradeFormDialog
import com.example.ui.components.pressScale
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.RecapScreen
import com.example.ui.screens.RuleEditorOverlay
import com.example.ui.screens.RuleEditorRequest
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SettingsScreenDialog
import com.example.ui.screens.TradeJournalScreen
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.TradeLedgerTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val viewModel: JournalViewModel = viewModel()
            val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
            val isPrivacyMode by viewModel.isPrivacyMode.collectAsStateWithLifecycle()
            Formatters.displayCurrency = appPreferences.displayCurrency
            Formatters.isPrivacyMode = isPrivacyMode
            SideEffect {
                Formatters.isPrivacyMode = isPrivacyMode
            }

            val currentDensity = LocalDensity.current
            val screenWidthDp = LocalConfiguration.current.screenWidthDp
            val targetWidthDp = 440f
            val densityScale = if (appPreferences.compactDensityEnabled && screenWidthDp in 300 until 440) {
                (screenWidthDp / targetWidthDp).coerceIn(0.84f, 1.0f)
            } else {
                1.0f
            }
            val adjustedDensity = remember(currentDensity, densityScale, appPreferences.compactDensityEnabled) {
                Density(
                    density = currentDensity.density * densityScale,
                    fontScale = if (appPreferences.compactDensityEnabled) {
                        currentDensity.fontScale.coerceIn(0.85f, 1.0f)
                    } else {
                        currentDensity.fontScale
                    }
                )
            }

            val platformHaptics = LocalHapticFeedback.current
            val effectiveHaptics = remember(platformHaptics, appPreferences.hapticsEnabled) {
                if (appPreferences.hapticsEnabled) {
                    platformHaptics
                } else {
                    object : HapticFeedback {
                        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
                    }
                }
            }

            CompositionLocalProvider(
                LocalDensity provides adjustedDensity,
                LocalHapticFeedback provides effectiveHaptics,
                LocalPrivacyMode provides isPrivacyMode,
                LocalAppLanguage provides appPreferences.appLanguage
            ) {
                TradeLedgerTheme(darkTheme = true) {
                    TradeLedgerApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun TradeLedgerApp(
    viewModel: JournalViewModel
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val snackbarHostState = remember { SnackbarHostState() }
    var profitCelebrationTrigger by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        LivePriceService.refreshLiveIdrRate(context, force = false)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accelerometer == null) {
            return@DisposableEffect onDispose {}
        }

        var isRegistered = false
        var lastTriggerTimeMs = 0L
        var lastPeakTimeMs = 0L
        var peakCount = 0
        var isAboveThreshold = false

        val shakeListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val values = event?.values ?: return
                if (values.size < 3) return
                val g = SensorManager.GRAVITY_EARTH
                val gX = values[0] / g
                val gY = values[1] / g
                val gZ = values[2] / g
                val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

                val now = System.currentTimeMillis()
                if (gForce > 2.35f) {
                    if (!isAboveThreshold) {
                        isAboveThreshold = true
                        if (now - lastTriggerTimeMs >= 1200L) {
                            peakCount = if (now - lastPeakTimeMs <= 400L) peakCount + 1 else 1
                            lastPeakTimeMs = now
                            if (peakCount >= 2) {
                                peakCount = 0
                                lastTriggerTimeMs = now
                                viewModel.togglePrivacyMode()
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                    }
                } else if (gForce < 1.85f) {
                    isAboveThreshold = false
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (!isRegistered) {
                        sensorManager.registerListener(
                            shakeListener,
                            accelerometer,
                            SensorManager.SENSOR_DELAY_UI
                        )
                        isRegistered = true
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    if (isRegistered) {
                        sensorManager.unregisterListener(shakeListener)
                        isRegistered = false
                    }
                    isAboveThreshold = false
                    peakCount = 0
                }
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            if (isRegistered) {
                sensorManager.unregisterListener(shakeListener)
            }
        }
    }

    ClearFocusOnKeyboardDismiss()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val capitalTransactions by viewModel.capitalTransactions.collectAsStateWithLifecycle()
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val strategies by viewModel.strategies.collectAsStateWithLifecycle()
    val tradeTags by viewModel.tradeTags.collectAsStateWithLifecycle()
    val availableTags by viewModel.availableTagNames.collectAsStateWithLifecycle()
    val trades by viewModel.trades.collectAsStateWithLifecycle()
    val mtmUpdatesByTradeId by viewModel.mtmUpdatesByTradeId.collectAsStateWithLifecycle()
    val partialExitsByTradeId by viewModel.partialExitsByTradeId.collectAsStateWithLifecycle()
    val customGeminiApiKey by viewModel.customGeminiApiKey.collectAsStateWithLifecycle()
    val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
    val isPrivacyMode by viewModel.isPrivacyMode.collectAsStateWithLifecycle()
    val appLockEnabledState by viewModel.appLockEnabledState.collectAsStateWithLifecycle()
    val appLockEnabled by viewModel.appLockEnabled.collectAsStateWithLifecycle()
    val hasCompletedAuthGateState by viewModel.hasCompletedAuthGateState.collectAsStateWithLifecycle()
    val authUser by viewModel.authUser.collectAsStateWithLifecycle()
    val isAuthLoading by viewModel.isAuthLoading.collectAsStateWithLifecycle()
    val authErrorMessage by viewModel.authErrorMessage.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val autoCloudSyncEnabled by viewModel.autoCloudSyncEnabled.collectAsStateWithLifecycle()
    val lastCloudSyncMillis by viewModel.lastCloudSyncMillis.collectAsStateWithLifecycle()
    val pendingCloudRestorePrompt by viewModel.pendingCloudRestorePrompt.collectAsStateWithLifecycle()
    val storageSummary by viewModel.storageSummary.collectAsStateWithLifecycle()
    val isStorageBusy by viewModel.isStorageBusy.collectAsStateWithLifecycle()
    val portfolioAiReviewState by viewModel.portfolioAiReviewState.collectAsStateWithLifecycle()
    val singleTradeAiReviews by viewModel.singleTradeAiReviews.collectAsStateWithLifecycle()
    val guardrailSettings by viewModel.guardrailSettings.collectAsStateWithLifecycle()
    val lastRiskLimitSavedAtMillis by viewModel.lastRiskLimitSavedAtMillis.collectAsStateWithLifecycle()
    val scalpRiskPercent by viewModel.scalpRiskPercent.collectAsStateWithLifecycle()
    val scalpLeverage by viewModel.scalpLeverage.collectAsStateWithLifecycle()
    val scalpChecklistItems by viewModel.scalpChecklistItems.collectAsStateWithLifecycle()
    val defaultMakerFeePct by viewModel.defaultMakerFeePct.collectAsStateWithLifecycle()
    val defaultTakerFeePct by viewModel.defaultTakerFeePct.collectAsStateWithLifecycle()
    val autoFillFeeOnClose by viewModel.autoFillFeeOnClose.collectAsStateWithLifecycle()
    val aiCoachStyle by viewModel.aiCoachStyle.collectAsStateWithLifecycle()
    val sessionTimezone by viewModel.sessionTimezone.collectAsStateWithLifecycle()
    val isSyncingAllMtm by viewModel.isSyncingAllMtm.collectAsStateWithLifecycle()
    val syncingMtmTradeIds by viewModel.syncingMtmTradeIds.collectAsStateWithLifecycle()
    val pendingManualMtmTrade by viewModel.pendingManualMtmTrade.collectAsStateWithLifecycle()
    val guardrails by viewModel.guardrails.collectAsStateWithLifecycle()
    val futureFilter by viewModel.futureFilter.collectAsStateWithLifecycle()
    val spotFilter by viewModel.spotFilter.collectAsStateWithLifecycle()
    val recapFilter by viewModel.recapFilter.collectAsStateWithLifecycle()
    val recapAnalytics by viewModel.recapAnalytics.collectAsStateWithLifecycle()

    var isSessionUnlocked by rememberSaveable { mutableStateOf(false) }
    var hasAutoTriggeredLock by rememberSaveable { mutableStateOf(false) }
    var lockErrorText by remember { mutableStateOf<String?>(null) }
    var activeAuthCancellation by remember { mutableStateOf<CancellationSignal?>(null) }

    val deviceCredentialFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            lockErrorText = null
            isSessionUnlocked = true
        } else {
            lockErrorText = tr(appPreferences.appLanguage, "unlock_retry")
        }
    }

    fun triggerUnlockAuthentication() {
        val hostActivity = activity ?: return
        if (!isDeviceScreenLockSecure(hostActivity)) {
            viewModel.disableAppLockForUnsecuredDevice()
            isSessionUnlocked = true
            return
        }
        lockErrorText = null
        activeAuthCancellation?.cancel()
        val signal = CancellationSignal()
        activeAuthCancellation = signal
        launchDeviceLockAuthentication(
            activity = hostActivity,
            cancellationSignal = signal,
            onLaunchLegacyCredentialIntent = { intent ->
                deviceCredentialFallbackLauncher.launch(intent)
            },
            onAuthenticated = {
                lockErrorText = null
                isSessionUnlocked = true
            },
            onAuthError = { message ->
                lockErrorText = message
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            activeAuthCancellation?.cancel()
        }
    }

    val isAppLocked = appLockEnabledState == true && !isSessionUnlocked
    val showAuthGate = hasCompletedAuthGateState == false && !authUser.isSignedIn
    val isLockCheckPending = appLockEnabledState == null || hasCompletedAuthGateState == null

    LaunchedEffect(appLockEnabledState, isSessionUnlocked) {
        if (appLockEnabledState == true && !isSessionUnlocked) {
            if (!isDeviceScreenLockSecure(context)) {
                viewModel.disableAppLockForUnsecuredDevice()
                isSessionUnlocked = true
            } else if (!hasAutoTriggeredLock) {
                hasAutoTriggeredLock = true
                triggerUnlockAuthentication()
            }
        }
    }

    BackHandler(enabled = isAppLocked || showAuthGate) {
        activity?.finish()
    }

    var formMarketType by remember { mutableStateOf<MarketType?>(null) }
    var editingTrade by remember { mutableStateOf<TradeEntity?>(null) }
    var resetChecklistMarketAfterSave by remember { mutableStateOf<MarketType?>(null) }
    var quickClosingTrade by remember { mutableStateOf<TradeEntity?>(null) }
    var partialExitTargetTrade by remember { mutableStateOf<TradeEntity?>(null) }
    var showQuickTradeEntry by remember { mutableStateOf(false) }
    var aiReviewTargetTrade by remember { mutableStateOf<TradeEntity?>(null) }
    var lastAiReviewTargetTrade by remember { mutableStateOf<TradeEntity?>(null) }
    if (aiReviewTargetTrade != null) {
        lastAiReviewTargetTrade = aiReviewTargetTrade
    }
    var showFullScreenAiCoach by remember { mutableStateOf(false) }
    var showManageCapital by remember { mutableStateOf(false) }
    var manageCapitalFullScreen by remember { mutableStateOf(true) }
    var showSettingsBackup by remember { mutableStateOf(false) }
    var openSettingsDirectlyToGuardrails by remember { mutableStateOf(false) }
    var riskLimitLockedMarket by remember { mutableStateOf<MarketType?>(null) }
    var ruleEditorRequest by remember { mutableStateOf<RuleEditorRequest?>(null) }
    var lastRuleEditorRequest by remember { mutableStateOf<RuleEditorRequest?>(null) }
    if (ruleEditorRequest != null) {
        lastRuleEditorRequest = ruleEditorRequest
    }
    var lightboxImage by remember { mutableStateOf<Pair<String, String>?>(null) }
    var selectedTradeId by remember { mutableStateOf<Long?>(null) }

    val closedTradesCount = recapAnalytics.statistics.wins +
        recapAnalytics.statistics.losses +
        recapAnalytics.statistics.breakevens
    LaunchedEffect(showFullScreenAiCoach) {
        if (showFullScreenAiCoach && portfolioAiReviewState is AiReviewUiState.Idle && closedTradesCount > 0) {
            viewModel.requestPortfolioAiReview()
        }
    }

    LaunchedEffect(selectedTab) {
        selectedTradeId = null
    }

    // SAF Launchers for ZIP, JSON & CSV Backup
    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) viewModel.exportZipToUri(uri) }

    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importZipFromUri(uri) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportJsonToUri(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importJsonFromUri(uri) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) viewModel.exportCsvToUri(uri) }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importCsvFromUri(uri) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = ruleEditorRequest != null) {
        ruleEditorRequest = null
    }

    androidx.activity.compose.BackHandler(
        enabled = selectedTab != MainTab.RULES &&
            selectedTradeId == null &&
            formMarketType == null &&
            !showSettingsBackup &&
            !showManageCapital &&
            !showFullScreenAiCoach &&
            !showQuickTradeEntry &&
            partialExitTargetTrade == null &&
            aiReviewTargetTrade == null &&
            ruleEditorRequest == null
    ) {
        viewModel.selectTab(MainTab.RULES)
    }

    val filteredFutureTrades = remember(trades, futureFilter) {
        viewModel.filterTrades(trades, MarketType.FUTURE, futureFilter)
    }
    val filteredSpotTrades = remember(trades, spotFilter) {
        viewModel.filterTrades(trades, MarketType.SPOT, spotFilter)
    }
    val totalPortfolioBalance = remember(accounts, capitalTransactions, trades) {
        accounts.sumOf { viewModel.currentBalanceForAccount(it.id) }
    }
    val mainAccountBalance = remember(accounts, capitalTransactions, trades) {
        val mainAcc = accounts.firstOrNull { it.name.equals("Main Account", ignoreCase = true) }
            ?: accounts.firstOrNull()
        if (mainAcc != null) viewModel.currentBalanceForAccount(mainAcc.id) else 10000.0
    }
    val activeFutureRunCount = remember(trades) {
        trades.count { it.marketType == MarketType.FUTURE.name && it.status == TradeStatus.RUN.name }
    }
    val activeSpotRunCount = remember(trades) {
        trades.count { it.marketType == MarketType.SPOT.name && it.status == TradeStatus.RUN.name }
    }
    var isCooldownActive by remember(guardrails.cooldownEndTimeMillis, guardrails.cooldownRemainingMillis) {
        mutableStateOf(
            guardrails.cooldownEndTimeMillis?.let { it > System.currentTimeMillis() }
                ?: (guardrails.cooldownRemainingMillis > 0L)
        )
    }
    LaunchedEffect(guardrails.cooldownEndTimeMillis) {
        val endMs = guardrails.cooldownEndTimeMillis
        if (endMs == null) {
            isCooldownActive = false
        } else {
            val remaining = endMs - System.currentTimeMillis()
            if (remaining > 0L) {
                isCooldownActive = true
                delay(remaining)
                isCooldownActive = false
            } else {
                isCooldownActive = false
            }
        }
    }
    val hasGuardrailAlert = guardrails.alerts.isNotEmpty() || isCooldownActive
    val futureBlockReasons = remember(guardrails, isCooldownActive) {
        guardrails.futureBlockReasons(isCooldownActive)
    }
    val spotBlockReasons = remember(guardrails, isCooldownActive) {
        guardrails.spotBlockReasons(isCooldownActive)
    }
    val isFutureEntryLocked = futureBlockReasons.isNotEmpty()
    val isSpotEntryLocked = spotBlockReasons.isNotEmpty()

    BackHandler(enabled = riskLimitLockedMarket != null) {
        riskLimitLockedMarket = null
    }

    BackHandler(enabled = pendingCloudRestorePrompt != null) {
        viewModel.dismissCloudRestorePrompt()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clearFocusOnTapOutside()
    ) {
        val useRail = maxWidth >= 680.dp

        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val topContentPadding = statusBarTop + 88.dp
        val bottomContentPadding = navBarBottom + if (useRail) 28.dp else 104.dp

        Scaffold(
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = colors.dockSurface,
                        header = {
                            Surface(
                                onClick = {
                                    if (isFutureEntryLocked && !showQuickTradeEntry) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        riskLimitLockedMarket = MarketType.FUTURE
                                    } else {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        formMarketType = null
                                        editingTrade = null
                                        resetChecklistMarketAfterSave = null
                                        showQuickTradeEntry = !showQuickTradeEntry
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isFutureEntryLocked && !showQuickTradeEntry) colors.surfaceElevated else colors.gold,
                                border = if (isFutureEntryLocked && !showQuickTradeEntry) BorderStroke(0.8.dp, colors.border) else null,
                                shadowElevation = if (isFutureEntryLocked && !showQuickTradeEntry) 0.dp else 4.dp,
                                modifier = Modifier
                                    .padding(top = 8.dp, bottom = 8.dp)
                                    .size(48.dp)
                                    .graphicsLayer { alpha = if (isFutureEntryLocked && !showQuickTradeEntry) 0.48f else 1f }
                                    .pressScale(0.92f)
                                    .testTag("rail_quick_trade_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = stringResource(R.string.cd_quick_trade_entry),
                                        tint = if (isFutureEntryLocked && !showQuickTradeEntry) colors.textMuted else colors.onAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    formMarketType = null
                                    editingTrade = null
                                    resetChecklistMarketAfterSave = null
                                    selectedTradeId = null
                                    viewModel.selectTab(tab)
                                },
                                icon = {
                                    BadgedTabNavIcon(
                                        tab = tab,
                                        selected = selected,
                                        hasGuardrailAlert = hasGuardrailAlert,
                                        activeFutureCount = activeFutureRunCount,
                                        activeSpotCount = activeSpotRunCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = mainTabLabel(LocalAppLanguage.current, tab),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.textPrimary,
                                    selectedTextColor = colors.textPrimary,
                                    indicatorColor = colors.dockActivePill,
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = 0.5.dp,
                        color = colors.border.copy(alpha = 0.5f)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    // Layer 1: Full-bleed scrollable content flowing behind both floating pills
                    val tabStateHolder = rememberSaveableStateHolder()
                    Crossfade(
                        targetState = selectedTab,
                        animationSpec = tween(durationMillis = 120),
                        label = "main_tab_crossfade",
                        modifier = Modifier.fillMaxSize()
                    ) { tab ->
                        tabStateHolder.SaveableStateProvider(key = tab) {
                            when (tab) {
                            MainTab.RULES -> RulesScreen(
                                rules = rules,
                                guardrails = guardrails,
                                onToggleRule = viewModel::toggleRule,
                                onAddRule = viewModel::addRule,
                                onEditRule = viewModel::updateRuleText,
                                onDeleteRule = viewModel::deleteRule,
                                onResetChecklist = viewModel::resetChecklist,
                                onMoveRuleUp = viewModel::moveRuleUp,
                                onMoveRuleDown = viewModel::moveRuleDown,
                                onStartTradeFromChecklist = { marketType ->
                                    val locked = if (marketType == MarketType.FUTURE) isFutureEntryLocked else isSpotEntryLocked
                                    if (locked) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        riskLimitLockedMarket = marketType
                                    } else {
                                        resetChecklistMarketAfterSave = marketType
                                        editingTrade = null
                                        formMarketType = marketType
                                    }
                                },
                                onOpenRiskGuardrailsSettings = {
                                    openSettingsDirectlyToGuardrails = true
                                    showSettingsBackup = true
                                },
                                onRequestAddRule = { market ->
                                    ruleEditorRequest = RuleEditorRequest.Add(market)
                                },
                                onRequestEditRule = { rule ->
                                    ruleEditorRequest = RuleEditorRequest.Edit(rule)
                                },
                                topPadding = topContentPadding,
                                bottomPadding = bottomContentPadding
                            )

                            MainTab.FUTURE -> TradeJournalScreen(
                                marketType = MarketType.FUTURE,
                                trades = filteredFutureTrades,
                                allTrades = trades,
                                mtmUpdatesByTradeId = mtmUpdatesByTradeId,
                                partialExitsByTradeId = partialExitsByTradeId,
                                accounts = accounts,
                                strategies = strategies,
                                availableTags = availableTags,
                                filter = futureFilter,
                                onUpdateFilter = viewModel::updateFutureFilter,
                                onAddTrade = {
                                    if (isFutureEntryLocked) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        riskLimitLockedMarket = MarketType.FUTURE
                                    } else {
                                        editingTrade = null
                                        formMarketType = MarketType.FUTURE
                                    }
                                },
                                onEditTrade = { trade ->
                                    editingTrade = trade
                                    formMarketType = MarketType.FUTURE
                                },
                                onDeleteTrade = viewModel::deleteTrade,
                                onMoveSlToBep = viewModel::moveStopLossToBreakeven,
                                onQuickCloseTrade = { trade -> quickClosingTrade = trade },
                                onLogMtm = viewModel::syncLiveMtmForTrade,
                                onPartialExit = { trade -> partialExitTargetTrade = trade },
                                onDeletePartialExit = viewModel::deletePartialExit,
                                onAiReviewTrade = { trade ->
                                    aiReviewTargetTrade = trade
                                    viewModel.requestSingleTradeAiReview(trade, forceRefresh = false)
                                },
                                onOpenScreenshot = { path, pair -> lightboxImage = path to pair },
                                onCopyImageUri = viewModel::copyScreenshotFromUri,
                                onUpdateBeforeScreenshot = { trade, path ->
                                    viewModel.saveTrade(trade.copy(screenshotPath = path))
                                },
                                onUpdateAfterScreenshot = { trade, path ->
                                    viewModel.saveTrade(trade.copy(afterScreenshotPath = path))
                                },
                                isSyncingAllMtm = isSyncingAllMtm,
                                syncingMtmTradeIds = syncingMtmTradeIds,
                                onSyncLiveMtm = viewModel::syncLiveMtmForTrade,
                                onSyncAllOpenMtm = { viewModel.syncAllOpenTradesMtm(MarketType.FUTURE) },
                                pendingManualMtmTrade = pendingManualMtmTrade,
                                onSubmitManualMtm = viewModel::submitManualMtm,
                                onDismissManualMtm = viewModel::dismissManualMtm,
                                isEntryLocked = isFutureEntryLocked,
                                selectedTradeId = selectedTradeId,
                                onSelectTradeId = { selectedTradeId = it },
                                topPadding = topContentPadding,
                                bottomPadding = bottomContentPadding
                            )

                            MainTab.SPOT -> TradeJournalScreen(
                                marketType = MarketType.SPOT,
                                trades = filteredSpotTrades,
                                allTrades = trades,
                                mtmUpdatesByTradeId = mtmUpdatesByTradeId,
                                partialExitsByTradeId = partialExitsByTradeId,
                                accounts = accounts,
                                strategies = strategies,
                                availableTags = availableTags,
                                filter = spotFilter,
                                onUpdateFilter = viewModel::updateSpotFilter,
                                onAddTrade = {
                                    if (isSpotEntryLocked) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        riskLimitLockedMarket = MarketType.SPOT
                                    } else {
                                        editingTrade = null
                                        formMarketType = MarketType.SPOT
                                    }
                                },
                                onEditTrade = { trade ->
                                    editingTrade = trade
                                    formMarketType = MarketType.SPOT
                                },
                                onDeleteTrade = viewModel::deleteTrade,
                                onMoveSlToBep = viewModel::moveStopLossToBreakeven,
                                onQuickCloseTrade = { trade -> quickClosingTrade = trade },
                                onLogMtm = viewModel::syncLiveMtmForTrade,
                                onPartialExit = { trade -> partialExitTargetTrade = trade },
                                onDeletePartialExit = viewModel::deletePartialExit,
                                onAiReviewTrade = { trade ->
                                    aiReviewTargetTrade = trade
                                    viewModel.requestSingleTradeAiReview(trade, forceRefresh = false)
                                },
                                onOpenScreenshot = { path, pair -> lightboxImage = path to pair },
                                onCopyImageUri = viewModel::copyScreenshotFromUri,
                                onUpdateBeforeScreenshot = { trade, path ->
                                    viewModel.saveTrade(trade.copy(screenshotPath = path))
                                },
                                onUpdateAfterScreenshot = { trade, path ->
                                    viewModel.saveTrade(trade.copy(afterScreenshotPath = path))
                                },
                                isSyncingAllMtm = isSyncingAllMtm,
                                syncingMtmTradeIds = syncingMtmTradeIds,
                                onSyncLiveMtm = viewModel::syncLiveMtmForTrade,
                                onSyncAllOpenMtm = { viewModel.syncAllOpenTradesMtm(MarketType.SPOT) },
                                pendingManualMtmTrade = pendingManualMtmTrade,
                                onSubmitManualMtm = viewModel::submitManualMtm,
                                onDismissManualMtm = viewModel::dismissManualMtm,
                                isEntryLocked = isSpotEntryLocked,
                                selectedTradeId = selectedTradeId,
                                onSelectTradeId = { selectedTradeId = it },
                                topPadding = topContentPadding,
                                bottomPadding = bottomContentPadding
                            )

                            MainTab.RECAP -> RecapScreen(
                                analytics = recapAnalytics,
                                allTrades = trades,
                                accounts = accounts,
                                availableTags = availableTags,
                                filter = recapFilter,
                                portfolioAiReviewState = portfolioAiReviewState,
                                onOpenAiCoach = { showFullScreenAiCoach = true },
                                onUpdateFilter = viewModel::updateRecapFilter,
                                onOpenManageCapital = {
                                    manageCapitalFullScreen = false
                                    showManageCapital = true
                                },
                                mtmUpdatesByTradeId = mtmUpdatesByTradeId,
                                sessionTimezone = sessionTimezone,
                                topPadding = topContentPadding,
                                bottomPadding = bottomContentPadding
                            )
                            }
                        }
                    }

                    // Layer 1b: In-App Add / Edit Trade Form inside Scaffold (respecting Top & Bottom Bar insets)
                    formMarketType?.let { mType ->
                        val nextNum = remember(trades, mType) {
                            (trades.filter { it.marketType == mType.name }.maxOfOrNull { it.tradeNumber } ?: 0) + 1
                        }
                        TradeFormDialog(
                            marketType = mType,
                            existingTrade = editingTrade,
                            nextTradeNumber = nextNum,
                            accounts = accounts,
                            strategies = strategies,
                            availableTags = availableTags,
                            suggestedRuleCheck = viewModel.suggestedRuleCheckStatus(mType),
                            defaultRiskPercent = guardrailSettings.defaultRiskPercent,
                            guardrails = guardrails,
                            balanceForAccount = viewModel::currentBalanceForAccount,
                            onAddAccount = viewModel::addAccount,
                            onAddStrategy = viewModel::addStrategy,
                            onAddTag = viewModel::addTradeTag,
                            onCopyImageUri = viewModel::copyScreenshotFromUri,
                            onSave = { trade ->
                                viewModel.saveTrade(trade)
                                resetChecklistMarketAfterSave?.let { checklistMarket ->
                                    viewModel.resetChecklist(checklistMarket)
                                    resetChecklistMarketAfterSave = null
                                }
                                if (shouldCelebrateProfit(trade)) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    profitCelebrationTrigger += 1L
                                }
                                formMarketType = null
                                editingTrade = null
                            },
                            onDismiss = {
                                resetChecklistMarketAfterSave = null
                                formMarketType = null
                                editingTrade = null
                            },
                            topPadding = topContentPadding,
                            bottomPadding = bottomContentPadding
                        )
                    }

                    // Layer 2: Floating Translucent Top Bar Pill
                    FloatingTopBarPill(
                        totalPortfolioBalance = totalPortfolioBalance,
                        onOpenSettings = {
                            openSettingsDirectlyToGuardrails = false
                            viewModel.refreshStorageSummary()
                            showSettingsBackup = true
                        },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )

                    // Layer 3: Floating Translucent Bottom Navigation Pill with Center Quick Trade Entry
                    if (!useRail) {
                        FloatingCapsuleBottomDock(
                            selectedTab = selectedTab,
                            hasGuardrailAlert = hasGuardrailAlert,
                            activeFutureRunCount = activeFutureRunCount,
                            activeSpotRunCount = activeSpotRunCount,
                            isQuickEntryOpen = showQuickTradeEntry,
                            isQuickEntryLocked = isFutureEntryLocked,
                            onSelectTab = { tab ->
                                formMarketType = null
                                editingTrade = null
                                resetChecklistMarketAfterSave = null
                                selectedTradeId = null
                                viewModel.selectTab(tab)
                            },
                            onOpenQuickTradeEntry = {
                                if (isFutureEntryLocked && !showQuickTradeEntry) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    riskLimitLockedMarket = MarketType.FUTURE
                                } else {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    formMarketType = null
                                    editingTrade = null
                                    resetChecklistMarketAfterSave = null
                                    showQuickTradeEntry = !showQuickTradeEntry
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        // Full-Screen Bento Settings Overlay with smooth slide + fade transition
        AnimatedVisibility(
            visible = showSettingsBackup,
            enter = slideInHorizontally(animationSpec = tween(160)) { it / 4 } + fadeIn(tween(140)),
            exit = slideOutHorizontally(animationSpec = tween(140)) { it / 4 } + fadeOut(tween(120)),
            modifier = Modifier.fillMaxSize()
        ) {
            val dateStamp = remember { SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) }
            SettingsScreenDialog(
                hasDummyData = trades.any { it.isDummy },
                guardrailSettings = guardrailSettings,
                lastRiskLimitSavedAtMillis = lastRiskLimitSavedAtMillis,
                cooldownEndTimeMillis = guardrails.cooldownEndTimeMillis,
                cooldownRemainingMillis = guardrails.cooldownRemainingMillis,
                scalpRiskPercent = scalpRiskPercent,
                scalpLeverage = scalpLeverage,
                scalpChecklistItems = scalpChecklistItems,
                defaultMakerFeePct = defaultMakerFeePct,
                defaultTakerFeePct = defaultTakerFeePct,
                autoFillFeeOnClose = autoFillFeeOnClose,
                aiCoachStyle = aiCoachStyle,
                sessionTimezone = sessionTimezone,
                accountCount = accounts.size,
                strategies = strategies,
                tradeTags = tradeTags,
                customGeminiApiKey = customGeminiApiKey,
                appPreferences = appPreferences,
                isPrivacyMode = isPrivacyMode,
                appLockEnabled = appLockEnabled,
                authUser = authUser,
                isAuthLoading = isAuthLoading,
                cloudSyncState = cloudSyncState,
                autoCloudSyncEnabled = autoCloudSyncEnabled,
                lastCloudSyncMillis = lastCloudSyncMillis,
                storageSummary = storageSummary,
                isStorageBusy = isStorageBusy,
                onSignInWithGoogle = {
                    val host = activity ?: context
                    viewModel.signInWithGoogle(host)
                },
                onSignOut = viewModel::signOut,
                onSetAutoCloudSync = viewModel::setAutoCloudSyncEnabled,
                onSyncToCloudNow = viewModel::syncToCloudNow,
                onRestoreFromCloudNow = viewModel::restoreFromCloudNow,
                onSaveGuardrailSettings = viewModel::updateGuardrailSettings,
                onSaveScalpSettings = viewModel::saveScalpSettings,
                onSaveScalpChecklistItems = viewModel::saveScalpChecklistItems,
                onSaveFeeSettings = viewModel::saveFeeSettings,
                onSaveAiCoachStyle = viewModel::saveAiCoachStyle,
                onSetSessionTimezone = viewModel::setSessionTimezone,
                onAddStrategy = viewModel::addStrategy,
                onDeleteStrategy = viewModel::deleteStrategy,
                onAddTradeTag = viewModel::addTradeTag,
                onDeleteTradeTag = viewModel::deleteTradeTag,
                onSaveCustomGeminiApiKey = viewModel::saveCustomGeminiApiKey,
                onSetAppLanguage = viewModel::setAppLanguage,
                onSetDisplayCurrency = viewModel::setDisplayCurrency,
                onSetHapticsEnabled = viewModel::setHapticsEnabled,
                onSetCompactDensityEnabled = viewModel::setCompactDensityEnabled,
                onSetPrivacyMode = viewModel::setPrivacyMode,
                onToggleAppLock = { enable ->
                    viewModel.setAppLockEnabled(
                        enabled = enable,
                        isDeviceSecure = isDeviceScreenLockSecure(context),
                        onEnabledSuccess = { isSessionUnlocked = true }
                    )
                },
                onRefreshStorageSummary = viewModel::refreshStorageSummary,
                onClearUnusedScreenshots = viewModel::clearUnusedScreenshots,
                onResetAllData = viewModel::resetAllData,
                onExportZip = { exportZipLauncher.launch("journal_app_full_backup_$dateStamp.zip") },
                onImportZip = {
                    importZipLauncher.launch(
                        arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*")
                    )
                },
                onExportJson = { exportJsonLauncher.launch("journal_app_backup_$dateStamp.json") },
                onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                onExportCsv = { exportCsvLauncher.launch("journal_app_trades_$dateStamp.csv") },
                onImportCsv = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                onClearDummyData = viewModel::clearDummyData,
                onOpenCapitalManager = {
                    manageCapitalFullScreen = true
                    showManageCapital = true
                },
                onDismiss = { showSettingsBackup = false },
                openDirectlyToGuardrails = openSettingsDirectlyToGuardrails
            )
        }

        // Full-Screen Portfolio AI Coach Overlay (above Floating Top Bar & Bottom Nav)
        AnimatedVisibility(
            visible = showFullScreenAiCoach,
            enter = slideInHorizontally(animationSpec = tween(160)) { it / 4 } + fadeIn(tween(140)),
            exit = slideOutHorizontally(animationSpec = tween(140)) { it / 4 } + fadeOut(tween(120)),
            modifier = Modifier.fillMaxSize()
        ) {
            PortfolioAiCoachFullScreenDialog(
                reviewState = portfolioAiReviewState,
                closedTradesCount = closedTradesCount,
                onAnalyze = viewModel::requestPortfolioAiReview,
                onDismiss = { showFullScreenAiCoach = false }
            )
        }

        // Single-Trade AI Review Bottom Sheet Overlay (above Floating Top Bar & Bottom Nav)
        AnimatedVisibility(
            visible = aiReviewTargetTrade != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            val activeTarget = aiReviewTargetTrade ?: lastAiReviewTargetTrade
            activeTarget?.let { targetTrade ->
                val freshTrade = trades.firstOrNull { it.id == targetTrade.id } ?: targetTrade
                val reviewState = singleTradeAiReviews[freshTrade.id] ?: AiReviewUiState.Loading
                SingleTradeAiReviewDialog(
                    trade = freshTrade,
                    reviewState = reviewState,
                    onRetryOrRegenerate = { viewModel.requestSingleTradeAiReview(freshTrade, forceRefresh = true) },
                    onDismiss = { aiReviewTargetTrade = null }
                )
            }
        }

        // Quick Close Centered Bento Overlay for active RUN trades (inherits 440dp LocalDensity)
        quickClosingTrade?.let { activeTrade ->
            val freshTrade = trades.firstOrNull { it.id == activeTrade.id } ?: activeTrade
            QuickCloseTradeDialog(
                trade = freshTrade,
                partialExits = partialExitsByTradeId[freshTrade.id].orEmpty(),
                defaultTakerFeePct = defaultTakerFeePct,
                autoFillFeeOnClose = autoFillFeeOnClose,
                onCopyImageUri = viewModel::copyScreenshotFromUri,
                onConfirmClose = { updatedTrade ->
                    viewModel.quickCloseTrade(updatedTrade)
                    if (shouldCelebrateProfit(updatedTrade)) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        profitCelebrationTrigger += 1L
                    }
                    quickClosingTrade = null
                },
                onDismiss = { quickClosingTrade = null }
            )
        }

        // Partial Take Profit / Scale-Out Centered Bento Overlay for active RUN trades
        partialExitTargetTrade?.let { activeTrade ->
            val freshTrade = trades.firstOrNull { it.id == activeTrade.id } ?: activeTrade
            PartialExitDialog(
                trade = freshTrade,
                existingPartials = partialExitsByTradeId[freshTrade.id].orEmpty(),
                defaultTakerFeePct = defaultTakerFeePct,
                autoFillFeeOnClose = autoFillFeeOnClose,
                onFetchLivePrice = { onResult -> viewModel.fetchLivePriceForTrade(freshTrade, onResult) },
                onConfirmPartialExit = { partialExit, moveSlToBep ->
                    viewModel.addPartialExit(
                        trade = freshTrade,
                        partialExit = partialExit,
                        moveSlToBep = moveSlToBep,
                        onAutoClosed = { closedTrade ->
                            if (shouldCelebrateProfit(closedTrade)) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                profitCelebrationTrigger += 1L
                            }
                        }
                    )
                    partialExitTargetTrade = null
                },
                onDismiss = { partialExitTargetTrade = null }
            )
        }

        // Centered Floating Stealth-Black ScalpTrade Modal triggered from Floating Navigation Dock
        AnimatedVisibility(
            visible = showQuickTradeEntry,
            enter = scaleIn(initialScale = 0.96f, animationSpec = tween(160)) + fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.fillMaxSize()
        ) {
            QuickTradeEntryDialog(
                accounts = accounts,
                mainAccountBalance = mainAccountBalance,
                scalpRiskPercent = scalpRiskPercent,
                scalpLeverage = scalpLeverage,
                scalpChecklistItems = scalpChecklistItems,
                guardrails = guardrails,
                trades = trades,
                onSave = { trade ->
                    viewModel.saveQuickTrade(trade)
                    showQuickTradeEntry = false
                },
                onDismiss = { showQuickTradeEntry = false }
            )
        }

        // Dual-Mode Accounts & Capital In-App Overlay (Full-Screen from Settings, Centered Bento Modal from Recap Wallet)
        AnimatedVisibility(
            visible = showManageCapital,
            enter = if (manageCapitalFullScreen) {
                slideInHorizontally(animationSpec = tween(160)) { it / 4 } + fadeIn(tween(140))
            } else {
                fadeIn(tween(140))
            },
            exit = if (manageCapitalFullScreen) {
                slideOutHorizontally(animationSpec = tween(140)) { it / 4 } + fadeOut(tween(120))
            } else {
                fadeOut(tween(120))
            },
            modifier = Modifier.fillMaxSize()
        ) {
            ManageCapitalDialog(
                accounts = accounts,
                transactions = capitalTransactions,
                balanceForAccount = viewModel::currentBalanceForAccount,
                onAddAccount = { name, bal -> viewModel.addAccount(name, bal) },
                onUpdateAccount = viewModel::updateAccount,
                onDeleteAccount = viewModel::deleteAccount,
                onLogCapitalTx = viewModel::addCapitalTransaction,
                onDeleteCapitalTx = viewModel::deleteCapitalTransaction,
                onDismiss = { showManageCapital = false },
                fullScreen = manageCapitalFullScreen
            )
        }

        // Centered In-App Hard-Lock Warning Overlay (NO Android Dialog wrapper)
        AnimatedVisibility(
            visible = riskLimitLockedMarket != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            val lockedMarket = riskLimitLockedMarket ?: MarketType.FUTURE
            RiskLimitReachedOverlay(
                marketType = lockedMarket,
                guardrails = guardrails,
                isCooldownActive = isCooldownActive,
                onDismiss = { riskLimitLockedMarket = null }
            )
        }

        // Centered In-App Add / Edit Rule Obsidian Bento Overlay (covers floating bars & inherits 440dp density)
        AnimatedVisibility(
            visible = ruleEditorRequest != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            lastRuleEditorRequest?.let { req ->
                RuleEditorOverlay(
                    request = req,
                    onConfirmAdd = { text, marketType ->
                        viewModel.addRule(text, marketType)
                        ruleEditorRequest = null
                    },
                    onConfirmEdit = { rule, text ->
                        viewModel.updateRuleText(rule, text)
                        ruleEditorRequest = null
                    },
                    onDismiss = { ruleEditorRequest = null }
                )
            }
        }

        // First-Launch Full-Screen Google Sign-In Overlay (shown only before auth gate completed)
        AnimatedVisibility(
            visible = showAuthGate && !isLockCheckPending,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            AuthScreen(
                isLoading = isAuthLoading,
                errorMessage = authErrorMessage,
                onContinueWithGoogle = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val host = activity ?: context
                    viewModel.signInWithGoogle(host)
                },
                onContinueOffline = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.continueAsGuest()
                }
            )
        }

        // Centered Obsidian Bento Cloud Backup Found Prompt (shown after Google Sign-In when cloud data exists)
        var lastCloudBackupPrompt by remember { mutableStateOf<CloudSyncMetadata?>(null) }
        if (pendingCloudRestorePrompt != null) {
            lastCloudBackupPrompt = pendingCloudRestorePrompt
        }
        AnimatedVisibility(
            visible = pendingCloudRestorePrompt != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            val activePrompt = pendingCloudRestorePrompt ?: lastCloudBackupPrompt
            if (activePrompt != null) {
                CloudBackupFoundOverlay(
                    metadata = activePrompt,
                    onKeepLocal = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.keepLocalAndSyncCloud()
                    },
                    onRestoreFromCloud = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.restoreFromCloudNow()
                    },
                    onDismiss = viewModel::dismissCloudRestorePrompt
                )
            }
        }

        // Neutral Obsidian cover while DataStore resolves initial App Lock & Auth Gate state
        if (isLockCheckPending) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            )
        }

        // Full-Screen Obsidian App Lock Overlay
        AnimatedVisibility(
            visible = isAppLocked,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            AppLockOverlay(
                errorMessage = lockErrorText,
                onUnlockClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    triggerUnlockAuthentication()
                }
            )
        }

        // Snackbar overlay styled as a floating dark rounded pill above the bottom dock (and above overlays)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = if (useRail || showSettingsBackup || showManageCapital || showFullScreenAiCoach || showQuickTradeEntry || showAuthGate) 20.dp else 90.dp
                )
        ) { data ->
            val message = data.visuals.message
            val isError = message.contains("failed", ignoreCase = true) ||
                message.contains("error", ignoreCase = true)
            Surface(
                modifier = Modifier.widthIn(max = 460.dp),
                shape = RoundedCornerShape(22.dp),
                color = colors.snackbarSurface,
                border = BorderStroke(
                    width = 0.8.dp,
                    color = if (isError) colors.loss.copy(alpha = 0.45f) else colors.snackbarBorder
                ),
                shadowElevation = 10.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                        contentDescription = if (isError) "Error" else "Success",
                        tint = if (isError) colors.loss else colors.profit,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        ProfitCelebrationOverlay(
            triggerKey = profitCelebrationTrigger,
            modifier = Modifier.fillMaxSize()
        )
    }

    // Zoomable Chart Screenshot Lightbox
    lightboxImage?.let { (path, pair) ->
        ChartLightboxDialog(
            imagePath = path,
            pairLabel = pair,
            onDismiss = { lightboxImage = null }
        )
    }
}

@Composable
private fun CloudBackupFoundOverlay(
    metadata: CloudSyncMetadata,
    onKeepLocal: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val tradeWord = if (metadata.tradeCount == 1) str("trade_singular") else str("trade_plural")
    val updatedLabel = if (metadata.updatedAtMillis > 0L) {
        Formatters.formatDateTime(metadata.updatedAtMillis)
    } else {
        str("recently")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null
            ) { onDismiss() }
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 344.dp)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null
                ) {}
                .testTag("cloud_backup_found_overlay"),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(0.8.dp, colors.border),
            shadowElevation = 18.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = str("cloud_backup_found"),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = str("cloud_backup_found"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (lang == "ID") "Snapshot tersinkron tersedia untuk akun Anda" else "Synced snapshot available for your account",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(0.6.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = str("snapshot_data"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                            Text(
                                text = if (metadata.tradeCount > 0) {
                                    "${metadata.tradeCount} $tradeWord · ${str("settings")}"
                                } else {
                                    if (lang == "ID") "Pengaturan, Akun & Aturan" else "Settings, Accounts & Rules"
                                },
                                style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = str("last_updated"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                            Text(
                                text = updatedLabel,
                                style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary
                            )
                        }
                        if (metadata.deviceName.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = str("device"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                                Text(
                                    text = metadata.deviceName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Text(
                    text = str("cloud_backup_found_desc"),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = colors.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onKeepLocal,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, colors.border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(42.dp)
                            .testTag("cloud_backup_keep_local_button")
                    ) {
                        Text(
                            text = str("keep_local"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onRestoreFromCloud,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF5F5F7),
                            contentColor = Color(0xFF0A0A0C)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(42.dp)
                            .testTag("cloud_backup_restore_button")
                    ) {
                        Text(
                            text = str("restore_from_cloud"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskLimitReachedOverlay(
    marketType: MarketType,
    guardrails: com.example.domain.RiskGuardrailsState,
    isCooldownActive: Boolean,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    var liveNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(isCooldownActive, guardrails.cooldownEndTimeMillis) {
        if (!isCooldownActive) return@LaunchedEffect
        while (true) {
            liveNowMillis = System.currentTimeMillis()
            val end = guardrails.cooldownEndTimeMillis
            if (end != null && liveNowMillis >= end) break
            delay(1000L)
        }
    }

    val reasons = remember(marketType, guardrails, isCooldownActive, liveNowMillis) {
        val list = if (marketType == MarketType.FUTURE) {
            guardrails.futureBlockReasons(isCooldownActive = isCooldownActive, nowMillis = liveNowMillis)
        } else {
            guardrails.spotBlockReasons(isCooldownActive = isCooldownActive, nowMillis = liveNowMillis)
        }
        if (list.isNotEmpty()) list else listOf("Active Risk Limit reached. Trading is currently paused.")
    }

    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 24.dp)
            .testTag("risk_limit_reached_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(0.8.dp, colors.loss.copy(alpha = 0.45f)),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.lossContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GppBad,
                            contentDescription = "Risk Limit Reached",
                            tint = colors.loss,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = str("risk_limit_reached"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = strFmt("entries_are_locked_fmt", marketTypeLabel(LocalAppLanguage.current, marketType)),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.loss,
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reasons.forEach { reason ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.loss)
                            )
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("risk_limit_reached_close_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceElevated,
                        contentColor = colors.textPrimary
                    ),
                    border = BorderStroke(0.8.dp, colors.border),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = str("close"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AppLockOverlay(
    errorMessage: String?,
    onUnlockClick: () -> Unit
) {
    val colors = LocalTradingColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .testTag("app_lock_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            border = BorderStroke(0.8.dp, colors.border),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                JournalBrandLogo(
                    size = 64.dp,
                    contentDescription = stringResource(R.string.app_name)
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(0.8.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = colors.gold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = str("app_lock").uppercase(),
                            style = MonoTypography.Tiny.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = colors.textSecondary
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = str("journal_locked"),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = errorMessage ?: str("unlock_prompt"),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (errorMessage != null) colors.loss else colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(6.dp))

                Button(
                    onClick = onUnlockClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("app_lock_unlock_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF5F5F7),
                        contentColor = Color(0xFF0A0A0C)
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = str("unlock"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun isDeviceScreenLockSecure(context: Context): Boolean {
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
    return km.isDeviceSecure
}

private fun launchDeviceLockAuthentication(
    activity: Activity,
    cancellationSignal: CancellationSignal,
    onLaunchLegacyCredentialIntent: (Intent) -> Unit,
    onAuthenticated: () -> Unit,
    onAuthError: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        try {
            val builder = BiometricPrompt.Builder(activity)
                .setTitle("Unlock Journal")
                .setSubtitle("Verify your identity to continue")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }

            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onAuthenticated()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED ||
                        errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                    ) {
                        onAuthError("Unlock cancelled. Tap Unlock to try again.")
                    } else {
                        onAuthError(errString?.toString()?.takeIf { it.isNotBlank() } ?: "Authentication failed. Tap Unlock to retry.")
                    }
                }

                override fun onAuthenticationFailed() {
                    onAuthError("Not recognized. Try again or use device PIN.")
                }
            }

            builder.build().authenticate(cancellationSignal, activity.mainExecutor, callback)
            return
        } catch (_: Exception) {
            // Fall through to KeyguardManager credential intent fallback
        }
    }

    val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    @Suppress("DEPRECATION")
    val confirmIntent = km?.createConfirmDeviceCredentialIntent(
        "Unlock Journal",
        "Verify your device PIN, pattern, or password"
    )
    if (confirmIntent != null) {
        onLaunchLegacyCredentialIntent(confirmIntent)
    } else {
        onAuthError("Unable to open device lock screen. Check device security settings.")
    }
}

@Composable
private fun FloatingTopBarPill(
    totalPortfolioBalance: Double,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.floatingTopBarSurface,
            border = BorderStroke(0.8.dp, colors.floatingBarBorder),
            shadowElevation = 10.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    JournalBrandLogo(
                        size = 36.dp,
                        contentDescription = stringResource(R.string.app_name)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TopBarEquityPill(
                            totalPortfolioBalance = totalPortfolioBalance
                        )
                    }
                }

                val settingsDesc = stringResource(R.string.cd_settings)
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = settingsDesc }
                        .testTag("open_settings_button")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(colors.textSecondary)
                        )
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(colors.textSecondary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingCapsuleBottomDock(
    selectedTab: MainTab,
    hasGuardrailAlert: Boolean,
    activeFutureRunCount: Int,
    activeSpotRunCount: Int,
    isQuickEntryOpen: Boolean,
    isQuickEntryLocked: Boolean = false,
    onSelectTab: (MainTab) -> Unit,
    onOpenQuickTradeEntry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val leftTabs = listOf(MainTab.RULES, MainTab.FUTURE)
    val rightTabs = listOf(MainTab.SPOT, MainTab.RECAP)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(28.dp),
            color = colors.floatingBottomBarSurface,
            border = BorderStroke(0.8.dp, colors.floatingBarBorder),
            shadowElevation = 12.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leftTabs.forEach { tab ->
                    DockNavTabItem(
                        tab = tab,
                        selected = selectedTab == tab,
                        hasGuardrailAlert = hasGuardrailAlert,
                        activeFutureRunCount = activeFutureRunCount,
                        activeSpotRunCount = activeSpotRunCount,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Center Quick Trade Entry Action Button inside the Floating Dock
                val showLockedAppearance = isQuickEntryLocked && !isQuickEntryOpen
                val quickBtnBg by animateColorAsState(
                    targetValue = when {
                        showLockedAppearance -> colors.surfaceElevated
                        isQuickEntryOpen -> colors.surfaceElevated
                        else -> colors.gold
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "dock_quick_trade_bg"
                )
                val quickBtnFg by animateColorAsState(
                    targetValue = when {
                        showLockedAppearance -> colors.textMuted
                        isQuickEntryOpen -> colors.textPrimary
                        else -> colors.onAccent
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "dock_quick_trade_fg"
                )
                Surface(
                    onClick = onOpenQuickTradeEntry,
                    shape = RoundedCornerShape(18.dp),
                    color = quickBtnBg,
                    border = when {
                        isQuickEntryOpen -> BorderStroke(1.dp, colors.textPrimary.copy(alpha = 0.7f))
                        showLockedAppearance -> BorderStroke(0.8.dp, colors.border)
                        else -> null
                    },
                    shadowElevation = if (isQuickEntryOpen || showLockedAppearance) 0.dp else 4.dp,
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .size(48.dp)
                        .graphicsLayer { alpha = if (showLockedAppearance) 0.48f else 1f }
                        .pressScale(0.92f)
                        .testTag("dock_quick_trade_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = stringResource(R.string.cd_quick_trade_entry),
                            tint = quickBtnFg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                rightTabs.forEach { tab ->
                    DockNavTabItem(
                        tab = tab,
                        selected = selectedTab == tab,
                        hasGuardrailAlert = hasGuardrailAlert,
                        activeFutureRunCount = activeFutureRunCount,
                        activeSpotRunCount = activeSpotRunCount,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DockNavTabItem(
    tab: MainTab,
    selected: Boolean,
    hasGuardrailAlert: Boolean,
    activeFutureRunCount: Int,
    activeSpotRunCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val pillColor by animateColorAsState(
        targetValue = if (selected) colors.dockActivePill else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "dock_pill_bg_${tab.route}"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) colors.textPrimary else colors.textSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "dock_pill_label_${tab.route}"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = pillColor,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("nav_tab_${tab.route}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BadgedTabNavIcon(
                tab = tab,
                selected = selected,
                hasGuardrailAlert = hasGuardrailAlert,
                activeFutureCount = activeFutureRunCount,
                activeSpotCount = activeSpotRunCount
            )
            Text(
                text = mainTabLabel(LocalAppLanguage.current, tab),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TopBarEquityPill(
    totalPortfolioBalance: Double
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val animatedBalance by animateFloatAsState(
        targetValue = totalPortfolioBalance.toFloat(),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "top_bar_equity_roll"
    )
    val displayBalance = if (animatedBalance == totalPortfolioBalance.toFloat()) {
        totalPortfolioBalance
    } else {
        animatedBalance.toDouble()
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = colors.surfaceElevated,
        border = BorderStroke(0.8.dp, colors.border),
        modifier = Modifier.testTag("top_bar_equity_pill")
    ) {
        Text(
            text = Formatters.formatUsd(displayBalance, masked = isPrivacyMode),
            style = MonoTypography.Tiny.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = colors.textSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
        )
    }
}

@Composable
private fun BadgedTabNavIcon(
    tab: MainTab,
    selected: Boolean,
    hasGuardrailAlert: Boolean,
    activeFutureCount: Int,
    activeSpotCount: Int
) {
    val colors = LocalTradingColors.current
    val showRulesDot = tab == MainTab.RULES && hasGuardrailAlert
    val activeRunCount = when (tab) {
        MainTab.FUTURE -> activeFutureCount
        MainTab.SPOT -> activeSpotCount
        else -> 0
    }
    var lastPositiveRunCount by remember(tab) {
        mutableIntStateOf(activeRunCount.coerceAtLeast(1))
    }
    if (activeRunCount > 0) {
        lastPositiveRunCount = activeRunCount
    }

    BadgedBox(
        badge = {
            when (tab) {
                MainTab.RULES -> {
                    AnimatedVisibility(
                        visible = showRulesDot,
                        enter = scaleIn() + fadeIn(),
                        exit = scaleOut() + fadeOut()
                    ) {
                        Badge(
                            containerColor = colors.loss,
                            modifier = Modifier
                                .size(8.dp)
                                .testTag("nav_badge_rules_alert")
                        )
                    }
                }

                MainTab.FUTURE, MainTab.SPOT -> {
                    AnimatedVisibility(
                        visible = activeRunCount > 0,
                        enter = scaleIn() + fadeIn(),
                        exit = scaleOut() + fadeOut()
                    ) {
                        Badge(
                            containerColor = if (selected) colors.gold else colors.goldContainer,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else colors.gold,
                            modifier = Modifier.testTag("nav_badge_${tab.route}_count")
                        ) {
                            Text(
                                text = if (lastPositiveRunCount > 99) "99+" else lastPositiveRunCount.toString(),
                                style = MonoTypography.Tiny.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                MainTab.RECAP -> Unit
            }
        }
    ) {
        TabNavIcon(tab = tab, selected = selected)
    }
}

private fun shouldCelebrateProfit(trade: TradeEntity): Boolean {
    return trade.status == TradeStatus.TP.name ||
        (trade.status == TradeStatus.CLOSE.name && trade.pnlDollar > 0.0)
}

private data class CelebrationParticle(
    val offsetXFraction: Float,
    val velocityXFraction: Float,
    val initialVelocityYFraction: Float,
    val gravityFraction: Float,
    val sizeDp: Float,
    val shape: Int,
    val isGold: Boolean,
    val startAngleDeg: Float,
    val rotationDeltaDeg: Float,
    val delayFrac: Float
)

@Composable
fun ProfitCelebrationOverlay(
    triggerKey: Long,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0L) return

    val colors = LocalTradingColors.current
    val goldColor = colors.gold
    val profitColor = colors.profit

    var isAnimating by remember(triggerKey) { mutableStateOf(true) }
    val progress = remember(triggerKey) { Animatable(0f) }

    val particles = remember(triggerKey) {
        val rng = Random(triggerKey * 31L + 17L)
        List(24) { idx ->
            val spread = ((idx + 0.5f) / 24f) * 2f - 1f
            CelebrationParticle(
                offsetXFraction = (rng.nextFloat() - 0.5f) * 0.06f,
                velocityXFraction = spread * 0.44f + (rng.nextFloat() - 0.5f) * 0.08f,
                initialVelocityYFraction = -0.10f - rng.nextFloat() * 0.14f,
                gravityFraction = 0.48f + rng.nextFloat() * 0.22f,
                sizeDp = 4.5f + rng.nextFloat() * 3.5f,
                shape = idx % 3,
                isGold = idx % 2 == 0,
                startAngleDeg = rng.nextFloat() * 360f,
                rotationDeltaDeg = (if (spread >= 0f) 1f else -1f) * (140f + rng.nextFloat() * 180f),
                delayFrac = rng.nextFloat() * 0.10f
            )
        }
    }

    LaunchedEffect(triggerKey) {
        isAnimating = true
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing)
        )
        isAnimating = false
    }

    if (!isAnimating) return

    Canvas(modifier = modifier) {
        val rawP = progress.value
        val originX = size.width * 0.5f
        val originY = size.height * 0.13f

        for (i in particles.indices) {
            val p = particles[i]
            val t = ((rawP - p.delayFrac) / (1f - p.delayFrac)).coerceIn(0f, 1f)
            if (t <= 0f || t >= 1f) continue

            val dragT = 1f - (1f - t) * (1f - t)
            val px = originX + (p.offsetXFraction + p.velocityXFraction * dragT) * size.width
            val py = originY + (p.initialVelocityYFraction * t + 0.5f * p.gravityFraction * t * t) * size.height

            val alpha = when {
                t < 0.10f -> t / 0.10f
                t > 0.55f -> (1f - t) / 0.45f
                else -> 1f
            }.coerceIn(0f, 1f) * 0.92f

            val baseSizePx = p.sizeDp.dp.toPx() * (1f - 0.28f * t)
            val particleColor = (if (p.isGold) goldColor else profitColor).copy(alpha = alpha)
            val center = Offset(px, py)
            val angle = p.startAngleDeg + p.rotationDeltaDeg * t

            rotate(degrees = angle, pivot = center) {
                when (p.shape) {
                    0 -> {
                        val side = baseSizePx * 0.95f
                        drawRect(
                            color = particleColor,
                            topLeft = Offset(px - side / 2f, py - side / 2f),
                            size = Size(side, side)
                        )
                    }
                    1 -> {
                        val barW = baseSizePx * 1.45f
                        val barH = baseSizePx * 0.52f
                        drawRoundRect(
                            color = particleColor,
                            topLeft = Offset(px - barW / 2f, py - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                        )
                    }
                    else -> {
                        drawCircle(
                            color = particleColor,
                            radius = baseSizePx * 0.42f,
                            center = center
                        )
                    }
                }
            }
        }
    }
}
