package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MarketType
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.domain.RiskCalculationResult
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.isIndonesian
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.util.Locale

@Composable
fun RiskCalculatorCard(
    marketType: MarketType,
    balanceText: String,
    onBalanceChange: (String) -> Unit,
    riskPercentText: String,
    onRiskPercentChange: (String) -> Unit,
    side: TradeSide,
    onSideChange: (TradeSide) -> Unit,
    entryText: String,
    onEntryChange: (String) -> Unit,
    slText: String,
    onSlChange: (String) -> Unit,
    tpText: String,
    onTpChange: (String) -> Unit,
    leverageText: String,
    onLeverageChange: (String) -> Unit,
    calcResult: RiskCalculationResult,
    status: TradeStatus,
    onAutoFillPnl: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val isFuture = marketType == MarketType.FUTURE
    val metricAnimSpec = tween<Float>(durationMillis = 250, easing = FastOutSlowInEasing)

    val animatedRiskAmount by animateFloatAsState(
        targetValue = calcResult.riskAmountDollar.toFloat(),
        animationSpec = metricAnimSpec,
        label = "calc_risk_amount"
    )
    val displayRiskAmount = if (animatedRiskAmount == calcResult.riskAmountDollar.toFloat()) {
        calcResult.riskAmountDollar
    } else {
        animatedRiskAmount.toDouble()
    }

    val animatedPositionSize by animateFloatAsState(
        targetValue = calcResult.positionSizeUsdt.toFloat(),
        animationSpec = metricAnimSpec,
        label = "calc_position_size"
    )
    val displayPositionSize = if (animatedPositionSize == calcResult.positionSizeUsdt.toFloat()) {
        calcResult.positionSizeUsdt
    } else {
        animatedPositionSize.toDouble()
    }

    val animatedEstimatedMargin by animateFloatAsState(
        targetValue = calcResult.estimatedMarginDollar.toFloat(),
        animationSpec = metricAnimSpec,
        label = "calc_estimated_margin"
    )
    val displayEstimatedMargin = if (animatedEstimatedMargin == calcResult.estimatedMarginDollar.toFloat()) {
        calcResult.estimatedMarginDollar
    } else {
        animatedEstimatedMargin.toDouble()
    }

    val animatedRiskReward by animateFloatAsState(
        targetValue = calcResult.riskRewardRatio.toFloat(),
        animationSpec = metricAnimSpec,
        label = "calc_rr_ratio"
    )
    val displayRiskReward = if (animatedRiskReward == calcResult.riskRewardRatio.toFloat()) {
        calcResult.riskRewardRatio
    } else {
        animatedRiskReward.toDouble()
    }

    var lastValidationWarning by remember { mutableStateOf("") }
    if (calcResult.validationWarning != null) {
        lastValidationWarning = calcResult.validationWarning
    }

    val entryVal = entryText.toDoubleOrNull() ?: 0.0
    val slVal = slText.toDoubleOrNull() ?: 0.0
    val hasValidEntryAndSl = entryVal > 0.0 && slVal > 0.0

    TradingCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        // Clean Section Header
        Text(
            text = if (id) "Risiko & Ukuran Posisi" else "Risk & Position Sizing",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(10.dp))

        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val decimalDoneOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done
        )
        val doneActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        )

        // Row 1: Account Balance & Risk %
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoInputField(
                label = if (id) "Saldo ($)" else "Balance ($)",
                value = balanceText,
                onValueChange = onBalanceChange,
                placeholder = "10000",
                keyboardOptions = decimalDoneOptions,
                keyboardActions = doneActions,
                modifier = Modifier.weight(1.25f),
                fieldModifier = Modifier.testTag("calc_balance_input")
            )
            BentoInputField(
                label = if (id) "Risiko (%)" else "Risk (%)",
                value = riskPercentText,
                onValueChange = onRiskPercentChange,
                placeholder = "1.0",
                keyboardOptions = decimalDoneOptions,
                keyboardActions = doneActions,
                modifier = Modifier.weight(0.75f),
                fieldModifier = Modifier.testTag("calc_risk_input")
            )
        }

        // Row 2 (Futures only): Side & Leverage
        if (isFuture) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1.25f)) {
                    Text(
                        text = if (id) "Arah" else "Side",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TradeSide.entries.forEach { option ->
                            val selected = side == option
                            val accent = if (option == TradeSide.LONG) colors.profit else colors.loss
                            val accentBg = if (option == TradeSide.LONG) colors.profitContainer else colors.lossContainer
                            val sideInteractionSource = remember { MutableInteractionSource() }
                            Surface(
                                onClick = { onSideChange(option) },
                                interactionSource = sideInteractionSource,
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accentBg else colors.surfaceElevated,
                                border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.7f)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .pressScale(interactionSource = sideInteractionSource)
                                    .testTag("calc_side_${option.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = option.label,
                                        style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) accent else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                BentoInputField(
                    label = "Leverage (x)",
                    value = leverageText,
                    onValueChange = onLeverageChange,
                    placeholder = "5",
                    keyboardOptions = decimalDoneOptions,
                    keyboardActions = doneActions,
                    modifier = Modifier.weight(0.75f),
                    fieldModifier = Modifier.testTag("calc_leverage_input")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Row 3: Entry / SL / TP
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BentoInputField(
                label = "Entry",
                value = entryText,
                onValueChange = onEntryChange,
                placeholder = "0.00",
                keyboardOptions = decimalDoneOptions,
                keyboardActions = doneActions,
                modifier = Modifier.weight(1f),
                fieldModifier = Modifier.testTag("calc_entry_input")
            )
            BentoInputField(
                label = "SL",
                value = slText,
                onValueChange = onSlChange,
                placeholder = "0.00",
                keyboardOptions = decimalDoneOptions,
                keyboardActions = doneActions,
                modifier = Modifier.weight(1f),
                fieldModifier = Modifier.testTag("calc_sl_input")
            )
            BentoInputField(
                label = "TP",
                value = tpText,
                onValueChange = onTpChange,
                placeholder = "0.00",
                keyboardOptions = decimalDoneOptions,
                keyboardActions = doneActions,
                modifier = Modifier.weight(1f),
                fieldModifier = Modifier.testTag("calc_tp_input")
            )
        }

        // Validation warning if prices inverted
        AnimatedVisibility(
            visible = calcResult.validationWarning != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.lossContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = colors.loss,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = lastValidationWarning,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.loss,
                        maxLines = 3
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Compact 3-Column Bento Summary Strip
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactSummaryMetric(
                        label = if (id) "Risiko ($)" else "Risk ($)",
                        value = Formatters.formatUsd(displayRiskAmount),
                        subValue = "SL ${Formatters.formatPercent(calcResult.slDistancePercent)}",
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    val posSubValue = if (isFuture) {
                        "Margin ${Formatters.formatCompactUsd(displayEstimatedMargin)}"
                    } else {
                        "${Formatters.formatQty(calcResult.positionQtyCoins)} qty"
                    }
                    CompactSummaryMetric(
                        label = if (id) "Ukuran Pos." else "Pos. Size",
                        value = if (displayPositionSize > 0.0) Formatters.formatCompactUsd(displayPositionSize) else "—",
                        subValue = posSubValue,
                        valueColor = if (displayPositionSize > 0.0) colors.textPrimary else colors.textMuted,
                        modifier = Modifier.weight(1f)
                    )

                    val rrValue = if (calcResult.riskRewardRatio > 0.0) {
                        String.format(Locale.US, "1:%.2f", displayRiskReward)
                    } else {
                        "—"
                    }
                    val rrColor = when {
                        calcResult.riskRewardRatio >= 3.0 -> colors.profit
                        calcResult.riskRewardRatio >= 2.0 -> colors.textPrimary
                        calcResult.riskRewardRatio > 0.0 -> colors.loss
                        else -> colors.textMuted
                    }
                    val rrSubValue = when {
                        calcResult.riskRewardRatio >= 3.0 -> if (id) "Optimal" else "Optimal"
                        calcResult.riskRewardRatio > 0.0 -> "< 1:3"
                        else -> if (isFuture) "${leverageText.trim().ifBlank { "1" }}x lev" else "Spot 1x"
                    }
                    CompactSummaryMetric(
                        label = if (id) "Est. R:R" else "Est. R:R",
                        value = rrValue,
                        subValue = rrSubValue,
                        valueColor = rrColor,
                        subValueColor = if (calcResult.riskRewardRatio >= 3.0) colors.profit.copy(alpha = 0.8f) else colors.textMuted,
                        alignment = Alignment.End,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Expandable Projected TP / SL line (only visible once Entry > 0 && SL > 0)
                AnimatedVisibility(
                    visible = hasValidEntryAndSl,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(thickness = 0.6.dp, color = colors.border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "TP",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.textMuted
                                )
                                Text(
                                    text = Formatters.formatUsd(calcResult.projectedTpProfitDollar, showSign = true),
                                    style = MonoTypography.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = colors.profit,
                                    maxLines = 1
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "SL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.textMuted
                                )
                                Text(
                                    text = Formatters.formatUsd(calcResult.projectedSlLossDollar),
                                    style = MonoTypography.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = colors.loss,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart One-Tap Auto-Fill PnL Button when Status is TP or SL
        if (status == TradeStatus.TP || status == TradeStatus.SL) {
            Spacer(Modifier.height(12.dp))
            val autoFillInteractionSource = remember { MutableInteractionSource() }
            FilledTonalButton(
                onClick = onAutoFillPnl,
                interactionSource = autoFillInteractionSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .pressScale(interactionSource = autoFillInteractionSource)
                    .testTag("auto_fill_pnl_button"),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (status == TradeStatus.TP) colors.profitContainer else colors.lossContainer,
                    contentColor = if (status == TradeStatus.TP) colors.profit else colors.loss
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoFixHigh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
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
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun CompactSummaryMetric(
    label: String,
    value: String,
    subValue: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    subValueColor: Color? = null,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    val colors = LocalTradingColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = alignment
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoTypography.Small.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = subValue,
            style = MonoTypography.Tiny.copy(fontSize = 10.sp),
            color = subValueColor ?: colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
