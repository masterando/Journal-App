package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccountEntity
import com.example.data.MarketType
import com.example.data.PreferencesManager
import com.example.data.RuleCheckStatus
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.data.TradeTagCodec
import com.example.domain.AnalyticsEngine
import com.example.domain.RiskCalculator
import com.example.domain.RiskGuardrailsState
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalPrivacyMode
import com.example.ui.formatAccountDisplayName
import com.example.ui.isIndonesian
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.util.Locale

private val FALLBACK_RECOMMENDED_PAIRS = listOf("BTCUSDT.P", "ETHUSDT.P", "SOLUSDT.P")

private val StealthModalBg = Color(0xFF0B0B0E)
private val StealthUnifiedCardBg = Color(0xFF121217)
private val StealthRiskSummaryBg = Color(0xFF0D0D11)
private val StealthInnerDarkBg = Color(0xFF09090B)
private val StealthPillInactiveBg = Color(0xFF16161B)
private val StealthBorderSubtle = Color.White.copy(alpha = 0.08f)
private val StealthDividerColor = Color.White.copy(alpha = 0.06f)
private val StealthCrispWhite = Color(0xFFF4F4F5)
private val StealthDarkText = Color(0xFF09090B)
private val StealthMutedLabel = Color(0xFFA1A1AA)

internal fun normalizeFuturePairUsdtP(raw: String): String {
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
    return "$withUsdt.P"
}

internal fun topRecommendedFuturePairs(trades: List<TradeEntity>): List<String> {
    val counts = LinkedHashMap<String, Int>()
    val latestTime = HashMap<String, Long>()
    trades.asSequence()
        .filter { it.marketType == MarketType.FUTURE.name }
        .forEach { trade ->
            val norm = normalizeFuturePairUsdtP(trade.pair)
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
    for (fallback in FALLBACK_RECOMMENDED_PAIRS) {
        if (result.size >= 3) break
        if (fallback !in result) result.add(fallback)
    }
    return result.take(3)
}

internal fun resolveScalpRuleCheckStatus(
    checkedCount: Int,
    totalCount: Int
): RuleCheckStatus {
    return when {
        totalCount > 0 && checkedCount >= totalCount -> RuleCheckStatus.FULL
        checkedCount > 0 -> RuleCheckStatus.PARTIAL
        else -> RuleCheckStatus.NOT_CHECKED
    }
}

internal fun resolveScalpRuleCheckStatus(
    maCrossChecked: Boolean,
    sidewaysChecked: Boolean,
    breakChecked: Boolean
): RuleCheckStatus {
    val checkedCount = (if (maCrossChecked) 1 else 0) +
        (if (sidewaysChecked) 1 else 0) +
        (if (breakChecked) 1 else 0)
    return resolveScalpRuleCheckStatus(checkedCount = checkedCount, totalCount = 3)
}

@Composable
fun QuickTradeEntryDialog(
    accounts: List<AccountEntity>,
    mainAccountBalance: Double,
    scalpRiskPercent: Double,
    scalpLeverage: Double,
    scalpChecklistItems: List<String> = PreferencesManager.DEFAULT_SCALP_CHECKLIST_ITEMS,
    guardrails: RiskGuardrailsState,
    trades: List<TradeEntity> = emptyList(),
    onSave: (TradeEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isPrivacyMode = LocalPrivacyMode.current

    val mainAccount = remember(accounts) {
        accounts.firstOrNull { it.name.equals("Main Account", ignoreCase = true) }
            ?: accounts.firstOrNull()
    }
    val mainAccountId = mainAccount?.id ?: 1L
    val mainAccountName = mainAccount?.name ?: "Main Account"
    val formattedMainAccountName = remember(mainAccountName, lang) {
        formatAccountDisplayName(lang, mainAccountName)
    }

    val recommendedPairs = remember(trades) {
        topRecommendedFuturePairs(trades)
    }

    var selectedSide by remember { mutableStateOf(TradeSide.LONG) }
    var pairText by remember { mutableStateOf(recommendedPairs.firstOrNull() ?: "BTCUSDT.P") }
    var entryPriceText by remember { mutableStateOf("") }
    var stopLossText by remember { mutableStateOf("") }
    var takeProfitText by remember { mutableStateOf("") }

    var showPairError by remember { mutableStateOf(false) }
    var showEntryError by remember { mutableStateOf(false) }
    var showSlError by remember { mutableStateOf(false) }

    // Dynamic Pre-Scalp Check state
    val effectiveChecklist = remember(scalpChecklistItems) {
        val cleaned = scalpChecklistItems.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) PreferencesManager.DEFAULT_SCALP_CHECKLIST_ITEMS else cleaned
    }
    var checkedRuleIndices by remember(effectiveChecklist) { mutableStateOf(emptySet<Int>()) }
    val totalScalpRules = effectiveChecklist.size
    val checkedScalpCount = checkedRuleIndices.size
    val allScalpRulesChecked = totalScalpRules > 0 && checkedScalpCount == totalScalpRules

    val entryVal = remember(entryPriceText) {
        entryPriceText.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
    }
    val slVal = remember(stopLossText) {
        stopLossText.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
    }
    val tpVal = remember(takeProfitText) {
        takeProfitText.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
    }

    val calcResult = remember(
        mainAccountBalance,
        scalpRiskPercent,
        selectedSide,
        entryVal,
        slVal,
        tpVal,
        scalpLeverage
    ) {
        RiskCalculator.calculate(
            marketType = MarketType.FUTURE,
            accountBalance = mainAccountBalance,
            riskPercent = scalpRiskPercent,
            side = selectedSide,
            entryPrice = entryVal,
            stopLossPrice = slVal,
            takeProfitPrice = tpVal,
            leverage = scalpLeverage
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

    fun dismissKeyboard() {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun submitScalpTrade() {
        val cleanedPair = pairText.trim().uppercase(Locale.US)
        val parsedEntry = entryPriceText.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
        val parsedSl = stopLossText.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
        val parsedTp = takeProfitText.trim().replace(",", ".").toDoubleOrNull() ?: 0.0

        showPairError = cleanedPair.isEmpty()
        showEntryError = parsedEntry <= 0.0
        showSlError = parsedSl <= 0.0
        if (showPairError || showEntryError || showSlError) return
        if (calcResult.validationWarning != null) return

        dismissKeyboard()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)

        val ruleCheckStatus = resolveScalpRuleCheckStatus(
            checkedCount = checkedScalpCount,
            totalCount = totalScalpRules
        )

        val newTrade = TradeEntity(
            id = 0L,
            tradeNumber = 0,
            marketType = MarketType.FUTURE.name,
            accountId = mainAccountId,
            openTimeMillis = System.currentTimeMillis(),
            closeTimeMillis = null,
            pair = cleanedPair,
            side = selectedSide.name,
            strategy = "Scalp",
            accountBalanceAtEntry = mainAccountBalance,
            riskPercent = scalpRiskPercent,
            entryPrice = parsedEntry,
            stopLossPrice = parsedSl,
            takeProfitPrice = parsedTp,
            leverage = scalpLeverage,
            emotionBefore = "Calm",
            ruleCheck = ruleCheckStatus.name,
            status = TradeStatus.RUN.name,
            grade = 7,
            tags = TradeTagCodec.encode(listOf("Scalp"))
        )
        onSave(newTrade)
    }

    BackHandler {
        dismissKeyboard()
        onDismiss()
    }
    ClearFocusOnKeyboardDismiss()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    dismissKeyboard()
                    onDismiss()
                }
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .testTag("scalp_trade_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissKeyboard() }
                ),
            shape = RoundedCornerShape(24.dp),
            color = StealthModalBg,
            border = BorderStroke(1.dp, StealthBorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Centered Top Modal Title: Bold Glowing White ⚡ Scalp Trade
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            Color.Transparent
                                        ),
                                        radius = size.maxDimension * 0.65f
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "Scalp Trade",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(
                                color = Color.White.copy(alpha = 0.45f),
                                blurRadius = 14f
                            )
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                }

                // Compute Live Calc Readout Strings
                val displayCurrency = Formatters.displayCurrency
                val idrRate = Formatters.idrRate
                val riskPctLabel = remember(scalpRiskPercent) {
                    AnalyticsEngine.formatLimitNumber(scalpRiskPercent)
                }
                val levIntLabel = remember(scalpLeverage) {
                    "${scalpLeverage.toInt()}x"
                }
                val positionSizePrimary = remember(
                    calcResult.positionSizeUsdt,
                    calcResult.validationWarning,
                    isPrivacyMode,
                    displayCurrency,
                    idrRate
                ) {
                    if (calcResult.positionSizeUsdt > 0.0 && calcResult.validationWarning == null) {
                        Formatters.formatUsd(calcResult.positionSizeUsdt, masked = isPrivacyMode)
                    } else {
                        "—"
                    }
                }
                val positionSizeSecondary = remember(
                    calcResult.positionQtyCoins,
                    calcResult.validationWarning,
                    pairBaseLabel,
                    id
                ) {
                    if (calcResult.positionQtyCoins > 0.0 && calcResult.validationWarning == null) {
                        "${Formatters.formatQty(calcResult.positionQtyCoins)} $pairBaseLabel"
                    } else {
                        if (id) "Atur Entry & SL" else "Set Entry & SL"
                    }
                }
                val rrPrimary = remember(
                    calcResult.riskRewardRatio,
                    calcResult.validationWarning
                ) {
                    if (calcResult.riskRewardRatio > 0.0 && calcResult.validationWarning == null) {
                        String.format(Locale.US, "1:%.2fR", calcResult.riskRewardRatio)
                    } else {
                        "—"
                    }
                }
                val rrSecondary = remember(
                    calcResult.projectedTpProfitDollar,
                    calcResult.validationWarning,
                    isPrivacyMode,
                    id,
                    displayCurrency,
                    idrRate
                ) {
                    if (calcResult.projectedTpProfitDollar > 0.0 && calcResult.validationWarning == null) {
                        Formatters.formatUsd(calcResult.projectedTpProfitDollar, showSign = true, masked = isPrivacyMode)
                    } else {
                        if (id) "Tambah TP" else "Optional TP"
                    }
                }
                val riskDollarPrimary = remember(
                    calcResult.riskAmountDollar,
                    isPrivacyMode,
                    displayCurrency,
                    idrRate
                ) {
                    Formatters.formatUsd(calcResult.riskAmountDollar, masked = isPrivacyMode)
                }
                val riskSubLabel = remember(
                    formattedMainAccountName,
                    riskPctLabel,
                    levIntLabel
                ) {
                    "$formattedMainAccountName · $riskPctLabel% · $levIntLabel"
                }

                // Single Unified Container Card (#121217) wrapping all 3 sections
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StealthUnifiedCardBg,
                    border = BorderStroke(1.dp, StealthDividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // SECTION 1: Asset Pair * + Side Toggle + 3 Dynamic Recommended ...USDT.P Pills
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                StealthInputField(
                                    label = if (id) "Pair Aset" else "Asset Pair",
                                    value = pairText,
                                    onValueChange = { raw ->
                                        pairText = raw.uppercase(Locale.US)
                                        if (showPairError && raw.isNotBlank()) showPairError = false
                                    },
                                    placeholder = "BTCUSDT.P",
                                    isError = showPairError,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { dismissKeyboard() }
                                    ),
                                    modifier = Modifier.weight(1.08f),
                                    fieldModifier = Modifier.testTag("quick_trade_pair_input")
                                )

                                Column(modifier = Modifier.weight(0.92f)) {
                                    Text(
                                        text = if (id) "Sisi" else "Side",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = StealthMutedLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    ScalpSideToggleGroup(
                                        selected = selectedSide,
                                        onSelect = { side ->
                                            if (selectedSide != side) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedSide = side
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (showPairError) {
                                Text(
                                    text = if (id) "Masukkan pair aset" else "Enter an asset pair",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                    color = colors.loss,
                                    maxLines = 1
                                )
                            }

                            // 3 Equal-Width Recommended ...USDT.P Pair Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                recommendedPairs.forEachIndexed { idx, pair ->
                                    val selected = pairText.trim().equals(pair, ignoreCase = true)
                                    Surface(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            pairText = pair
                                            showPairError = false
                                            dismissKeyboard()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) StealthCrispWhite else StealthPillInactiveBg,
                                        border = if (selected) null else BorderStroke(0.8.dp, StealthBorderSubtle),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 36.dp)
                                            .testTag("quick_trade_recent_pair_$idx")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = pair,
                                                style = MonoTypography.Tiny.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) StealthDarkText else StealthMutedLabel,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = StealthDividerColor
                        )

                        // SECTION 2: Pre-Scalp Check (Header + Vertical Checklist Rows separated by 1.dp dividers)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            val ruleLabel = when {
                                allScalpRulesChecked -> "RULE: Checked"
                                checkedScalpCount > 0 -> "RULE: Partial"
                                else -> "RULE: Not Checked"
                            }
                            val ruleColor = when {
                                allScalpRulesChecked -> colors.profit
                                checkedScalpCount > 0 -> colors.warning
                                else -> StealthMutedLabel
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (id) "Cek Pra-Scalp" else "Pre-Scalp Check",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = StealthCrispWhite
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = if (allScalpRulesChecked) colors.profitContainer else Color(0xFF18181D)
                                    ) {
                                        Text(
                                            text = "$checkedScalpCount/$totalScalpRules",
                                            style = MonoTypography.Tiny.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (allScalpRulesChecked) colors.profit else StealthMutedLabel,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = ruleLabel,
                                    style = MonoTypography.Tiny.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = ruleColor,
                                    maxLines = 1
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pre_scalp_check_container")
                            ) {
                                effectiveChecklist.forEachIndexed { ruleIdx, ruleText ->
                                    val isChecked = ruleIdx in checkedRuleIndices
                                    ScalpChecklistRow(
                                        label = ruleText,
                                        checked = isChecked,
                                        onToggle = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            checkedRuleIndices = if (isChecked) {
                                                checkedRuleIndices - ruleIdx
                                            } else {
                                                checkedRuleIndices + ruleIdx
                                            }
                                        },
                                        modifier = Modifier.testTag("scalp_rule_item_$ruleIdx")
                                    )
                                    if (ruleIdx < effectiveChecklist.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = StealthDividerColor
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = StealthDividerColor
                        )

                        // SECTION 3: 3-Column Price Inputs + Unified Risk Summary Box (#0D0D11)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                StealthInputField(
                                    label = if (id) "Entry" else "Entry Price",
                                    value = entryPriceText,
                                    onValueChange = { raw ->
                                        entryPriceText = raw
                                        if (showEntryError && (raw.trim().replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0) {
                                            showEntryError = false
                                        }
                                    },
                                    placeholder = "0.00",
                                    isError = showEntryError,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { dismissKeyboard() }
                                    ),
                                    modifier = Modifier.weight(1f),
                                    fieldModifier = Modifier.testTag("quick_trade_entry_input")
                                )

                                StealthInputField(
                                    label = "Stop Loss",
                                    value = stopLossText,
                                    onValueChange = { raw ->
                                        stopLossText = raw
                                        if (showSlError && (raw.trim().replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0) {
                                            showSlError = false
                                        }
                                    },
                                    placeholder = "0.00",
                                    isError = showSlError,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { dismissKeyboard() }
                                    ),
                                    modifier = Modifier.weight(1f),
                                    fieldModifier = Modifier.testTag("scalp_sl_input")
                                )

                                StealthInputField(
                                    label = "Take Profit",
                                    value = takeProfitText,
                                    onValueChange = { raw -> takeProfitText = raw },
                                    placeholder = if (id) "Opsional" else "Optional",
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { dismissKeyboard() }
                                    ),
                                    modifier = Modifier.weight(1f),
                                    fieldModifier = Modifier.testTag("scalp_tp_input")
                                )
                            }

                            // Inline Price Validation Warning
                            AnimatedVisibility(
                                visible = calcResult.validationWarning != null,
                                enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                                exit = shrinkVertically(tween(150)) + fadeOut(tween(130))
                            ) {
                                calcResult.validationWarning?.let { warning ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.lossContainer)
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                            .testTag("scalp_validation_warning"),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WarningAmber,
                                            contentDescription = if (id) "Peringatan validasi" else "Validation warning",
                                            tint = colors.loss,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = warning,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.loss
                                        )
                                    }
                                }
                            }

                            // Unified 3-Column Risk Summary Bar (#0D0D11) with 1.dp Vertical Hairline Dividers
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StealthRiskSummaryBg,
                                border = BorderStroke(1.dp, StealthDividerColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scalp_live_calc_strip")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ScalpCalcMetricCell(
                                        label = if (id) "Ukuran Posisi" else "Position Size",
                                        primary = positionSizePrimary,
                                        secondary = positionSizeSecondary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 9.dp, vertical = 10.dp)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(StealthDividerColor)
                                    )

                                    ScalpCalcMetricCell(
                                        label = "Est. R:R",
                                        primary = rrPrimary,
                                        secondary = rrSecondary,
                                        primaryColor = if (calcResult.riskRewardRatio >= 1.5 && calcResult.validationWarning == null) {
                                            colors.profit
                                        } else {
                                            StealthCrispWhite
                                        },
                                        secondaryColor = if (calcResult.projectedTpProfitDollar > 0.0 && calcResult.validationWarning == null) {
                                            colors.profit
                                        } else {
                                            StealthMutedLabel
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 9.dp, vertical = 10.dp)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(StealthDividerColor)
                                    )

                                    ScalpCalcMetricCell(
                                        label = if (id) "Risiko $" else "Risk $",
                                        primary = riskDollarPrimary,
                                        secondary = riskSubLabel,
                                        primaryColor = colors.loss,
                                        secondaryColor = StealthMutedLabel,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 9.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Risk Guardrails Banner (if triggered)
                AnimatedVisibility(
                    visible = guardrails.alerts.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val firstAlert = guardrails.alerts.firstOrNull()
                    if (firstAlert != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.warning.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = firstAlert,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.warning,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Full-width crisp white CTA button at the bottom inside the modal
                Button(
                    onClick = { submitScalpTrade() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StealthCrispWhite,
                        contentColor = StealthDarkText
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressScale(0.98f)
                        .testTag("quick_trade_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = StealthDarkText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (id) "Catat Scalp Trade" else "Log Scalp Trade",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = StealthDarkText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun StealthInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    placeholder: String = "",
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = LocalTradingColors.current
    var isFocused by remember { mutableStateOf(false) }
    val resolvedBorder = when {
        isError -> BorderStroke(1.dp, colors.loss)
        isFocused -> BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
        else -> BorderStroke(1.dp, StealthDividerColor)
    }
    val textStyle = MonoTypography.Small.copy(
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Medium,
        color = StealthCrispWhite
    )

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = if (isError) colors.loss else StealthMutedLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = StealthInnerDarkBg,
            border = resolvedBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = textStyle,
                cursorBrush = SolidColor(StealthCrispWhite),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = fieldModifier
                    .fillMaxSize()
                    .onFocusChanged { isFocused = it.isFocused },
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = textStyle.copy(color = Color(0xFF52525B)),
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

@Composable
private fun ScalpSideToggleGroup(
    selected: TradeSide,
    onSelect: (TradeSide) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(12.dp),
        color = StealthInnerDarkBg,
        border = BorderStroke(1.dp, StealthDividerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TradeSide.entries.forEach { side ->
                val isSelected = side == selected
                val activeBg = if (side == TradeSide.LONG) colors.profitContainer else colors.lossContainer
                val activeFg = if (side == TradeSide.LONG) colors.profit else colors.loss
                val bg by animateColorAsState(
                    targetValue = if (isSelected) activeBg else Color.Transparent,
                    animationSpec = tween(160),
                    label = "scalp_side_bg_${side.name}"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) activeFg else StealthMutedLabel,
                    animationSpec = tween(160),
                    label = "scalp_side_fg_${side.name}"
                )
                Surface(
                    onClick = { onSelect(side) },
                    shape = RoundedCornerShape(9.dp),
                    color = bg,
                    border = if (isSelected) BorderStroke(0.8.dp, activeFg.copy(alpha = 0.45f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .testTag("quick_trade_side_${side.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = side.label,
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
private fun ScalpChecklistRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val textColor by animateColorAsState(
        targetValue = if (checked) StealthCrispWhite else Color(0xFFD4D4D8),
        animationSpec = tween(140),
        label = "scalp_check_row_text"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp)
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(19.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (checked) colors.profit else StealthInnerDarkBg)
                .border(
                    width = 1.dp,
                    color = if (checked) colors.profit else Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(5.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = StealthDarkText,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = textColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ScalpCalcMetricCell(
    label: String,
    primary: String,
    secondary: String,
    modifier: Modifier = Modifier,
    primaryColor: Color? = null,
    secondaryColor: Color? = null
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = StealthMutedLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = primary,
            style = MonoTypography.Small.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = primaryColor ?: StealthCrispWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = secondary,
            style = MonoTypography.Tiny.copy(
                fontSize = 11.sp,
                lineHeight = 14.5.sp
            ),
            color = secondaryColor ?: StealthMutedLabel,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
