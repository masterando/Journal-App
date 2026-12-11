package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MtmUpdateEntity
import com.example.data.RuleCheckStatus
import com.example.data.TradeEntity
import com.example.data.TradeStatus
import com.example.domain.CategoryPerformanceStat
import com.example.domain.DayPnlCell
import com.example.domain.EquityPoint
import com.example.domain.MonthlyGainLossPoint
import com.example.domain.PairStat
import com.example.domain.SessionPerformanceStat
import com.example.domain.StrategyStat
import com.example.domain.TagPerformanceStat
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.LocalPrivacyMode
import com.example.ui.calendarWeekHeaders
import com.example.ui.disciplineCategoryLabel
import com.example.ui.sessionDisplayLabel
import com.example.ui.str
import com.example.ui.strFmt
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import com.example.ui.tr
import com.example.ui.trFmt
import com.example.ui.weekdayShortLabel
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private enum class BalanceChartMode { EQUITY, DRAWDOWN }

@Immutable
private data class DrawdownPoint(
    val label: String,
    val balance: Double,
    val runningPeak: Double,
    val ddDollar: Double,
    val ddPercent: Double
)

// 1. ACCOUNT BALANCE LINE / AREA CHART (+ UNDERWATER DRAWDOWN MODE)
@Composable
fun AccountBalanceChartCard(
    points: List<EquityPoint>,
    modifier: Modifier = Modifier,
    onOpenAiCoach: (() -> Unit)? = null,
    isAiLoading: Boolean = false
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val haptics = LocalHapticFeedback.current
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    var chartMode by remember { mutableStateOf(BalanceChartMode.EQUITY) }
    val isDrawdown = chartMode == BalanceChartMode.DRAWDOWN

    val drawdownPoints = remember(points) {
        var runningPeak = Double.NEGATIVE_INFINITY
        points.map { point ->
            if (point.balance > runningPeak) {
                runningPeak = point.balance
            }
            val rawDdDollar = point.balance - runningPeak
            val ddDollar = if (abs(rawDdDollar) < 1e-9) 0.0 else rawDdDollar
            val rawDdPercent = if (runningPeak > 0.0) {
                ((point.balance - runningPeak) / runningPeak) * 100.0
            } else {
                0.0
            }
            val ddPercent = if (abs(rawDdPercent) < 1e-9) 0.0 else rawDdPercent
            DrawdownPoint(
                label = point.label,
                balance = point.balance,
                runningPeak = runningPeak,
                ddDollar = ddDollar,
                ddPercent = ddPercent
            )
        }
    }
    val maxDrawdownPoint = remember(drawdownPoints) {
        drawdownPoints.minByOrNull { it.ddPercent }
    }

    TradingCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isDrawdown) str("drawdown_curve") else str("account_balance_curve"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2
                )
                if (isDrawdown) {
                    Text(
                        text = str("tap_inspect_drawdown"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 2
                    )
                }
            }
            if (!isDrawdown) {
                val activePoint = selectedIdx?.let { points.getOrNull(it) } ?: points.lastOrNull()
                if (activePoint != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = Formatters.formatUsd(activePoint.balance, masked = isPrivacyMode),
                            style = MonoTypography.Medium.copy(fontWeight = FontWeight.Bold),
                            color = colors.gold,
                            maxLines = 1
                        )
                        Text(
                            text = if (activePoint.deltaDollar != 0.0) {
                                "${activePoint.label} (${Formatters.formatUsd(activePoint.deltaDollar, true, masked = isPrivacyMode)})"
                            } else activePoint.label,
                            style = MonoTypography.Tiny,
                            color = if (activePoint.deltaDollar >= 0) colors.profit else colors.loss,
                            textAlign = TextAlign.End,
                            maxLines = 2
                        )
                    }
                }
            } else {
                val inspectedDd = selectedIdx?.let { drawdownPoints.getOrNull(it) }
                val activeDd = inspectedDd ?: maxDrawdownPoint ?: drawdownPoints.lastOrNull()
                if (activeDd != null) {
                    val ddPrefix = inspectedDd?.label ?: str("max_short")
                    val ddUsdStr = Formatters.formatUsd(activeDd.ddDollar, masked = isPrivacyMode)
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = Formatters.formatPercent(activeDd.ddPercent),
                            style = MonoTypography.Medium.copy(fontWeight = FontWeight.Bold),
                            color = if (activeDd.ddPercent < 0.0) colors.loss else colors.profit,
                            maxLines = 1
                        )
                        Text(
                            text = "$ddPrefix ($ddUsdStr)",
                            style = MonoTypography.Tiny,
                            color = if (activeDd.ddDollar < 0.0) colors.loss else colors.textSecondary,
                            textAlign = TextAlign.End,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BalanceChartModeToggle(
                selectedMode = chartMode,
                onSelect = { newMode ->
                    if (newMode != chartMode) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        chartMode = newMode
                    }
                }
            )
            if (isDrawdown && drawdownPoints.isNotEmpty()) {
                val latestDd = drawdownPoints.last()
                Text(
                    text = strFmt("now_pct_fmt", Formatters.formatPercent(latestDd.ddPercent)),
                    style = MonoTypography.Tiny,
                    color = if (latestDd.ddPercent < 0.0) colors.loss.copy(alpha = 0.85f) else colors.textMuted,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (points.size < 2) {
            Box(modifier = Modifier.fillMaxWidth()) {
                EmptyChartPlaceholder(
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    message = if (isDrawdown) {
                        str("empty_drawdown_curve")
                    } else {
                        str("empty_equity_curve")
                    }
                )
                if (onOpenAiCoach != null) {
                    FloatingChartAiButton(
                        onClick = onOpenAiCoach,
                        isLoading = isAiLoading,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.dp, bottom = 6.dp)
                    )
                }
            }
        } else {
            val normalizedYs = remember(points) {
                val minBal = points.minOf { it.balance }
                val maxBal = points.maxOf { it.balance }
                val range = (maxBal - minBal).takeIf { it > 0.0 } ?: (maxBal * 0.1).coerceAtLeast(100.0)
                val padMin = minBal - range * 0.15
                val padMax = maxBal + range * 0.15
                val span = (padMax - padMin).coerceAtLeast(1.0)
                FloatArray(points.size) { idx ->
                    ((points[idx].balance - padMin) / span).toFloat().coerceIn(0f, 1f)
                }
            }
            val drawdownDepths = remember(drawdownPoints) {
                val maxDepth = drawdownPoints.maxOfOrNull { abs(it.ddPercent) } ?: 0.0
                val paddedMaxDepth = if (maxDepth > 0.0) maxDepth * 1.15 else 5.0
                FloatArray(drawdownPoints.size) { idx ->
                    (abs(drawdownPoints[idx].ddPercent) / paddedMaxDepth).toFloat().coerceIn(0f, 1f)
                }
            }
            val isPositiveOverall = remember(points) {
                points.last().balance >= points.first().balance
            }
            val activeLineColor = if (isDrawdown) {
                colors.loss
            } else if (isPositiveOverall) {
                colors.profit
            } else {
                colors.loss
            }
            val gridColor = colors.border.copy(alpha = 0.35f)
            val zeroBaselineColor = colors.textMuted.copy(alpha = 0.55f)
            val selectedGuideColor = colors.gold.copy(alpha = 0.6f)
            val goldColor = colors.gold
            val animProgress = remember(points, chartMode) { Animatable(0f) }
            LaunchedEffect(points, chartMode) {
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                )
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val leftPadPx = 8.dp.toPx()
                                val rightPadPx = 8.dp.toPx()
                                val usableW = (size.width - leftPadPx - rightPadPx).coerceAtLeast(1f)
                                val stepX = usableW / (points.size - 1).coerceAtLeast(1)
                                val idx = ((offset.x - leftPadPx) / stepX).roundToInt().coerceIn(0, points.lastIndex)
                                selectedIdx = idx
                            }
                        }
                        .pointerInput(points) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val leftPadPx = 8.dp.toPx()
                                val rightPadPx = 8.dp.toPx()
                                val usableW = (size.width - leftPadPx - rightPadPx).coerceAtLeast(1f)
                                val stepX = usableW / (points.size - 1).coerceAtLeast(1)
                                val idx = ((change.position.x - leftPadPx) / stepX).roundToInt().coerceIn(0, points.lastIndex)
                                selectedIdx = idx
                            }
                        }
                        .drawWithCache {
                            val leftPad = 8.dp.toPx()
                            val rightPad = 8.dp.toPx()
                            val topPad = if (isDrawdown) 18.dp.toPx() else 12.dp.toPx()
                            val bottomPad = 12.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                            val count = if (isDrawdown) drawdownDepths.size else normalizedYs.size
                            val denom = (count - 1).coerceAtLeast(1)
                            val bottomY = topPad + chartH

                            val coords = Array(count) { idx ->
                                val x = leftPad + (idx.toFloat() / denom) * chartW
                                val y = if (isDrawdown) {
                                    topPad + drawdownDepths[idx] * chartH
                                } else {
                                    bottomY - normalizedYs[idx] * chartH
                                }
                                Offset(x, y)
                            }

                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    val prev = coords[i - 1]
                                    val cur = coords[i]
                                    val midX = (prev.x + cur.x) / 2f
                                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                                }
                            }

                            val fillPath = Path().apply {
                                val anchorY = if (isDrawdown) topPad else bottomY
                                moveTo(coords.first().x, anchorY)
                                lineTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    val prev = coords[i - 1]
                                    val cur = coords[i]
                                    val midX = (prev.x + cur.x) / 2f
                                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                                }
                                lineTo(coords.last().x, anchorY)
                                close()
                            }

                            val fillBrush = if (isDrawdown) {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        activeLineColor.copy(alpha = 0.06f),
                                        activeLineColor.copy(alpha = 0.34f)
                                    ),
                                    startY = topPad,
                                    endY = bottomY
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        activeLineColor.copy(alpha = 0.30f),
                                        Color.Transparent
                                    ),
                                    startY = topPad,
                                    endY = bottomY
                                )
                            }

                            val lineStroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                            val gridStrokePx = 1.dp.toPx()
                            val baselineStrokePx = 1.1.dp.toPx()
                            val baselineDash = PathEffect.dashPathEffect(
                                floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                                0f
                            )
                            val guideStrokePx = 1.2.dp.toPx()
                            val selectedRadiusPx = 5.5.dp.toPx()
                            val endX = size.width - rightPad

                            onDrawBehind {
                                if (isDrawdown) {
                                    drawLine(
                                        color = zeroBaselineColor,
                                        start = Offset(leftPad, topPad),
                                        end = Offset(endX, topPad),
                                        strokeWidth = baselineStrokePx,
                                        pathEffect = baselineDash
                                    )
                                    for (g in 1..3) {
                                        val y = topPad + (chartH / 3f) * g
                                        drawLine(
                                            color = gridColor,
                                            start = Offset(leftPad, y),
                                            end = Offset(endX, y),
                                            strokeWidth = gridStrokePx
                                        )
                                    }
                                } else {
                                    for (g in 0..3) {
                                        val y = topPad + (chartH / 3f) * g
                                        drawLine(
                                            color = gridColor,
                                            start = Offset(leftPad, y),
                                            end = Offset(endX, y),
                                            strokeWidth = gridStrokePx
                                        )
                                    }
                                }

                                clipRect(right = size.width * animProgress.value) {
                                    drawPath(path = fillPath, brush = fillBrush)
                                    drawPath(path = linePath, color = activeLineColor, style = lineStroke)

                                    val activeSelection = selectedIdx
                                    if (activeSelection != null && activeSelection in coords.indices) {
                                        val pt = coords[activeSelection]
                                        drawLine(
                                            color = selectedGuideColor,
                                            start = Offset(pt.x, topPad),
                                            end = Offset(pt.x, bottomY),
                                            strokeWidth = guideStrokePx
                                        )
                                        drawCircle(
                                            color = goldColor,
                                            radius = selectedRadiusPx,
                                            center = pt
                                        )
                                    }
                                }
                            }
                        }
                )

                if (isDrawdown) {
                    Text(
                        text = "0%",
                        style = MonoTypography.Tiny.copy(fontSize = 9.sp),
                        color = colors.textMuted.copy(alpha = 0.8f),
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 8.dp, top = 1.dp)
                    )
                }

                if (onOpenAiCoach != null) {
                    FloatingChartAiButton(
                        onClick = onOpenAiCoach,
                        isLoading = isAiLoading,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.dp, bottom = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(points.first().label, style = MonoTypography.Tiny, color = colors.textMuted, maxLines = 1)
                if (points.size > 2) {
                    Text(points[points.size / 2].label, style = MonoTypography.Tiny, color = colors.textMuted, maxLines = 1)
                }
                Text(points.last().label, style = MonoTypography.Tiny, color = colors.textMuted, maxLines = 1)
            }
        }
    }
}

@Composable
private fun BalanceChartModeToggle(
    selectedMode: BalanceChartMode,
    onSelect: (BalanceChartMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        modifier = modifier.testTag("balance_chart_mode_toggle"),
        shape = RoundedCornerShape(10.dp),
        color = colors.pillSurface,
        border = BorderStroke(0.8.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(2.5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BalanceChartModeSegment(
                label = str("equity"),
                selected = selectedMode == BalanceChartMode.EQUITY,
                activeBg = colors.gold,
                activeContent = colors.onAccent,
                onClick = { onSelect(BalanceChartMode.EQUITY) },
                modifier = Modifier.testTag("balance_chart_mode_equity")
            )
            BalanceChartModeSegment(
                label = str("drawdown"),
                selected = selectedMode == BalanceChartMode.DRAWDOWN,
                activeBg = colors.loss,
                activeContent = Color.White,
                onClick = { onSelect(BalanceChartMode.DRAWDOWN) },
                modifier = Modifier.testTag("balance_chart_mode_drawdown")
            )
        }
    }
}

@Composable
private fun BalanceChartModeSegment(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeContent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 12.dp
) {
    val colors = LocalTradingColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        label = "balance_mode_bg_$label"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) activeContent else colors.textSecondary,
        label = "balance_mode_fg_$label"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        modifier = modifier.defaultMinSize(minHeight = 30.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FloatingChartAiButton(
    onClick: () -> Unit,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val pulseScale = if (isLoading) {
        val transition = rememberInfiniteTransition(label = "chart_ai_btn_pulse")
        transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "chart_ai_btn_scale"
        ).value
    } else {
        1f
    }

    val shape = RoundedCornerShape(8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(28.dp)
            .pressScale(pressedScale = 0.92f)
            .clip(shape)
            .background(colors.goldContainer, shape)
            .border(0.8.dp, colors.gold.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .testTag("recap_ai_analyze_button")
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = "Open AI Coach Review",
            tint = colors.gold,
            modifier = Modifier
                .size(15.dp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
        )
    }
}

private enum class GainLossChartMode { MONTHLY, R_DIST, MFE }

@Immutable
private data class RDistBucket(
    val key: String,
    val label: String,
    val count: Int
)

@Immutable
private data class MfeComparisonPoint(
    val tradeId: Long,
    val pairShort: String,
    val peakMfeR: Double,
    val finalR: Double,
    val capturePct: Double?
)

// 2. MONTHLY GAIN VS LOSS / R-MULTIPLE DISTRIBUTION / MFE VS FINAL PNL BAR CHART
@Composable
fun GainLossGroupedBarChartCard(
    data: List<MonthlyGainLossPoint>,
    closedTrades: List<TradeEntity> = emptyList(),
    mtmUpdatesByTradeId: Map<Long, List<MtmUpdateEntity>> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val displayCurrency = Formatters.displayCurrency
    val haptics = LocalHapticFeedback.current
    var selectedIdx by remember(data) { mutableStateOf<Int?>(null) }
    var selectedMfeIdx by remember(closedTrades, mtmUpdatesByTradeId) { mutableStateOf<Int?>(null) }
    var chartMode by remember { mutableStateOf(GainLossChartMode.MONTHLY) }
    val isRDist = chartMode == GainLossChartMode.R_DIST
    val isMfe = chartMode == GainLossChartMode.MFE

    val validClosedTrades = remember(closedTrades) {
        closedTrades.filter { it.status != TradeStatus.RUN.name }
    }
    val avgR = remember(validClosedTrades) {
        if (validClosedTrades.isNotEmpty()) {
            validClosedTrades.map { it.pnlRMultiple }.average()
        } else {
            0.0
        }
    }
    val rBuckets = remember(validClosedTrades) {
        var ltMinus1 = 0
        var minus1 = 0
        var be = 0
        var plus1To2 = 0
        var plus2To3 = 0
        var gtPlus3 = 0
        validClosedTrades.forEach { t ->
            val r = t.pnlRMultiple
            when {
                r < -1.15 -> ltMinus1++
                r < -0.25 -> minus1++
                r <= 0.25 -> be++
                r < 2.0 -> plus1To2++
                r < 3.0 -> plus2To3++
                else -> gtPlus3++
            }
        }
        listOf(
            RDistBucket("lt_m1", "< -1R", ltMinus1),
            RDistBucket("m1", "-1R", minus1),
            RDistBucket("be", "BE", be),
            RDistBucket("p1_2", "+1-2R", plus1To2),
            RDistBucket("p2_3", "+2-3R", plus2To3),
            RDistBucket("gt_p3", "> +3R", gtPlus3)
        )
    }

    val mfePoints = remember(validClosedTrades, mtmUpdatesByTradeId) {
        validClosedTrades
            .filter { t -> !mtmUpdatesByTradeId[t.id].isNullOrEmpty() }
            .sortedByDescending { it.closeTimeMillis ?: it.openTimeMillis }
            .take(10)
            .reversed()
            .map { t ->
                val updates = mtmUpdatesByTradeId[t.id].orEmpty()
                val maxMtmR = updates.maxOfOrNull { it.unrealizedPnlR } ?: 0.0
                val peakMfeR = maxOf(0.0, maxMtmR, t.pnlRMultiple)
                val finalR = t.pnlRMultiple
                val capturePct = if (peakMfeR > 0.0) {
                    ((finalR.coerceAtLeast(0.0) / peakMfeR) * 100.0).coerceIn(0.0, 100.0)
                } else {
                    null
                }
                val cleanPair = t.pair.trim()
                    .substringBefore("/")
                    .removeSuffix("USDT")
                    .removeSuffix("USD")
                    .ifBlank { t.pair.trim().take(5) }
                    .take(6)
                MfeComparisonPoint(
                    tradeId = t.id,
                    pairShort = cleanPair,
                    peakMfeR = peakMfeR,
                    finalR = finalR,
                    capturePct = capturePct
                )
            }
    }
    val avgCapturePct = remember(mfePoints) {
        val capturable = mfePoints.mapNotNull { it.capturePct }
        if (capturable.isNotEmpty()) capturable.average() else 0.0
    }

    TradingCard(modifier = modifier.testTag("gain_loss_chart_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (chartMode) {
                        GainLossChartMode.MONTHLY -> str("gain_vs_loss_monthly")
                        GainLossChartMode.R_DIST -> str("r_multiple_distribution")
                        GainLossChartMode.MFE -> str("mfe_vs_final_pnl")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2
                )
                Text(
                    text = when (chartMode) {
                        GainLossChartMode.MONTHLY -> str("gain_vs_loss_chart_sub")
                        GainLossChartMode.R_DIST -> str("r_dist_chart_sub")
                        GainLossChartMode.MFE -> str("mfe_chart_sub")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 2
                )
            }
            when (chartMode) {
                GainLossChartMode.MONTHLY -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(color = colors.profit, label = str("gain"))
                        LegendDot(color = colors.loss, label = str("loss"))
                    }
                }
                GainLossChartMode.R_DIST -> {
                    if (validClosedTrades.isNotEmpty()) {
                        val avgRColor = when {
                            avgR > 0.0 -> colors.profit
                            avgR < 0.0 -> colors.loss
                            else -> colors.textSecondary
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = avgRColor.copy(alpha = 0.14f),
                            border = BorderStroke(0.6.dp, avgRColor.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("r_dist_avg_r_badge")
                        ) {
                            Text(
                                text = strFmt("avg_r_fmt", Formatters.formatR(avgR)),
                                style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                                color = avgRColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
                GainLossChartMode.MFE -> {
                    if (mfePoints.isNotEmpty()) {
                        val captureColor = when {
                            avgCapturePct >= 70.0 -> colors.profit
                            avgCapturePct >= 40.0 -> colors.warning
                            else -> colors.loss
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = captureColor.copy(alpha = 0.14f),
                            border = BorderStroke(0.6.dp, captureColor.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("mfe_avg_capture_badge")
                        ) {
                            Text(
                                text = strFmt("avg_capture_fmt", avgCapturePct),
                                style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                                color = captureColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GainLossChartModeToggle(
                selectedMode = chartMode,
                onSelect = { newMode ->
                    if (newMode != chartMode) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        chartMode = newMode
                    }
                }
            )
            if (isMfe && mfePoints.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = colors.profit.copy(alpha = 0.45f), label = str("mode_mfe"))
                    LegendDot(color = colors.profit, label = str("final_short"))
                }
            }
        }

        if (chartMode == GainLossChartMode.MONTHLY && selectedIdx != null && data.getOrNull(selectedIdx!!) != null) {
            val item = data[selectedIdx!!]
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(0.5.dp, colors.border.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.monthKey,
                        style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                        color = colors.gold,
                        maxLines = 1
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strFmt("gain_colon_fmt", Formatters.formatUsd(item.totalGain, true, masked = isPrivacyMode)),
                            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.profit,
                            maxLines = 2
                        )
                        Text(
                            text = strFmt("loss_colon_fmt", Formatters.formatUsd(-item.totalLossAbs, masked = isPrivacyMode)),
                            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.loss,
                            textAlign = TextAlign.End,
                            maxLines = 2
                        )
                    }
                }
            }
        } else if (isMfe && selectedMfeIdx != null && mfePoints.getOrNull(selectedMfeIdx!!) != null) {
            val pt = mfePoints[selectedMfeIdx!!]
            val finalColor = when {
                pt.finalR > 0.0 -> colors.profit
                pt.finalR < 0.0 -> colors.loss
                else -> colors.textMuted
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(0.5.dp, colors.border.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pt.pairShort,
                        style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                        color = colors.gold,
                        maxLines = 1
                    )
                    Text(
                        text = strFmt("mfe_space_fmt", Formatters.formatR(pt.peakMfeR)),
                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.profit.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                    Text(
                        text = strFmt("final_space_fmt", Formatters.formatR(pt.finalR)),
                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                        color = finalColor,
                        maxLines = 1
                    )
                    if (pt.capturePct != null) {
                        Text(
                            text = String.format(Locale.US, "%.0f%%", pt.capturePct),
                            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        val isEmptyState = when (chartMode) {
            GainLossChartMode.MONTHLY -> data.isEmpty()
            GainLossChartMode.R_DIST -> validClosedTrades.isEmpty()
            GainLossChartMode.MFE -> mfePoints.isEmpty()
        }
        if (isEmptyState) {
            EmptyChartPlaceholder(
                icon = Icons.Default.BarChart,
                message = when (chartMode) {
                    GainLossChartMode.MONTHLY -> str("empty_monthly_chart")
                    GainLossChartMode.R_DIST -> str("empty_r_dist_chart")
                    GainLossChartMode.MFE -> str("empty_mfe_chart")
                }
            )
        } else {
            val animProgress = remember(data, rBuckets, mfePoints, chartMode) { Animatable(0f) }
            LaunchedEffect(data, rBuckets, mfePoints, chartMode) {
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                )
            }

            when (chartMode) {
                GainLossChartMode.MONTHLY -> {
                    val maxVal = remember(data) {
                        data.maxOf { max(it.totalGain, it.totalLossAbs) }.coerceAtLeast(1.0)
                    }
                    val gainLabels = remember(data, isPrivacyMode, displayCurrency) {
                        data.map { if (it.totalGain > 0.0) Formatters.formatCompactUsd(it.totalGain, masked = isPrivacyMode) else "" }
                    }
                    val lossLabels = remember(data, isPrivacyMode, displayCurrency) {
                        data.map { if (it.totalLossAbs > 0.0) Formatters.formatCompactUsd(-it.totalLossAbs, masked = isPrivacyMode) else "" }
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val minGroupWidth = 84.dp
                        val groupSpacing = 10.dp
                        val requiredWidth = minGroupWidth * data.size + groupSpacing * (data.size - 1).coerceAtLeast(0)
                        val useScroll = requiredWidth > maxWidth
                        val rowMod = if (useScroll) {
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(top = 8.dp)
                                .height(206.dp)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .height(206.dp)
                        }

                        Row(
                            modifier = rowMod,
                            horizontalArrangement = Arrangement.spacedBy(groupSpacing),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            data.forEachIndexed { idx, item ->
                                val gainFrac = (item.totalGain / maxVal).toFloat().coerceIn(0f, 1f)
                                val lossFrac = (item.totalLossAbs / maxVal).toFloat().coerceIn(0f, 1f)
                                val isSelected = selectedIdx == idx
                                val colMod = if (useScroll) Modifier.width(minGroupWidth) else Modifier.weight(1f)

                                Column(
                                    modifier = colMod
                                        .background(
                                            color = if (isSelected) colors.surfaceElevated else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedIdx = if (isSelected) null else idx }
                                        .padding(top = 8.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            if (item.totalGain > 0.0) {
                                                Box(
                                                    modifier = Modifier.wrapContentWidth(unbounded = true),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = gainLabels[idx],
                                                        style = MonoTypography.Tiny.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = colors.profit,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Visible
                                                    )
                                                }
                                                Spacer(Modifier.height(4.dp))
                                            }
                                            val gainBarColor = if (item.totalGain > 0) colors.profit else colors.border.copy(alpha = 0.35f)
                                            Spacer(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.82f)
                                                    .height((122.dp * gainFrac).coerceAtLeast(if (item.totalGain > 0) 6.dp else 2.dp))
                                                    .drawBehind {
                                                        val barH = size.height * animProgress.value
                                                        if (barH > 0f) {
                                                            val r = 5.dp.toPx().coerceAtMost(size.width / 2f)
                                                            clipRect {
                                                                drawRoundRect(
                                                                    color = gainBarColor,
                                                                    topLeft = Offset(0f, size.height - barH),
                                                                    size = Size(size.width, barH + r),
                                                                    cornerRadius = CornerRadius(r, r)
                                                                )
                                                            }
                                                        }
                                                    }
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            if (item.totalLossAbs > 0.0) {
                                                Box(
                                                    modifier = Modifier.wrapContentWidth(unbounded = true),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = lossLabels[idx],
                                                        style = MonoTypography.Tiny.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = colors.loss,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Visible
                                                    )
                                                }
                                                Spacer(Modifier.height(4.dp))
                                            }
                                            val lossBarColor = if (item.totalLossAbs > 0) colors.loss else colors.border.copy(alpha = 0.35f)
                                            Spacer(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.82f)
                                                    .height((122.dp * lossFrac).coerceAtLeast(if (item.totalLossAbs > 0) 6.dp else 2.dp))
                                                    .drawBehind {
                                                        val barH = size.height * animProgress.value
                                                        if (barH > 0f) {
                                                            val r = 5.dp.toPx().coerceAtMost(size.width / 2f)
                                                            clipRect {
                                                                drawRoundRect(
                                                                    color = lossBarColor,
                                                                    topLeft = Offset(0f, size.height - barH),
                                                                    size = Size(size.width, barH + r),
                                                                    cornerRadius = CornerRadius(r, r)
                                                                )
                                                            }
                                                        }
                                                    }
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = item.monthLabel,
                                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSelected) colors.gold else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                GainLossChartMode.R_DIST -> {
                    val maxBucketCount = remember(rBuckets) {
                        rBuckets.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .height(206.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        rBuckets.forEach { bucket ->
                            val frac = (bucket.count.toFloat() / maxBucketCount.toFloat()).coerceIn(0f, 1f)
                            val accentColor = when (bucket.key) {
                                "lt_m1" -> colors.loss
                                "m1" -> colors.loss.copy(alpha = 0.68f)
                                "be" -> colors.textMuted
                                "p1_2" -> colors.profit.copy(alpha = 0.62f)
                                "p2_3" -> colors.profit.copy(alpha = 0.82f)
                                else -> colors.profit
                            }
                            val barColor = if (bucket.count > 0) accentColor else colors.border.copy(alpha = 0.35f)

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 8.dp, bottom = 6.dp, start = 2.dp, end = 2.dp)
                                    .testTag("r_dist_bucket_${bucket.key}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    if (bucket.count > 0) {
                                        Box(
                                            modifier = Modifier.wrapContentWidth(unbounded = true),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = bucket.count.toString(),
                                                style = MonoTypography.Tiny.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = accentColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Visible
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                    }
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth(0.76f)
                                            .height((122.dp * frac).coerceAtLeast(if (bucket.count > 0) 6.dp else 2.dp))
                                            .drawBehind {
                                                val barH = size.height * animProgress.value
                                                if (barH > 0f) {
                                                    val r = 5.dp.toPx().coerceAtMost(size.width / 2f)
                                                    clipRect {
                                                        drawRoundRect(
                                                            color = barColor,
                                                            topLeft = Offset(0f, size.height - barH),
                                                            size = Size(size.width, barH + r),
                                                            cornerRadius = CornerRadius(r, r)
                                                        )
                                                    }
                                                }
                                            }
                                    )
                                }

                                Spacer(Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier.wrapContentWidth(unbounded = true),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = bucket.label,
                                        style = MonoTypography.Tiny.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (bucket.count > 0) colors.textSecondary else colors.textMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Visible
                                    )
                                }
                            }
                        }
                    }
                }

                GainLossChartMode.MFE -> {
                    val maxAbsR = remember(mfePoints) {
                        mfePoints.maxOfOrNull { max(it.peakMfeR, abs(it.finalR)) }?.coerceAtLeast(0.5) ?: 1.0
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val minGroupWidth = 66.dp
                        val groupSpacing = 8.dp
                        val requiredWidth = minGroupWidth * mfePoints.size + groupSpacing * (mfePoints.size - 1).coerceAtLeast(0)
                        val useScroll = requiredWidth > maxWidth
                        val rowMod = if (useScroll) {
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(top = 8.dp)
                                .height(206.dp)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .height(206.dp)
                        }

                        Row(
                            modifier = rowMod,
                            horizontalArrangement = Arrangement.spacedBy(groupSpacing),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            mfePoints.forEachIndexed { idx, pt ->
                                val mfeFrac = (pt.peakMfeR / maxAbsR).toFloat().coerceIn(0f, 1f)
                                val finalFrac = (abs(pt.finalR) / maxAbsR).toFloat().coerceIn(0f, 1f)
                                val isSelected = selectedMfeIdx == idx
                                val colMod = if (useScroll) Modifier.width(minGroupWidth) else Modifier.weight(1f)
                                val peakBarColor = if (pt.peakMfeR > 0.0) {
                                    colors.profit.copy(alpha = 0.32f)
                                } else {
                                    colors.border.copy(alpha = 0.35f)
                                }
                                val finalBarColor = when {
                                    pt.finalR > 0.0 -> colors.profit
                                    pt.finalR < 0.0 -> colors.loss
                                    else -> colors.textMuted
                                }

                                Column(
                                    modifier = colMod
                                        .background(
                                            color = if (isSelected) colors.surfaceElevated else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedMfeIdx = if (isSelected) null else idx }
                                        .padding(top = 8.dp, bottom = 6.dp, start = 4.dp, end = 4.dp)
                                        .testTag("mfe_trade_col_$idx"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        // Peak MFE Bar
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            if (pt.peakMfeR > 0.0) {
                                                Box(
                                                    modifier = Modifier.wrapContentWidth(unbounded = true),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = String.format(Locale.US, "+%.1f", pt.peakMfeR),
                                                        style = MonoTypography.Tiny.copy(
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = colors.profit.copy(alpha = 0.72f),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Visible
                                                    )
                                                }
                                                Spacer(Modifier.height(4.dp))
                                            }
                                            Spacer(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.84f)
                                                    .height((122.dp * mfeFrac).coerceAtLeast(if (pt.peakMfeR > 0.0) 6.dp else 2.dp))
                                                    .drawBehind {
                                                        val barH = size.height * animProgress.value
                                                        if (barH > 0f) {
                                                            val r = 5.dp.toPx().coerceAtMost(size.width / 2f)
                                                            clipRect {
                                                                drawRoundRect(
                                                                    color = peakBarColor,
                                                                    topLeft = Offset(0f, size.height - barH),
                                                                    size = Size(size.width, barH + r),
                                                                    cornerRadius = CornerRadius(r, r)
                                                                )
                                                            }
                                                        }
                                                    }
                                            )
                                        }

                                        // Final PnL Bar
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            Box(
                                                modifier = Modifier.wrapContentWidth(unbounded = true),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (pt.finalR > 0.0) {
                                                        String.format(Locale.US, "+%.1f", pt.finalR)
                                                    } else {
                                                        String.format(Locale.US, "%.1f", pt.finalR)
                                                    },
                                                    style = MonoTypography.Tiny.copy(
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = finalBarColor,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Visible
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Spacer(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.84f)
                                                    .height((122.dp * finalFrac).coerceAtLeast(if (pt.finalR != 0.0) 6.dp else 3.dp))
                                                    .drawBehind {
                                                        val barH = size.height * animProgress.value
                                                        if (barH > 0f) {
                                                            val r = 5.dp.toPx().coerceAtMost(size.width / 2f)
                                                            clipRect {
                                                                drawRoundRect(
                                                                    color = finalBarColor,
                                                                    topLeft = Offset(0f, size.height - barH),
                                                                    size = Size(size.width, barH + r),
                                                                    cornerRadius = CornerRadius(r, r)
                                                                )
                                                            }
                                                        }
                                                    }
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = pt.pairShort,
                                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSelected) colors.gold else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GainLossChartModeToggle(
    selectedMode: GainLossChartMode,
    onSelect: (GainLossChartMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        modifier = modifier
            .wrapContentWidth()
            .height(30.dp)
            .testTag("gain_loss_chart_mode_toggle"),
        shape = RoundedCornerShape(9.dp),
        color = colors.pillSurface,
        border = BorderStroke(0.8.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GainLossChartModeSegment(
                label = str("monthly_tab"),
                selected = selectedMode == GainLossChartMode.MONTHLY,
                activeBg = colors.gold,
                activeContent = colors.onAccent,
                onClick = { onSelect(GainLossChartMode.MONTHLY) },
                modifier = Modifier.testTag("gain_loss_chart_mode_monthly")
            )
            GainLossChartModeSegment(
                label = str("r_dist_tab"),
                selected = selectedMode == GainLossChartMode.R_DIST,
                activeBg = colors.gold,
                activeContent = colors.onAccent,
                onClick = { onSelect(GainLossChartMode.R_DIST) },
                modifier = Modifier.testTag("gain_loss_chart_mode_r_dist")
            )
            GainLossChartModeSegment(
                label = str("mode_mfe"),
                selected = selectedMode == GainLossChartMode.MFE,
                activeBg = colors.gold,
                activeContent = colors.onAccent,
                onClick = { onSelect(GainLossChartMode.MFE) },
                modifier = Modifier.testTag("gain_loss_chart_mode_mfe")
            )
        }
    }
}

@Composable
private fun GainLossChartModeSegment(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeContent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        label = "gain_loss_mode_bg_$label"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) activeContent else colors.textSecondary,
        label = "gain_loss_mode_fg_$label"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(7.dp),
        color = bgColor,
        modifier = modifier.height(26.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = textColor,
                maxLines = 1
            )
        }
    }
}

// 3. STRATEGY BREAKDOWN BAR CHART
@Composable
fun StrategyBreakdownChartCard(
    strategies: List<StrategyStat>,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current

    TradingCard(modifier = modifier) {
        Text(
            text = str("strategy_breakdown"),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 2
        )
        Text(
            text = str("strategy_breakdown_sub"),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
            maxLines = 2
        )
        Spacer(Modifier.height(14.dp))

        if (strategies.isEmpty()) {
            EmptyChartPlaceholder(
                icon = Icons.Default.Analytics,
                message = str("no_strategy_data")
            )
        } else {
            val maxAbs = remember(strategies) {
                strategies.maxOf { abs(it.netPnl) }.coerceAtLeast(1.0)
            }
            val animProgress = remember(strategies) { Animatable(0f) }
            LaunchedEffect(strategies) {
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                )
            }
            val trackColor = colors.surfaceElevated
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                strategies.forEach { s ->
                    val frac = (abs(s.netPnl) / maxAbs).toFloat().coerceIn(0.04f, 1f)
                    val barColor = if (s.netPnl >= 0) colors.profit else colors.loss
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${s.strategy} (${s.tradeCount})",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${Formatters.formatUsd(s.netPnl, true, masked = isPrivacyMode)} · ${String.format(Locale.US, "%.0f%%", s.winRate)} WR",
                                style = MonoTypography.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = barColor,
                                textAlign = TextAlign.End,
                                maxLines = 2
                            )
                        }
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .drawBehind {
                                    drawRect(color = trackColor)
                                    val barW = size.width * frac * animProgress.value
                                    if (barW > 0f) {
                                        val corner = size.height / 2f
                                        drawRoundRect(
                                            color = barColor,
                                            size = Size(barW, size.height),
                                            cornerRadius = CornerRadius(corner, corner)
                                        )
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

// 3B. CUSTOM TAG BREAKDOWN BAR CHART (TAP TO FILTER)
@Composable
fun TagBreakdownChartCard(
    tags: List<TagPerformanceStat>,
    selectedTags: Set<String>,
    onToggleTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current

    TradingCard(modifier = modifier.testTag("tag_breakdown_chart_card")) {
        Text(
            text = str("custom_tag_breakdown"),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 2
        )
        Text(
            text = str("tag_breakdown_sub"),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
            maxLines = 2
        )
        Spacer(Modifier.height(14.dp))

        if (tags.isEmpty()) {
            EmptyChartPlaceholder(
                icon = Icons.Default.LocalOffer,
                message = str("empty_tag_breakdown")
            )
        } else {
            val maxAbs = remember(tags) {
                tags.maxOf { abs(it.netPnl) }.coerceAtLeast(1.0)
            }
            val animProgress = remember(tags) { Animatable(0f) }
            LaunchedEffect(tags) {
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                )
            }
            val trackColor = colors.surfaceElevated
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tags.forEachIndexed { idx, t ->
                    val frac = (abs(t.netPnl) / maxAbs).toFloat().coerceIn(0.04f, 1f)
                    val barColor = if (t.netPnl >= 0) colors.profit else colors.loss
                    val isSelected = selectedTags.any { it.equals(t.tag, ignoreCase = true) }
                    val rowShape = RoundedCornerShape(10.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(if (isSelected) colors.goldContainer.copy(alpha = 0.45f) else Color.Transparent)
                            .then(
                                if (isSelected) {
                                    Modifier.border(0.75.dp, colors.gold.copy(alpha = 0.6f), rowShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleTag(t.tag)
                            }
                            .padding(horizontal = if (isSelected) 8.dp else 2.dp, vertical = 5.dp)
                            .testTag("tag_breakdown_row_$idx"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "#",
                                    style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                    color = colors.gold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${t.tag} (${t.tradeCount})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) colors.gold else colors.textPrimary,
                                    maxLines = 2
                                )
                            }
                            Text(
                                text = "${Formatters.formatUsd(t.netPnl, true, masked = LocalPrivacyMode.current)} · ${String.format(Locale.US, "%.0f%%", t.winRate)} WR",
                                style = MonoTypography.Small.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = barColor,
                                textAlign = TextAlign.End,
                                maxLines = 2
                            )
                        }
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .drawBehind {
                                    drawRect(color = trackColor)
                                    val barW = size.width * frac * animProgress.value
                                    if (barW > 0f) {
                                        val corner = size.height / 2f
                                        drawRoundRect(
                                            color = barColor,
                                            size = Size(barW, size.height),
                                            cornerRadius = CornerRadius(corner, corner)
                                        )
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

// 4. PAIR BREAKDOWN DONUT CHART
@Composable
fun PairBreakdownDonutChartCard(
    pairs: List<PairStat>,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val haptics = LocalHapticFeedback.current

    TradingCard(modifier = modifier) {
        Text(
            text = str("pair_breakdown"),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 2
        )
        Text(
            text = str("pair_breakdown_donut_sub"),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
            maxLines = 2
        )
        Spacer(Modifier.height(16.dp))

        if (pairs.isEmpty()) {
            EmptyChartPlaceholder(
                icon = Icons.Default.DonutLarge,
                message = str("no_trades_logged_yet")
            )
        } else {
            val totalCount = remember(pairs) { pairs.sumOf { it.count }.coerceAtLeast(1) }
            val topPairs = remember(pairs) { pairs.take(6) }
            val sweepAngles = remember(pairs, totalCount) {
                FloatArray(pairs.size) { idx -> (pairs[idx].count.toFloat() / totalCount) * 360f }
            }
            val animProgress = remember(pairs) { Animatable(0f) }
            LaunchedEffect(pairs) {
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
                )
            }
            var selectedIndex by remember(pairs) { mutableStateOf<Int?>(null) }

            val sliceFocusStates = key(pairs) {
                pairs.indices.map { idx ->
                    animateFloatAsState(
                        targetValue = if (selectedIndex == idx) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "donut_slice_focus_$idx"
                    )
                }
            }
            val sliceAlphaStates = key(pairs) {
                pairs.indices.map { idx ->
                    val targetAlpha = when {
                        selectedIndex == null -> 1f
                        selectedIndex == idx -> 1f
                        else -> 0.32f
                    }
                    animateFloatAsState(
                        targetValue = targetAlpha,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "donut_slice_alpha_$idx"
                    )
                }
            }

            val palette = colors.chartPalette
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val donutSize = (maxWidth * 0.36f).coerceIn(118.dp, 152.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(donutSize)
                            .pointerInput(pairs, sweepAngles) {
                                detectTapGestures { offset ->
                                    val minDim = minOf(size.width, size.height).toFloat()
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = offset.x - cx
                                    val dy = offset.y - cy
                                    val dist = hypot(dx, dy)
                                    val innerThreshold = minDim * 0.30f
                                    if (dist <= innerThreshold) {
                                        if (selectedIndex != null) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedIndex = null
                                        }
                                    } else if (dist <= minDim * 0.52f && sweepAngles.isNotEmpty()) {
                                        val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                        val rel = ((deg + 90f) % 360f + 360f) % 360f
                                        var acc = 0f
                                        var hitIdx = sweepAngles.lastIndex
                                        for (i in sweepAngles.indices) {
                                            acc += sweepAngles[i]
                                            if (rel <= acc) {
                                                hitIdx = i
                                                break
                                            }
                                        }
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedIndex = if (selectedIndex == hitIdx) null else hitIdx
                                    }
                                }
                            }
                            .testTag("pair_donut_chart"),
                        contentAlignment = Alignment.Center
                    ) {
                        Spacer(
                            modifier = Modifier
                                .size(donutSize)
                                .drawWithCache {
                                    val baseStrokeW = size.minDimension * 0.14f
                                    val maxStrokeW = baseStrokeW * 1.35f
                                    val glowExtraPx = 6.dp.toPx()
                                    val centerInset = (maxStrokeW + glowExtraPx) / 2f + 1.dp.toPx()
                                    val diameter = (size.minDimension - centerInset * 2f).coerceAtLeast(1f)
                                    val topLeft = Offset(centerInset, centerInset)
                                    val arcSize = Size(diameter, diameter)
                                    val baseArcStroke = Stroke(width = baseStrokeW, cap = StrokeCap.Butt)
                                    val startAngles = FloatArray(sweepAngles.size)
                                    val arcSweeps = FloatArray(sweepAngles.size)
                                    val multiSlice = sweepAngles.size > 1

                                    onDrawBehind {
                                        val progress = animProgress.value
                                        var curAngle = -120f + (30f * progress)
                                        for (idx in sweepAngles.indices) {
                                            val sweep = sweepAngles[idx] * progress
                                            startAngles[idx] = curAngle
                                            arcSweeps[idx] = if (multiSlice) {
                                                (sweep - 2f * progress).coerceAtLeast(0.5f)
                                            } else {
                                                sweep
                                            }
                                            curAngle += sweep
                                        }

                                        // Draw resting / unselected slices first
                                        for (idx in sweepAngles.indices) {
                                            val sweep = sweepAngles[idx] * progress
                                            if (sweep <= 0.2f) continue
                                            val focus = sliceFocusStates[idx].value
                                            if (focus > 0.01f) continue
                                            val alphaVal = sliceAlphaStates[idx].value.coerceIn(0f, 1f)
                                            val segColor = palette[idx % palette.size].copy(alpha = alphaVal)
                                            drawArc(
                                                color = segColor,
                                                startAngle = startAngles[idx],
                                                sweepAngle = arcSweeps[idx],
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = baseArcStroke
                                            )
                                        }

                                        // Draw focused / transitioning slices on top with glow and 1.35x spring width
                                        for (idx in sweepAngles.indices) {
                                            val sweep = sweepAngles[idx] * progress
                                            if (sweep <= 0.2f) continue
                                            val focus = sliceFocusStates[idx].value
                                            if (focus <= 0.01f) continue
                                            val clampedFocus = focus.coerceAtLeast(0f)
                                            val alphaVal = sliceAlphaStates[idx].value.coerceIn(0f, 1f)
                                            val baseColor = palette[idx % palette.size]
                                            val strokeW = baseStrokeW * (1f + 0.35f * clampedFocus)

                                            drawArc(
                                                color = baseColor.copy(alpha = (0.28f * clampedFocus).coerceIn(0f, 0.35f)),
                                                startAngle = startAngles[idx],
                                                sweepAngle = arcSweeps[idx],
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(
                                                    width = strokeW + glowExtraPx * clampedFocus,
                                                    cap = StrokeCap.Butt
                                                )
                                            )
                                            drawArc(
                                                color = baseColor.copy(alpha = alphaVal),
                                                startAngle = startAngles[idx],
                                                sweepAngle = arcSweeps[idx],
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                            )
                                        }
                                    }
                                }
                        )

                        AnimatedContent(
                            targetState = selectedIndex,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220)) + scaleIn(
                                    initialScale = 0.88f,
                                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                                )).togetherWith(
                                    fadeOut(animationSpec = tween(160)) + scaleOut(
                                        targetScale = 0.88f,
                                        animationSpec = tween(160)
                                    )
                                )
                            },
                            label = "pair_donut_center_readout",
                            modifier = Modifier
                                .width((donutSize * 0.56f).coerceAtLeast(64.dp))
                                .testTag("pair_donut_center")
                        ) { activeIdx ->
                            val selectedPair = activeIdx?.let { pairs.getOrNull(it) }
                            if (selectedPair == null) {
                                val animatedCount by remember(totalCount, animProgress) {
                                    derivedStateOf {
                                        (totalCount * animProgress.value).roundToInt().coerceIn(0, totalCount)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = animatedCount.toString(),
                                        style = MonoTypography.Large,
                                        color = colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = str("trades_title"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                val isPrivacyMode = LocalPrivacyMode.current
                                val pnlColor = if (selectedPair.netPnl >= 0.0) colors.profit else colors.loss
                                val pnlText = when {
                                    isPrivacyMode -> Formatters.formatCompactUsd(selectedPair.netPnl, masked = true)
                                    selectedPair.netPnl > 0.0 -> "+${Formatters.formatCompactUsd(selectedPair.netPnl, masked = false)}"
                                    else -> Formatters.formatCompactUsd(selectedPair.netPnl, masked = false)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = compactPairSymbol(selectedPair.pair),
                                        style = MonoTypography.Small.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", selectedPair.percentage),
                                        style = MonoTypography.Tiny.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = pnlText,
                                        style = MonoTypography.Tiny.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = pnlColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        topPairs.forEachIndexed { idx, p ->
                            val segColor = palette[idx % palette.size]
                            val isSelected = selectedIndex == idx
                            val dotScale = animateFloatAsState(
                                targetValue = if (isSelected) 1.35f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "donut_legend_dot_$idx"
                            )
                            val rowDimAlpha = animateFloatAsState(
                                targetValue = if (selectedIndex == null || isSelected) 1f else 0.55f,
                                animationSpec = tween(durationMillis = 200),
                                label = "donut_legend_alpha_$idx"
                            )
                            val rowShape = RoundedCornerShape(8.dp)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        val delay = idx * 0.08f
                                        val span = (1f - delay).coerceAtLeast(0.25f)
                                        val localP = ((animProgress.value - delay) / span).coerceIn(0f, 1f)
                                        val eased = 1f - (1f - localP) * (1f - localP)
                                        alpha = eased * rowDimAlpha.value
                                        translationX = (1f - eased) * 14.dp.toPx()
                                    }
                                    .clip(rowShape)
                                    .background(if (isSelected) colors.surfaceElevated else Color.Transparent)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(0.75.dp, segColor.copy(alpha = 0.45f), rowShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedIndex = if (isSelected) null else idx
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("pair_donut_legend_$idx"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .graphicsLayer {
                                                val s = dotScale.value
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .clip(CircleShape)
                                            .background(segColor)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = p.pair,
                                        style = MonoTypography.Small.copy(
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 2
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "%.1f%% (%d)", p.percentage, p.count),
                                    style = MonoTypography.Tiny.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun compactPairSymbol(pair: String): String {
    val normalized = pair.trim().uppercase(Locale.US)
    if (normalized.isEmpty()) return ""
    val strippedPerp = normalized
        .removeSuffix(".P")
        .removeSuffix("-PERP")
        .removeSuffix("_PERP")
        .removeSuffix("PERP")
    val slashIdx = strippedPerp.indexOf('/')
    val base = if (slashIdx > 0) {
        strippedPerp.substring(0, slashIdx)
    } else {
        val quoteSuffixes = listOf("USDT", "USDC", "BUSD")
        val matched = quoteSuffixes.firstOrNull { suffix ->
            strippedPerp.endsWith(suffix) && strippedPerp.length > suffix.length + 1
        }
        if (matched != null) strippedPerp.removeSuffix(matched) else strippedPerp
    }
    return base.ifBlank { normalized }
}

// 5. RULE DISCIPLINE & PSYCHOLOGY BAR CHART
@Composable
fun DisciplinePsychologyChartCard(
    ruleStats: List<CategoryPerformanceStat>,
    emotionStats: List<CategoryPerformanceStat>,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    var showEmotions by remember { mutableStateOf(false) }
    val activeList = if (showEmotions) emotionStats else ruleStats

    TradingCard(modifier = modifier) {
        Text(
            text = str("rule_discipline_psychology"),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 2
        )
        Text(
            text = str("rule_discipline_chart_sub"),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
            maxLines = 2
        )

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PsychologyTogglePill(
                label = str("rule_check"),
                selected = !showEmotions,
                onClick = { showEmotions = false }
            )
            PsychologyTogglePill(
                label = str("emotion_before"),
                selected = showEmotions,
                onClick = { showEmotions = true }
            )
        }

        Spacer(Modifier.height(14.dp))

        if (activeList.all { it.tradeCount == 0 }) {
            EmptyChartPlaceholder(
                icon = Icons.Default.Psychology,
                message = str("empty_psychology_chart")
            )
        } else {
            val animProgress = remember(ruleStats, emotionStats, showEmotions) { Animatable(0f) }
            LaunchedEffect(ruleStats, emotionStats, showEmotions) {
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                )
            }
            val trackColor = colors.surfaceElevated
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                activeList.forEach { stat ->
                    val wrFrac = (stat.winRate / 100.0).toFloat().coerceIn(0f, 1f)
                    val targetFrac = if (stat.tradeCount > 0) wrFrac.coerceAtLeast(0.05f) else 0f
                    val pnlColor = if (stat.netPnl >= 0) colors.profit else colors.loss
                    val barColor = when {
                        stat.label == RuleCheckStatus.FULL.label -> colors.profit
                        stat.label == RuleCheckStatus.PARTIAL.label -> colors.warning
                        stat.label == RuleCheckStatus.NOT_CHECKED.label -> colors.loss
                        stat.netPnl >= 0 -> colors.profit
                        else -> colors.loss
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${disciplineCategoryLabel(lang, stat.label)} (${stat.tradeCount})",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.graphicsLayer { alpha = animProgress.value }
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.0f%% WR", stat.winRate),
                                    style = MonoTypography.Small,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                                Text(
                                    text = Formatters.formatUsd(stat.netPnl, true, masked = LocalPrivacyMode.current),
                                    style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                    color = pnlColor,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .drawBehind {
                                    drawRect(color = trackColor)
                                    val barW = size.width * targetFrac * animProgress.value
                                    if (barW > 0f) {
                                        val corner = size.height / 2f
                                        drawRoundRect(
                                            color = barColor,
                                            size = Size(barW, size.height),
                                            cornerRadius = CornerRadius(corner, corner)
                                        )
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PsychologyTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.surfaceElevated else colors.surfaceElevated.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.8.dp,
            color = if (selected) colors.textPrimary else colors.border
        ),
        modifier = modifier.defaultMinSize(minHeight = 38.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Immutable
private data class ExecutionGradeBucketStat(
    val key: String,
    val label: String,
    val tradeCount: Int,
    val winRate: Double,
    val avgR: Double,
    val netPnl: Double
)

// 5A-2. EXECUTION GRADE VS. PNL BAR CHART
@Composable
fun ExecutionGradePnlChartCard(
    closedTrades: List<TradeEntity>,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val lang = LocalAppLanguage.current

    val gradedTrades = remember(closedTrades) {
        closedTrades.filter { it.status != TradeStatus.RUN.name && it.grade in 1..10 }
    }

    val avgGrade = remember(gradedTrades) {
        if (gradedTrades.isNotEmpty()) {
            gradedTrades.map { it.grade }.average()
        } else {
            null
        }
    }

    val buckets = remember(gradedTrades, lang) {
        fun buildBucket(key: String, label: String, matching: List<TradeEntity>): ExecutionGradeBucketStat {
            val wins = matching.count { t ->
                t.status == TradeStatus.TP.name || (t.status == TradeStatus.CLOSE.name && t.pnlDollar > 0.0)
            }
            val losses = matching.count { t ->
                t.status == TradeStatus.SL.name || (t.status == TradeStatus.CLOSE.name && t.pnlDollar < 0.0)
            }
            return ExecutionGradeBucketStat(
                key = key,
                label = label,
                tradeCount = matching.size,
                winRate = if (wins + losses > 0) (wins.toDouble() / (wins + losses)) * 100.0 else 0.0,
                avgR = if (matching.isNotEmpty()) matching.map { it.pnlRMultiple }.average() else 0.0,
                netPnl = matching.sumOf { it.pnlDollar }
            )
        }
        listOf(
            buildBucket("a", tr(lang, "a_grade_bucket"), gradedTrades.filter { it.grade >= 8 }),
            buildBucket("b", tr(lang, "b_grade_bucket"), gradedTrades.filter { it.grade in 5..7 }),
            buildBucket("c", tr(lang, "c_grade_bucket"), gradedTrades.filter { it.grade in 1..4 })
        )
    }

    TradingCard(modifier = modifier.testTag("execution_grade_pnl_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = str("execution_grade_vs_pnl"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2
                )
                Text(
                    text = str("grade_chart_sub"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 2
                )
            }
            if (avgGrade != null) {
                val gradePillColor = when {
                    avgGrade >= 8.0 -> colors.profit
                    avgGrade >= 5.0 -> colors.warning
                    else -> colors.loss
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = gradePillColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.6.dp, gradePillColor.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("execution_grade_avg_pill")
                ) {
                    Text(
                        text = String.format(Locale.US, "★ %.1f / 10", avgGrade),
                        style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                        color = gradePillColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (gradedTrades.isEmpty()) {
            EmptyChartPlaceholder(
                icon = Icons.Default.Star,
                message = str("empty_grade_chart")
            )
        } else {
            val animProgress = remember(buckets) { Animatable(0f) }
            LaunchedEffect(buckets) {
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                )
            }
            val trackColor = colors.surfaceElevated

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                buckets.forEach { stat ->
                    val hasTrades = stat.tradeCount > 0
                    val wrFrac = (stat.winRate / 100.0).toFloat().coerceIn(0f, 1f)
                    val targetFrac = if (hasTrades) wrFrac.coerceAtLeast(0.05f) else 0f
                    val barColor = when (stat.key) {
                        "a" -> colors.profit
                        "b" -> colors.warning
                        else -> colors.loss
                    }
                    val pnlColor = when {
                        !hasTrades -> colors.textMuted
                        stat.netPnl > 0.0 -> colors.profit
                        stat.netPnl < 0.0 -> colors.loss
                        else -> colors.gold
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("execution_grade_row_${stat.key}"),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${stat.label} (${stat.tradeCount})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (hasTrades) colors.textPrimary else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (hasTrades) {
                                    Formatters.formatUsd(stat.netPnl, showSign = true, masked = isPrivacyMode)
                                } else {
                                    "—"
                                },
                                style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                color = pnlColor,
                                maxLines = 1,
                                modifier = Modifier.graphicsLayer { alpha = animProgress.value }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = animProgress.value },
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasTrades) {
                                Text(
                                    text = String.format(Locale.US, "%.0f%% WR", stat.winRate),
                                    style = MonoTypography.Tiny,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                                Text(
                                    text = strFmt("avg_space_fmt", Formatters.formatR(stat.avgR)),
                                    style = MonoTypography.Tiny.copy(fontWeight = FontWeight.SemiBold),
                                    color = when {
                                        stat.avgR > 0.0 -> colors.profit
                                        stat.avgR < 0.0 -> colors.loss
                                        else -> colors.textSecondary
                                    },
                                    maxLines = 1
                                )
                            } else {
                                Text(
                                    text = str("no_trades"),
                                    style = MonoTypography.Tiny,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .drawBehind {
                                    drawRect(color = trackColor)
                                    val barW = size.width * targetFrac * animProgress.value
                                    if (barW > 0f) {
                                        val corner = size.height / 2f
                                        drawRoundRect(
                                            color = barColor,
                                            size = Size(barW, size.height),
                                            cornerRadius = CornerRadius(corner, corner)
                                        )
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

private enum class SessionBreakdownMode { SESSION, DAY }

@Immutable
private data class WeekdayPerformanceStat(
    val calendarDayOfWeek: Int,
    val shortLabel: String,
    val tradeCount: Int,
    val winRate: Double,
    val netPnl: Double
)

private val WEEKDAY_ORDER = listOf(
    Calendar.MONDAY to "Mon",
    Calendar.TUESDAY to "Tue",
    Calendar.WEDNESDAY to "Wed",
    Calendar.THURSDAY to "Thu",
    Calendar.FRIDAY to "Fri",
    Calendar.SATURDAY to "Sat",
    Calendar.SUNDAY to "Sun"
)

// 5B. TRADING SESSION & DAY-OF-WEEK PERFORMANCE CARD (LOCAL / UTC)
@Composable
fun SessionPerformanceChartCard(
    sessions: List<SessionPerformanceStat>,
    closedTrades: List<TradeEntity> = emptyList(),
    sessionTimezone: String = Formatters.sessionTimezone,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    var breakdownMode by remember { mutableStateOf(SessionBreakdownMode.SESSION) }
    val isDayMode = breakdownMode == SessionBreakdownMode.DAY

    val tzBadge = remember(sessionTimezone) {
        Formatters.sessionTimezoneBadge(sessionTimezone)
    }

    val weekdayStats = remember(closedTrades, sessionTimezone, lang) {
        val tz = if (sessionTimezone.equals("UTC", ignoreCase = true)) {
            TimeZone.getTimeZone("UTC")
        } else {
            TimeZone.getDefault()
        }
        val cal = Calendar.getInstance(tz)
        val grouped = closedTrades
            .filter { it.status != TradeStatus.RUN.name }
            .groupBy { trade ->
                cal.timeInMillis = trade.openTimeMillis
                cal.get(Calendar.DAY_OF_WEEK)
            }
        WEEKDAY_ORDER.map { (calDay, shortLabel) ->
            val matching = grouped[calDay].orEmpty()
            val wins = matching.count { t ->
                t.status == TradeStatus.TP.name || (t.status == TradeStatus.CLOSE.name && t.pnlDollar > 0.0)
            }
            val losses = matching.count { t ->
                t.status == TradeStatus.SL.name || (t.status == TradeStatus.CLOSE.name && t.pnlDollar < 0.0)
            }
            WeekdayPerformanceStat(
                calendarDayOfWeek = calDay,
                shortLabel = weekdayShortLabel(lang, calDay, shortLabel),
                tradeCount = matching.size,
                winRate = if (wins + losses > 0) (wins.toDouble() / (wins + losses)) * 100.0 else 0.0,
                netPnl = matching.sumOf { it.pnlDollar }
            )
        }
    }

    TradingCard(
        modifier = modifier.testTag("session_performance_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isDayMode) str("day_of_week_performance") else str("trading_session_performance"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2
                )
                Text(
                    text = if (isDayMode) {
                        strFmt("day_perf_sub_fmt", tzBadge)
                    } else {
                        strFmt("session_perf_sub_fmt", tzBadge)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 2
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.goldContainer,
                modifier = Modifier.testTag("session_timezone_badge")
            ) {
                Text(
                    text = tzBadge,
                    style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
                    color = colors.gold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        SessionBreakdownModeToggle(
            selectedMode = breakdownMode,
            onSelect = { newMode ->
                if (newMode != breakdownMode) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    breakdownMode = newMode
                }
            }
        )

        Spacer(Modifier.height(14.dp))

        val hasAnySessionTrades = remember(sessions) { sessions.any { it.tradeCount > 0 } }
        val hasAnyWeekdayTrades = remember(weekdayStats) { weekdayStats.any { it.tradeCount > 0 } }
        val hasActiveData = if (isDayMode) hasAnyWeekdayTrades else hasAnySessionTrades

        if (!hasActiveData) {
            EmptyChartPlaceholder(
                icon = Icons.Default.Schedule,
                message = if (isDayMode) {
                    str("empty_day_perf")
                } else {
                    str("empty_session_perf")
                }
            )
        } else {
            val animProgress = remember(sessions, weekdayStats, breakdownMode) { Animatable(0f) }
            LaunchedEffect(sessions, weekdayStats, breakdownMode) {
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                )
            }
            val trackColor = colors.surface

            if (!isDayMode) {
                val maxAbsPnl = remember(sessions) {
                    sessions.maxOfOrNull { abs(it.netPnl) }?.coerceAtLeast(1.0) ?: 1.0
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sessions.forEach { stat ->
                        val hasTrades = stat.tradeCount > 0
                        val barFrac = if (hasTrades) (abs(stat.netPnl) / maxAbsPnl).toFloat().coerceIn(0.05f, 1f) else 0f
                        val pnlColor = when {
                            !hasTrades -> colors.textMuted
                            stat.netPnl > 0.0 -> colors.profit
                            stat.netPnl < 0.0 -> colors.loss
                            else -> colors.gold
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(
                                width = 0.5.dp,
                                color = if (hasTrades) colors.border.copy(alpha = 0.35f) else colors.border.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sessionDisplayLabel(lang, stat.label),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (hasTrades) colors.textPrimary else colors.textSecondary,
                                            maxLines = 2
                                        )
                                        val windowLabel = remember(stat.session, sessionTimezone) {
                                            Formatters.formatSessionWindow(stat.session, sessionTimezone)
                                        }
                                        Text(
                                            text = windowLabel,
                                            style = MonoTypography.Tiny,
                                            color = colors.textMuted,
                                            maxLines = 2
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (hasTrades) Formatters.formatUsd(stat.netPnl, showSign = true, masked = isPrivacyMode) else "—",
                                            style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                            color = pnlColor,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (hasTrades) String.format(Locale.US, "%.0f%% WR", stat.winRate) else str("no_trades"),
                                            style = MonoTypography.Tiny,
                                            color = if (hasTrades) colors.gold else colors.textMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .drawBehind {
                                            drawRect(color = trackColor)
                                            val barW = size.width * barFrac * animProgress.value
                                            if (barW > 0f) {
                                                val corner = size.height / 2f
                                                drawRoundRect(
                                                    color = pnlColor,
                                                    size = Size(barW, size.height),
                                                    cornerRadius = CornerRadius(corner, corner)
                                                )
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            } else {
                val maxAbsDayPnl = remember(weekdayStats) {
                    weekdayStats.maxOfOrNull { abs(it.netPnl) }?.coerceAtLeast(1.0) ?: 1.0
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    weekdayStats.forEach { stat ->
                        val hasTrades = stat.tradeCount > 0
                        val barFrac = if (hasTrades) (abs(stat.netPnl) / maxAbsDayPnl).toFloat().coerceIn(0.05f, 1f) else 0f
                        val pnlColor = when {
                            !hasTrades -> colors.textMuted
                            stat.netPnl > 0.0 -> colors.profit
                            stat.netPnl < 0.0 -> colors.loss
                            else -> colors.gold
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(
                                width = 0.5.dp,
                                color = if (hasTrades) colors.border.copy(alpha = 0.35f) else colors.border.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weekday_perf_row_${stat.shortLabel.lowercase(Locale.US)}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stat.shortLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (hasTrades) colors.textPrimary else colors.textSecondary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (hasTrades) {
                                                "(${stat.tradeCount})"
                                            } else {
                                                str("no_trades")
                                            },
                                            style = MonoTypography.Tiny,
                                            color = colors.textMuted,
                                            maxLines = 1
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (hasTrades) {
                                            Text(
                                                text = String.format(Locale.US, "%.0f%% WR", stat.winRate),
                                                style = MonoTypography.Tiny,
                                                color = colors.gold,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = if (hasTrades) {
                                                Formatters.formatUsd(stat.netPnl, showSign = true, masked = isPrivacyMode)
                                            } else {
                                                "—"
                                            },
                                            style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                                            color = pnlColor,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .drawBehind {
                                            drawRect(color = trackColor)
                                            val barW = size.width * barFrac * animProgress.value
                                            if (barW > 0f) {
                                                val corner = size.height / 2f
                                                drawRoundRect(
                                                    color = pnlColor,
                                                    size = Size(barW, size.height),
                                                    cornerRadius = CornerRadius(corner, corner)
                                                )
                                            }
                                        }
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
private fun SessionBreakdownModeToggle(
    selectedMode: SessionBreakdownMode,
    onSelect: (SessionBreakdownMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        modifier = modifier.testTag("session_chart_mode_toggle"),
        shape = RoundedCornerShape(10.dp),
        color = colors.pillSurface,
        border = BorderStroke(0.8.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(2.5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BalanceChartModeSegment(
                label = str("session_tab"),
                selected = selectedMode == SessionBreakdownMode.SESSION,
                activeBg = colors.gold,
                activeContent = colors.onAccent,
                onClick = { onSelect(SessionBreakdownMode.SESSION) },
                modifier = Modifier.testTag("session_chart_mode_session")
            )
            BalanceChartModeSegment(
                label = str("day_tab"),
                selected = selectedMode == SessionBreakdownMode.DAY,
                activeBg = colors.gold,
                activeContent = colors.onAccent,
                onClick = { onSelect(SessionBreakdownMode.DAY) },
                modifier = Modifier.testTag("session_chart_mode_day")
            )
        }
    }
}

// 6. MONTHLY PNL CALENDAR HEATMAP
@Composable
fun MonthlyPnlCalendarHeatmapCard(
    year: Int,
    monthZeroBased: Int,
    dayCells: Map<Int, DayPnlCell>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val isPrivacyMode = LocalPrivacyMode.current
    val displayCurrency = Formatters.displayCurrency
    val lang = LocalAppLanguage.current
    var selectedDay by remember(year, monthZeroBased) { mutableStateOf<Int?>(null) }

    val calendarMetrics = remember(year, monthZeroBased) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val rowCount = (offset + days + 6) / 7
        Triple(days, offset, rowCount)
    }
    val (daysInMonth, firstDayOffset, rows) = calendarMetrics
    val monthTitle = remember(year, monthZeroBased) {
        Formatters.formatMonthYear(year, monthZeroBased)
    }
    val monthNet = remember(dayCells) { dayCells.values.sumOf { it.pnlDollar } }
    val monthNetText = remember(monthNet, isPrivacyMode, displayCurrency, lang) {
        trFmt(lang, "net_colon_fmt", Formatters.formatUsd(monthNet, showSign = true, masked = isPrivacyMode))
    }
    val formattedCellValues = remember(dayCells, isPrivacyMode, displayCurrency) {
        dayCells.mapValues { Formatters.formatCompactUsd(it.value.pnlDollar, masked = isPrivacyMode) }
    }
    val animProgress = remember(year, monthZeroBased, dayCells) { Animatable(0f) }
    LaunchedEffect(year, monthZeroBased, dayCells) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
        )
    }

    TradingCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = str("monthly_pnl_calendar"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2
                )
                Text(
                    text = monthNetText,
                    style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                    color = if (monthNet >= 0) colors.profit else colors.loss,
                    maxLines = 2
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.textPrimary)
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    maxLines = 1
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = colors.textPrimary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            calendarWeekHeaders(lang).forEach { h ->
                Text(
                    text = h,
                    style = MonoTypography.Tiny,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (c in 0 until 7) {
                        val slot = r * 7 + c
                        val dayNum = slot - firstDayOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val cell = dayCells[dayNum]
                            val isSelected = selectedDay == dayNum
                            val bg = when {
                                cell == null -> colors.surfaceElevated.copy(alpha = 0.45f)
                                cell.pnlDollar > 0 -> colors.profitContainer
                                cell.pnlDollar < 0 -> colors.lossContainer
                                else -> colors.goldContainer
                            }
                            val fg = when {
                                cell == null -> colors.textMuted
                                cell.pnlDollar > 0 -> colors.profit
                                cell.pnlDollar < 0 -> colors.loss
                                else -> colors.gold
                            }
                            val cellBorder = when {
                                isSelected -> BorderStroke(1.4.dp, colors.gold)
                                cell == null -> null
                                cell.pnlDollar > 0 -> BorderStroke(0.75.dp, colors.profit.copy(alpha = 0.35f))
                                cell.pnlDollar < 0 -> BorderStroke(0.75.dp, colors.loss.copy(alpha = 0.35f))
                                else -> BorderStroke(0.75.dp, colors.gold.copy(alpha = 0.30f))
                            }
                            val dayIndex = dayNum - 1
                            Surface(
                                onClick = { selectedDay = if (isSelected) null else dayNum },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .aspectRatio(0.95f)
                                    .graphicsLayer {
                                        val cellProgress = ((animProgress.value - (dayIndex * 0.012f)) / 0.6f).coerceIn(0f, 1f)
                                        val scale = 0.85f + (0.15f * cellProgress)
                                        alpha = cellProgress
                                        scaleX = scale
                                        scaleY = scale
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = bg,
                                border = cellBorder
                            ) {
                                Column(
                                    modifier = Modifier.padding(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MonoTypography.Tiny.copy(
                                            fontWeight = if (cell != null) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = fg,
                                        maxLines = 1
                                    )
                                    if (cell != null) {
                                        Text(
                                            text = formattedCellValues[dayNum].orEmpty(),
                                            style = MonoTypography.Tiny.copy(fontSize = 8.5.sp),
                                            color = fg,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.surfaceElevated.copy(alpha = 0.65f),
            border = BorderStroke(0.5.dp, colors.border.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = colors.profit, label = str("profit"))
                LegendDot(color = colors.loss, label = str("loss"))
                LegendDot(color = colors.gold, label = str("breakeven"))
            }
        }

        if (selectedDay != null) {
            val cell = dayCells[selectedDay!!]
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(0.5.dp, colors.border.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strFmt("day_month_fmt", selectedDay!!, monthTitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (cell != null) "${Formatters.formatUsd(cell.pnlDollar, true, masked = isPrivacyMode)} (${cell.tradeCount})" else str("no_closed_trades"),
                        style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            cell == null -> colors.textSecondary
                            cell.pnlDollar >= 0 -> colors.profit
                            else -> colors.loss
                        },
                        textAlign = TextAlign.End,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyChartPlaceholder(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceElevated.copy(alpha = 0.55f),
        border = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = LocalTradingColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary, maxLines = 1)
    }
}
