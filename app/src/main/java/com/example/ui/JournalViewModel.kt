package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AccountEntity
import com.example.data.AppDatabase
import com.example.data.AppPreferences
import com.example.data.BackupManager
import com.example.data.CapitalTransactionEntity
import com.example.data.CapitalTxType
import com.example.data.DateRangePreset
import com.example.data.LastUsedTradeDefaults
import com.example.data.LocalStorageSummary
import com.example.data.MarketFilter
import com.example.data.MarketType
import com.example.data.MtmUpdateEntity
import com.example.data.PartialExitEntity
import com.example.data.PreferencesManager
import com.example.data.RiskGuardrailSettings
import com.example.data.RuleCheckStatus
import com.example.data.RuleItemEntity
import com.example.data.StrategyEntity
import com.example.data.TradeEntity
import com.example.data.TradeRepository
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.data.TradeTagCodec
import com.example.data.TradeTagEntity
import com.example.domain.AiTradeCoachService
import com.example.domain.AnalyticsEngine
import com.example.domain.AuthUserState
import com.example.domain.CloudBackupPreview
import com.example.domain.CloudSyncManager
import com.example.domain.CloudSyncMetadata
import com.example.domain.CloudSyncUiState
import com.example.domain.GoogleAuthManager
import com.example.domain.LivePriceResult
import com.example.domain.LivePriceService
import com.example.domain.RecapAnalytics
import com.example.domain.RiskCalculator
import com.example.domain.RiskGuardrailsState
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import kotlin.math.abs

data class ResolvedQuickTradeDefaults(
    val marketType: MarketType = MarketType.FUTURE,
    val side: TradeSide = TradeSide.LONG,
    val accountId: Long = 1L,
    val accountName: String = "Main Account",
    val accountBalance: Double = 10000.0,
    val strategy: String = "Retracement",
    val riskPercent: Double = 1.0,
    val leverage: Double = 5.0,
    val slDistancePercent: Double = 1.5,
    val tpDistancePercent: Double = 3.0,
    val emotionBefore: String = "Calm",
    val isFromLastTrade: Boolean = false
)

enum class MainTab(val route: String, val label: String) {
    RULES("rules", "Rules"),
    FUTURE("future", "Future"),
    SPOT("spot", "Spot"),
    RECAP("recap", "Recap")
}

data class TradeFilterState(
    val accountId: Long? = null,
    val status: String? = null,
    val strategy: String? = null,
    val tag: String? = null,
    val pairQuery: String = "",
    val datePreset: DateRangePreset = DateRangePreset.ALL_TIME,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null
)

data class RecapFilterState(
    val accountId: Long? = null,
    val marketFilter: MarketFilter = MarketFilter.ALL,
    val selectedTags: Set<String> = emptySet(),
    val datePreset: DateRangePreset = DateRangePreset.ALL_TIME,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null
)

sealed interface AiReviewUiState {
    data object Idle : AiReviewUiState
    data object Loading : AiReviewUiState
    data class Success(
        val text: String,
        val generatedAtMillis: Long,
        val includedChartImage: Boolean = false,
        val modelUsed: String = AiTradeCoachService.PRIMARY_MODEL_ID,
        val modelDisplayLabel: String = AiTradeCoachService.formatModelDisplayName(modelUsed, usedFallback = false)
    ) : AiReviewUiState
    data class Error(val message: String) : AiReviewUiState
}

class JournalViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val prefs = PreferencesManager(application)
    private val repository = TradeRepository(db, prefs)

    val accounts: StateFlow<List<AccountEntity>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val capitalTransactions: StateFlow<List<CapitalTransactionEntity>> = repository.capitalTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rules: StateFlow<List<RuleItemEntity>> = repository.rules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val strategies: StateFlow<List<StrategyEntity>> = repository.strategies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tradeTags: StateFlow<List<TradeTagEntity>> = repository.tradeTags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trades: StateFlow<List<TradeEntity>> = repository.trades
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val availableTagNames: StateFlow<List<String>> = combine(tradeTags, trades) { savedTags, allTrades ->
        val seen = LinkedHashSet<String>()
        val ordered = mutableListOf<String>()
        savedTags.forEach { tag ->
            val cleaned = TradeTagCodec.normalize(tag.name)
            if (cleaned.isNotEmpty() && seen.add(cleaned.lowercase())) {
                ordered.add(cleaned)
            }
        }
        allTrades.forEach { trade ->
            trade.tagList().forEach { tagName ->
                if (seen.add(tagName.lowercase())) {
                    ordered.add(tagName)
                }
            }
        }
        ordered
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mtmUpdatesByTradeId: StateFlow<Map<Long, List<MtmUpdateEntity>>> = repository.mtmUpdates
        .map { list -> list.groupBy { it.tradeId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val partialExitsByTradeId: StateFlow<Map<Long, List<PartialExitEntity>>> = repository.partialExits
        .map { list -> list.groupBy { it.tradeId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val customGeminiApiKey: StateFlow<String> = repository.customGeminiApiKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val appPreferences: StateFlow<AppPreferences> = repository.appPreferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val isPrivacyMode: StateFlow<Boolean> = repository.isPrivacyMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val guardrailSettings: StateFlow<RiskGuardrailSettings> = repository.riskGuardrailSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RiskGuardrailSettings())

    val lastRiskLimitSavedAtMillis: StateFlow<Long> = repository.lastRiskLimitSavedAtMillis
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val scalpRiskPercent: StateFlow<Double> = repository.scalpRiskPercent
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0)

    val scalpLeverage: StateFlow<Double> = repository.scalpLeverage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 50.0)

    val scalpChecklistItems: StateFlow<List<String>> = repository.scalpChecklistItems
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            PreferencesManager.DEFAULT_SCALP_CHECKLIST_ITEMS
        )

    val defaultMakerFeePct: StateFlow<Double> = repository.defaultMakerFeePct
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.02)

    val defaultTakerFeePct: StateFlow<Double> = repository.defaultTakerFeePct
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.05)

    val autoFillFeeOnClose: StateFlow<Boolean> = repository.autoFillFeeOnClose
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val aiCoachStyle: StateFlow<String> = repository.aiCoachStyle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiTradeCoachService.COACH_STYLE_BALANCED)

    val sessionTimezone: StateFlow<String> = repository.sessionTimezone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "LOCAL")

    val appLockEnabledState: StateFlow<Boolean?> = repository.appLockEnabled
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val appLockEnabled: StateFlow<Boolean> = repository.appLockEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hasCompletedAuthGateState: StateFlow<Boolean?> = repository.hasCompletedAuthGate
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val hasCompletedAuthGate: StateFlow<Boolean> = repository.hasCompletedAuthGate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val authUser: StateFlow<AuthUserState> = GoogleAuthManager.observeAuthState(application)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = GoogleAuthManager.currentUserState(application)
        )

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    private val _authErrorMessage = MutableStateFlow<String?>(null)
    val authErrorMessage: StateFlow<String?> = _authErrorMessage.asStateFlow()

    val autoCloudSyncEnabled: StateFlow<Boolean> = repository.autoCloudSyncEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val lastCloudSyncMillis: StateFlow<Long> = repository.lastCloudSyncMillis
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    private val _cloudSyncState = MutableStateFlow<CloudSyncUiState>(CloudSyncUiState.Idle)
    val cloudSyncState: StateFlow<CloudSyncUiState> = _cloudSyncState.asStateFlow()

    private val _pendingCloudRestorePrompt = MutableStateFlow<CloudSyncMetadata?>(null)
    val pendingCloudRestorePrompt: StateFlow<CloudSyncMetadata?> = _pendingCloudRestorePrompt.asStateFlow()

    private val cloudSyncMutex = Mutex()
    private var autoSyncJob: Job? = null
    private var cloudSyncListener: ListenerRegistration? = null
    private var cloudSyncListenerUid: String? = null
    private var lastAppliedCloudTimestampMillis: Long = 0L
    @Volatile
    private var lastLocalMutationMillis: Long = 0L
    @Volatile
    private var hasPendingLocalSync: Boolean = false
    @Volatile
    private var isUploadingToCloud: Boolean = false
    @Volatile
    private var isApplyingRemoteSnapshot: Boolean = false
    private var isCheckingCloudOnSignIn: Boolean = false

    val lastUsedTradeDefaults: StateFlow<LastUsedTradeDefaults> = repository.lastUsedTradeDefaults
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LastUsedTradeDefaults())

    val quickTradeDefaults: StateFlow<ResolvedQuickTradeDefaults> = combine(
        lastUsedTradeDefaults,
        trades,
        accounts,
        capitalTransactions,
        combine(strategies, guardrailSettings) { s, g -> s to g }
    ) { saved, allTrades, allAccounts, allTxs, (allStrategies, settings) ->
        val latestTrade = allTrades
            .filter { !it.isDummy }
            .maxByOrNull { it.openTimeMillis }
            ?: allTrades.maxByOrNull { it.openTimeMillis }

        val latestFutureTrade = allTrades
            .filter { !it.isDummy && it.marketType == MarketType.FUTURE.name }
            .maxByOrNull { it.openTimeMillis }
            ?: allTrades
                .filter { it.marketType == MarketType.FUTURE.name }
                .maxByOrNull { it.openTimeMillis }

        val resolvedMarket = when {
            saved.hasSavedDefaults -> MarketType.fromString(saved.marketType)
            latestTrade != null -> MarketType.fromString(latestTrade.marketType)
            else -> MarketType.FUTURE
        }

        val resolvedSide = when {
            saved.hasSavedDefaults -> TradeSide.fromString(saved.side)
            latestFutureTrade != null -> TradeSide.fromString(latestFutureTrade.side)
            else -> TradeSide.LONG
        }

        val targetAccountId = when {
            saved.hasSavedDefaults && saved.accountId > 0L -> saved.accountId
            latestTrade != null -> latestTrade.accountId
            else -> allAccounts.firstOrNull()?.id ?: 1L
        }
        val resolvedAccount = allAccounts.firstOrNull { it.id == targetAccountId } ?: allAccounts.firstOrNull()
        val accountBalance = if (resolvedAccount != null) {
            AnalyticsEngine.computeAccountCurrentBalance(resolvedAccount, allTxs, allTrades)
        } else {
            10000.0
        }

        val resolvedStrategy = when {
            saved.hasSavedDefaults && saved.strategy.isNotBlank() -> saved.strategy
            latestTrade != null && latestTrade.strategy.isNotBlank() -> latestTrade.strategy
            allStrategies.isNotEmpty() -> allStrategies.first().name
            else -> "Retracement"
        }

        val resolvedRiskPct = when {
            saved.hasSavedDefaults && saved.riskPercent > 0.0 -> saved.riskPercent
            latestTrade != null && latestTrade.riskPercent > 0.0 -> latestTrade.riskPercent
            else -> settings.defaultRiskPercent
        }.coerceIn(0.1, 100.0)

        val resolvedLeverage = when {
            saved.hasSavedDefaults && saved.leverage >= 1.0 -> saved.leverage
            latestFutureTrade != null && latestFutureTrade.leverage >= 1.0 -> latestFutureTrade.leverage
            else -> 5.0
        }.coerceIn(1.0, 200.0)

        val latestSlPct = allTrades
            .sortedByDescending { it.openTimeMillis }
            .firstOrNull { it.entryPrice > 0.0 && it.stopLossPrice > 0.0 }
            ?.let { (abs(it.entryPrice - it.stopLossPrice) / it.entryPrice) * 100.0 }
            ?.takeIf { it in 0.01..95.0 }

        val latestTpPct = allTrades
            .sortedByDescending { it.openTimeMillis }
            .firstOrNull { it.entryPrice > 0.0 && it.takeProfitPrice > 0.0 }
            ?.let { (abs(it.takeProfitPrice - it.entryPrice) / it.entryPrice) * 100.0 }
            ?.takeIf { it in 0.01..500.0 }

        val resolvedSlPct = when {
            saved.hasSavedDefaults && saved.slDistancePercent > 0.0 -> saved.slDistancePercent
            latestSlPct != null -> latestSlPct
            else -> 1.5
        }

        val resolvedTpPct = when {
            saved.hasSavedDefaults && saved.tpDistancePercent > 0.0 -> saved.tpDistancePercent
            latestTpPct != null -> latestTpPct
            else -> 3.0
        }

        val resolvedEmotion = when {
            saved.hasSavedDefaults && saved.emotionBefore.isNotBlank() -> saved.emotionBefore
            latestTrade != null && latestTrade.emotionBefore.isNotBlank() -> latestTrade.emotionBefore
            else -> "Calm"
        }

        ResolvedQuickTradeDefaults(
            marketType = resolvedMarket,
            side = resolvedSide,
            accountId = resolvedAccount?.id ?: 1L,
            accountName = resolvedAccount?.name ?: "Main Account",
            accountBalance = accountBalance,
            strategy = resolvedStrategy,
            riskPercent = resolvedRiskPct,
            leverage = resolvedLeverage,
            slDistancePercent = resolvedSlPct,
            tpDistancePercent = resolvedTpPct,
            emotionBefore = resolvedEmotion,
            isFromLastTrade = saved.hasSavedDefaults || latestTrade != null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ResolvedQuickTradeDefaults())

    private val _portfolioAiReviewState = MutableStateFlow<AiReviewUiState>(AiReviewUiState.Idle)
    val portfolioAiReviewState: StateFlow<AiReviewUiState> = _portfolioAiReviewState.asStateFlow()

    private val _singleTradeAiReviews = MutableStateFlow<Map<Long, AiReviewUiState>>(emptyMap())
    val singleTradeAiReviews: StateFlow<Map<Long, AiReviewUiState>> = _singleTradeAiReviews.asStateFlow()

    private val _selectedTab = MutableStateFlow(MainTab.RULES)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _futureFilter = MutableStateFlow(TradeFilterState())
    val futureFilter: StateFlow<TradeFilterState> = _futureFilter.asStateFlow()

    private val _spotFilter = MutableStateFlow(TradeFilterState())
    val spotFilter: StateFlow<TradeFilterState> = _spotFilter.asStateFlow()

    private val _recapFilter = MutableStateFlow(RecapFilterState())
    val recapFilter: StateFlow<RecapFilterState> = _recapFilter.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private val _isSyncingAllMtm = MutableStateFlow(false)
    val isSyncingAllMtm: StateFlow<Boolean> = _isSyncingAllMtm.asStateFlow()

    private val _syncingMtmTradeIds = MutableStateFlow<Set<Long>>(emptySet())
    val syncingMtmTradeIds: StateFlow<Set<Long>> = _syncingMtmTradeIds.asStateFlow()

    private val _pendingManualMtmQueue = MutableStateFlow<List<TradeEntity>>(emptyList())
    val pendingManualMtmTrade: StateFlow<TradeEntity?> = _pendingManualMtmQueue
        .map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _storageSummary = MutableStateFlow(LocalStorageSummary())
    val storageSummary: StateFlow<LocalStorageSummary> = _storageSummary.asStateFlow()

    private val _isStorageBusy = MutableStateFlow(false)
    val isStorageBusy: StateFlow<Boolean> = _isStorageBusy.asStateFlow()

    val guardrails: StateFlow<RiskGuardrailsState> = combine(
        accounts,
        capitalTransactions,
        trades,
        guardrailSettings
    ) { accs, txs, trds, settings ->
        AnalyticsEngine.computeGuardrails(accs, txs, trds, settings)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        RiskGuardrailsState(0.0, 0.0, 0.0, 0.0, 0, 3, 0, 2, alerts = emptyList())
    )

    val recapAnalytics: StateFlow<RecapAnalytics> = combine(
        accounts,
        capitalTransactions,
        trades,
        recapFilter
    ) { accs, txs, trds, filter ->
        val (startMs, endMs) = resolveDateBounds(filter.datePreset, filter.customStartMillis, filter.customEndMillis)
        AnalyticsEngine.computeRecap(
            accounts = accs,
            transactions = txs,
            allTrades = trds,
            selectedAccountId = filter.accountId,
            marketFilter = filter.marketFilter,
            startMillis = startMs,
            endMillis = endMs,
            selectedTags = filter.selectedTags
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AnalyticsEngine.computeRecap(emptyList(), emptyList(), emptyList(), null, MarketFilter.ALL, null, null)
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            refreshStorageSummary()
        }
        viewModelScope.launch {
            repository.appPreferences.collect { pref ->
                Formatters.displayCurrency = pref.displayCurrency
            }
        }
        viewModelScope.launch {
            repository.isPrivacyMode.collect { masked ->
                Formatters.isPrivacyMode = masked
            }
        }
        viewModelScope.launch {
            repository.sessionTimezone.collect { tz ->
                Formatters.sessionTimezone = tz
            }
        }
        viewModelScope.launch {
            lastAppliedCloudTimestampMillis = repository.lastCloudSyncMillis.first()
            combine(authUser, autoCloudSyncEnabled) { user, autoEnabled ->
                user to autoEnabled
            }
                .distinctUntilChanged()
                .collect { (user, autoEnabled) ->
                    val shouldListen = user.isSignedIn && user.uid.isNotBlank() && autoEnabled
                    if (!shouldListen) {
                        detachCloudSyncListener()
                    } else if (cloudSyncListener == null || cloudSyncListenerUid != user.uid) {
                        detachCloudSyncListener()
                        cloudSyncListenerUid = user.uid
                        cloudSyncListener = CloudSyncManager.observeCloudSync(
                            context = getApplication(),
                            uid = user.uid
                        ) { remote ->
                            handleRemoteCloudSnapshot(user.uid, remote)
                        }
                    }
                }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun signInWithGoogle(activityContext: Context) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            isCheckingCloudOnSignIn = true
            _authErrorMessage.value = null
            var startedCloudCheck = false
            try {
                val result = GoogleAuthManager.signInWithGoogle(activityContext)
                result.onSuccess { user ->
                    repository.setHasCompletedAuthGate(true)
                    val label = user.displayName.ifBlank { user.email.ifBlank { "Google Account" } }
                    _snackbarMessages.tryEmit("Signed in as $label")
                    if (user.uid.isNotBlank()) {
                        startedCloudCheck = true
                        checkCloudBackupAfterSignIn(user.uid)
                    }
                }.onFailure { err ->
                    val message = err.message?.takeIf { it.isNotBlank() } ?: "Google Sign-In failed."
                    _authErrorMessage.value = message
                    _snackbarMessages.tryEmit(message)
                }
            } finally {
                if (!startedCloudCheck) {
                    isCheckingCloudOnSignIn = false
                }
                _isAuthLoading.value = false
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _isAuthLoading.value = true
            try {
                autoSyncJob?.cancel()
                autoSyncJob = null
                detachCloudSyncListener()
                lastAppliedCloudTimestampMillis = 0L
                lastLocalMutationMillis = 0L
                hasPendingLocalSync = false
                _pendingCloudRestorePrompt.value = null
                _cloudSyncState.value = CloudSyncUiState.Idle
                GoogleAuthManager.signOut(getApplication())
                _authErrorMessage.value = null
                _snackbarMessages.tryEmit("Signed out")
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            _authErrorMessage.value = null
            repository.setHasCompletedAuthGate(true)
        }
    }

    fun setAutoCloudSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoCloudSyncEnabled(enabled)
            if (!enabled) {
                autoSyncJob?.cancel()
                autoSyncJob = null
                detachCloudSyncListener()
            }
            _snackbarMessages.tryEmit(
                if (enabled) "Auto Cloud Sync enabled" else "Auto Cloud Sync paused"
            )
        }
    }

    fun syncToCloudNow() {
        val user = authUser.value
        if (!user.isSignedIn || user.uid.isBlank()) {
            _snackbarMessages.tryEmit("Sign in with Google to sync to cloud")
            return
        }
        if (_cloudSyncState.value is CloudSyncUiState.Syncing) return
        autoSyncJob?.cancel()
        autoSyncJob = null
        viewModelScope.launch {
            performCloudPush(user.uid, showSnackbar = true)
        }
    }

    fun restoreFromCloudNow() {
        val user = authUser.value
        if (!user.isSignedIn || user.uid.isBlank()) {
            _snackbarMessages.tryEmit("Sign in with Google to restore from cloud")
            return
        }
        if (_cloudSyncState.value is CloudSyncUiState.Syncing) return
        autoSyncJob?.cancel()
        autoSyncJob = null
        _pendingCloudRestorePrompt.value = null

        viewModelScope.launch {
            cloudSyncMutex.withLock {
                _cloudSyncState.value = CloudSyncUiState.Syncing
                val pullResult = CloudSyncManager.pullSnapshot(getApplication(), user.uid)
                pullResult.onSuccess { (payloadJson, updatedAtMillis) ->
                    val restoreResult = withContext(Dispatchers.IO) {
                        runCatching { repository.restoreCloudJsonSnapshot(payloadJson) }
                    }
                    restoreResult.onSuccess { restoredTrades ->
                        val syncedAt = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
                        hasPendingLocalSync = false
                        lastLocalMutationMillis = 0L
                        lastAppliedCloudTimestampMillis = maxOf(lastAppliedCloudTimestampMillis, syncedAt)
                        repository.setLastCloudSyncMillis(syncedAt)
                        _cloudSyncState.value = CloudSyncUiState.Success(syncedAt)
                        refreshStorageSummary()
                        val tradeWord = if (restoredTrades == 1) "trade" else "trades"
                        _snackbarMessages.tryEmit("Restored $restoredTrades $tradeWord from cloud")
                    }.onFailure { err ->
                        val msg = err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Failed to parse cloud backup"
                        _cloudSyncState.value = CloudSyncUiState.Error(msg)
                        _snackbarMessages.tryEmit("Cloud restore failed: $msg")
                    }
                }.onFailure { err ->
                    val msg = err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not download cloud backup"
                    _cloudSyncState.value = CloudSyncUiState.Error(msg)
                    _snackbarMessages.tryEmit("Cloud restore failed: $msg")
                }
            }
        }
    }

    fun keepLocalAndSyncCloud() {
        _pendingCloudRestorePrompt.value = null
        markLocalMutation()
        val user = authUser.value
        if (user.isSignedIn && user.uid.isBlank().not() && autoCloudSyncEnabled.value) {
            viewModelScope.launch {
                performCloudPush(user.uid, showSnackbar = true)
            }
        } else {
            _snackbarMessages.tryEmit("Kept local journal data")
        }
    }

    fun dismissCloudRestorePrompt() {
        _pendingCloudRestorePrompt.value = null
    }

    private fun checkCloudBackupAfterSignIn(uid: String) {
        viewModelScope.launch {
            try {
                val metadataResult = CloudSyncManager.fetchCloudMetadata(getApplication(), uid)
                metadataResult.onSuccess { metadata ->
                    if (metadata.exists) {
                        _pendingCloudRestorePrompt.value = metadata
                    } else if (autoCloudSyncEnabled.value) {
                        performCloudPush(uid, showSnackbar = false)
                    }
                }
            } finally {
                isCheckingCloudOnSignIn = false
            }
        }
    }

    private fun detachCloudSyncListener() {
        cloudSyncListener?.remove()
        cloudSyncListener = null
        cloudSyncListenerUid = null
    }

    private fun markLocalMutation() {
        lastLocalMutationMillis = maxOf(lastLocalMutationMillis, System.currentTimeMillis())
        hasPendingLocalSync = true
    }

    private fun handleRemoteCloudSnapshot(expectedUid: String, remote: CloudBackupPreview) {
        viewModelScope.launch {
            cloudSyncMutex.withLock {
                val activeUser = authUser.value
                if (!activeUser.isSignedIn || activeUser.uid != expectedUid || !autoCloudSyncEnabled.value) {
                    return@withLock
                }
                if (hasPendingLocalSync ||
                    autoSyncJob?.isActive == true ||
                    isUploadingToCloud ||
                    isCheckingCloudOnSignIn ||
                    _pendingCloudRestorePrompt.value != null
                ) {
                    return@withLock
                }
                val currentKnownTs = maxOf(
                    lastAppliedCloudTimestampMillis,
                    lastCloudSyncMillis.value,
                    lastLocalMutationMillis
                )
                if (remote.updatedAtMillis <= currentKnownTs + 500L) {
                    return@withLock
                }
                if (isApplyingRemoteSnapshot) {
                    return@withLock
                }

                isApplyingRemoteSnapshot = true
                val previousTs = currentKnownTs
                lastAppliedCloudTimestampMillis = remote.updatedAtMillis

                try {
                    val restoreResult = withContext(Dispatchers.IO) {
                        runCatching { repository.restoreCloudJsonSnapshot(remote.payloadJson) }
                    }
                    restoreResult.onSuccess {
                        val syncedAt = remote.updatedAtMillis
                        lastAppliedCloudTimestampMillis = maxOf(lastAppliedCloudTimestampMillis, syncedAt)
                        repository.setLastCloudSyncMillis(syncedAt)
                        _cloudSyncState.value = CloudSyncUiState.Success(syncedAt)
                        refreshStorageSummary()
                        val sourceLabel = remote.deviceName.ifBlank { "Cloud" }
                        _snackbarMessages.tryEmit("Auto-synced from $sourceLabel")
                    }.onFailure { err ->
                        lastAppliedCloudTimestampMillis = previousTs
                        android.util.Log.w("CloudSync", "Auto-pull restore failed: ${err.message}")
                    }
                } finally {
                    isApplyingRemoteSnapshot = false
                }
            }
        }
    }

    override fun onCleared() {
        detachCloudSyncListener()
        autoSyncJob?.cancel()
        super.onCleared()
    }

    private fun scheduleAutoSync(immediate: Boolean = false) {
        markLocalMutation()
        val user = authUser.value
        if (!user.isSignedIn || user.uid.isBlank() || !autoCloudSyncEnabled.value || _pendingCloudRestorePrompt.value != null) {
            return
        }
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            if (!immediate) {
                delay(3_000L)
            }
            val activeUser = authUser.value
            if (!activeUser.isSignedIn || activeUser.uid.isBlank() || !autoCloudSyncEnabled.value || _pendingCloudRestorePrompt.value != null) {
                return@launch
            }
            performCloudPush(activeUser.uid, showSnackbar = false)
        }
    }

    private suspend fun performCloudPush(uid: String, showSnackbar: Boolean) {
        cloudSyncMutex.withLock {
            isUploadingToCloud = true
            _cloudSyncState.value = CloudSyncUiState.Syncing
            try {
                var lastSyncedTradeCount = 0
                var didSucceed = false
                while (true) {
                    val mutationWatermark = lastLocalMutationMillis
                    val exportResult = withContext(Dispatchers.IO) {
                        runCatching { repository.exportJsonSnapshotWithCount() }
                    }
                    val (payloadJson, tradeCount) = exportResult.getOrElse { err ->
                        val msg = err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Failed to build backup snapshot"
                        _cloudSyncState.value = CloudSyncUiState.Error(msg)
                        if (showSnackbar) {
                            _snackbarMessages.tryEmit("Cloud sync failed: $msg")
                        }
                        return
                    }

                    val pushResult = CloudSyncManager.pushSnapshot(
                        context = getApplication(),
                        uid = uid,
                        payloadJson = payloadJson,
                        tradeCount = tradeCount
                    )
                    var pushSucceeded = false
                    pushResult.onSuccess { syncedAtMillis ->
                        pushSucceeded = true
                        didSucceed = true
                        lastSyncedTradeCount = tradeCount
                        lastAppliedCloudTimestampMillis = maxOf(lastAppliedCloudTimestampMillis, syncedAtMillis)
                        repository.setLastCloudSyncMillis(syncedAtMillis)
                        _cloudSyncState.value = CloudSyncUiState.Success(syncedAtMillis)
                    }.onFailure { err ->
                        val msg = err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Cloud sync failed"
                        _cloudSyncState.value = CloudSyncUiState.Error(msg)
                        if (showSnackbar) {
                            _snackbarMessages.tryEmit("Cloud sync failed: $msg")
                        }
                    }

                    if (!pushSucceeded) {
                        break
                    }
                    if (lastLocalMutationMillis <= mutationWatermark) {
                        hasPendingLocalSync = false
                        break
                    }
                }
                if (didSucceed && showSnackbar) {
                    val tradeWord = if (lastSyncedTradeCount == 1) "trade" else "trades"
                    _snackbarMessages.tryEmit("Synced $lastSyncedTradeCount $tradeWord to cloud")
                }
            } finally {
                isUploadingToCloud = false
            }
        }
    }

    fun setAppLanguage(language: String) {
        viewModelScope.launch {
            repository.setAppLanguage(language)
            val label = if (language.equals("ID", ignoreCase = true)) "Indonesia" else "English"
            _snackbarMessages.tryEmit("Language set to $label")
            scheduleAutoSync()
        }
    }

    fun setDisplayCurrency(currency: String) {
        viewModelScope.launch {
            repository.setDisplayCurrency(currency)
            Formatters.displayCurrency = currency.uppercase()
            _snackbarMessages.tryEmit("Display currency set to ${currency.uppercase()}")
            scheduleAutoSync()
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticsEnabled(enabled)
        }
    }

    fun setCompactDensityEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setCompactDensityEnabled(enabled)
        }
    }

    fun setPrivacyMode(enabled: Boolean) {
        Formatters.isPrivacyMode = enabled
        viewModelScope.launch {
            repository.setPrivacyMode(enabled)
        }
    }

    fun togglePrivacyMode() {
        setPrivacyMode(!isPrivacyMode.value)
    }

    fun updateGuardrailSettings(settings: RiskGuardrailSettings) {
        viewModelScope.launch {
            val remaining = AnalyticsEngine.riskLimitEditLockRemainingMillis(lastRiskLimitSavedAtMillis.value)
            if (remaining > 0L) {
                val countdown = AnalyticsEngine.formatLockCountdown(remaining)
                _snackbarMessages.tryEmit("Risk Limit is locked · Editable in $countdown")
                return@launch
            }
            repository.saveRiskGuardrailSettings(settings)
            _snackbarMessages.tryEmit("Risk Limit saved · Locked for 24h")
            scheduleAutoSync()
        }
    }

    fun saveScalpSettings(riskPercent: Double, leverage: Double) {
        viewModelScope.launch {
            val safeRisk = riskPercent.coerceIn(0.1, 100.0)
            val safeLev = leverage.coerceIn(1.0, 200.0)
            repository.saveScalpSettings(safeRisk, safeLev)
            val riskStr = AnalyticsEngine.formatLimitNumber(safeRisk)
            val levStr = AnalyticsEngine.formatLimitNumber(safeLev)
            _snackbarMessages.tryEmit("Scalp settings saved ($riskStr% risk · ${levStr}x)")
            scheduleAutoSync()
        }
    }

    fun saveScalpChecklistItems(items: List<String>, feedbackMessage: String? = null) {
        val cleaned = items.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) {
            _snackbarMessages.tryEmit("At least one Pre-Scalp rule is required")
            return
        }
        viewModelScope.launch {
            repository.saveScalpChecklistItems(cleaned)
            scheduleAutoSync()
            feedbackMessage?.takeIf { it.isNotBlank() }?.let {
                _snackbarMessages.tryEmit(it)
            }
        }
    }

    fun saveFeeSettings(
        makerFeePct: Double,
        takerFeePct: Double,
        autoFillFeeOnClose: Boolean
    ) {
        viewModelScope.launch {
            val safeMaker = makerFeePct.coerceIn(0.0, 5.0)
            val safeTaker = takerFeePct.coerceIn(0.0, 5.0)
            repository.saveFeeSettings(safeMaker, safeTaker, autoFillFeeOnClose)
            val makerStr = formatFeePercentClean(safeMaker)
            val takerStr = formatFeePercentClean(safeTaker)
            _snackbarMessages.tryEmit("Default fees saved (Maker $makerStr% · Taker $takerStr%)")
            scheduleAutoSync()
        }
    }

    fun saveAiCoachStyle(style: String) {
        val normalized = AiTradeCoachService.normalizeCoachStyle(style)
        viewModelScope.launch {
            repository.saveAiCoachStyle(normalized)
            val label = when (normalized) {
                AiTradeCoachService.COACH_STYLE_STRICT -> "Strict"
                AiTradeCoachService.COACH_STYLE_CONCISE -> "Concise"
                else -> "Balanced"
            }
            _snackbarMessages.tryEmit("AI Coach style set to $label")
            scheduleAutoSync()
        }
    }

    fun setSessionTimezone(timezone: String) {
        val normalized = if (timezone.equals("UTC", ignoreCase = true)) "UTC" else "LOCAL"
        Formatters.sessionTimezone = normalized
        viewModelScope.launch {
            repository.setSessionTimezone(normalized)
            val display = Formatters.sessionTimezoneDisplayLabel(normalized)
            _snackbarMessages.tryEmit("Session timezone set to $display")
            scheduleAutoSync()
        }
    }

    fun setAppLockEnabled(
        enabled: Boolean,
        isDeviceSecure: Boolean,
        onEnabledSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (enabled && !isDeviceSecure) {
                repository.setAppLockEnabled(false)
                _snackbarMessages.tryEmit("Set up a device screen lock (fingerprint or PIN) before enabling App Lock")
                return@launch
            }
            repository.setAppLockEnabled(enabled)
            if (enabled) {
                onEnabledSuccess()
            }
            _snackbarMessages.tryEmit(if (enabled) "App Lock enabled" else "App Lock disabled")
        }
    }

    fun disableAppLockForUnsecuredDevice() {
        viewModelScope.launch {
            repository.setAppLockEnabled(false)
            _snackbarMessages.tryEmit("App Lock disabled — no device screen lock is configured")
        }
    }

    fun refreshStorageSummary() {
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) {
                val tradeCount = repository.getTradeCount()
                BackupManager.computeStorageSummary(getApplication(), tradeCount)
            }
            _storageSummary.value = summary
        }
    }

    fun clearUnusedScreenshots() {
        if (_isStorageBusy.value) return
        viewModelScope.launch {
            _isStorageBusy.value = true
            try {
                val (cleanupResult, updatedSummary) = withContext(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    val referenced = repository.getReferencedScreenshotPaths()
                    val result = BackupManager.clearUnusedScreenshots(
                        screenshotsDir = File(app.filesDir, "screenshots"),
                        referencedPaths = referenced
                    )
                    val tradeCount = repository.getTradeCount()
                    val summary = BackupManager.computeStorageSummary(app, tradeCount)
                    result to summary
                }
                _storageSummary.value = updatedSummary
                val message = if (cleanupResult.deletedCount == 0) {
                    "No unused screenshots found"
                } else {
                    val fileWord = if (cleanupResult.deletedCount == 1) "screenshot" else "screenshots"
                    "Cleared ${cleanupResult.deletedCount} unused $fileWord (${BackupManager.formatStorageBytes(cleanupResult.freedBytes)} freed)"
                }
                _snackbarMessages.tryEmit(message)
            } finally {
                _isStorageBusy.value = false
            }
        }
    }

    fun resetAllData() {
        if (_isStorageBusy.value) return
        viewModelScope.launch {
            _isStorageBusy.value = true
            try {
                val updatedSummary = withContext(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    repository.resetAllData()
                    BackupManager.clearAllScreenshots(File(app.filesDir, "screenshots"))
                    val tradeCount = repository.getTradeCount()
                    BackupManager.computeStorageSummary(app, tradeCount)
                }
                _portfolioAiReviewState.value = AiReviewUiState.Idle
                _singleTradeAiReviews.value = emptyMap()
                _futureFilter.value = TradeFilterState()
                _spotFilter.value = TradeFilterState()
                _recapFilter.value = RecapFilterState()
                _storageSummary.value = updatedSummary
                _snackbarMessages.tryEmit("All trading data reset to a clean journal")
                scheduleAutoSync()
            } finally {
                _isStorageBusy.value = false
            }
        }
    }

    private fun formatFeePercentClean(value: Double): String {
        val formatted = String.format(java.util.Locale.US, "%.4f", value)
            .trimEnd('0')
            .trimEnd('.')
        return if (formatted.isEmpty()) "0" else formatted
    }

    fun saveCustomGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            val trimmed = apiKey.trim()
            repository.setCustomGeminiApiKey(trimmed)
            _snackbarMessages.tryEmit(
                if (trimmed.isEmpty()) "Custom Gemini API key cleared (using default)"
                else "Custom Gemini API key saved"
            )
        }
    }

    fun requestPortfolioAiReview() {
        val currentAnalytics = recapAnalytics.value
        val filter = recapFilter.value
        val (startMs, endMs) = resolveDateBounds(filter.datePreset, filter.customStartMillis, filter.customEndMillis)

        val filteredClosedTrades = trades.value.filter { t ->
            t.status != TradeStatus.RUN.name &&
                (filter.accountId == null || t.accountId == filter.accountId) &&
                when (filter.marketFilter) {
                    MarketFilter.ALL -> true
                    MarketFilter.FUTURE -> t.marketType == MarketType.FUTURE.name
                    MarketFilter.SPOT -> t.marketType == MarketType.SPOT.name
                } &&
                t.hasAnyTag(filter.selectedTags) &&
                (startMs == null || t.openTimeMillis >= startMs) &&
                (endMs == null || t.openTimeMillis <= endMs)
        }

        val language = appPreferences.value.appLanguage
        if (filteredClosedTrades.isEmpty()) {
            _portfolioAiReviewState.value = AiReviewUiState.Error(
                if (language.equals("ID", ignoreCase = true)) {
                    "Belum ada closed trade pada filter aktif untuk dianalisis."
                } else {
                    "No closed trades match the active filter for analysis."
                }
            )
            return
        }

        val effectiveKey = AiTradeCoachService.resolveEffectiveApiKey(
            customKey = customGeminiApiKey.value,
            buildConfigKey = BuildConfig.GEMINI_API_KEY
        )

        val coachStyle = aiCoachStyle.value
        viewModelScope.launch {
            _portfolioAiReviewState.value = AiReviewUiState.Loading
            val result = AiTradeCoachService.reviewPortfolio(
                analytics = currentAnalytics,
                recentTrades = filteredClosedTrades,
                apiKey = effectiveKey,
                language = language,
                aiCoachStyle = coachStyle
            )
            _portfolioAiReviewState.value = result.fold(
                onSuccess = {
                    AiReviewUiState.Success(
                        text = it.text,
                        generatedAtMillis = it.generatedAtMillis,
                        includedChartImage = it.includedChartImage,
                        modelUsed = it.modelUsed,
                        modelDisplayLabel = it.modelDisplayLabel
                    )
                },
                onFailure = { err ->
                    AiReviewUiState.Error(
                        err.localizedMessage ?: if (language.equals("ID", ignoreCase = true)) {
                            "Gagal menganalisis portofolio."
                        } else {
                            "Failed to analyze portfolio."
                        }
                    )
                }
            )
        }
    }

    fun requestSingleTradeAiReview(trade: TradeEntity, forceRefresh: Boolean = false) {
        val cached = _singleTradeAiReviews.value[trade.id]
        if (!forceRefresh && (cached is AiReviewUiState.Success || cached is AiReviewUiState.Loading)) {
            return
        }

        val language = appPreferences.value.appLanguage
        val effectiveKey = AiTradeCoachService.resolveEffectiveApiKey(
            customKey = customGeminiApiKey.value,
            buildConfigKey = BuildConfig.GEMINI_API_KEY
        )

        val coachStyle = aiCoachStyle.value
        viewModelScope.launch {
            _singleTradeAiReviews.update { it + (trade.id to AiReviewUiState.Loading) }
            val result = AiTradeCoachService.reviewSingleTrade(
                trade = trade,
                apiKey = effectiveKey,
                language = language,
                aiCoachStyle = coachStyle
            )
            val nextState = result.fold(
                onSuccess = {
                    AiReviewUiState.Success(
                        text = it.text,
                        generatedAtMillis = it.generatedAtMillis,
                        includedChartImage = it.includedChartImage,
                        modelUsed = it.modelUsed,
                        modelDisplayLabel = it.modelDisplayLabel
                    )
                },
                onFailure = { err ->
                    AiReviewUiState.Error(
                        err.localizedMessage ?: if (language.equals("ID", ignoreCase = true)) {
                            "Gagal menganalisis trade ini."
                        } else {
                            "Failed to analyze this trade."
                        }
                    )
                }
            )
            _singleTradeAiReviews.update { it + (trade.id to nextState) }
        }
    }

    fun suggestedRuleCheckStatus(marketType: MarketType = MarketType.FUTURE): RuleCheckStatus {
        val currentRules = rules.value.filter { it.marketType.equals(marketType.name, ignoreCase = true) }
        if (currentRules.isEmpty()) return RuleCheckStatus.NOT_CHECKED
        val checkedCount = currentRules.count { it.isChecked }
        return when {
            checkedCount == currentRules.size -> RuleCheckStatus.FULL
            checkedCount > 0 -> RuleCheckStatus.PARTIAL
            else -> RuleCheckStatus.NOT_CHECKED
        }
    }

    fun currentBalanceForAccount(accountId: Long): Double {
        val acc = accounts.value.firstOrNull { it.id == accountId } ?: accounts.value.firstOrNull() ?: return 10000.0
        return AnalyticsEngine.computeAccountCurrentBalance(acc, capitalTransactions.value, trades.value)
    }

    fun updateFutureFilter(transform: (TradeFilterState) -> TradeFilterState) {
        _futureFilter.update(transform)
    }

    fun updateSpotFilter(transform: (TradeFilterState) -> TradeFilterState) {
        _spotFilter.update(transform)
    }

    fun updateRecapFilter(transform: (RecapFilterState) -> RecapFilterState) {
        _recapFilter.update(transform)
    }

    // Rules
    fun toggleRule(rule: RuleItemEntity) = viewModelScope.launch {
        repository.toggleRule(rule)
        scheduleAutoSync()
    }
    fun addRule(text: String, marketType: MarketType = MarketType.FUTURE) = viewModelScope.launch {
        if (text.isNotBlank()) {
            repository.addRule(text, marketType)
            _snackbarMessages.tryEmit("Rule added to ${marketType.label} checklist")
            scheduleAutoSync()
        }
    }
    fun updateRuleText(rule: RuleItemEntity, newText: String) = viewModelScope.launch {
        if (newText.isNotBlank()) {
            repository.updateRuleText(rule, newText)
            scheduleAutoSync()
        }
    }
    fun deleteRule(rule: RuleItemEntity) = viewModelScope.launch {
        repository.deleteRule(rule)
        scheduleAutoSync()
    }
    fun moveRuleUp(rule: RuleItemEntity) = viewModelScope.launch {
        repository.moveRuleUp(rule)
        scheduleAutoSync()
    }
    fun moveRuleDown(rule: RuleItemEntity) = viewModelScope.launch {
        repository.moveRuleDown(rule)
        scheduleAutoSync()
    }
    fun resetChecklist(marketType: MarketType = MarketType.FUTURE) = viewModelScope.launch {
        repository.resetChecklist(marketType)
        _snackbarMessages.tryEmit("${marketType.label} checklist reset")
        scheduleAutoSync()
    }

    // Accounts & Capital
    fun addAccount(name: String, startingBalance: Double, onCreated: (Long) -> Unit = {}) = viewModelScope.launch {
        if (name.isNotBlank()) {
            val id = repository.addAccount(name, startingBalance.coerceAtLeast(0.0))
            _snackbarMessages.tryEmit("Account \"$name\" created")
            scheduleAutoSync()
            onCreated(id)
        }
    }
    fun updateAccount(account: AccountEntity) = viewModelScope.launch {
        repository.updateAccount(account)
        _snackbarMessages.tryEmit("Account updated")
        scheduleAutoSync()
    }
    fun deleteAccount(account: AccountEntity) = viewModelScope.launch {
        if (accounts.value.size <= 1) {
            _snackbarMessages.tryEmit("At least one account is required")
            return@launch
        }
        repository.deleteAccount(account)
        _snackbarMessages.tryEmit("Account deleted")
        scheduleAutoSync()
    }
    fun addCapitalTransaction(accountId: Long, type: CapitalTxType, amount: Double, note: String) = viewModelScope.launch {
        if (amount > 0.0) {
            repository.addCapitalTransaction(accountId, type, amount, note)
            _snackbarMessages.tryEmit("${type.label} of ${Formatters.formatUsd(amount)} logged")
            scheduleAutoSync()
        }
    }
    fun deleteCapitalTransaction(tx: CapitalTransactionEntity) = viewModelScope.launch {
        repository.deleteCapitalTransaction(tx)
        scheduleAutoSync()
    }

    // Strategies
    fun addStrategy(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) {
            repository.addStrategy(name)
            _snackbarMessages.tryEmit("Strategy \"$name\" added")
            scheduleAutoSync()
        }
    }
    fun deleteStrategy(strategy: StrategyEntity) = viewModelScope.launch {
        if (strategies.value.size <= 1) {
            _snackbarMessages.tryEmit("At least one strategy is required")
            return@launch
        }
        repository.deleteStrategy(strategy)
        _snackbarMessages.tryEmit("Strategy \"${strategy.name}\" removed")
        scheduleAutoSync()
    }

    // Custom Trade Tags
    fun addTradeTag(name: String) = viewModelScope.launch {
        val cleaned = TradeTagCodec.normalize(name)
        if (cleaned.isNotBlank()) {
            repository.addTradeTag(cleaned)
            _snackbarMessages.tryEmit("Tag \"$cleaned\" added")
            scheduleAutoSync()
        }
    }

    fun deleteTradeTag(tag: TradeTagEntity) = viewModelScope.launch {
        repository.deleteTradeTag(tag)
        _snackbarMessages.tryEmit("Tag \"${tag.name}\" removed")
        scheduleAutoSync()
    }

    // Trades
    fun saveTrade(trade: TradeEntity) = viewModelScope.launch {
        repository.saveTrade(trade, recordAsLastUsed = true)
        val action = if (trade.id == 0L) "logged" else "updated"
        _snackbarMessages.tryEmit("${trade.pair} trade $action")
        scheduleAutoSync()
    }

    fun saveQuickTrade(trade: TradeEntity) = viewModelScope.launch {
        repository.saveTrade(trade, recordAsLastUsed = false)
        _snackbarMessages.tryEmit(
            "Scalp logged ${trade.pair} (${trade.side}) @ ${Formatters.formatPrice(trade.entryPrice)}"
        )
        scheduleAutoSync()
    }

    fun moveStopLossToBreakeven(trade: TradeEntity) = viewModelScope.launch {
        if (!trade.isBreakevenMoved) {
            if (trade.entryPrice <= 0.0) {
                _snackbarMessages.tryEmit("Set an entry price before moving SL to breakeven")
                return@launch
            }
            prefs.saveOriginalStopLoss(trade.id.toString(), trade.stopLossPrice)
            val updated = trade.copy(
                stopLossPrice = trade.entryPrice,
                isBreakevenMoved = true
            )
            repository.saveTrade(updated, recordAsLastUsed = false)
            _snackbarMessages.tryEmit("${trade.pair} SL moved to breakeven (${Formatters.formatPrice(trade.entryPrice)})")
            scheduleAutoSync()
        } else {
            val originalSl = prefs.popOriginalStopLoss(trade.id.toString())
            val updated = if (originalSl != null && originalSl > 0.0) {
                trade.copy(
                    stopLossPrice = originalSl,
                    isBreakevenMoved = false
                )
            } else {
                trade.copy(isBreakevenMoved = false)
            }
            repository.saveTrade(updated, recordAsLastUsed = false)
            val message = if (originalSl != null && originalSl > 0.0) {
                "${trade.pair} SL restored (${Formatters.formatPrice(originalSl)})"
            } else if (trade.stopLossPrice > 0.0 && trade.stopLossPrice != trade.entryPrice) {
                "${trade.pair} SL restored (${Formatters.formatPrice(trade.stopLossPrice)})"
            } else {
                "${trade.pair} breakeven cleared"
            }
            _snackbarMessages.tryEmit(message)
            scheduleAutoSync()
        }
    }

    fun quickCloseTrade(closedTrade: TradeEntity) = viewModelScope.launch {
        repository.saveTrade(closedTrade, recordAsLastUsed = false)
        _snackbarMessages.tryEmit("${closedTrade.pair} closed (${closedTrade.status}) · ${Formatters.formatUsd(closedTrade.pnlDollar, true)}")
        scheduleAutoSync()
    }

    fun logMtmUpdate(pair: String, update: MtmUpdateEntity) = viewModelScope.launch {
        markLocalMutation()
        repository.addMtmUpdate(update.copy(id = 0L))
        _snackbarMessages.tryEmit(
            "$pair MTM logged: ${Formatters.formatUsd(update.unrealizedPnlDollar, true)} (${Formatters.formatR(update.unrealizedPnlR)})"
        )
        scheduleAutoSync(immediate = true)
    }

    fun deleteMtmUpdate(update: MtmUpdateEntity) = viewModelScope.launch {
        markLocalMutation()
        repository.deleteMtmUpdate(update)
        _snackbarMessages.tryEmit("MTM snapshot removed")
        scheduleAutoSync(immediate = true)
    }

    fun addPartialExit(
        trade: TradeEntity,
        partialExit: PartialExitEntity,
        moveSlToBep: Boolean,
        onAutoClosed: (TradeEntity) -> Unit = {}
    ) = viewModelScope.launch {
        repository.addPartialExit(partialExit)
        val allPartials = repository.getPartialExitsForTrade(trade.id)
        val totalClosedPct = allPartials.sumOf { it.closedPercent }
        var updatedTrade = trade
        val didMoveBep = moveSlToBep && trade.entryPrice > 0.0 && !trade.isBreakevenMoved
        if (didMoveBep) {
            updatedTrade = updatedTrade.copy(
                stopLossPrice = trade.entryPrice,
                isBreakevenMoved = true
            )
        }
        if (totalClosedPct >= 99.9) {
            val totalBookedPnl = allPartials.sumOf { it.realizedPnlDollar }
            val totalBookedR = allPartials.sumOf { it.realizedPnlR }
            val totalBookedFees = allPartials.sumOf { it.feeDollar }
            val weightedAvgExit = if (totalClosedPct > 0.0) {
                allPartials.sumOf { it.exitPrice * it.closedPercent } / totalClosedPct
            } else {
                partialExit.exitPrice
            }
            val marketType = MarketType.fromString(trade.marketType)
            val side = TradeSide.fromString(trade.side)
            val calc = RiskCalculator.calculate(
                marketType = marketType,
                accountBalance = trade.accountBalanceAtEntry,
                riskPercent = trade.riskPercent,
                side = side,
                entryPrice = trade.entryPrice,
                stopLossPrice = trade.stopLossPrice,
                takeProfitPrice = trade.takeProfitPrice,
                leverage = trade.leverage,
                isBreakevenMoved = updatedTrade.isBreakevenMoved
            )
            val (_, totalPct) = RiskCalculator.calculateMetricsFromNetPnl(
                netPnlDollar = totalBookedPnl,
                positionSizeUsdt = calc.positionSizeUsdt,
                accountBalance = trade.accountBalanceAtEntry,
                riskAmountDollar = calc.riskAmountDollar
            )
            val finalStatus = if (totalBookedPnl > 0.0) TradeStatus.TP.name else TradeStatus.CLOSE.name
            val closedTrade = updatedTrade.copy(
                status = finalStatus,
                closeTimeMillis = System.currentTimeMillis(),
                pnlDollar = totalBookedPnl,
                pnlRMultiple = totalBookedR,
                pnlPercent = totalPct,
                exitPrice = weightedAvgExit,
                feeDollar = trade.feeDollar + totalBookedFees
            )
            repository.saveTrade(closedTrade, recordAsLastUsed = false)
            _snackbarMessages.tryEmit(
                "${trade.pair} scaled out 100% ($finalStatus) · ${Formatters.formatUsd(totalBookedPnl, true)}"
            )
            scheduleAutoSync()
            onAutoClosed(closedTrade)
        } else {
            if (didMoveBep) {
                prefs.saveOriginalStopLoss(trade.id.toString(), trade.stopLossPrice)
                repository.saveTrade(updatedTrade, recordAsLastUsed = false)
            }
            val bepSuffix = if (didMoveBep) " · SL → BEP" else ""
            _snackbarMessages.tryEmit(
                "${trade.pair} ${partialExit.label} (${partialExit.closedPercent.toInt()}%) booked · ${Formatters.formatUsd(partialExit.realizedPnlDollar, true)}$bepSuffix"
            )
            scheduleAutoSync()
        }
    }

    fun deletePartialExit(exit: PartialExitEntity) = viewModelScope.launch {
        repository.deletePartialExit(exit)
        _snackbarMessages.tryEmit("Partial exit (${exit.label}) removed")
        scheduleAutoSync()
    }

    fun fetchLivePriceForTrade(
        trade: TradeEntity,
        onResult: (Result<LivePriceResult>) -> Unit
    ) {
        viewModelScope.launch {
            val result = LivePriceService.fetchLivePrice(
                rawPair = trade.pair,
                marketType = MarketType.fromString(trade.marketType)
            )
            onResult(result)
        }
    }

    fun syncLiveMtmForTrade(trade: TradeEntity) {
        if (trade.id in _syncingMtmTradeIds.value) return
        viewModelScope.launch {
            _syncingMtmTradeIds.update { it + trade.id }
            try {
                val liveTrade = trades.value.firstOrNull { it.id == trade.id } ?: trade
                val marketType = MarketType.fromString(liveTrade.marketType)
                val res = LivePriceService.fetchLivePrice(
                    rawPair = liveTrade.pair,
                    marketType = marketType
                )
                val live = res.getOrNull()
                if (live == null) {
                    val reason = res.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() } ?: "Unavailable"
                    if (reason.contains("Unable to connect", ignoreCase = true)) {
                        _snackbarMessages.tryEmit("Could not sync ${liveTrade.pair} live price: $reason")
                    } else {
                        val latestTrade = trades.value.firstOrNull { it.id == liveTrade.id } ?: liveTrade
                        enqueueManualMtmTrades(listOf(latestTrade))
                    }
                    return@launch
                }
                val latestTrade = trades.value.firstOrNull { it.id == liveTrade.id } ?: liveTrade
                val remainingFraction = RiskCalculator.remainingPositionFraction(
                    partialExitsByTradeId.value[latestTrade.id].orEmpty()
                )
                val mtm = RiskCalculator.calculateMarkToMarket(
                    trade = latestTrade,
                    markPrice = live.price,
                    remainingFraction = remainingFraction
                )
                if (mtm == null) {
                    _snackbarMessages.tryEmit("Could not calculate MTM for ${latestTrade.pair}")
                    return@launch
                }
                markLocalMutation()
                val existingMaxTs = mtmUpdatesByTradeId.value[latestTrade.id]?.maxOfOrNull { it.timestampMillis } ?: 0L
                val snapshotTimestamp = maxOf(live.fetchedAtMillis, System.currentTimeMillis(), existingMaxTs + 1L)
                repository.addMtmUpdate(
                    MtmUpdateEntity(
                        id = 0L,
                        tradeId = latestTrade.id,
                        timestampMillis = snapshotTimestamp,
                        markPrice = live.price,
                        unrealizedPnlDollar = mtm.unrealizedPnlDollar,
                        unrealizedPnlR = mtm.unrealizedPnlR,
                        unrealizedPnlPercent = mtm.unrealizedPnlPercent,
                        note = "Auto Live · ${live.source}"
                    )
                )
                _snackbarMessages.tryEmit(
                    "${latestTrade.pair} sync @${Formatters.formatPrice(live.price)}-${Formatters.formatUsd(mtm.unrealizedPnlDollar, true)}(${Formatters.formatR(mtm.unrealizedPnlR)})"
                )
                scheduleAutoSync(immediate = true)
            } finally {
                _syncingMtmTradeIds.update { it - trade.id }
            }
        }
    }

    fun syncAllOpenTradesMtm(marketType: MarketType) {
        if (_isSyncingAllMtm.value) return
        val openTrades = trades.value.filter {
            it.marketType == marketType.name && it.status == TradeStatus.RUN.name
        }
        if (openTrades.isEmpty()) {
            _snackbarMessages.tryEmit("No open ${marketType.label} trades to sync")
            return
        }

        viewModelScope.launch {
            _isSyncingAllMtm.value = true
            try {
                val results = coroutineScope {
                    openTrades.map { trade ->
                        async {
                            trade to LivePriceService.fetchLivePrice(trade.pair, marketType)
                        }
                    }.awaitAll()
                }

                var syncedCount = 0
                var networkFailureCount = 0
                val failedTrades = mutableListOf<TradeEntity>()
                val partialsMap = partialExitsByTradeId.value
                results.forEach { (trade, res) ->
                    val latestTrade = trades.value.firstOrNull { it.id == trade.id } ?: trade
                    val live = res.getOrNull()
                    if (live == null) {
                        val reason = res.exceptionOrNull()?.message.orEmpty()
                        if (reason.contains("Unable to connect", ignoreCase = true)) {
                            networkFailureCount++
                        } else {
                            failedTrades.add(latestTrade)
                        }
                        return@forEach
                    }
                    val remainingFraction = RiskCalculator.remainingPositionFraction(partialsMap[latestTrade.id].orEmpty())
                    val mtm = RiskCalculator.calculateMarkToMarket(
                        trade = latestTrade,
                        markPrice = live.price,
                        remainingFraction = remainingFraction
                    ) ?: return@forEach
                    markLocalMutation()
                    val existingMaxTs = mtmUpdatesByTradeId.value[latestTrade.id]?.maxOfOrNull { it.timestampMillis } ?: 0L
                    repository.addMtmUpdate(
                        MtmUpdateEntity(
                            id = 0L,
                            tradeId = latestTrade.id,
                            timestampMillis = maxOf(live.fetchedAtMillis, System.currentTimeMillis(), existingMaxTs + 1L),
                            markPrice = live.price,
                            unrealizedPnlDollar = mtm.unrealizedPnlDollar,
                            unrealizedPnlR = mtm.unrealizedPnlR,
                            unrealizedPnlPercent = mtm.unrealizedPnlPercent,
                            note = "Auto Live · ${live.source}"
                        )
                    )
                    syncedCount++
                }

                if (failedTrades.isNotEmpty()) {
                    enqueueManualMtmTrades(failedTrades)
                }

                val message = when {
                    syncedCount == openTrades.size ->
                        "Synced live price for $syncedCount open ${if (syncedCount == 1) "trade" else "trades"}"
                    syncedCount > 0 && failedTrades.isNotEmpty() ->
                        "Synced $syncedCount of ${openTrades.size} open trades · ${failedTrades.size} need manual MTM"
                    syncedCount > 0 ->
                        "Synced live price for $syncedCount of ${openTrades.size} open trades"
                    failedTrades.isNotEmpty() ->
                        null
                    networkFailureCount > 0 ->
                        "Unable to connect to Binance API. Check your internet connection."
                    else -> "Could not sync live price"
                }
                if (message != null) {
                    _snackbarMessages.tryEmit(message)
                }
                if (syncedCount > 0) {
                    scheduleAutoSync(immediate = true)
                }
            } finally {
                _isSyncingAllMtm.value = false
            }
        }
    }

    private fun enqueueManualMtmTrades(failedTrades: List<TradeEntity>) {
        if (failedTrades.isEmpty()) return
        _pendingManualMtmQueue.update { current ->
            val existingIds = current.map { it.id }.toSet()
            current + failedTrades.filter { it.id !in existingIds }
        }
    }

    fun submitManualMtm(trade: TradeEntity, markPrice: Double) {
        if (!markPrice.isFinite() || markPrice <= 0.0) return
        viewModelScope.launch {
            val latestTrade = trades.value.firstOrNull { it.id == trade.id } ?: trade
            val remainingFraction = RiskCalculator.remainingPositionFraction(
                partialExitsByTradeId.value[latestTrade.id].orEmpty()
            )
            val mtm = RiskCalculator.calculateMarkToMarket(
                trade = latestTrade,
                markPrice = markPrice,
                remainingFraction = remainingFraction
            )
            if (mtm == null) {
                _snackbarMessages.tryEmit("Could not calculate MTM for ${latestTrade.pair}")
                _pendingManualMtmQueue.update { queue -> queue.filterNot { it.id == trade.id } }
                return@launch
            }
            markLocalMutation()
            val existingMaxTs = mtmUpdatesByTradeId.value[latestTrade.id]?.maxOfOrNull { it.timestampMillis } ?: 0L
            val snapshotTimestamp = maxOf(System.currentTimeMillis(), existingMaxTs + 1L)
            val source = "Manual"
            repository.addMtmUpdate(
                MtmUpdateEntity(
                    id = 0L,
                    tradeId = latestTrade.id,
                    timestampMillis = snapshotTimestamp,
                    markPrice = markPrice,
                    unrealizedPnlDollar = mtm.unrealizedPnlDollar,
                    unrealizedPnlR = mtm.unrealizedPnlR,
                    unrealizedPnlPercent = mtm.unrealizedPnlPercent,
                    note = source
                )
            )
            _snackbarMessages.tryEmit(
                "${latestTrade.pair} sync @${Formatters.formatPrice(markPrice)}-${Formatters.formatUsd(mtm.unrealizedPnlDollar, true)}(${Formatters.formatR(mtm.unrealizedPnlR)})"
            )
            _pendingManualMtmQueue.update { queue -> queue.filterNot { it.id == trade.id } }
            scheduleAutoSync(immediate = true)
        }
    }

    fun dismissManualMtm() {
        _pendingManualMtmQueue.update { queue ->
            if (queue.isEmpty()) queue else queue.drop(1)
        }
    }

    fun deleteTrade(trade: TradeEntity) = viewModelScope.launch {
        repository.deleteTrade(trade)
        _snackbarMessages.tryEmit("${trade.pair} trade deleted")
        scheduleAutoSync()
    }

    fun clearDummyData() = viewModelScope.launch {
        repository.clearDummyData()
        _snackbarMessages.tryEmit("Dummy sample trades cleared")
        scheduleAutoSync()
    }

    fun copyScreenshotFromUri(uri: Uri, onResult: (String?) -> Unit) = viewModelScope.launch {
        val path = withContext(Dispatchers.IO) {
            BackupManager.copyImageToInternalStorage(getApplication(), uri)
        }
        onResult(path)
    }

    // Export / Import via SAF
    fun exportZipToUri(uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val payload = repository.getFullBackupPayload()
                val screenshotCount = getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    BackupManager.exportToZip(payload, out)
                } ?: error("Cannot open output stream")
                payload.trades.size to screenshotCount
            }
        }
        _snackbarMessages.tryEmit(
            if (result.isSuccess) {
                val (tradeCount, chartCount) = result.getOrDefault(0 to 0)
                "Full ZIP backup exported ($tradeCount trades, $chartCount charts)"
            } else {
                "ZIP export failed: ${result.exceptionOrNull()?.localizedMessage}"
            }
        )
    }

    fun importZipFromUri(uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val app = getApplication<Application>()
                val screenshotsDir = File(app.filesDir, "screenshots")
                val zipResult = app.contentResolver.openInputStream(uri)?.use { input ->
                    BackupManager.importFromZip(input, screenshotsDir)
                } ?: error("Cannot read ZIP archive")
                val importedTrades = repository.restoreFullPayload(zipResult.payload, replaceEmptyTables = true)
                importedTrades to zipResult.screenshotCount
            }
        }
        if (result.isSuccess) {
            scheduleAutoSync()
        }
        _snackbarMessages.tryEmit(
            if (result.isSuccess) {
                val (tradeCount, chartCount) = result.getOrDefault(0 to 0)
                "Restored full backup ($tradeCount trades, $chartCount charts)"
            } else {
                "ZIP import failed: ${result.exceptionOrNull()?.localizedMessage}"
            }
        )
    }

    fun exportJsonToUri(uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val json = repository.exportJsonSnapshot()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output stream")
            }
        }
        _snackbarMessages.tryEmit(
            if (result.isSuccess) "JSON backup exported successfully"
            else "JSON export failed: ${result.exceptionOrNull()?.localizedMessage}"
        )
    }

    fun importJsonFromUri(uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val text = getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read file")
                repository.importJsonSnapshot(text)
            }
        }
        if (result.isSuccess) {
            scheduleAutoSync()
        }
        _snackbarMessages.tryEmit(
            if (result.isSuccess) "Imported JSON backup (${result.getOrDefault(0)} trades)"
            else "JSON import failed: ${result.exceptionOrNull()?.localizedMessage}"
        )
    }

    fun exportCsvToUri(uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val csv = repository.exportCsvSnapshot()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output stream")
            }
        }
        _snackbarMessages.tryEmit(
            if (result.isSuccess) "CSV trades exported successfully"
            else "CSV export failed: ${result.exceptionOrNull()?.localizedMessage}"
        )
    }

    fun importCsvFromUri(uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val text = getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read file")
                repository.importCsvTrades(text)
            }
        }
        if (result.isSuccess) {
            scheduleAutoSync()
        }
        _snackbarMessages.tryEmit(
            if (result.isSuccess) "Imported ${result.getOrDefault(0)} trades from CSV"
            else "CSV import failed: ${result.exceptionOrNull()?.localizedMessage}"
        )
    }

    fun filterTrades(list: List<TradeEntity>, marketType: MarketType, filter: TradeFilterState): List<TradeEntity> {
        val (startMs, endMs) = resolveDateBounds(filter.datePreset, filter.customStartMillis, filter.customEndMillis)
        return list.filter { t ->
            t.marketType == marketType.name &&
                (filter.accountId == null || t.accountId == filter.accountId) &&
                (filter.status == null || t.status == filter.status) &&
                (filter.strategy == null || t.strategy.equals(filter.strategy, ignoreCase = true)) &&
                (filter.tag == null || t.hasTag(filter.tag)) &&
                (filter.pairQuery.isBlank() || t.pair.contains(filter.pairQuery.trim(), ignoreCase = true)) &&
                (startMs == null || t.openTimeMillis >= startMs) &&
                (endMs == null || t.openTimeMillis <= endMs)
        }
    }

    companion object {
        fun resolveDateBounds(
            preset: DateRangePreset,
            customStart: Long?,
            customEnd: Long?
        ): Pair<Long?, Long?> {
            val cal = Calendar.getInstance()
            return when (preset) {
                DateRangePreset.THIS_MONTH -> {
                    val start = (cal.clone() as Calendar).apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    start to null
                }
                DateRangePreset.THIS_YEAR -> {
                    val start = (cal.clone() as Calendar).apply {
                        set(Calendar.MONTH, Calendar.JANUARY)
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    start to null
                }
                DateRangePreset.ALL_TIME -> null to null
                DateRangePreset.CUSTOM -> customStart to customEnd
            }
        }
    }
}
