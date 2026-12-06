package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
import com.example.ui.str
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.util.Locale

private val DEFAULT_SCALP_PAIRS = listOf("BTC", "XMR", "HYPE", "ETH", "1000PEPE")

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
    val headerSubtitle = remember(formattedMainAccountName) {
        "Future · $formattedMainAccountName"
    }

    var selectedSide by remember { mutableStateOf(TradeSide.LONG) }
    var pairText by remember { mutableStateOf("") }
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
    var showCheckDoneOverlay by remember(effectiveChecklist) { mutableStateOf(false) }

    LaunchedEffect(allScalpRulesChecked) {
        if (allScalpRulesChecked) {
            showCheckDoneOverlay = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            showCheckDoneOverlay = false
        }
    }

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
        val cleaned = pairText.trim().uppercase()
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
        val cleanedPair = pairText.trim().uppercase()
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

    BackHandler(onBack = onDismiss)
    ClearFocusOnKeyboardDismiss()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .clearFocusOnTapOutside()
            .testTag("scalp_trade_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header: ⚡ ScalpTrade · Future · Main Account + Close (✕)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.goldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ScalpTrade",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        dismissKeyboard()
                        onDismiss()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .testTag("quick_trade_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = str("close"),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.7f))

            // Main Scrollable Form Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Asset Pair + Compact LONG | SHORT + Quick Chips + Pre-Scalp Check Bento Card
                TradingCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        BentoInputField(
                            label = if (id) "Pair Aset *" else "Asset Pair *",
                            value = pairText,
                            onValueChange = { raw ->
                                pairText = raw.uppercase()
                                if (showPairError && raw.isNotBlank()) showPairError = false
                            },
                            placeholder = "BTC",
                            isError = showPairError,
                            errorText = null,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { dismissKeyboard() }
                            ),
                            modifier = Modifier.weight(1.05f),
                            fieldModifier = Modifier.testTag("quick_trade_pair_input")
                        )

                        ScalpSideToggleGroup(
                            selected = selectedSide,
                            onSelect = { side ->
                                if (selectedSide != side) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedSide = side
                                }
                            },
                            modifier = Modifier.weight(0.95f)
                        )
                    }

                    if (showPairError) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (id) "Masukkan pair aset" else "Enter an asset pair",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = colors.loss,
                            maxLines = 1
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Quick Pair Chips (BTC, XMR, HYPE, ETH, 1000PEPE)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DEFAULT_SCALP_PAIRS.forEachIndexed { idx, pair ->
                            val selected = pairText.equals(pair, ignoreCase = true)
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    pairText = pair
                                    showPairError = false
                                    dismissKeyboard()
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) colors.gold else colors.surfaceElevated,
                                border = if (selected) null else BorderStroke(0.6.dp, colors.border.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 32.dp)
                                    .testTag("quick_trade_recent_pair_$idx")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pair,
                                        style = MonoTypography.Tiny.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) colors.onAccent else colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.65f))
                    Spacer(Modifier.height(12.dp))

                    // Compact Pre-Scalp Check Block
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (id) "Cek Pra-Scalp" else "Pre-Scalp Check",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (allScalpRulesChecked) colors.profitContainer else colors.surfaceElevated,
                            modifier = Modifier.clickable(enabled = allScalpRulesChecked && !showCheckDoneOverlay) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showCheckDoneOverlay = true
                            }
                        ) {
                            Text(
                                text = if (allScalpRulesChecked) {
                                    "$totalScalpRules/$totalScalpRules · ${if (id) "Siap" else "Ready"}"
                                } else {
                                    "$checkedScalpCount/$totalScalpRules"
                                },
                                style = MonoTypography.Tiny.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (allScalpRulesChecked) colors.profit else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    val overlayVisible = allScalpRulesChecked && showCheckDoneOverlay
                    val rulesAlpha by animateFloatAsState(
                        targetValue = if (overlayVisible) 0.42f else 1f,
                        animationSpec = tween(160),
                        label = "pre_scalp_rules_alpha"
                    )

                    val maxRuleLen = remember(effectiveChecklist) {
                        effectiveChecklist.maxOfOrNull { it.length } ?: 0
                    }
                    val columnCount = remember(effectiveChecklist, maxRuleLen) {
                        when {
                            maxRuleLen > 18 -> 1
                            effectiveChecklist.size <= 3 && maxRuleLen <= 12 -> effectiveChecklist.size.coerceAtLeast(1)
                            effectiveChecklist.size == 4 -> 2
                            maxRuleLen > 12 -> 2
                            else -> 3
                        }
                    }
                    val indexedRows = remember(effectiveChecklist, columnCount) {
                        effectiveChecklist.withIndex().toList().chunked(columnCount)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pre_scalp_check_container")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = rulesAlpha },
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            indexedRows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    rowItems.forEach { indexedRule ->
                                        val ruleIdx = indexedRule.index
                                        val isChecked = ruleIdx in checkedRuleIndices
                                        ScalpCheckRulePill(
                                            label = indexedRule.value,
                                            checked = isChecked,
                                            enabled = !overlayVisible,
                                            onToggle = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                checkedRuleIndices = if (isChecked) {
                                                    checkedRuleIndices - ruleIdx
                                                } else {
                                                    checkedRuleIndices + ruleIdx
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("scalp_rule_item_$ruleIdx")
                                        )
                                    }
                                    if (rowItems.size < columnCount && columnCount > 1) {
                                        repeat(columnCount - rowItems.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = overlayVisible,
                            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)),
                            exit = fadeOut(tween(160)),
                            modifier = Modifier.matchParentSize()
                        ) {
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showCheckDoneOverlay = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.72f),
                                border = BorderStroke(0.8.dp, colors.profit.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("scalp_check_done_overlay")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(colors.profit.copy(alpha = 0.14f)),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = if (id) "Selesai" else "Done",
                                        tint = colors.profit,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (id) "Selesai" else "Done",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        ),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Entry, Stop Loss & Take Profit Inputs Card
                TradingCard(contentPadding = PaddingValues(14.dp)) {
                    BentoInputField(
                        label = if (id) "Harga Entry *" else "Entry Price *",
                        value = entryPriceText,
                        onValueChange = { raw ->
                            entryPriceText = raw
                            if (showEntryError && (raw.trim().replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0) {
                                showEntryError = false
                            }
                        },
                        placeholder = "0.00",
                        isError = showEntryError,
                        errorText = if (id) "Masukkan harga entry yang valid" else "Enter a valid entry price",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { dismissKeyboard() }
                        ),
                        fieldModifier = Modifier.testTag("quick_trade_entry_input")
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        BentoInputField(
                            label = "Stop Loss *",
                            value = stopLossText,
                            onValueChange = { raw ->
                                stopLossText = raw
                                if (showSlError && (raw.trim().replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0) {
                                    showSlError = false
                                }
                            },
                            placeholder = "0.00",
                            isError = showSlError,
                            errorText = if (id) "Masukkan harga SL" else "Enter SL price",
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

                        BentoInputField(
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
                                    .padding(top = 10.dp)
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
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.loss
                                )
                            }
                        }
                    }
                }

                // 4. Live 3-Column Auto Risk Sizing Bento Strip
                val displayCurrency = Formatters.displayCurrency
                val idrRate = Formatters.idrRate
                val riskPctLabel = remember(scalpRiskPercent) {
                    AnalyticsEngine.formatLimitNumber(scalpRiskPercent)
                }
                val levIntLabel = remember(scalpLeverage) {
                    "${scalpLeverage.toInt()}x"
                }
                val accountBalanceHeaderText = remember(
                    formattedMainAccountName,
                    mainAccountBalance,
                    isPrivacyMode,
                    displayCurrency,
                    idrRate
                ) {
                    "$formattedMainAccountName · ${Formatters.formatUsd(mainAccountBalance, masked = isPrivacyMode)}"
                }
                val marginSubLabel = remember(
                    calcResult.estimatedMarginDollar,
                    mainAccountBalance,
                    riskPctLabel,
                    levIntLabel,
                    isPrivacyMode,
                    id,
                    displayCurrency,
                    idrRate
                ) {
                    if (calcResult.estimatedMarginDollar > 0.0) {
                        "$riskPctLabel% · $levIntLabel · Margin ${Formatters.formatCompactUsd(calcResult.estimatedMarginDollar, masked = isPrivacyMode)}"
                    } else {
                        "$riskPctLabel% · $levIntLabel · ${if (id) "Saldo" else "Bal"} ${Formatters.formatCompactUsd(mainAccountBalance, masked = isPrivacyMode)}"
                    }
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
                        if (id) "Tambah TP untuk R:R" else "Add TP for R:R"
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

                TradingCard(
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("scalp_live_calc_strip")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (id) "KALKULASI RISIKO LANGSUNG" else "LIVE RISK SIZING",
                            style = MonoTypography.Tiny.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = colors.textMuted
                        )
                        Text(
                            text = accountBalanceHeaderText,
                            style = MonoTypography.Tiny.copy(fontSize = 10.5.sp),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ScalpCalcMetricCell(
                            label = if (id) "Ukuran Posisi" else "Position Size",
                            primary = positionSizePrimary,
                            secondary = positionSizeSecondary,
                            modifier = Modifier.weight(1f)
                        )

                        ScalpCalcMetricCell(
                            label = "Est. R:R",
                            primary = rrPrimary,
                            secondary = rrSecondary,
                            primaryColor = if (calcResult.riskRewardRatio >= 1.5 && calcResult.validationWarning == null) {
                                colors.profit
                            } else {
                                colors.textPrimary
                            },
                            secondaryColor = if (calcResult.projectedTpProfitDollar > 0.0 && calcResult.validationWarning == null) {
                                colors.profit
                            } else {
                                colors.textMuted
                            },
                            modifier = Modifier.weight(1f)
                        )

                        ScalpCalcMetricCell(
                            label = if (id) "Risiko ($)" else "Risk ($)",
                            primary = riskDollarPrimary,
                            secondary = marginSubLabel,
                            primaryColor = colors.loss,
                            secondaryColor = colors.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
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
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.warning,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 5. Sticky Bottom Action Bar (never clipped above navigationBarsPadding)
            HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        dismissKeyboard()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(0.85f)
                        .height(44.dp)
                        .testTag("quick_trade_cancel_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    border = BorderStroke(1.dp, colors.border.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = str("cancel"),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = { submitScalpTrade() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.gold,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(44.dp)
                        .pressScale(0.97f)
                        .testTag("quick_trade_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (id) "Catat Scalp" else "Log Scalp",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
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
        color = colors.surfaceElevated,
        border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.65f))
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
                    label = "scalp_side_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) activeFg else colors.textSecondary,
                    animationSpec = tween(160),
                    label = "scalp_side_fg"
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
                                fontSize = 12.sp,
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
private fun ScalpCheckRulePill(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val bg by animateColorAsState(
        targetValue = if (checked) colors.profitContainer else colors.surfaceElevated,
        animationSpec = tween(160),
        label = "scalp_rule_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.profit.copy(alpha = 0.45f) else colors.border.copy(alpha = 0.7f),
        animationSpec = tween(160),
        label = "scalp_rule_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (checked) colors.profit else colors.textPrimary,
        animationSpec = tween(160),
        label = "scalp_rule_text"
    )

    Surface(
        onClick = onToggle,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(0.8.dp, borderColor),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (checked) colors.profit else Color.Transparent)
                    .then(
                        if (!checked) {
                            Modifier.background(colors.border.copy(alpha = 0.35f), CircleShape)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF09090B),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
    val colors = LocalTradingColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = primary,
                style = MonoTypography.Small.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = primaryColor ?: colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = secondary,
                style = MonoTypography.Tiny.copy(
                    fontSize = 9.5.sp,
                    lineHeight = 13.sp
                ),
                color = secondaryColor ?: colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
