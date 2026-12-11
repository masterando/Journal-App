package com.example.ui.components

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AccountEntity
import com.example.data.AppDatabase
import com.example.data.EmotionAfterPresets
import com.example.data.EmotionBeforePresets
import com.example.data.MarketType
import com.example.data.PartialExitEntity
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
import com.example.ui.LocalPrivacyMode
import com.example.ui.disciplineCategoryLabel
import com.example.ui.formatAccountDisplayName
import com.example.ui.isIndonesian
import com.example.ui.ruleCheckLabel
import com.example.ui.str
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import com.example.ui.tradeStatusLabel
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private val FormScreenBg = Color(0xFF09090B)
private val FormFieldBg = Color(0xFF111115)
private val FormOrderCardBg = Color(0xFF121217)
private val FormTonalFill = Color(0xFF15151A)
private val FormFocusedBorder = Color.White.copy(alpha = 0.24f)
private val FormTabContainerBg = Color(0xFF141418)
private val FormPillInactiveBg = Color(0xFF16161B)
private val FormBorderSubtle = Color.White.copy(alpha = 0.08f)
private val FormDividerSubtle = Color.White.copy(alpha = 0.06f)
private val FormCrispWhite = Color(0xFFF4F4F5)
private val FormDarkText = Color(0xFF09090B)
private val FormMutedText = Color(0xFFA1A1AA)
private val FormPlaceholderText = Color(0xFF52525B)

private val FALLBACK_FUTURE_RECOMMENDED = listOf("BTCUSDT.P", "ETHUSDT.P", "SOLUSDT.P")
private val FALLBACK_SPOT_RECOMMENDED = listOf("BTCUSDT", "ETHUSDT", "SOLUSDT")

private fun normalizeMarketPairForRecommendation(raw: String, marketType: MarketType): String {
    val cleaned = raw.trim().uppercase(Locale.US)
        .replace("/", "")
        .replace("-", "")
        .replace(" ", "")
    if (cleaned.isEmpty()) return ""
    val withoutP = if (cleaned.endsWith(".P")) cleaned.removeSuffix(".P") else cleaned
    val withUsdt = when {
        withoutP.endsWith("USDT") && withoutP.length > 4 -> withoutP
        withoutP.endsWith("USD") && withoutP.length > 3 -> withoutP.removeSuffix("USD") + "USDT"
        else -> "${withoutP}USDT"
    }
    return if (marketType == MarketType.FUTURE) "$withUsdt.P" else withUsdt
}

private fun topRecommendedPairsForMarket(
    trades: List<TradeEntity>,
    marketType: MarketType
): List<String> {
    val fallback = if (marketType == MarketType.FUTURE) {
        FALLBACK_FUTURE_RECOMMENDED
    } else {
        FALLBACK_SPOT_RECOMMENDED
    }
    val counts = LinkedHashMap<String, Int>()
    val latestTime = HashMap<String, Long>()
    trades.asSequence()
        .filter { it.marketType == marketType.name }
        .forEach { trade ->
            val norm = normalizeMarketPairForRecommendation(trade.pair, marketType)
            if (norm.isNotEmpty()) {
                counts[norm] = (counts[norm] ?: 0) + 1
                val prev = latestTime[norm] ?: 0L
                if (trade.openTimeMillis > prev) latestTime[norm] = trade.openTimeMillis
            }
        }
    val ranked = counts.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, Int>> { it.value }
                .thenByDescending { latestTime[it.key] ?: 0L }
        )
        .map { it.key }
        .take(3)
    val result = ranked.toMutableList()
    for (fb in fallback) {
        if (result.size >= 3) break
        if (fb !in result) result.add(fb)
    }
    return result.take(3)
}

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
    onDismiss: () -> Unit,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val context = LocalContext.current
    val isPrivacyMode = LocalPrivacyMode.current
    val isFuture = marketType == MarketType.FUTURE
    val isEditing = existingTrade != null

    val voiceTranscriber = remember(context) { VoiceNoteTranscriber(context) }
    val voiceState by voiceTranscriber.state.collectAsStateWithLifecycle()
    var micPermissionDenied by remember { mutableStateOf(false) }

    DisposableEffect(voiceTranscriber) {
        onDispose { voiceTranscriber.release() }
    }

    var historyTrades by remember { mutableStateOf<List<TradeEntity>>(emptyList()) }
    LaunchedEffect(marketType) {
        historyTrades = runCatching {
            AppDatabase.getInstance(context).tradeDao().getAllOnce()
        }.getOrDefault(emptyList())
    }
    val recommendedPairs = remember(historyTrades, marketType) {
        topRecommendedPairsForMarket(historyTrades, marketType)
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
    var lastPresetEmotionBefore by remember {
        mutableStateOf(
            EmotionBeforePresets.firstOrNull { it.equals(emotionBefore, ignoreCase = true) } ?: "Calm"
        )
    }
    var showCustomEmotionBefore by remember {
        mutableStateOf(
            emotionBefore.isNotBlank() && EmotionBeforePresets.none { it.equals(emotionBefore, ignoreCase = true) }
        )
    }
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
    var showCustomEmotionAfter by remember {
        mutableStateOf(
            emotionAfter.isNotBlank() && EmotionAfterPresets.none { it.equals(emotionAfter, ignoreCase = true) }
        )
    }
    var grade by remember { mutableIntStateOf(existingTrade?.grade ?: 8) }
    var lessonLearned by remember { mutableStateOf(existingTrade?.lessonLearned ?: "") }
    var screenshotPath by remember { mutableStateOf(existingTrade?.screenshotPath) }
    var afterScreenshotPath by remember { mutableStateOf(existingTrade?.afterScreenshotPath) }
    val preservedChartLink = remember(existingTrade?.id) { existingTrade?.chartLink ?: "" }

    // Smart default tab: Setup & Risk (0) for new trades; Outcome (2) when editing an open RUN trade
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
    var accountDropdownExpanded by remember { mutableStateOf(false) }
    var strategyDropdownExpanded by remember { mutableStateOf(false) }
    var pairError by remember { mutableStateOf(false) }
    var pendingTradeToSave by remember { mutableStateOf<TradeEntity?>(null) }
    var disciplineViolations by remember { mutableStateOf<List<String>>(emptyList()) }

    var existingPartials by remember(existingTrade?.id) {
        mutableStateOf<List<PartialExitEntity>>(emptyList())
    }
    LaunchedEffect(existingTrade?.id) {
        val tradeId = existingTrade?.id ?: 0L
        existingPartials = if (tradeId > 0L) {
            runCatching {
                AppDatabase.getInstance(context).partialExitDao().getByTradeId(tradeId)
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
    }
    val bookedPartialPnl = remember(existingPartials) {
        existingPartials.sumOf { it.realizedPnlDollar }
    }
    val remainingPct = remember(existingPartials) {
        RiskCalculator.remainingPositionPercent(existingPartials)
    }

    val calcResult = remember(
        balanceText,
        riskPercentText,
        side,
        entryText,
        slText,
        tpText,
        leverageText,
        marketType,
        defaultRiskPercent,
        existingTrade?.isBreakevenMoved
    ) {
        RiskCalculator.calculate(
            marketType = marketType,
            accountBalance = balanceText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            riskPercent = riskPercentText.replace(",", ".").toDoubleOrNull() ?: defaultRiskPercent,
            side = side,
            entryPrice = entryText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            stopLossPrice = slText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            takeProfitPrice = tpText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            leverage = leverageText.replace(",", ".").toDoubleOrNull() ?: 5.0,
            isBreakevenMoved = existingTrade?.isBreakevenMoved == true
        )
    }

    val pairBaseLabel = remember(pairText) {
        val cleaned = pairText.trim().uppercase(Locale.US).removeSuffix(".P")
        when {
            cleaned.isEmpty() -> "qty"
            cleaned.endsWith("/USDT") -> cleaned.removeSuffix("/USDT").ifBlank { "qty" }
            cleaned.endsWith("USDT") && cleaned.length > 4 -> cleaned.removeSuffix("USDT")
            cleaned.endsWith("/USD") -> cleaned.removeSuffix("/USD").ifBlank { "qty" }
            else -> cleaned
        }
    }

    fun syncMetricsFromManualNetPnl(netPnlStr: String) {
        val netPnlVal = netPnlStr.replace(",", ".").toDoubleOrNull() ?: return
        val (rMult, pnlPct) = RiskCalculator.calculateMetricsFromNetPnl(
            netPnlDollar = netPnlVal,
            positionSizeUsdt = calcResult.positionSizeUsdt,
            accountBalance = balanceText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            riskAmountDollar = calcResult.riskAmountDollar
        )
        pnlRText = String.format(Locale.US, "%.2f", rMult)
        pnlPercentText = String.format(Locale.US, "%.2f", pnlPct)
    }

    fun syncPnlFromExit(exitStr: String, feeStr: String, fundingStr: String) {
        val entryVal = entryText.replace(",", ".").toDoubleOrNull() ?: 0.0
        val exitVal = exitStr.replace(",", ".").toDoubleOrNull() ?: 0.0
        val feeVal = feeStr.replace(",", ".").toDoubleOrNull() ?: 0.0
        val fundingVal = fundingStr.replace(",", ".").toDoubleOrNull() ?: 0.0
        val remainingPosUsdt = calcResult.positionSizeUsdt * (remainingPct / 100.0)
        val res = RiskCalculator.calculatePnlFromExitPrice(
            marketType = marketType,
            side = side,
            entryPrice = entryVal,
            exitPrice = exitVal,
            positionSizeUsdt = remainingPosUsdt,
            accountBalance = balanceText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            riskAmountDollar = calcResult.riskAmountDollar,
            feeDollar = feeVal,
            fundingDollar = fundingVal
        )
        if (res != null) {
            if (res.hasValidPositionSize) {
                val combinedNet = bookedPartialPnl + res.netPnlDollar
                pnlDollarText = String.format(Locale.US, "%.2f", combinedNet)
                if (existingPartials.isNotEmpty()) {
                    syncMetricsFromManualNetPnl(pnlDollarText)
                } else {
                    pnlRText = String.format(Locale.US, "%.2f", res.pnlRMultiple)
                    pnlPercentText = String.format(Locale.US, "%.2f", res.pnlPercent)
                }
            } else if (existingPartials.isNotEmpty() && remainingPct <= 0.0) {
                val combinedNet = bookedPartialPnl - (feeVal + fundingVal)
                pnlDollarText = String.format(Locale.US, "%.2f", combinedNet)
                syncMetricsFromManualNetPnl(pnlDollarText)
            } else {
                pnlPercentText = String.format(Locale.US, "%.2f", res.pnlPercent)
                if (feeVal != 0.0 || fundingVal != 0.0 || existingPartials.isNotEmpty()) {
                    val combinedNet = bookedPartialPnl + res.netPnlDollar
                    if (existingPartials.isNotEmpty()) {
                        pnlDollarText = String.format(Locale.US, "%.2f", combinedNet)
                        syncMetricsFromManualNetPnl(pnlDollarText)
                    } else {
                        val manualNet = pnlDollarText.replace(",", ".").toDoubleOrNull()
                        if (manualNet == null) {
                            pnlDollarText = String.format(Locale.US, "%.2f", combinedNet)
                            pnlRText = String.format(Locale.US, "%.2f", res.pnlRMultiple)
                        }
                    }
                }
            }
        } else if (status == TradeStatus.BEP || (existingPartials.isNotEmpty() && (feeVal != 0.0 || fundingVal != 0.0))) {
            val combinedNet = bookedPartialPnl - (feeVal + fundingVal)
            pnlDollarText = String.format(Locale.US, "%.2f", combinedNet)
            if (combinedNet == 0.0) {
                pnlRText = "0.00"
                pnlPercentText = "0.00"
            } else {
                syncMetricsFromManualNetPnl(pnlDollarText)
            }
        }
    }

    fun autoFillPnlFromTarget() {
        val totalCosts = (feeDollarText.replace(",", ".").toDoubleOrNull() ?: 0.0) +
            (fundingDollarText.replace(",", ".").toDoubleOrNull() ?: 0.0)
        if (status == TradeStatus.TP) {
            if (tpText.isNotBlank()) {
                exitPriceText = tpText
                syncPnlFromExit(tpText, feeDollarText, fundingDollarText)
            } else {
                val remainingTpDollar = calcResult.projectedTpProfitDollar * (remainingPct / 100.0)
                val net = bookedPartialPnl + remainingTpDollar - totalCosts
                pnlDollarText = String.format(Locale.US, "%.2f", net)
                syncMetricsFromManualNetPnl(pnlDollarText)
            }
        } else if (status == TradeStatus.SL) {
            if (slText.isNotBlank()) {
                exitPriceText = slText
                syncPnlFromExit(slText, feeDollarText, fundingDollarText)
            } else {
                val remainingSlDollar = calcResult.projectedSlLossDollar * (remainingPct / 100.0)
                val net = bookedPartialPnl + remainingSlDollar - totalCosts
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
        val statusChanged = existingTrade == null || existingTrade.status != status.name
        if (statusChanged) {
            when (status) {
                TradeStatus.TP, TradeStatus.SL -> autoFillPnlFromTarget()
                TradeStatus.BEP -> {
                    if (entryText.isNotBlank()) exitPriceText = entryText
                    val totalCosts = (feeDollarText.replace(",", ".").toDoubleOrNull() ?: 0.0) +
                        (fundingDollarText.replace(",", ".").toDoubleOrNull() ?: 0.0)
                    val netBep = bookedPartialPnl - totalCosts
                    pnlDollarText = String.format(Locale.US, "%.2f", netBep)
                    if (netBep == 0.0) {
                        pnlRText = "0.00"
                        pnlPercentText = "0.00"
                    } else {
                        syncMetricsFromManualNetPnl(pnlDollarText)
                    }
                }
                else -> Unit
            }
        }
        val finalCloseTime = if (status == TradeStatus.RUN) {
            null
        } else {
            closeTimeMillis ?: System.currentTimeMillis()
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
            accountBalanceAtEntry = balanceText.replace(",", ".").toDoubleOrNull() ?: 10000.0,
            riskPercent = riskPercentText.replace(",", ".").toDoubleOrNull() ?: defaultRiskPercent,
            entryPrice = entryText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            stopLossPrice = slText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            takeProfitPrice = tpText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            exitPrice = exitPriceText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            feeDollar = feeDollarText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            fundingDollar = fundingDollarText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            isBreakevenMoved = existingTrade?.isBreakevenMoved ?: false,
            leverage = if (isFuture) (leverageText.replace(",", ".").toDoubleOrNull() ?: 5.0) else 1.0,
            reasonBefore = reasonBefore.trim(),
            emotionBefore = emotionBefore.trim(),
            ruleCheck = ruleCheck.name,
            status = status.name,
            pnlDollar = pnlDollarText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            pnlRMultiple = pnlRText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            pnlPercent = pnlPercentText.replace(",", ".").toDoubleOrNull() ?: 0.0,
            emotionAfter = emotionAfter.trim(),
            grade = grade,
            lessonLearned = lessonLearned.trim(),
            screenshotPath = screenshotPath,
            afterScreenshotPath = afterScreenshotPath,
            chartLink = preservedChartLink.trim(),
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

    BackHandler {
        clearInputFocus()
        onDismiss()
    }

    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val resolvedTopPadding = if (topPadding > 0.dp) {
        topPadding
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 14.dp
    }
    val fallbackBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 14.dp
    val baseBottom = if (bottomPadding > 0.dp) bottomPadding else fallbackBottom
    val resolvedBottomPadding = if (imeBottom > baseBottom) imeBottom + 8.dp else baseBottom

    // In-App #09090B Container (respects Scaffold Top & Bottom Bar insets)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FormScreenBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { clearInputFocus() }
            )
            .padding(
                top = resolvedTopPadding,
                bottom = resolvedBottomPadding,
                start = 16.dp,
                end = 16.dp
            )
    ) {
        val modalTitle = when {
            isEditing -> if (id) "Ubah Trade" else "Edit Trade"
            isFuture -> if (id) "Catat Trade Future" else "Log Future Trade"
            else -> if (id) "Catat Trade Spot" else "Log Spot Trade"
        }
        Text(
            text = modalTitle,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 27.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold
            ),
            color = FormCrispWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            contentAlignment = Alignment.CenterStart
        ) {
            StealthStepTabBar(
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

        Spacer(Modifier.height(12.dp))

        // Unified #111116 Container Card wrapping Setup & Risk, Plan & Chart, and Outcome
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF111116),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(formScrollState)
                    .padding(14.dp)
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
                            // STEP 1: SETUP & RISK (Borderless, Cleanly Spaced)
                            val density = LocalDensity.current
                            var accountAnchorWidthPx by remember { mutableIntStateOf(0) }
                            var strategyAnchorWidthPx by remember { mutableIntStateOf(0) }
                            val decimalDoneOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            )
                            val doneActions = KeyboardActions(onDone = { clearInputFocus() })

                            // 1. Account & Strategy side-by-side
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    val currentAccName = accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "Main Account"
                                    StealthFormSelectorField(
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
                                                label = formatAccountDisplayName(lang, acc.name),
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
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    StealthFormSelectorField(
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
                                    }
                                }
                            }

                            // 2. Asset Pair + Direction + 3 Dynamic Recommended Pair Pills
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    StealthFormInputField(
                                        label = if (id) "Pair Aset" else "Asset Pair",
                                        value = pairText,
                                        onValueChange = {
                                            pairText = it.uppercase(Locale.US)
                                            pairError = false
                                        },
                                        placeholder = recommendedPairs.firstOrNull() ?: if (isFuture) "BTCUSDT.P" else "BTCUSDT",
                                        isError = pairError,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Characters,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = doneActions,
                                        textStyle = MonoTypography.Small.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        modifier = Modifier.weight(if (isFuture) 1.06f else 1f),
                                        fieldModifier = Modifier.testTag("trade_pair_input")
                                    )

                                    if (isFuture) {
                                        Column(modifier = Modifier.weight(0.94f)) {
                                            Text(
                                                text = if (id) "Arah" else "Direction",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = FormMutedText,
                                                maxLines = 1
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            StealthDirectionToggle(
                                                selected = side,
                                                isFuture = isFuture,
                                                onSelect = { side = it },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }

                                if (pairError) {
                                    Text(
                                        text = if (id) "Masukkan pair trading" else "Enter trading pair",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                        color = colors.loss,
                                        maxLines = 1
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    recommendedPairs.forEachIndexed { idx, recPair ->
                                        val isSelected = pairText.trim().equals(recPair, ignoreCase = true)
                                        Surface(
                                            onClick = {
                                                pairText = recPair
                                                pairError = false
                                                clearInputFocus()
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) FormCrispWhite else FormFieldBg,
                                            border = if (isSelected) null else BorderStroke(1.dp, FormBorderSubtle),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                                .testTag("trade_form_rec_pair_$idx")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = recPair,
                                                    style = MonoTypography.Tiny.copy(
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) FormDarkText else FormMutedText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3 & 4. Unified #121217 Bento Order Card (Entry / SL / TP + Risk % / Leverage)
                            val monoNumberStyle = MonoTypography.Small.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = FormOrderCardBg,
                                border = BorderStroke(1.dp, FormDividerSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // 3-Column Numeric Row: Entry Price, Stop Loss, Take Profit
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StealthFormInputField(
                                            label = if (id) "Harga Entry" else "Entry Price",
                                            value = entryText,
                                            onValueChange = { entryText = it },
                                            placeholder = "0.00",
                                            keyboardOptions = decimalDoneOptions,
                                            keyboardActions = doneActions,
                                            textStyle = monoNumberStyle,
                                            modifier = Modifier.weight(1f),
                                            fieldModifier = Modifier.testTag("calc_entry_input")
                                        )
                                        StealthFormInputField(
                                            label = "Stop Loss",
                                            value = slText,
                                            onValueChange = { slText = it },
                                            placeholder = "0.00",
                                            keyboardOptions = decimalDoneOptions,
                                            keyboardActions = doneActions,
                                            textStyle = monoNumberStyle,
                                            modifier = Modifier.weight(1f),
                                            fieldModifier = Modifier.testTag("calc_sl_input")
                                        )
                                        StealthFormInputField(
                                            label = "Take Profit",
                                            value = tpText,
                                            onValueChange = { tpText = it },
                                            placeholder = "0.00",
                                            keyboardOptions = decimalDoneOptions,
                                            keyboardActions = doneActions,
                                            textStyle = monoNumberStyle,
                                            modifier = Modifier.weight(1f),
                                            fieldModifier = Modifier.testTag("calc_tp_input")
                                        )
                                    }

                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = FormDividerSubtle
                                    )

                                    // 2-Column Numeric Row: Risk % (RPT) & Leverage (x) / Account Balance ($)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        StealthFormInputField(
                                            label = if (id) "Risiko % (RPT)" else "Risk % (RPT)",
                                            value = riskPercentText,
                                            onValueChange = { riskPercentText = it },
                                            placeholder = "1.0",
                                            keyboardOptions = decimalDoneOptions,
                                            keyboardActions = doneActions,
                                            textStyle = monoNumberStyle,
                                            modifier = Modifier.weight(1f),
                                            fieldModifier = Modifier.testTag("calc_risk_input")
                                        )
                                        if (isFuture) {
                                            StealthFormInputField(
                                                label = "Leverage (x)",
                                                value = leverageText,
                                                onValueChange = { leverageText = it },
                                                placeholder = "5",
                                                keyboardOptions = decimalDoneOptions,
                                                keyboardActions = doneActions,
                                                textStyle = monoNumberStyle,
                                                modifier = Modifier.weight(1f),
                                                fieldModifier = Modifier.testTag("calc_leverage_input")
                                            )
                                        } else {
                                            StealthFormInputField(
                                                label = if (id) "Saldo Akun ($)" else "Account Balance ($)",
                                                value = balanceText,
                                                onValueChange = { balanceText = it },
                                                placeholder = "10000",
                                                keyboardOptions = decimalDoneOptions,
                                                keyboardActions = doneActions,
                                                textStyle = monoNumberStyle,
                                                modifier = Modifier.weight(1f),
                                                fieldModifier = Modifier.testTag("calc_balance_input")
                                            )
                                        }
                                    }
                                }
                            }

                            // 5. Open Time selector row
                            StealthFormSelectorField(
                                label = if (id) "Waktu Buka" else "Open Time",
                                value = Formatters.formatDateTime(openTimeMillis),
                                trailingIcon = Icons.Default.CalendarMonth,
                                highlighted = false,
                                onClick = {
                                    clearInputFocus()
                                    showOpenDatePicker = true
                                },
                                textStyle = MonoTypography.Small.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Optional Validation Warning
                            AnimatedVisibility(
                                visible = calcResult.validationWarning != null,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                calcResult.validationWarning?.let { warning ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.lossContainer)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = colors.loss,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = warning,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                            color = colors.loss,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }

                            // 6. Live Risk Summary Card with 1.dp Vertical Hairline Dividers: Position Size | Est. R:R | Risk $
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = FormOrderCardBg,
                                border = BorderStroke(1.dp, FormDividerSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val posPrimary = if (calcResult.positionSizeUsdt > 0.0 && calcResult.validationWarning == null) {
                                        Formatters.formatUsd(calcResult.positionSizeUsdt, masked = isPrivacyMode)
                                    } else {
                                        "—"
                                    }
                                    val posSecondary = if (calcResult.positionQtyCoins > 0.0 && calcResult.validationWarning == null) {
                                        "${Formatters.formatQty(calcResult.positionQtyCoins)} $pairBaseLabel"
                                    } else if (isFuture) {
                                        "Margin ${Formatters.formatCompactUsd(calcResult.estimatedMarginDollar, masked = isPrivacyMode)}"
                                    } else {
                                        if (id) "Atur Entry & SL" else "Set Entry & SL"
                                    }
                                    FormReadoutCell(
                                        label = if (id) "Ukuran Posisi" else "Position Size",
                                        primary = posPrimary,
                                        secondary = posSecondary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(FormDividerSubtle)
                                    )

                                    val rrPrimary = if (calcResult.riskRewardRatio > 0.0 && calcResult.validationWarning == null) {
                                        String.format(Locale.US, "1:%.2f", calcResult.riskRewardRatio)
                                    } else {
                                        "—"
                                    }
                                    val rrColor = when {
                                        calcResult.riskRewardRatio >= 2.5 && calcResult.validationWarning == null -> colors.profit
                                        calcResult.riskRewardRatio > 0.0 && calcResult.validationWarning == null -> FormCrispWhite
                                        else -> FormMutedText
                                    }
                                    val rrSecondary = if (calcResult.projectedTpProfitDollar > 0.0 && calcResult.validationWarning == null) {
                                        Formatters.formatUsd(calcResult.projectedTpProfitDollar, showSign = true, masked = isPrivacyMode)
                                    } else if (isFuture) {
                                        "${leverageText.trim().ifBlank { "1" }}x lev"
                                    } else {
                                        "Spot 1x"
                                    }
                                    FormReadoutCell(
                                        label = "Est. R:R",
                                        primary = rrPrimary,
                                        secondary = rrSecondary,
                                        primaryColor = rrColor,
                                        secondaryColor = if (calcResult.projectedTpProfitDollar > 0.0 && calcResult.validationWarning == null) {
                                            colors.profit
                                        } else {
                                            FormMutedText
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(FormDividerSubtle)
                                    )

                                    val riskPrimary = Formatters.formatUsd(calcResult.riskAmountDollar, masked = isPrivacyMode)
                                    val riskSecondary = if (calcResult.slDistancePercent > 0.0) {
                                        "SL ${Formatters.formatPercent(calcResult.slDistancePercent)}"
                                    } else {
                                        formatAccountDisplayName(lang, accounts.firstOrNull { it.id == selectedAccountId }?.name ?: "Main Account")
                                    }
                                    FormReadoutCell(
                                        label = if (id) "Risiko $" else "Risk $",
                                        primary = riskPrimary,
                                        secondary = riskSecondary,
                                        primaryColor = colors.loss,
                                        secondaryColor = FormMutedText,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }

                        1 -> {
                            // STEP 2: PLAN & CHART (No Chart Link field, Before & After side-by-side, Zero-Scroll)
                            // 1. Rule Check: Checked | Some | Not Checked
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (id) "Cek Aturan" else "Rule Check",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = FormMutedText
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("rule_check_dropdown"),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RuleCheckStatus.entries.forEach { option ->
                                        val isSelected = ruleCheck == option
                                        val accent = when (option) {
                                            RuleCheckStatus.FULL -> colors.profit
                                            RuleCheckStatus.PARTIAL -> colors.warning
                                            RuleCheckStatus.NOT_CHECKED -> colors.loss
                                        }
                                        val accentContainer = when (option) {
                                            RuleCheckStatus.FULL -> colors.profitContainer
                                            RuleCheckStatus.PARTIAL -> colors.warning.copy(alpha = 0.16f)
                                            RuleCheckStatus.NOT_CHECKED -> colors.lossContainer
                                        }
                                        Surface(
                                            onClick = { ruleCheck = option },
                                            shape = RoundedCornerShape(11.dp),
                                            color = if (isSelected) accentContainer else FormFieldBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) accent.copy(alpha = 0.65f) else FormBorderSubtle
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .testTag("rule_check_chip_${option.name.lowercase()}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 6.dp)
                                            ) {
                                                Text(
                                                    text = ruleCheckLabel(lang, option),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontSize = 13.5.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) accent else FormMutedText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Custom Tags (Selection Only — Managed in Settings)
                            StealthTagsPickerSection(
                                availableTags = availableTags,
                                selectedTags = selectedTags,
                                onToggleTag = { tag ->
                                    val exists = selectedTags.any { it.equals(tag, ignoreCase = true) }
                                    selectedTags = if (exists) {
                                        selectedTags.filterNot { it.equals(tag, ignoreCase = true) }
                                    } else {
                                        selectedTags + tag
                                    }
                                }
                            )

                            // 3. Emotion Before (Single-row horizontal chips + "+ Custom" toggleable input)
                            val hasCustomEmotionBefore = emotionBefore.isNotBlank() &&
                                EmotionBeforePresets.none { it.equals(emotionBefore, ignoreCase = true) }
                            val isCustomEmotionBeforeVisible = showCustomEmotionBefore || hasCustomEmotionBefore
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = str("emotion_before"),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = FormMutedText
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EmotionBeforePresets.forEach { preset ->
                                        StealthOptionChip(
                                            label = disciplineCategoryLabel(lang, preset),
                                            selected = emotionBefore.equals(preset, ignoreCase = true) && !showCustomEmotionBefore,
                                            onClick = {
                                                emotionBefore = preset
                                                lastPresetEmotionBefore = preset
                                                showCustomEmotionBefore = false
                                            }
                                        )
                                    }
                                    StealthOptionChip(
                                        label = if (id) "+ Kustom" else "+ Custom",
                                        selected = isCustomEmotionBeforeVisible,
                                        modifier = Modifier.testTag("emotion_before_custom_chip"),
                                        onClick = {
                                            if (isCustomEmotionBeforeVisible) {
                                                showCustomEmotionBefore = false
                                                if (hasCustomEmotionBefore || emotionBefore.isBlank()) {
                                                    emotionBefore = lastPresetEmotionBefore
                                                }
                                            } else {
                                                showCustomEmotionBefore = true
                                                if (EmotionBeforePresets.any { it.equals(emotionBefore, ignoreCase = true) }) {
                                                    emotionBefore = ""
                                                }
                                            }
                                        }
                                    )
                                }
                                AnimatedVisibility(
                                    visible = isCustomEmotionBeforeVisible,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    StealthFormInputField(
                                        label = "",
                                        value = emotionBefore,
                                        onValueChange = { emotionBefore = it },
                                        placeholder = if (id) "Atau emosi pra-trade kustom" else "Or custom pre-trade emotion",
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                                        fieldHeight = 42.dp,
                                        modifier = Modifier.fillMaxWidth(),
                                        fieldModifier = Modifier.testTag("emotion_before_custom_input")
                                    )
                                }
                            }

                            // 4. Merged Entry Thesis + Voice Note Header above Thesis Box
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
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
                                    },
                                    headerTitle = if (id) "Thesis Entry" else "Entry Thesis"
                                )
                                StealthFormTextArea(
                                    label = "",
                                    value = reasonBefore,
                                    onValueChange = { reasonBefore = it },
                                    placeholder = if (id) "Korelasi BTC, POI HTF, level Fib..." else "BTC correlation, HTF POI, Fib level...",
                                    minLines = 2,
                                    maxLines = 3,
                                    fieldModifier = Modifier.testTag("reason_before_input")
                                )
                            }

                            // 5. Before Chart Upload Bar (Compact 52.dp horizontal bar when empty)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (id) "Chart Sebelum" else "Before Chart",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = FormMutedText
                                )
                                StealthChartUploadTile(
                                    title = if (id) "Unggah Chart Sebelum" else "Upload Before Chart",
                                    imagePath = screenshotPath,
                                    contentDesc = if (id) "Screenshot chart sebelum terpilih" else "Selected before chart screenshot",
                                    removeContentDesc = if (id) "Hapus screenshot sebelum" else "Remove before screenshot",
                                    onPick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onRemove = { screenshotPath = null },
                                    emptyHeight = 52.dp,
                                    compactEmptyBar = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    uploadTag = "pick_screenshot_button",
                                    removeTag = null
                                )
                            }
                        }

                        else -> {
                            // STEP 3: OUTCOME (Zero-Scroll target on RUN, smooth expansion when closed)
                            // 1. Full-Width Segmented Trade Status: RUN | TP | SL | BEP | CLOSE
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (id) "Status Trade" else "Trade Status",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = FormMutedText
                                )
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    color = FormTonalFill,
                                    border = BorderStroke(1.dp, FormBorderSubtle)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        statusOptions.forEach { opt ->
                                            val isSelected = status == opt
                                            val statusTint = when (opt) {
                                                TradeStatus.RUN -> colors.gold
                                                TradeStatus.TP -> colors.profit
                                                TradeStatus.SL -> colors.loss
                                                TradeStatus.BEP -> FormCrispWhite
                                                TradeStatus.CLOSE -> FormCrispWhite
                                            }
                                            val statusBg = when (opt) {
                                                TradeStatus.RUN -> colors.goldContainer
                                                TradeStatus.TP -> colors.profitContainer
                                                TradeStatus.SL -> colors.lossContainer
                                                else -> FormCrispWhite
                                            }
                                            val statusFg = when (opt) {
                                                TradeStatus.RUN, TradeStatus.TP, TradeStatus.SL -> statusTint
                                                else -> FormDarkText
                                            }
                                            Surface(
                                                onClick = {
                                                    status = opt
                                                    when (opt) {
                                                        TradeStatus.RUN -> closeTimeMillis = null
                                                        TradeStatus.TP, TradeStatus.SL -> autoFillPnlFromTarget()
                                                        TradeStatus.BEP -> {
                                                            if (entryText.isNotBlank()) exitPriceText = entryText
                                                            val totalCosts = (feeDollarText.replace(",", ".").toDoubleOrNull() ?: 0.0) +
                                                                (fundingDollarText.replace(",", ".").toDoubleOrNull() ?: 0.0)
                                                            val netBep = bookedPartialPnl - totalCosts
                                                            pnlDollarText = String.format(Locale.US, "%.2f", netBep)
                                                            if (netBep == 0.0) {
                                                                pnlRText = "0.00"
                                                                pnlPercentText = "0.00"
                                                            } else {
                                                                syncMetricsFromManualNetPnl(pnlDollarText)
                                                            }
                                                            if (closeTimeMillis == null) {
                                                                closeTimeMillis = System.currentTimeMillis()
                                                            }
                                                        }
                                                        TradeStatus.CLOSE -> {
                                                            if (closeTimeMillis == null) {
                                                                closeTimeMillis = System.currentTimeMillis()
                                                            }
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isSelected) statusBg else Color.Transparent,
                                                border = if (isSelected) BorderStroke(1.dp, statusTint.copy(alpha = 0.55f)) else null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .testTag("status_chip_${opt.name.lowercase()}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 4.dp)
                                                ) {
                                                    Text(
                                                        text = tradeStatusLabel(lang, opt),
                                                        style = MonoTypography.Small.copy(
                                                            fontSize = 13.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = if (isSelected) statusFg else FormMutedText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Sleek Execution Grade Slider
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (id) "Nilai Eksekusi" else "Execution Grade",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = FormMutedText
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = FormFieldBg,
                                        border = BorderStroke(1.dp, FormBorderSubtle)
                                    ) {
                                        Text(
                                            text = "$grade / 10",
                                            style = MonoTypography.Small.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.gold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                StealthSlimGradeSlider(
                                    grade = grade,
                                    onGradeChange = { grade = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("execution_grade_slider")
                                )
                            }

                            // 4. Emotion After (Symmetrical 3x2 Grid + "+ Custom" toggleable input)
                            val hasCustomEmotionAfter = emotionAfter.isNotBlank() &&
                                EmotionAfterPresets.none { it.equals(emotionAfter, ignoreCase = true) }
                            val isCustomEmotionAfterVisible = showCustomEmotionAfter || hasCustomEmotionAfter
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (id) "Emosi Sesudah" else "Emotion After",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = FormMutedText
                                    )
                                    Surface(
                                        onClick = {
                                            if (isCustomEmotionAfterVisible) {
                                                showCustomEmotionAfter = false
                                                if (hasCustomEmotionAfter) {
                                                    emotionAfter = ""
                                                }
                                            } else {
                                                showCustomEmotionAfter = true
                                                if (EmotionAfterPresets.any { it.equals(emotionAfter, ignoreCase = true) }) {
                                                    emotionAfter = ""
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isCustomEmotionAfterVisible) FormCrispWhite else FormTonalFill,
                                        border = if (isCustomEmotionAfterVisible) null else BorderStroke(1.dp, FormBorderSubtle),
                                        modifier = Modifier
                                            .height(28.dp)
                                            .testTag("emotion_after_custom_chip")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = if (id) "+ Kustom" else "+ Custom",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isCustomEmotionAfterVisible) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isCustomEmotionAfterVisible) FormDarkText else FormMutedText,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    EmotionAfterPresets.chunked(3).forEach { rowPresets ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowPresets.forEach { preset ->
                                                val isSelected = emotionAfter.equals(preset, ignoreCase = true) && !showCustomEmotionAfter
                                                Surface(
                                                    onClick = {
                                                        emotionAfter = preset
                                                        showCustomEmotionAfter = false
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isSelected) FormCrispWhite else FormFieldBg,
                                                    border = if (isSelected) null else BorderStroke(1.dp, FormBorderSubtle),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(38.dp)
                                                        .testTag("emotion_after_chip_${preset.lowercase()}")
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = disciplineCategoryLabel(lang, preset),
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontSize = 13.sp,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                            ),
                                                            color = if (isSelected) FormDarkText else FormMutedText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                AnimatedVisibility(
                                    visible = isCustomEmotionAfterVisible,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    StealthFormInputField(
                                        label = "",
                                        value = emotionAfter,
                                        onValueChange = { emotionAfter = it },
                                        placeholder = if (id) "Atau emosi pasca-trade kustom" else "Or custom post-trade emotion",
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { clearInputFocus() }),
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                                        fieldHeight = 42.dp,
                                        modifier = Modifier.fillMaxWidth(),
                                        fieldModifier = Modifier.testTag("emotion_after_custom_input")
                                    )
                                }
                            }

                            // 5. Lesson Learned
                            StealthFormTextArea(
                                label = if (id) "Pelajaran (1 kalimat)" else "Lesson Learned (1 sentence)",
                                value = lessonLearned,
                                onValueChange = { lessonLearned = it },
                                placeholder = if (id) "Apa yang perlu diulang atau diperbaiki..." else "What to repeat or fix next time...",
                                minLines = 2,
                                maxLines = 3
                            )

                            // 6. After Chart Upload Bar (Compact 52.dp horizontal bar when empty)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (id) "Chart Sesudah (Exit / Hasil)" else "After Chart (Exit / Result)",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = FormMutedText
                                )
                                StealthChartUploadTile(
                                    title = if (id) "Unggah Chart Sesudah" else "Upload After Chart",
                                    imagePath = afterScreenshotPath,
                                    contentDesc = if (id) "Screenshot chart sesudah terpilih" else "Selected after chart screenshot",
                                    removeContentDesc = if (id) "Hapus screenshot sesudah" else "Remove after screenshot",
                                    onPick = {
                                        afterPhotoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onRemove = { afterScreenshotPath = null },
                                    tileHeight = 128.dp,
                                    emptyHeight = 52.dp,
                                    compactEmptyBar = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    uploadTag = "pick_after_screenshot_button",
                                    removeTag = "remove_after_screenshot_button"
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // Pinned Bottom Action Bar: Cancel / Back | Next | Save Trade (uniform 46.dp height, 14.dp corners)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    clearInputFocus()
                    if (selectedTab > 0) {
                        selectedTab = (selectedTab - 1).coerceAtLeast(0)
                    } else {
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, FormBorderSubtle),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("trade_form_back_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = FormMutedText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = if (selectedTab > 0) str("back") else str("cancel"),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = FormMutedText,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (selectedTab < tabTitles.lastIndex) {
                Surface(
                    onClick = {
                        clearInputFocus()
                        selectedTab = (selectedTab + 1).coerceAtMost(tabTitles.lastIndex)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = FormPillInactiveBg,
                    border = BorderStroke(1.dp, FormBorderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("trade_form_next_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (id) "Lanjut" else "Next",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = FormCrispWhite,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = FormCrispWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    clearInputFocus()
                    attemptSave()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = FormCrispWhite,
                    contentColor = FormDarkText
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .height(46.dp)
                    .pressScale(0.97f)
                    .testTag("save_trade_button")
            ) {
                Text(
                    text = if (id) "Simpan Trade" else "Save Trade",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = FormDarkText,
                    maxLines = 1,
                    softWrap = false
                )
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
private fun StealthStepTabBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
    errorIndices: Set<Int> = emptySet()
) {
    val colors = LocalTradingColors.current
    Surface(
        modifier = modifier
            .wrapContentWidth()
            .height(32.dp),
        shape = RoundedCornerShape(50),
        color = FormTabContainerBg,
        border = BorderStroke(1.dp, FormDividerSubtle)
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .fillMaxHeight()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val hasError = index in errorIndices
                val bg by animateColorAsState(
                    targetValue = if (isSelected) FormCrispWhite else Color.Transparent,
                    animationSpec = tween(durationMillis = 150),
                    label = "form_tab_bg_$index"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) FormDarkText else FormMutedText,
                    animationSpec = tween(durationMillis = 150),
                    label = "form_tab_fg_$index"
                )
                Surface(
                    onClick = { onSelect(index) },
                    shape = RoundedCornerShape(50),
                    color = bg,
                    modifier = Modifier
                        .wrapContentWidth()
                        .fillMaxHeight()
                        .testTag("${tagPrefix}_$index")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (hasError) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(colors.loss)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StealthTagsPickerSection(
    availableTags: List<String>,
    selectedTags: List<String>,
    onToggleTag: (String) -> Unit
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val haptics = LocalHapticFeedback.current

    val mergedOptions = remember(availableTags, selectedTags) {
        val seen = LinkedHashSet<String>()
        val list = mutableListOf<String>()
        (availableTags + selectedTags).forEach { raw ->
            val cleaned = TradeTagCodec.normalize(raw)
            if (cleaned.isNotEmpty() && seen.add(cleaned.lowercase())) {
                list.add(cleaned)
            }
        }
        list
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = str("custom_tags"),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = FormMutedText
            )
            if (selectedTags.isNotEmpty()) {
                Text(
                    text = if (id) "${selectedTags.size} dipilih" else "${selectedTags.size} selected",
                    style = MonoTypography.Tiny.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.gold,
                    maxLines = 1
                )
            }
        }

        if (mergedOptions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                mergedOptions.forEachIndexed { idx, tag ->
                    val isSelected = selectedTags.any { it.equals(tag, ignoreCase = true) }
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleTag(tag)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) FormCrispWhite else FormFieldBg,
                        border = if (isSelected) null else BorderStroke(1.dp, FormBorderSubtle),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("form_tag_chip_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = FormDarkText,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) FormDarkText else FormMutedText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = if (id) "Belum ada tag — atur di Pengaturan" else "No tags yet — manage in Settings",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = FormPlaceholderText
            )
        }
    }
}

@Composable
private fun StealthChartUploadTile(
    title: String,
    imagePath: String?,
    contentDesc: String,
    removeContentDesc: String,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    tileHeight: androidx.compose.ui.unit.Dp = 86.dp,
    emptyHeight: androidx.compose.ui.unit.Dp = tileHeight,
    compactEmptyBar: Boolean = false,
    uploadTag: String,
    removeTag: String? = null
) {
    val colors = LocalTradingColors.current
    val hasImage = !imagePath.isNullOrBlank() && File(imagePath).exists()

    if (hasImage) {
        Box(
            modifier = modifier
                .height(tileHeight)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onPick)
                .testTag(uploadTag)
        ) {
            AsyncImage(
                model = File(imagePath!!),
                contentDescription = contentDesc,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = FormCrispWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(FormScreenBg.copy(alpha = 0.85f))
                    .let { if (removeTag != null) it.testTag(removeTag) else it }
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = removeContentDesc,
                    tint = colors.loss,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    } else {
        Surface(
            onClick = onPick,
            modifier = modifier
                .height(emptyHeight)
                .testTag(uploadTag),
            shape = RoundedCornerShape(12.dp),
            color = FormTonalFill,
            border = BorderStroke(1.dp, FormBorderSubtle)
        ) {
            if (compactEmptyBar) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = FormCrispWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = FormCrispWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StealthDirectionToggle(
    selected: TradeSide,
    isFuture: Boolean,
    onSelect: (TradeSide) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(12.dp),
        color = FormFieldBg,
        border = BorderStroke(1.dp, FormBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TradeSide.entries.forEach { option ->
                val isEnabled = isFuture || option == TradeSide.LONG
                val isSelected = selected == option
                val accent = if (option == TradeSide.LONG) colors.profit else colors.loss
                val accentBg = if (option == TradeSide.LONG) colors.profitContainer else colors.lossContainer
                val bg by animateColorAsState(
                    targetValue = if (isSelected) accentBg else Color.Transparent,
                    animationSpec = tween(150),
                    label = "form_side_bg_${option.name}"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) accent else FormMutedText,
                    animationSpec = tween(150),
                    label = "form_side_fg_${option.name}"
                )
                Surface(
                    onClick = { if (isEnabled) onSelect(option) },
                    enabled = isEnabled,
                    shape = RoundedCornerShape(9.dp),
                    color = bg,
                    border = if (isSelected) BorderStroke(0.8.dp, accent.copy(alpha = 0.5f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .graphicsLayer { alpha = if (isEnabled) 1f else 0.32f }
                        .testTag("calc_side_${option.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = option.label,
                            style = MonoTypography.Small.copy(
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StealthFormInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    placeholder: String = "",
    isError: Boolean = false,
    leadingIcon: ImageVector? = null,
    fieldHeight: androidx.compose.ui.unit.Dp = 46.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = MonoTypography.Small.copy(
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    )
) {
    val colors = LocalTradingColors.current
    var isFocused by remember { mutableStateOf(false) }
    val resolvedBorder = when {
        isError -> BorderStroke(1.dp, colors.loss)
        isFocused -> BorderStroke(1.dp, FormFocusedBorder)
        else -> null
    }
    val resolvedTextStyle = textStyle.copy(color = FormCrispWhite)

    Column(modifier = modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (isError) colors.loss else FormMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = FormTonalFill,
            border = resolvedBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(fieldHeight)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = FormMutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = resolvedTextStyle,
                    cursorBrush = SolidColor(FormCrispWhite),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = fieldModifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onFocusChanged { isFocused = it.isFocused },
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (value.isEmpty() && placeholder.isNotEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = resolvedTextStyle.copy(color = FormPlaceholderText),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun StealthFormTextArea(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    minLines: Int = 2,
    maxLines: Int = 3,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val resolvedBorder = if (isFocused) {
        BorderStroke(1.dp, FormFocusedBorder)
    } else {
        null
    }
    val textStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        color = FormCrispWhite
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = FormMutedText
            )
            Spacer(Modifier.height(6.dp))
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = FormTonalFill,
            border = resolvedBorder,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = (minLines * 28).dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                minLines = minLines,
                maxLines = maxLines,
                textStyle = textStyle,
                cursorBrush = SolidColor(FormCrispWhite),
                modifier = fieldModifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .onFocusChanged { isFocused = it.isFocused },
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = textStyle.copy(color = FormPlaceholderText)
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

@Composable
private fun StealthFormSelectorField(
    label: String,
    value: String,
    trailingIcon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    triggerModifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium)
) {
    Column(modifier = modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = FormMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
        }
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            color = FormTonalFill,
            border = if (highlighted) BorderStroke(1.dp, FormFocusedBorder) else null,
            modifier = triggerModifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    style = textStyle,
                    color = FormCrispWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = FormMutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StealthSlimGradeSlider(
    grade: Int,
    onGradeChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thumbRadiusPx = with(density) { 7.dp.toPx() }
    val trackHeightPx = with(density) { 3.dp.toPx() }
    val currentGrade = grade.coerceIn(1, 10)
    val latestGrade by rememberUpdatedState(currentGrade)
    val latestOnGradeChange by rememberUpdatedState(onGradeChange)

    fun resolveGrade(x: Float, width: Float): Int {
        val usableWidth = (width - thumbRadiusPx * 2f).coerceAtLeast(1f)
        val fraction = ((x - thumbRadiusPx) / usableWidth).coerceIn(0f, 1f)
        return (1 + (fraction * 9f).roundToInt()).coerceIn(1, 10)
    }

    Box(
        modifier = modifier
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val next = resolveGrade(offset.x, size.width.toFloat())
                    if (next != latestGrade) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnGradeChange(next)
                    }
                }
            }
            .pointerInput(Unit) {
                var lastEmitted = latestGrade
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val next = resolveGrade(offset.x, size.width.toFloat())
                        lastEmitted = next
                        if (next != latestGrade) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnGradeChange(next)
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val next = resolveGrade(change.position.x, size.width.toFloat())
                        if (next != lastEmitted) {
                            lastEmitted = next
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnGradeChange(next)
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val startX = thumbRadiusPx
            val endX = (size.width - thumbRadiusPx).coerceAtLeast(startX)
            val fraction = ((currentGrade - 1) / 9f).coerceIn(0f, 1f)
            val thumbX = startX + (endX - startX) * fraction
            val centerY = size.height / 2f

            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(startX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = trackHeightPx,
                cap = StrokeCap.Round
            )
            if (thumbX > startX) {
                drawLine(
                    color = Color.White,
                    start = Offset(startX, centerY),
                    end = Offset(thumbX, centerY),
                    strokeWidth = trackHeightPx,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = Color.White,
                radius = thumbRadiusPx,
                center = Offset(thumbX, centerY)
            )
        }
    }
}

@Composable
private fun StealthOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) FormCrispWhite else FormFieldBg,
        border = if (selected) null else BorderStroke(1.dp, FormBorderSubtle),
        modifier = modifier.height(36.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) FormDarkText else FormMutedText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FormReadoutCell(
    label: String,
    primary: String,
    secondary: String,
    modifier: Modifier = Modifier,
    primaryColor: Color? = null,
    secondaryColor: Color? = null
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            color = FormMutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = primary,
            style = MonoTypography.Small.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            ),
            color = primaryColor ?: FormCrispWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = secondary,
            style = MonoTypography.Tiny.copy(
                fontSize = 11.5.sp,
                lineHeight = 14.sp
            ),
            color = secondaryColor ?: FormMutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
