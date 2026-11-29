package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MarketType
import com.example.data.MtmUpdateEntity
import com.example.data.PartialExitEntity
import com.example.data.RuleCheckStatus
import com.example.data.TradeEntity
import com.example.data.TradeSide
import com.example.data.TradeStatus
import com.example.domain.RiskCalculator
import com.example.ui.Formatters
import com.example.ui.LocalPrivacyMode
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpandableTradeCard(
    trade: TradeEntity,
    accountName: String,
    mtmUpdates: List<MtmUpdateEntity> = emptyList(),
    precomputedLatestMtm: MtmUpdateEntity? = null,
    partialExits: List<PartialExitEntity> = emptyList(),
    onClick: () -> Unit,
    onMoveSlToBep: () -> Unit,
    onQuickClose: () -> Unit,
    onLogMtm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current

    val marketType = remember(trade.marketType) { MarketType.fromString(trade.marketType) }
    val side = remember(trade.side) { TradeSide.fromString(trade.side) }
    val status = remember(trade.status) { TradeStatus.fromString(trade.status) }
    val ruleCheck = remember(trade.ruleCheck) { RuleCheckStatus.fromString(trade.ruleCheck) }
    val tags = remember(trade.tags) { trade.tagList() }
    val latestMtm = precomputedLatestMtm ?: remember(mtmUpdates) {
        mtmUpdates.maxWithOrNull(compareBy<MtmUpdateEntity> { it.timestampMillis }.thenBy { it.id })
    }

    val pnlColor = when {
        status == TradeStatus.RUN && latestMtm != null -> when {
            latestMtm.unrealizedPnlDollar > 0.0 -> colors.profit
            latestMtm.unrealizedPnlDollar < 0.0 -> colors.loss
            else -> colors.gold
        }
        status == TradeStatus.RUN -> colors.gold
        trade.pnlDollar > 0 -> colors.profit
        trade.pnlDollar < 0 -> colors.loss
        else -> colors.textSecondary
    }

    val calc = remember(trade) {
        RiskCalculator.calculate(
            marketType = marketType,
            accountBalance = trade.accountBalanceAtEntry,
            riskPercent = trade.riskPercent,
            side = side,
            entryPrice = trade.entryPrice,
            stopLossPrice = trade.stopLossPrice,
            takeProfitPrice = trade.takeProfitPrice,
            leverage = trade.leverage
        )
    }

    val openDateText = remember(trade.openTimeMillis) {
        Formatters.formatDateTime(trade.openTimeMillis)
    }
    val displayCurrency = Formatters.displayCurrency
    val isPrivacyMode = LocalPrivacyMode.current
    val primaryMetric = remember(status, latestMtm, trade.pnlDollar, displayCurrency, isPrivacyMode) {
        when {
            status == TradeStatus.RUN && latestMtm != null ->
                Formatters.formatUsd(latestMtm.unrealizedPnlDollar, showSign = true, masked = isPrivacyMode)
            status == TradeStatus.RUN -> "OPEN"
            else -> Formatters.formatUsd(trade.pnlDollar, showSign = true, masked = isPrivacyMode)
        }
    }
    val subMetric = remember(status, latestMtm, marketType, calc.riskRewardRatio, trade.pnlRMultiple, trade.pnlPercent) {
        when {
            status == TradeStatus.RUN && latestMtm != null -> {
                val unit = if (marketType == MarketType.FUTURE) {
                    Formatters.formatR(latestMtm.unrealizedPnlR)
                } else {
                    Formatters.formatPercent(latestMtm.unrealizedPnlPercent, showSign = true)
                }
                "MTM · $unit"
            }
            status == TradeStatus.RUN && calc.riskRewardRatio > 0 -> String.format(Locale.US, "Target 1:%.1fR", calc.riskRewardRatio)
            marketType == MarketType.FUTURE -> Formatters.formatR(trade.pnlRMultiple)
            else -> Formatters.formatPercent(trade.pnlPercent, showSign = true)
        }
    }

    val statusTint = when (status) {
        TradeStatus.RUN -> colors.gold
        TradeStatus.TP -> colors.profit
        TradeStatus.SL -> colors.loss
        TradeStatus.BEP -> colors.textSecondary
        TradeStatus.CLOSE -> when {
            trade.pnlDollar > 0.0 -> colors.profit
            trade.pnlDollar < 0.0 -> colors.loss
            else -> colors.textSecondary
        }
    }

    val isUpward = marketType == MarketType.SPOT || side == TradeSide.LONG
    val directionLabel = when {
        marketType == MarketType.SPOT -> "Spot"
        side == TradeSide.LONG && trade.leverage > 1.0 -> "Long ${trade.leverage.toInt()}x"
        side == TradeSide.LONG -> "Long"
        trade.leverage > 1.0 -> "Short ${trade.leverage.toInt()}x"
        else -> "Short"
    }

    val ruleTint = when (ruleCheck) {
        RuleCheckStatus.FULL -> colors.profit
        RuleCheckStatus.PARTIAL -> colors.warning
        RuleCheckStatus.NOT_CHECKED -> colors.loss
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trade_card_${trade.id}"),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(
            width = 0.8.dp,
            color = if (status == TradeStatus.RUN) colors.gold.copy(alpha = 0.42f) else colors.border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Pair name (titleLarge bold + tiny muted #N) | Large bold PnL (+248.60 USD or OPEN)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = trade.pair.ifBlank { "PAIR" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "#${trade.tradeNumber}",
                        style = MonoTypography.Tiny.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = colors.textMuted.copy(alpha = 0.65f),
                        maxLines = 1
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = primaryMetric,
                        style = MonoTypography.Medium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = pnlColor,
                        maxLines = 1
                    )
                    Text(
                        text = subMetric,
                        style = MonoTypography.Tiny,
                        color = pnlColor.copy(alpha = 0.80f),
                        maxLines = 1
                    )
                }
            }

            // Row 2: Circular directional icon + "Long 5x"/"Spot" + Status | Date & time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (isUpward) colors.profitContainer else colors.lossContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isUpward) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            contentDescription = directionLabel,
                            tint = if (isUpward) colors.profit else colors.loss,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = directionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                    Text(
                        text = status.label,
                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                        color = statusTint,
                        maxLines = 1
                    )
                    AnimatedVisibility(
                        visible = trade.isBreakevenMoved,
                        enter = scaleIn(
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                        ) + fadeIn(),
                        exit = fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.profitContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "SL @ BEP",
                                style = MonoTypography.Tiny.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = colors.profit,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = openDateText,
                    style = MonoTypography.Tiny,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }

            // Row 3: Star + "Grade X/10" + Rule Check status (Checked / Some / Not Checked)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Grade ${trade.grade}/10",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
                Text(
                    text = ruleCheck.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ruleTint,
                    maxLines = 1
                )
                if (accountName.isNotBlank()) {
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                    Text(
                        text = accountName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 4: Dark rounded pill tags (0xFF0E0D15, 12.dp) for Strategy, Trade Tags, and Partial TP badge
            val showPartialBadge = status == TradeStatus.RUN && partialExits.isNotEmpty()
            if (showPartialBadge || trade.strategy.isNotBlank() || tags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showPartialBadge) {
                        val bookedPct = remember(partialExits) {
                            partialExits.sumOf { it.closedPercent }.coerceIn(0.0, 100.0).roundToInt()
                        }
                        val bookedPnl = remember(partialExits) {
                            partialExits.sumOf { it.realizedPnlDollar }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.profitContainer,
                            border = BorderStroke(0.7.dp, colors.profit.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("trade_card_partial_badge_${trade.id}")
                        ) {
                            Text(
                                text = "$bookedPct% Booked · ${Formatters.formatUsd(bookedPnl, showSign = true, masked = isPrivacyMode)}",
                                style = MonoTypography.Tiny.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.profit,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (trade.strategy.isNotBlank()) {
                        BentoDarkTagPill(
                            text = trade.strategy,
                            accent = false
                        )
                    }
                    val visibleTags = tags.take(4)
                    visibleTags.forEach { tag ->
                        BentoDarkTagPill(
                            text = "#$tag",
                            accent = true
                        )
                    }
                    if (tags.size > visibleTags.size) {
                        BentoDarkTagPill(
                            text = "+${tags.size - visibleTags.size}",
                            accent = false
                        )
                    }
                }
            }

            // Row 5 (RUN Trades): Sleek 1-row MTM / BEP / Close pill buttons
            if (status == TradeStatus.RUN) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onLogMtm,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("log_mtm_${trade.id}"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.50f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.gold)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = "Log Mark-to-Market",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (mtmUpdates.isEmpty()) "MTM" else "MTM (${mtmUpdates.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoveSlToBep()
                        },
                        enabled = !trade.isBreakevenMoved && trade.entryPrice > 0.0,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("move_sl_bep_${trade.id}"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        border = BorderStroke(
                            1.dp,
                            if (trade.isBreakevenMoved) colors.profit.copy(alpha = 0.45f) else colors.border
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = colors.profit,
                            disabledContentColor = colors.profit.copy(alpha = 0.65f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Move SL to BEP",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (trade.isBreakevenMoved) "BEP ✓" else "BEP",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickClose()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("quick_close_${trade.id}"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.gold,
                            contentColor = colors.onAccent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Quick Close",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Close",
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
private fun BentoDarkTagPill(
    text: String,
    accent: Boolean
) {
    val colors = LocalTradingColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.pillSurface,
        border = BorderStroke(
            width = 0.7.dp,
            color = if (accent) colors.gold.copy(alpha = 0.28f) else colors.border
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (accent) colors.gold else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
