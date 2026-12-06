package com.example.ui.components

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AccountEntity
import com.example.data.EmotionAfterPresets
import com.example.data.EmotionBeforePresets
import com.example.data.MarketType
import com.example.data.RuleCheckStatus
import com.example.data.StrategyEntity
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.data.TradeTagCodec
import com.example.domain.AnalyticsEngine
import com.example.domain.RiskCalculator
import com.example.domain.RiskGuardrailsState
import com.example.domain.VoiceNoteTranscriber
import com.example.domain.VoiceTranscriptionState
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.disciplineCategoryLabel
import com.example.ui.formatAccountDisplayName
import com.example.ui.isIndonesian
import com.example.ui.marketTypeLabel
import com.example.ui.ruleCheckLabel
import com.example.ui.str
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import com.example.ui.tradeStatusLabel
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradeFormDialog(
    marketType: MarketType,
    existingTrade: TradeEntity?,
    nextTradeNumber: Int,
    accounts: List<AccountEntity>,
    strategies: List<StrategyEntity>,
    availableTags: List<String> = emptyList(),
    suggestedRuleCheck: RuleCheckStatus,
    defaultRiskPercent: Double = 1.0,
    guardrails: RiskGuardrailsState = RiskGuardrailsState(0.0, 0.0, 0.0, 0.0, 0, 3, 0, 2, alerts = emptyList()),
    balanceForAccount: (Long) -> Double,
    onAddAccount: (String, Double, (Long) -> Unit) -> Unit,
    onAddStrategy: (String) -> Unit,
    onAddTag: (String) -> Unit = {},
    onCopyImageUri: (Uri, (String?) -> Unit) -> Unit,
    onSave: (TradeEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val context = LocalContext.current
    val isFuture = marketType == MarketType.FUTURE
    val isEditing = existingTrade != null

    val voiceTranscriber = remember(context) { VoiceNoteTranscriber(context) }
    val voiceState by voiceTranscriber.state.collectAsStateWithLifecycle()
    var micPermissionDenied by remember { mutableStateOf(false) }

    DisposableEffect(voiceTranscriber) {
        onDispose { voiceTranscriber.release() }
    }

    val initialAccountId = existingTrade?.accountId ?: accounts.firstOrNull()?.id ?: 1L
    var selectedAccountId by remember { mutableLongStateOf(initialAccountId) }
    var balanceText by remember {
        val initBal = existingTrade?.accountBalanceAtEntry ?: balanceForAccount(initialAccountId)
        mutableStateOf(String.format(Locale.US, "%.2f", initBal))
    }
    var riskPercentText by remember {
        val initialRisk = existingTrade?.riskPercent ?: defaultRiskPercent
        mutableStateOf(AnalyticsEngine.formatLimitNumber(initialRisk))
    }
    var side by remember {
        mutableStateOf(
            if (!isFuture) TradeSide.LONG
            else TradeSide.fromString(existingTrade?.side ?: TradeSide.LONG.name)
        )
    }
    var entryText by remember {
        mutableStateOf(existingTrade?.entryPrice?.takeIf { it > 0 }?.let { Formatters.formatPrice(it) } ?: "")
    }
    var slText by remember {
        mutableStateOf(existingTrade?.stopLossPrice?.takeIf { it > 0 }?.let { Formatters.formatPrice(it) } ?: "")
    }
    var tpText by remember {
        mutableStateOf(existingTrade?.takeProfitPrice?.takeIf { it > 0 }?.let { Formatters.formatPrice(it) } ?: "")
    }
    var exitPriceText by remember {
        mutableStateOf(existingTrade?.exitPrice?.takeIf { it > 0 }?.let { Formatters.formatPrice(it) } ?: "")
    }
    var feeDollarText by remember {
        mutableStateOf(existingTrade?.feeDollar?.takeIf { it != 0.0 }?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }
    var fundingDollarText by remember {
        mutableStateOf(existingTrade?.fundingDollar?.takeIf { it != 0.0 }?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }
    var leverageText by remember {
        mutableStateOf(existingTrade?.leverage?.let { if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString() } ?: if (isFuture) "5" else "1")
    }

    var pairText by remember { mutableStateOf(existingTrade?.pair ?: "") }
    var strategyText by remember {
        mutableStateOf(existingTrade?.strategy ?: strategies.firstOrNull()?.name ?: "Retracement")
    }
    var selectedTags by remember {
        mutableStateOf(existingTrade?.tagList().orEmpty())
    }
    var openTimeMillis by remember { mutableLongStateOf(existingTrade?.openTimeMillis ?: System.currentTimeMillis()) }
    var closeTimeMillis by remember { mutableStateOf(existingTrade?.closeTimeMillis) }
    var reasonBefore by remember { mutableStateOf(existingTrade?.reasonBefore ?: "") }
    var emotionBefore by remember { mutableStateOf(existingTrade?.emotionBefore ?: "Calm") }
    var ruleCheck by remember {
        mutableStateOf(
            existingTrade?.let { RuleCheckStatus.fromString(it.ruleCheck) } ?: suggestedRuleCheck
        )
    }
    var status by remember {
        mutableStateOf(existingTrade?.let { TradeStatus.fromString(it.status) } ?: TradeStatus.RUN)
    }
    var pnlDollarText by remember {
        mutableStateOf(existingTrade?.pnlDollar?.takeIf { it != 0.0 }?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }
    var pnlRText by remember {
        mutableStateOf(existingTrade?.pnlRMultiple?.takeIf { it != 0.0 }?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }
    var pnlPercentText by remember {
        mutableStateOf(existingTrade?.pnlPercent?.takeIf { it != 0.0 }?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }
    var emotionAfter by remember { mutableStateOf(existingTrade?.emotionAfter ?: "") }
    var grade by remember { mutableIntStateOf(existingTrade?.grade ?: 8) }
    var lessonLearned by remember { mutableStateOf(existingTrade?.lessonLearned ?: "") }
    var screenshotPath by remember { mutableStateOf(existingTrade?.screenshotPath) }
    var afterScreenshotPath by remember { mutableStateOf(existingTrade?.afterScreenshotPath) }
    var chartLink by remember { mutableStateOf(existingTrade?.chartLink ?: "") }

    // Smart default tab: Setup & Risk (0) for new trades; Outcome (2) when editing an open RUN trade, otherwise Setup & Risk (0)
    var selectedTab by remember {
        mutableIntStateOf(
            if (existingTrade != null && TradeStatus.fromString(existingTrade.status) == TradeStatus.RUN) 2 else 0
        )
    }
    val formScrollState = rememberScrollState()
    LaunchedEffect(selectedTab) {
        formScrollState.scrollTo(0)
        if (selectedTab != 1 && voiceState is VoiceTranscriptionState.Listening) {
            voiceTranscriber.stopListening()
        }
    }

    var showOpenDatePicker by remember { mutableStateOf(false) }
    var showCloseDatePicker by remember { mutableStateOf(false) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showAddStrategyDialog by remember { mutableStateOf(false) }
    var accountDropdownExpanded by remember { mutableStateOf(false) }
    var strategyDropdownExpanded by remember { mutableStateOf(false) }
    var ruleCheckDropdownExpanded by remember { mutableStateOf(false) }
    var pairError by remember { mutableStateOf(false) }
    var pendingTradeToSave by remember { mutableStateOf<TradeEntity?>(null) }
    var disciplineViolations by remember { mutableStateOf<List<String>>(emptyList()) }

    val calcResult = remember(balanceText, riskPercentText, side, entryText, slText, tpText, leverageText, marketType, defaultRiskPercent) {
        RiskCalculator.calculate(
            marketType = marketType,
            accountBalance = balanceText.toDoubleOrNull() ?: 0.0,
            riskPercent = riskPercentText.toDoubleOrNull() ?: defaultRiskPercent,
            side = side,
            entryPrice = entryText.toDoubleOrNull() ?: 0.0,
            stopLossPrice = slText.toDoubleOrNull() ?: 0.0,
            takeProfitPrice = tpText.toDoubleOrNull() ?: 0.0,
            leverage = leverageText.toDoubleOrNull() ?: 5.0
        )
    }

    fun syncPnlFromExit(exitStr: String, feeStr: String, fundingStr: String) {
        val entryVal = entryText.toDoubleOrNull() ?: 0.0
        val exitVal = exitStr.toDoubleOrNull() ?: 0.0
        val feeVal = feeStr.toDoubleOrNull() ?: 0.0
        val fundingVal = fundingStr.toDoubleOrNull() ?: 0.0
        val res = RiskCalculator.calculatePnlFromExitPrice(
            marketType = marketType,
            side = side,
            entryPrice = entryVal,
            exitPrice = exitVal,
            positionSizeUsdt = calcResult.positionSizeUsdt,
            accountBalance = balanceText.toDoubleOrNull() ?: 0.0,
            riskAmountDollar = calcResult.riskAmountDollar,
            feeDollar = feeVal,
            fundingDollar = fundingVal
        )
        if (res != null) {
            if (res.hasValidPositionSize) {
                pnlDollarText = String.format(Locale.US, "%.2f", res.netPnlDollar)
                pnlRText = String.format(Locale.US, "%.2f", res.pnlRMultiple)
                pnlPercentText = String.format(Locale.US, "%.2f", res.pnlPercent)
            } else {
                pnlPercentText = String.format(Locale.US, "%.2f", res.pnlPercent)
                if (feeVal != 0.0 || fundingVal != 0.0) {
                    val manualNet = pnlDollarText.toDoubleOrNull()
                    if (manualNet == null) {
                        pnlDollarText = String.format(Locale.US, "%.2f", res.netPnlDollar)
                        pnlRText = String.format(Locale.US, "%.2f", res.pnlRMultiple)
                    }
                }
            }
        }
    }

    fun syncMetricsFromManualNetPnl(netPnlStr: String) {
        val netPnlVal = netPnlStr.toDoubleOrNull() ?: return
        val (rMult, pnlPct) = RiskCalculator.calculateMetricsFromNetPnl(
            netPnlDollar = netPnlVal,
            positionSizeUsdt = calcResult.positionSizeUsdt,
            accountBalance = balanceText.toDoubleOrNull() ?: 0.0,
            riskAmountDollar = calcResult.riskAmountDollar
        )
        pnlRText = String.format(Locale.US, "%.2f", rMult)
        pnlPercentText = String.format(Locale.US, "%.2f", pnlPct)
    }

    fun autoFillPnlFromTarget() {
        if (status == TradeStatus.TP) {
            if (tpText.isNotBlank()) {
                exitPriceText = tpText
                syncPnlFromExit(tpText, feeDollarText, fundingDollarText)
            } else {
                val net = calcResult.projectedTpProfitDollar - ((feeDollarText.toDoubleOrNull() ?: 0.0) + (fundingDollarText.toDoubleOrNull() ?: 0.0))
                pnlDollarText = String.format(Locale.US, "%.2f", net)
                syncMetricsFromManualNetPnl(pnlDollarText)
            }
        } else if (status == TradeStatus.SL) {
            if (slText.isNotBlank()) {
                exitPriceText = slText
                syncPnlFromExit(slText, feeDollarText, fundingDollarText)
            } else {
                val net = calcResult.projectedSlLossDollar - ((feeDollarText.toDoubleOrNull() ?: 0.0) + (fundingDollarText.toDoubleOrNull() ?: 0.0))
                pnlDollarText = String.format(Locale.US, "%.2f", net)
                syncMetricsFromManualNetPnl(pnlDollarText)
            }
        }
        if (closeTimeMillis == null) closeTimeMillis = System.currentTimeMillis()
    }

    fun attemptSave() {
        if (pairText.isBlank()) {
            pairError = true
            selectedTab = 0
            return
        }
        val finalCloseTime = if (status != TradeStatus.RUN && closeTimeMillis == null) {
            System.currentTimeMillis()
        } else {
            closeTimeMillis
        }
        val builtTrade = TradeEntity(
            id = existingTrade?.id ?: 0L,
            tradeNumber = existingTrade?.tradeNumber ?: nextTradeNumber,
            marketType = marketType.name,
            accountId = selectedAccountId,
            openTimeMillis = openTimeMillis,
            closeTimeMillis = finalCloseTime,
            pair = pairText.trim().uppercase(Locale.US),
            side = if (isFuture) side.name else TradeSide.LONG.name,
            strategy = strategyText.trim().ifBlank { "Retracement" },
            accountBalanceAtEntry = balanceText.toDoubleOrNull() ?: 10000.0,
            riskPercent = riskPercentText.toDoubleOrNull() ?: defaultRiskPercent,
            entryPrice = entryText.toDoubleOrNull() ?: 0.0,
            stopLossPrice = slText.toDoubleOrNull() ?: 0.0,
            takeProfitPrice = tpText.toDoubleOrNull() ?: 0.0,
            exitPrice = exitPriceText.toDoubleOrNull() ?: 0.0,
            feeDollar = feeDollarText.toDoubleOrNull() ?: 0.0,
            fundingDollar = fundingDollarText.toDoubleOrNull() ?: 0.0,
            isBreakevenMoved = existingTrade?.isBreakevenMoved ?: false,
            leverage = if (isFuture) (leverageText.toDoubleOrNull() ?: 5.0) else 1.0,
            reasonBefore = reasonBefore.trim(),
            emotionBefore = emotionBefore.trim(),
            ruleCheck = ruleCheck.name,
            status = status.name,
            pnlDollar = pnlDollarText.toDoubleOrNull() ?: 0.0,
            pnlRMultiple = pnlRText.toDoubleOrNull() ?: 0.0,
            pnlPercent = pnlPercentText.toDoubleOrNull() ?: 0.0,
            emotionAfter = emotionAfter.trim(),
            grade = grade,
            lessonLearned = lessonLearned.trim(),
            screenshotPath = screenshotPath,
            afterScreenshotPath = afterScreenshotPath,
            chartLink = chartLink.trim(),
            isDummy = false,
            tags = TradeTagCodec.encode(selectedTags)
        )

        if (existingTrade == null) {
            val violations = mutableListOf<String>()
            val liveCooldownRemaining = guardrails.cooldownEndTimeMillis?.let {
                (it - System.currentTimeMillis()).coerceAtLeast(0L)
            } ?: guardrails.cooldownRemainingMillis

            if (liveCooldownRemaining > 0L) {
                violations.add(
                    if (id) {
                        "Cool-down aktif: ${AnalyticsEngine.formatCountdown(liveCooldownRemaining)} tersisa setelah ${guardrails.consecutiveLosses} rugi beruntun."
                    } else {
                        "Cool-down active: ${AnalyticsEngine.formatCountdown(liveCooldownRemaining)} remaining after ${guardrails.consecutiveLosses} consecutive losses."
                    }
                )
            }
            if (ruleCheck != RuleCheckStatus.FULL) {
                violations.add(
                    if (id) {
                        "Status checklist pra-trade adalah ${ruleCheckLabel(lang, ruleCheck)} (harus ${ruleCheckLabel(lang, RuleCheckStatus.FULL)})."
                    } else {
                        "Pre-trade checklist status is ${ruleCheck.label} (must be ${RuleCheckStatus.FULL.label})."
                    }
                )
            }
            violations.addAll(guardrails.alerts)

            if (violations.isNotEmpty()) {
                disciplineViolations = violations
                pendingTradeToSave = builtTrade
                return
            }
        }

        onSave(builtTrade)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCopyImageUri(uri) { savedPath ->
                if (savedPath != null) screenshotPath = savedPath
            }
        }
    }

    val afterPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCopyImageUri(uri) { savedPath ->
                if (savedPath != null) afterScreenshotPath = savedPath
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDenied = false
            voiceTranscriber.startListening { transcript ->
                reasonBefore = VoiceNoteTranscriber.appendTranscriptToNotes(reasonBefore, transcript)
            }
        } else {
            micPermissionDenied = true
        }
    }

    val statusOptions = if (isFuture) {
        listOf(TradeStatus.RUN, TradeStatus.TP, TradeStatus.SL, TradeStatus.BEP, TradeStatus.CLOSE)
    } else {
        listOf(TradeStatus.RUN, TradeStatus.TP, TradeStatus.SL, TradeStatus.CLOSE)
    }
    val tabTitles = if (id) {
        listOf("Setup & Risiko", "Rencana & Chart", "Hasil")
    } else {
        listOf("Setup & Risk", "Plan & Chart", "Outcome")
    }

    ClearFocusOnKeyboardDismiss()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val clearInputFocus = {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clearFocusOnTapOutside()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // 1. ULTRA-CLEAN SINGLE-ROW TOP HEADER
            Surface(color = colors.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = str("close"),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val displayNum = existingTrade?.tradeNumber ?: nextTradeNumber
                        Text(
                            text = if (isEditing) {
                                if (id) "Ubah ${marketTypeLabel(lang, marketType)}" else "Edit ${marketTypeLabel(lang, marketType)}"
                            } else {
                                if (id) "Catat ${marketTypeLabel(lang, marketType)}" else "Log ${marketTypeLabel(lang, marketType)}"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "#$displayNum",
                            style = MonoTypography.Tiny.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = colors.textMuted.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = {
                            clearInputFocus()
                            attemptSave()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.gold,
                            contentColor = colors.background
                        ),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("save_trade_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(str("save"), fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            // 2. 3-TAB SEGMENTED BAR
            Surface(color = colors.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    SegmentedTabBar(
                        options = tabTitles,
                        selectedIndex = selectedTab,
                        onSelect = {
                            clearInputFocus()
                            selectedTab = it
                        },
                        tagPrefix = "trade_form_tab",
                        errorIndices = if (pairError) setOf(0) else emptySet()
                    )
                }
            }
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))

                // 4. ACTIVE SECTION CONTENT (SCROLLABLE)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(formScrollState)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Crossfade(
                        targetState = selectedTab,
                        animationSpec = tween(durationMillis = 160),
                        label = "trade_form_tab_crossfade"
                    ) { tab ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            when (tab) {
                                0 -> {
                            // TAB 1: SETUP & RISK
                            TradingCard(contentPadding = PaddingValues(14.dp)) {
                                Text(
                                    text = if (id) "Setup Posisi" else "Position Setup",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Spacer(Modifier.height(10.dp))

                                val density = LocalDensity.current
                                var accountAnchorWidthPx by remember { mutableIntStateOf(0) }
                                var strategyAnchorWidthPx by remember { mutableIntStateOf(0) }

                                // Row 1: Pair * | Account dropdown
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    BentoInputField(
                                        label = "Pair *",
                                        value = pairText,
                                        onValueChange = {
                                            pairText = it.uppercase(Locale.US)
                                            pairError = false
                                        },
                                        placeholder = if (isFuture) "BTCUSDT.P" else "ETH",
                                        isError = pairError,
                                        errorText = if (id) "Masukkan pair trading" else "Enter trading pair",
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Characters,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                        textStyle = MonoTypography.Small.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        modifier = Modifier.weight(1f),
                                        fieldModifier = Modifier.testTag("trade_pair_input")
                                    )

                                    Box(modifier = Modifier.weight(1f)) {
                                        val currentAccName = accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "Main Account"
                                        BentoSelectorField(
                                            label = if (id) "Akun" else "Account",
                                            value = formatAccountDisplayName(lang, currentAccName),
                                            trailingIcon = Icons.Default.ArrowDropDown,
                                            highlighted = accountDropdownExpanded,
                                            onClick = {
                                                clearInputFocus()
                                                accountDropdownExpanded = true
                                            },
                                            triggerModifier = Modifier.onGloballyPositioned { accountAnchorWidthPx = it.size.width }
                                        )
                                        CompactDropdownMenu(
                                            expanded = accountDropdownExpanded,
                                            onDismissRequest = { accountDropdownExpanded = false },
                                            anchorWidthDp = with(density) { accountAnchorWidthPx.toDp() },
                                            matchExactWidth = true
                                        ) {
                                            accounts.forEach { acc ->
                                                CompactDropdownItem(
                                                    label = "${formatAccountDisplayName(lang, acc.name)} (${Formatters.formatCompactUsd(balanceForAccount(acc.id))})",
                                                    selected = selectedAccountId == acc.id,
                                                    onClick = {
                                                        selectedAccountId = acc.id
                                                        if (!isEditing) {
                                                            balanceText = String.format(Locale.US, "%.2f", balanceForAccount(acc.id))
                                                        }
                                                        accountDropdownExpanded = false
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = colors.border, thickness = 0.6.dp)
                                            CompactDropdownItem(
                                                label = if (id) "+ Tambah Akun Baru" else "+ Add New Account",
                                                selected = false,
                                                accentColor = colors.gold,
                                                onClick = {
                                                    accountDropdownExpanded = false
                                                    showAddAccountDialog = true
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                // Row 2: Strategy dropdown | Open Date & Time picker
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        BentoSelectorField(
                                            label = str("strategy"),
                                            value = strategyText,
                                            trailingIcon = Icons.Default.ArrowDropDown,
                                            highlighted = strategyDropdownExpanded,
                                            onClick = {
                                                clearInputFocus()
                                                strategyDropdownExpanded = true
                                            },
                                            triggerModifier = Modifier.onGloballyPositioned { strategyAnchorWidthPx = it.size.width }
                                        )
                                        CompactDropdownMenu(
                                            expanded = strategyDropdownExpanded,
                                            onDismissRequest = { strategyDropdownExpanded = false },
                                            anchorWidthDp = with(density) { strategyAnchorWidthPx.toDp() },
                                            matchExactWidth = true
                                        ) {
                                            strategies.forEach { strat ->
                                                CompactDropdownItem(
                                                    label = strat.name,
                                                    selected = strategyText == strat.name,
                                                    onClick = {
                                                        strategyText = strat.name
                                                        strategyDropdownExpanded = false
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = colors.border, thickness = 0.6.dp)
                                            CompactDropdownItem(
                                                label = if (id) "+ Strategi Kustom" else "+ Custom Strategy",
                                                selected = false,
                                                accentColor = colors.gold,
                                                onClick = {
                                                    strategyDropdownExpanded = false
                                                    showAddStrategyDialog = true
                                                }
                                            )
                                        }
                                    }

                                    BentoSelectorField(
                                        label = if (id) "Tanggal & Jam Buka" else "Open Date & Time",
                                        value = Formatters.formatDateTime(openTimeMillis),
                                        trailingIcon = Icons.Default.CalendarMonth,
                                        onClick = {
                                            clearInputFocus()
                                            showOpenDatePicker = true
                                        },
                                        textStyle = MonoTypography.Tiny.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            RiskCalculatorCard(
                                marketType = marketType,
                                balanceText = balanceText,
                                onBalanceChange = { balanceText = it },
                                riskPercentText = riskPercentText,
                                onRiskPercentChange = { riskPercentText = it },
                                side = side,
                                onSideChange = { side = it },
                                entryText = entryText,
                                onEntryChange = { entryText = it },
                                slText = slText,
                                onSlChange = { slText = it },
                                tpText = tpText,
                                onTpChange = { tpText = it },
                                leverageText = leverageText,
                                onLeverageChange = { leverageText = it },
                                calcResult = calcResult,
                                status = status,
                                onAutoFillPnl = { autoFillPnlFromTarget() }
                            )
                        }

                        1 -> {
                            // TAB 2: PLAN & CHART
                            TradingCard(contentPadding = PaddingValues(14.dp)) {
                                Text(
                                    text = if (id) "Rencana Pra-Trade & Disiplin" else "Pre-Trade Plan & Discipline",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.gold
                                )
                                Spacer(Modifier.height(10.dp))

                                val ruleCheckDensity = LocalDensity.current
                                var ruleCheckAnchorWidthPx by remember { mutableIntStateOf(0) }
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = ruleCheckLabel(lang, ruleCheck),
                                        onValueChange = {},
                                        readOnly = true,
                                        singleLine = true,
                                        label = { Text(if (id) "Status Cek Aturan" else "Rule Check Status", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { ruleCheckAnchorWidthPx = it.size.width }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clickable {
                                                clearInputFocus()
                                                ruleCheckDropdownExpanded = true
                                            }
                                            .testTag("rule_check_dropdown")
                                    )
                                    CompactDropdownMenu(
                                        expanded = ruleCheckDropdownExpanded,
                                        onDismissRequest = { ruleCheckDropdownExpanded = false },
                                        anchorWidthDp = with(ruleCheckDensity) { ruleCheckAnchorWidthPx.toDp() },
                                        matchExactWidth = true
                                    ) {
                                        RuleCheckStatus.entries.forEach { option ->
                                            CompactDropdownItem(
                                                label = ruleCheckLabel(lang, option),
                                                selected = ruleCheck == option,
                                                onClick = {
                                                    ruleCheck = option
                                                    ruleCheckDropdownExpanded = false
                                                },
                                                modifier = Modifier.testTag("rule_check_chip_${option.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))

                                Text(str("emotion_before"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    EmotionBeforePresets.forEach { preset ->
                                        FilterPill(
                                            label = disciplineCategoryLabel(lang, preset),
                                            selected = emotionBefore.equals(preset, ignoreCase = true),
                                            onClick = { emotionBefore = preset },
                                            compact = true
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = emotionBefore,
                                    onValueChange = { emotionBefore = it },
                                    label = { Text(if (id) "Atau emosi pra-trade kustom" else "Or custom pre-trade emotion") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(Modifier.height(12.dp))
                                VoiceNoteRecorderSection(
                                    voiceState = voiceState,
                                    permissionDenied = micPermissionDenied,
                                    onToggleRecord = {
                                        if (voiceState is VoiceTranscriptionState.Listening) {
                                            voiceTranscriber.stopListening()
                                        } else {
                                            micPermissionDenied = false
                                            voiceTranscriber.clearError()
                                            if (voiceTranscriber.hasRecordAudioPermission()) {
                                                voiceTranscriber.startListening { transcript ->
                                                    reasonBefore = VoiceNoteTranscriber.appendTranscriptToNotes(
                                                        reasonBefore,
                                                        transcript
                                                    )
                                                }
                                            } else {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    onCancelRecord = { voiceTranscriber.cancel() },
                                    onDismissError = {
                                        micPermissionDenied = false
                                        voiceTranscriber.clearError()
                                    }
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = reasonBefore,
                                    onValueChange = { reasonBefore = it },
                                    placeholder = {
                                        Text(
                                            if (id) "Korelasi BTC, POI HTF, level Fib, cek funding..."
                                            else "BTC correlation, HTF POI, Fib level, funding check..."
                                        )
                                    },
                                    minLines = 3,
                                    maxLines = 5,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reason_before_input")
                                )
                            }

                            TradingCard(contentPadding = PaddingValues(14.dp)) {
                                TradeTagsPickerSection(
                                    availableTags = availableTags,
                                    selectedTags = selectedTags,
                                    onToggleTag = { tag ->
                                        val exists = selectedTags.any { it.equals(tag, ignoreCase = true) }
                                        selectedTags = if (exists) {
                                            selectedTags.filterNot { it.equals(tag, ignoreCase = true) }
                                        } else {
                                            selectedTags + tag
                                        }
                                    },
                                    onAddCustomTag = { customTag ->
                                        onAddTag(customTag)
                                        if (selectedTags.none { it.equals(customTag, ignoreCase = true) }) {
                                            selectedTags = selectedTags + customTag
                                        }
                                    }
                                )
                            }

                            TradingCard(contentPadding = PaddingValues(14.dp)) {
                                Text(
                                    text = if (id) "Chart & Bukti" else "Chart & Evidence",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.gold
                                )
                                Spacer(Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = chartLink,
                                    onValueChange = { chartLink = it },
                                    label = { Text(if (id) "Tautan Chart (URL TradingView)" else "Chart Link (TradingView URL)") },
                                    placeholder = { Text("https://www.tradingview.com/x/...") },
                                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(Modifier.height(12.dp))
                                Text(if (id) "Chart Sebelum (Entry / Rencana)" else "Before Chart (Entry / Plan)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Spacer(Modifier.height(8.dp))

                                if (!screenshotPath.isNullOrBlank() && File(screenshotPath!!).exists()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    ) {
                                        AsyncImage(
                                            model = File(screenshotPath!!),
                                            contentDescription = if (id) "Screenshot chart sebelum terpilih" else "Selected before chart screenshot",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        IconButton(
                                            onClick = { screenshotPath = null },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(colors.background.copy(alpha = 0.85f))
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = if (id) "Hapus screenshot sebelum" else "Remove before screenshot", tint = colors.loss, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }

                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("pick_screenshot_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, colors.border.copy(alpha = 0.7f))
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = colors.gold, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (screenshotPath == null) {
                                            if (id) "Unggah Chart Sebelum" else "Upload Before Chart"
                                        } else {
                                            if (id) "Ganti Chart Sebelum" else "Replace Before Chart"
                                        },
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                        }

                        else -> {
                            // TAB 3: OUTCOME
                            TradingCard(contentPadding = PaddingValues(14.dp)) {
                                Text(
                                    text = if (id) "Eksekusi & Hasil" else "Execution & Outcome",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.gold
                                )
                                Spacer(Modifier.height(10.dp))

                                Text(if (id) "Status Trade" else "Trade Status", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    statusOptions.forEach { opt ->
                                        FilterPill(
                                            label = tradeStatusLabel(lang, opt),
                                            selected = status == opt,
                                            onClick = {
                                                status = opt
                                                if (opt == TradeStatus.BEP) {
                                                    if (entryText.isNotBlank()) exitPriceText = entryText
                                                    val totalCosts = (feeDollarText.toDoubleOrNull() ?: 0.0) + (fundingDollarText.toDoubleOrNull() ?: 0.0)
                                                    val netBep = -totalCosts
                                                    pnlDollarText = String.format(Locale.US, "%.2f", netBep)
                                                    if (totalCosts == 0.0) {
                                                        pnlRText = "0.00"
                                                        pnlPercentText = "0.00"
                                                    } else {
                                                        syncMetricsFromManualNetPnl(pnlDollarText)
                                                    }
                                                }
                                                if (opt != TradeStatus.RUN && closeTimeMillis == null) {
                                                    closeTimeMillis = System.currentTimeMillis()
                                                }
                                            },
                                            compact = true,
                                            modifier = Modifier.testTag("status_chip_${opt.name.lowercase()}")
                                        )
                                    }
                                }

                                if (status == TradeStatus.TP || status == TradeStatus.SL) {
                                    Spacer(Modifier.height(10.dp))
                                    FilledTonalButton(
                                        onClick = { autoFillPnlFromTarget() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 44.dp)
                                            .testTag("outcome_auto_fill_pnl_button"),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = if (status == TradeStatus.TP) colors.profitContainer else colors.lossContainer,
                                            contentColor = if (status == TradeStatus.TP) colors.profit else colors.loss
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoFixHigh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        val label = if (status == TradeStatus.TP) {
                                            if (id) {
                                                "Isi Otomatis TP (${Formatters.formatUsd(calcResult.projectedTpProfitDollar, true)} · +${String.format(Locale.US, "%.2f", calcResult.riskRewardRatio)}R)"
                                            } else {
                                                "Auto-Fill TP (${Formatters.formatUsd(calcResult.projectedTpProfitDollar, true)} · +${String.format(Locale.US, "%.2f", calcResult.riskRewardRatio)}R)"
                                            }
                                        } else {
                                            if (id) {
                                                "Isi Otomatis SL (${Formatters.formatUsd(calcResult.projectedSlLossDollar)} · -1.00R)"
                                            } else {
                                                "Auto-Fill SL (${Formatters.formatUsd(calcResult.projectedSlLossDollar)} · -1.00R)"
                                            }
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                DateFieldTile(
                                    label = if (id) "Tanggal & Jam Tutup" else "Close Date & Time",
                                    value = closeTimeMillis?.let { Formatters.formatDateTime(it) } ?: if (id) "Masih Terbuka" else "Still Open",
                                    onClick = { showCloseDatePicker = true },
                                    onClear = if (closeTimeMillis != null) ({ closeTimeMillis = null }) else null,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = exitPriceText,
                                        onValueChange = {
                                            exitPriceText = it
                                            syncPnlFromExit(it, feeDollarText, fundingDollarText)
                                        },
                                        label = { Text(if (id) "Harga Exit" else "Exit Price", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        placeholder = { Text("0.00") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                        textStyle = MonoTypography.Small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("exit_price_input")
                                    )
                                    OutlinedTextField(
                                        value = feeDollarText,
                                        onValueChange = {
                                            feeDollarText = it
                                            syncPnlFromExit(exitPriceText, it, fundingDollarText)
                                        },
                                        label = { Text(if (id) "Biaya Trade ($)" else "Trading Fee ($)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        placeholder = { Text("0.00") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                        textStyle = MonoTypography.Small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fee_dollar_input")
                                    )
                                }

                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = fundingDollarText,
                                        onValueChange = {
                                            fundingDollarText = it
                                            syncPnlFromExit(exitPriceText, feeDollarText, it)
                                        },
                                        label = { Text("Funding ($)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        placeholder = { Text("0.00") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                        textStyle = MonoTypography.Small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("funding_dollar_input")
                                    )
                                    OutlinedTextField(
                                        value = pnlDollarText,
                                        onValueChange = {
                                            pnlDollarText = it
                                            syncMetricsFromManualNetPnl(it)
                                        },
                                        label = { Text(if (id) "PnL Bersih ($)" else "Net PnL ($)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        placeholder = { Text("0.00") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                        textStyle = MonoTypography.Small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pnl_dollar_input")
                                    )
                                }

                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = pnlRText,
                                        onValueChange = { pnlRText = it },
                                        label = { Text("PnL (R)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        placeholder = { Text("+3.0 / -1.0") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                        textStyle = MonoTypography.Small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pnl_r_input")
                                    )
                                    OutlinedTextField(
                                        value = pnlPercentText,
                                        onValueChange = { pnlPercentText = it },
                                        label = { Text("PnL (%)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        placeholder = { Text("+12.5") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                        textStyle = MonoTypography.Small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pnl_percent_input")
                                    )
                                }
                            }

                            TradingCard(contentPadding = PaddingValues(14.dp)) {
                                Text(
                                    text = if (id) "Ulasan Pasca-Trade" else "Post-Trade Review",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.gold
                                )
                                Spacer(Modifier.height(10.dp))

                                Text(if (id) "Emosi Sesudah" else "Emotion After", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    EmotionAfterPresets.forEach { preset ->
                                        FilterPill(
                                            label = disciplineCategoryLabel(lang, preset),
                                            selected = emotionAfter.equals(preset, ignoreCase = true),
                                            onClick = { emotionAfter = preset },
                                            compact = true
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = emotionAfter,
                                    onValueChange = { emotionAfter = it },
                                    label = { Text(if (id) "Atau emosi pasca-trade kustom" else "Or custom post-trade emotion") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (id) "Nilai Eksekusi" else "Execution Grade", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.goldContainer)
                                            .padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "$grade / 10",
                                            style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                            color = colors.gold
                                        )
                                    }
                                }
                                Slider(
                                    value = grade.toFloat(),
                                    onValueChange = { grade = it.roundToInt().coerceIn(1, 10) },
                                    valueRange = 1f..10f,
                                    steps = 8,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.gold,
                                        activeTrackColor = colors.gold
                                    )
                                )

                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = lessonLearned,
                                    onValueChange = { lessonLearned = it },
                                    label = { Text(if (id) "Pelajaran (1 kalimat)" else "Lesson Learned (1 sentence)") },
                                    placeholder = { Text(if (id) "Apa yang perlu diulang atau diperbaiki..." else "What to repeat or fix next time...") },
                                    singleLine = false,
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(Modifier.height(14.dp))
                                Text(if (id) "Chart Sesudah (Exit / Hasil)" else "After Chart (Exit / Result)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Spacer(Modifier.height(8.dp))

                                if (!afterScreenshotPath.isNullOrBlank() && File(afterScreenshotPath!!).exists()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    ) {
                                        AsyncImage(
                                            model = File(afterScreenshotPath!!),
                                            contentDescription = if (id) "Screenshot chart sesudah terpilih" else "Selected after chart screenshot",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        IconButton(
                                            onClick = { afterScreenshotPath = null },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(colors.background.copy(alpha = 0.85f))
                                                .testTag("remove_after_screenshot_button")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = if (id) "Hapus screenshot sesudah" else "Remove after screenshot", tint = colors.loss, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }

                                OutlinedButton(
                                    onClick = {
                                        afterPhotoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("pick_after_screenshot_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, colors.border.copy(alpha = 0.7f))
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = colors.gold, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (afterScreenshotPath == null) {
                                            if (id) "Unggah Chart Sesudah" else "Upload After Chart"
                                        } else {
                                            if (id) "Ganti Chart Sesudah" else "Replace After Chart"
                                        },
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }

            // 5. COMPACT BOTTOM STEP NAVIGATION BAR
            HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
            Surface(color = colors.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedTab > 0) {
                        OutlinedButton(
                            onClick = {
                                clearInputFocus()
                                selectedTab = (selectedTab - 1).coerceAtLeast(0)
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.border.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("trade_form_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(str("back"), color = colors.textPrimary, maxLines = 1)
                        }
                    } else {
                        Spacer(Modifier.width(68.dp))
                    }

                    Text(
                        text = "${selectedTab + 1} / 3 · ${tabTitles[selectedTab]}",
                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Medium),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (selectedTab < tabTitles.lastIndex) {
                        FilledTonalButton(
                            onClick = {
                                clearInputFocus()
                                selectedTab = (selectedTab + 1).coerceAtMost(tabTitles.lastIndex)
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colors.goldContainer,
                                contentColor = colors.gold
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("trade_form_next_button")
                        ) {
                            Text(if (id) "Lanjut" else "Next", fontWeight = FontWeight.Bold, maxLines = 1)
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                clearInputFocus()
                                attemptSave()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.gold,
                                contentColor = colors.background
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("trade_form_bottom_save_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(str("save"), fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showOpenDatePicker) {
        DateTimePickerFlow(
            initialMillis = openTimeMillis,
            onConfirm = { openTimeMillis = it },
            onDismiss = { showOpenDatePicker = false }
        )
    }

    if (showCloseDatePicker) {
        DateTimePickerFlow(
            initialMillis = closeTimeMillis ?: System.currentTimeMillis(),
            onConfirm = { closeTimeMillis = it },
            onDismiss = { showCloseDatePicker = false }
        )
    }

    if (showAddAccountDialog) {
        var newName by remember { mutableStateOf("") }
        var newBal by remember { mutableStateOf("5000") }
        AlertDialog(
            onDismissRequest = { showAddAccountDialog = false },
            title = { Text(if (id) "Tambah Akun Trading" else "Add Trading Account") },
            text = {
                ClearFocusOnKeyboardDismiss()
                val dialogFocus = LocalFocusManager.current
                val dialogKeyboard = LocalSoftwareKeyboardController.current
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(str("account_name")) },
                        placeholder = { Text(if (id) "mis., Akun Sub Bybit" else "e.g., Bybit Sub Account") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                dialogFocus.clearFocus()
                                dialogKeyboard?.hide()
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newBal,
                        onValueChange = { newBal = it },
                        label = { Text(if (id) "Saldo Awal ($)" else "Starting Balance ($)") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                dialogFocus.clearFocus()
                                dialogKeyboard?.hide()
                            }
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val dialogFocus = LocalFocusManager.current
                val dialogKeyboard = LocalSoftwareKeyboardController.current
                TextButton(
                    onClick = {
                        dialogFocus.clearFocus()
                        dialogKeyboard?.hide()
                        val bal = newBal.toDoubleOrNull() ?: 1000.0
                        if (newName.isNotBlank()) {
                            onAddAccount(newName, bal) { newId ->
                                selectedAccountId = newId
                                balanceText = String.format(Locale.US, "%.2f", bal)
                            }
                            showAddAccountDialog = false
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text(str("add")) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddAccountDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text(str("cancel")) }
            }
        )
    }

    if (showAddStrategyDialog) {
        var newStrat by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddStrategyDialog = false },
            title = { Text(if (id) "Tambah Strategi Kustom" else "Add Custom Strategy") },
            text = {
                ClearFocusOnKeyboardDismiss()
                val dialogFocus = LocalFocusManager.current
                val dialogKeyboard = LocalSoftwareKeyboardController.current
                OutlinedTextField(
                    value = newStrat,
                    onValueChange = { newStrat = it },
                    label = { Text(if (id) "Nama Strategi" else "Strategy Name") },
                    placeholder = { Text(if (id) "mis., Liquidity Sweep" else "e.g., Liquidity Sweep") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            dialogFocus.clearFocus()
                            dialogKeyboard?.hide()
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                val dialogFocus = LocalFocusManager.current
                val dialogKeyboard = LocalSoftwareKeyboardController.current
                TextButton(
                    onClick = {
                        dialogFocus.clearFocus()
                        dialogKeyboard?.hide()
                        if (newStrat.isNotBlank()) {
                            onAddStrategy(newStrat.trim())
                            strategyText = newStrat.trim()
                            showAddStrategyDialog = false
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text(str("add")) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddStrategyDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text(str("cancel")) }
            }
        )
    }

    pendingTradeToSave?.let { tradeToConfirm ->
        AlertDialog(
            onDismissRequest = {
                pendingTradeToSave = null
                disciplineViolations = emptyList()
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = if (id) "Peringatan disiplin" else "Discipline warning",
                    tint = colors.loss,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = if (id) "Peringatan Disiplin" else "Discipline Warning",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.loss
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (id) {
                            "Satu atau beberapa batas risiko atau aturan disiplin sedang dilanggar:"
                        } else {
                            "One or more risk guardrails or discipline rules are currently violated:"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    disciplineViolations.forEach { violation ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.lossContainer)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "•",
                                color = colors.loss,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(
                                text = violation,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.loss
                            )
                        }
                    }
                    Text(
                        text = if (id) {
                            "Yakin ingin mengabaikan aturan dan tetap menyimpan trade ini?"
                        } else {
                            "Are you sure you want to override your rules and save this trade?"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingTradeToSave = null
                        disciplineViolations = emptyList()
                        onSave(tradeToConfirm)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.loss,
                        contentColor = colors.background
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("discipline_warning_confirm_button")
                ) {
                    Text(if (id) "Tetap Simpan" else "Save Anyway", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        pendingTradeToSave = null
                        disciplineViolations = emptyList()
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.border.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("discipline_warning_cancel_button")
                ) {
                    Text(str("cancel"), color = colors.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun DateFieldTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 56.dp),
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceElevated
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = if (onClear != null) 2.dp else 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 2
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 2
                )
            }
            if (onClear != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isIndonesian(LocalAppLanguage.current)) "Hapus tanggal" else "Clear date",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
