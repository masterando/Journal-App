package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalPrivacyMode
import com.example.ui.isIndonesian
import com.example.ui.ruleCheckLabel
import com.example.ui.str
import com.example.ui.theme.MonoTypography
import com.example.ui.tr
import com.example.ui.trFmt
import com.example.ui.tradeStatusLabel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val CardObsidianFill = Color(0xFF111115)
private val CardClosedBorder = Color.White.copy(alpha = 0.08f)
private val CardDividerColor = Color.White.copy(alpha = 0.06f)
private val CardPairText = Color(0xFFF4F4F5)
private val CardOffWhiteValue = Color(0xFFE4E4E7)
private val CardSecondaryMuted = Color(0xFFA1A1AA)
private val CardLabelMuted = Color(0xFF71717A)
private val CardDotSeparator = Color(0xFF52525B)
private val CardTagPillBg = Color(0xFF1B1B20)
private val CardActionDarkBg = Color(0xFF18181D)
private val CardActionDarkBorder = Color.White.copy(alpha = 0.12f)
private val CardClosePillBg = Color(0xFFF4F4F5)
private val CardClosePillText = Color(0xFF09090B)

private val CardEmeraldBg = Color(0xFF102820)
private val CardEmeraldText = Color(0xFF10B981)
private val CardCrimsonBg = Color(0xFF2D151B)
private val CardRoseText = Color(0xFFF43F5E)
private val CardAmberBg = Color(0xFF2B2212)
private val CardAmberText = Color(0xFFF59E0B)
private val CardNeutralPillBg = Color(0xFF1C1C22)

private val cardFooterDateFmt = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("MMM d, HH:mm", Locale.US)
}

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
    onPartialExit: () -> Unit = {},
    isSyncingMtm: Boolean = false,
    isCompact: Boolean = false,
    cardIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    val marketType = remember(trade.id, trade.marketType) { MarketType.fromString(trade.marketType) }
    val side = remember(trade.id, trade.side) { TradeSide.fromString(trade.side) }
    val status = remember(trade.id, trade.status) { TradeStatus.fromString(trade.status) }
    val ruleCheck = remember(trade.id, trade.ruleCheck) { RuleCheckStatus.fromString(trade.ruleCheck) }
    val tags = remember(trade.id, trade.tags) { trade.tagList() }
    val visibleTags = remember(tags) { tags.take(4) }
    val latestMtm = precomputedLatestMtm ?: remember(trade.id, mtmUpdates) {
        mtmUpdates.maxWithOrNull(compareBy<MtmUpdateEntity> { it.timestampMillis }.thenBy { it.id })
    }

    val calc = remember(
        trade.id,
        status,
        marketType,
        trade.accountBalanceAtEntry,
        trade.riskPercent,
        side,
        trade.entryPrice,
        trade.stopLossPrice,
        trade.takeProfitPrice,
        trade.leverage,
        trade.isBreakevenMoved
    ) {
        if (status == TradeStatus.RUN) {
            RiskCalculator.calculate(
                marketType = marketType,
                accountBalance = trade.accountBalanceAtEntry,
                riskPercent = trade.riskPercent,
                side = side,
                entryPrice = trade.entryPrice,
                stopLossPrice = trade.stopLossPrice,
                takeProfitPrice = trade.takeProfitPrice,
                leverage = trade.leverage,
                isBreakevenMoved = trade.isBreakevenMoved
            )
        } else {
            null
        }
    }

    val pnlColor = when {
        status == TradeStatus.RUN && latestMtm != null -> when {
            latestMtm.unrealizedPnlDollar > 0.0 -> CardEmeraldText
            latestMtm.unrealizedPnlDollar < 0.0 -> CardRoseText
            else -> CardAmberText
        }
        status == TradeStatus.RUN -> CardAmberText
        trade.pnlDollar > 0.0 -> CardEmeraldText
        trade.pnlDollar < 0.0 -> CardRoseText
        else -> CardSecondaryMuted
    }

    val displayCurrency = Formatters.displayCurrency
    val idrRate = Formatters.idrRate
    val isPrivacyMode = LocalPrivacyMode.current
    val lang = LocalAppLanguage.current

    val primaryMetric = remember(
        trade.id,
        trade.pnlDollar,
        trade.status,
        latestMtm,
        displayCurrency,
        idrRate,
        isPrivacyMode,
        lang
    ) {
        when {
            status == TradeStatus.RUN && latestMtm != null ->
                Formatters.formatUsd(latestMtm.unrealizedPnlDollar, showSign = true, masked = isPrivacyMode)
            status == TradeStatus.RUN -> tr(lang, "open")
            else -> Formatters.formatUsd(trade.pnlDollar, showSign = true, masked = isPrivacyMode)
        }
    }

    val secondaryMetric = remember(
        trade.id,
        trade.status,
        trade.pnlRMultiple,
        trade.pnlPercent,
        marketType,
        latestMtm,
        calc
    ) {
        when {
            status == TradeStatus.RUN && latestMtm != null -> {
                if (marketType == MarketType.FUTURE) {
                    Formatters.formatR(latestMtm.unrealizedPnlR)
                } else {
                    Formatters.formatPercent(latestMtm.unrealizedPnlPercent, showSign = true)
                }
            }
            status == TradeStatus.RUN && (calc?.riskRewardRatio ?: 0.0) > 0.0 ->
                String.format(Locale.US, "1:%.2fR", calc!!.riskRewardRatio)
            marketType == MarketType.FUTURE -> Formatters.formatR(trade.pnlRMultiple)
            else -> Formatters.formatPercent(trade.pnlPercent, showSign = true)
        }
    }

    val isUpward = marketType == MarketType.SPOT || side == TradeSide.LONG
    val directionPillLabel = remember(trade.id, marketType, side, trade.leverage) {
        when {
            marketType == MarketType.SPOT -> "SPOT"
            side == TradeSide.LONG && trade.leverage > 1.0 -> "LONG ${trade.leverage.toInt()}x"
            side == TradeSide.LONG -> "LONG"
            trade.leverage > 1.0 -> "SHORT ${trade.leverage.toInt()}x"
            else -> "SHORT"
        }
    }
    val directionPillBg = if (isUpward) CardEmeraldBg else CardCrimsonBg
    val directionPillText = if (isUpward) CardEmeraldText else CardRoseText

    val statusText = remember(status, lang) { tradeStatusLabel(lang, status) }
    val (statusPillBg, statusPillText) = when (status) {
        TradeStatus.RUN -> CardAmberBg to CardAmberText
        TradeStatus.TP -> CardEmeraldBg to CardEmeraldText
        TradeStatus.SL -> CardCrimsonBg to CardRoseText
        TradeStatus.BEP -> CardEmeraldBg to CardEmeraldText
        TradeStatus.CLOSE -> when {
            trade.pnlDollar > 0.0 -> CardEmeraldBg to CardEmeraldText
            trade.pnlDollar < 0.0 -> CardCrimsonBg to CardRoseText
            else -> CardNeutralPillBg to CardSecondaryMuted
        }
    }

    val ruleCheckText = remember(ruleCheck, lang) { ruleCheckLabel(lang, ruleCheck) }
    val ruleTint = when (ruleCheck) {
        RuleCheckStatus.FULL -> CardEmeraldText
        RuleCheckStatus.PARTIAL -> CardAmberText
        RuleCheckStatus.NOT_CHECKED -> CardRoseText
    }

    val footerDateText = remember(trade.id, trade.openTimeMillis) {
        cardFooterDateFmt.get()!!.format(Date(trade.openTimeMillis))
    }

    val borderColor = if (status == TradeStatus.RUN) {
        val pulseTransition = rememberInfiniteTransition(label = "run_card_border_pulse")
        val pulseProgress by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "run_border_alpha"
        )
        lerp(
            Color.White.copy(alpha = 0.14f),
            CardAmberText.copy(alpha = 0.42f),
            pulseProgress
        )
    } else {
        CardClosedBorder
    }

    val staggerDelay = if (cardIndex < 8) cardIndex * 16 else 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trade_card_${trade.id}"),
        shape = RoundedCornerShape(18.dp),
        color = CardObsidianFill,
        border = BorderStroke(width = 1.dp, color = borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1 — Pair & PnL Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = trade.pair.ifBlank { "PAIR" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CardPairText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(directionPillBg)
                                .padding(horizontal = 7.dp, vertical = 2.5.dp)
                        ) {
                            Text(
                                text = directionPillLabel,
                                style = MonoTypography.Tiny.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = directionPillText,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(statusPillBg)
                                .padding(horizontal = 7.dp, vertical = 2.5.dp)
                        ) {
                            Text(
                                text = statusText,
                                style = MonoTypography.Tiny.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = statusPillText,
                                maxLines = 1
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = primaryMetric,
                        style = MonoTypography.Medium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = pnlColor,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = secondaryMetric,
                        style = MonoTypography.Small.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = CardSecondaryMuted,
                        maxLines = 1
                    )
                }
            }

            // Row 2 — Collapsible Metadata Block (Hidden cleanly in Compact Mode)
            AnimatedVisibility(
                visible = !isCompact,
                enter = fadeIn(tween(150, delayMillis = staggerDelay)) + expandVertically(tween(180, delayMillis = staggerDelay)),
                exit = fadeOut(tween(100)) + shrinkVertically(tween(150))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Price Line: Entry · Mark/Exit · TP
                    val entryText = if (trade.entryPrice > 0.0) Formatters.formatPrice(trade.entryPrice) else "—"
                    val midLabel = if (status == TradeStatus.RUN) "Mark" else "Exit"
                    val midValue = if (status == TradeStatus.RUN) {
                        if ((latestMtm?.markPrice ?: 0.0) > 0.0) Formatters.formatPrice(latestMtm!!.markPrice) else "—"
                    } else {
                        if (trade.exitPrice > 0.0) Formatters.formatPrice(trade.exitPrice) else "—"
                    }
                    val tpText = if (trade.takeProfitPrice > 0.0) Formatters.formatPrice(trade.takeProfitPrice) else "—"

                    val priceLine = remember(entryText, midLabel, midValue, tpText) {
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = CardLabelMuted, fontWeight = FontWeight.Normal)) {
                                append("Entry ")
                            }
                            withStyle(SpanStyle(color = CardOffWhiteValue, fontWeight = FontWeight.Medium)) {
                                append(entryText)
                            }
                            withStyle(SpanStyle(color = CardDotSeparator)) {
                                append("  ·  ")
                            }
                            withStyle(SpanStyle(color = CardLabelMuted, fontWeight = FontWeight.Normal)) {
                                append("$midLabel ")
                            }
                            withStyle(SpanStyle(color = CardOffWhiteValue, fontWeight = FontWeight.Medium)) {
                                append(midValue)
                            }
                            withStyle(SpanStyle(color = CardDotSeparator)) {
                                append("  ·  ")
                            }
                            withStyle(SpanStyle(color = CardLabelMuted, fontWeight = FontWeight.Normal)) {
                                append("TP ")
                            }
                            withStyle(SpanStyle(color = CardOffWhiteValue, fontWeight = FontWeight.Medium)) {
                                append(tpText)
                            }
                        }
                    }

                    Text(
                        text = priceLine,
                        style = MonoTypography.Small.copy(
                            fontSize = 12.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Strategy · Rule · Tags Line
                    val showPartialBadge = status == TradeStatus.RUN && partialExits.isNotEmpty()
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (trade.strategy.isNotBlank()) {
                            Text(
                                text = trade.strategy.trim(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CardSecondaryMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = CardDotSeparator,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }

                        Text(
                            text = ruleCheckText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = ruleTint,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )

                        if (showPartialBadge || visibleTags.isNotEmpty()) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = CardDotSeparator,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }

                        if (showPartialBadge) {
                            val bookedPct = remember(partialExits) {
                                partialExits.sumOf { it.closedPercent }.coerceIn(0.0, 100.0).roundToInt()
                            }
                            val bookedPnl = remember(partialExits) {
                                partialExits.sumOf { it.realizedPnlDollar }
                            }
                            val bookedLabel = remember(bookedPct, bookedPnl, displayCurrency, idrRate, isPrivacyMode, lang) {
                                trFmt(
                                    lang,
                                    "booked_fmt",
                                    bookedPct,
                                    Formatters.formatUsd(bookedPnl, showSign = true, masked = isPrivacyMode)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .testTag("trade_card_partial_badge_${trade.id}")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CardEmeraldBg)
                                    .padding(horizontal = 7.dp, vertical = 2.5.dp)
                            ) {
                                Text(
                                    text = bookedLabel,
                                    style = MonoTypography.Tiny.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = CardEmeraldText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        visibleTags.forEach { tag ->
                            ObsidianTagPill(
                                text = if (tag.startsWith("#")) tag else "#$tag",
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        if (tags.size > visibleTags.size) {
                            ObsidianTagPill(
                                text = "+${tags.size - visibleTags.size}",
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                }
            }

            // Row 3 — Clean Bottom Footer with Hairline Divider & Right-Aligned Action Pills
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(thickness = 1.dp, color = CardDividerColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = footerDateText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = CardLabelMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 6.dp)
                    )

                    if (status == TradeStatus.RUN) {
                        val remainingPct = remember(partialExits) {
                            RiskCalculator.remainingPositionPercent(partialExits)
                        }
                        val partialEnabled = remainingPct > 0.1
                        val partialBg = if (partialEnabled) CardEmeraldBg else CardEmeraldBg.copy(alpha = 0.55f)
                        val partialBorder = CardEmeraldText.copy(alpha = if (partialEnabled) 0.35f else 0.18f)
                        val partialTextColor = if (partialEnabled) CardEmeraldText else CardEmeraldText.copy(alpha = 0.45f)

                        val canMoveBep = !trade.isBreakevenMoved && trade.entryPrice > 0.0
                        val bepBg = if (trade.isBreakevenMoved) CardEmeraldBg else CardActionDarkBg
                        val bepBorder = if (trade.isBreakevenMoved) {
                            CardEmeraldText.copy(alpha = 0.45f)
                        } else {
                            CardActionDarkBorder
                        }
                        val bepTextColor = if (trade.isBreakevenMoved) {
                            CardEmeraldText
                        } else if (canMoveBep) {
                            CardPairText
                        } else {
                            CardLabelMuted
                        }

                        val pillShape = RoundedCornerShape(7.dp)
                        val pillTextStyle = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. MTM — instant 1-tap Binance live sync with loading spinner
                            Surface(
                                shape = pillShape,
                                color = CardActionDarkBg,
                                border = BorderStroke(1.dp, CardActionDarkBorder),
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .wrapContentHeight()
                                    .clip(pillShape)
                                    .clickable(
                                        enabled = !isSyncingMtm,
                                        role = Role.Button
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onLogMtm()
                                    }
                                    .testTag("log_mtm_${trade.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSyncingMtm) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(10.dp),
                                            strokeWidth = 1.5.dp,
                                            color = CardPairText
                                        )
                                    }
                                    Text(
                                        text = str("mtm"),
                                        style = pillTextStyle,
                                        color = if (isSyncingMtm) CardPairText.copy(alpha = 0.78f) else CardPairText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // 2. Partial — opens Partial Take Profit action
                            Surface(
                                shape = pillShape,
                                color = partialBg,
                                border = BorderStroke(1.dp, partialBorder),
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .wrapContentHeight()
                                    .clip(pillShape)
                                    .clickable(
                                        enabled = partialEnabled,
                                        role = Role.Button
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPartialExit()
                                    }
                                    .testTag("partial_tp_${trade.id}")
                            ) {
                                Text(
                                    text = if (isIndonesian(lang)) "Parsial" else "Partial",
                                    style = pillTextStyle,
                                    color = partialTextColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            // 3. BEP
                            Surface(
                                shape = pillShape,
                                color = bepBg,
                                border = BorderStroke(1.dp, bepBorder),
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .wrapContentHeight()
                                    .clip(pillShape)
                                    .clickable(
                                        enabled = canMoveBep,
                                        role = Role.Button
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveSlToBep()
                                    }
                                    .testTag("move_sl_bep_${trade.id}")
                            ) {
                                Text(
                                    text = if (trade.isBreakevenMoved) str("bep_done") else str("bep"),
                                    style = pillTextStyle,
                                    color = bepTextColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            // 4. Close
                            Surface(
                                shape = pillShape,
                                color = CardClosePillBg,
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .wrapContentHeight()
                                    .clip(pillShape)
                                    .clickable(role = Role.Button) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickClose()
                                    }
                                    .testTag("quick_close_${trade.id}")
                            ) {
                                Text(
                                    text = str("close"),
                                    style = pillTextStyle,
                                    color = CardClosePillText,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ObsidianTagPill(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(CardTagPillBg)
            .padding(horizontal = 7.dp, vertical = 2.5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            color = CardSecondaryMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
