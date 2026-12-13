package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MtmUpdateEntity
import com.example.data.TradeEntity
import com.example.domain.RiskCalculator
import com.example.ui.Formatters
import com.example.ui.LocalAppLanguage
import com.example.ui.isIndonesian
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoTypography
import kotlin.math.abs
import kotlin.math.roundToInt

private data class MtmChartPoint(
    val label: String,
    val timestampMillis: Long,
    val pnlDollar: Double,
    val pnlR: Double,
    val markPrice: Double,
    val note: String
)

@Composable
fun MtmProgressSection(
    trade: TradeEntity,
    updates: List<MtmUpdateEntity>,
    modifier: Modifier = Modifier,
    chartHeightDp: Int = 136
) {
    val colors = LocalTradingColors.current
    val lang = LocalAppLanguage.current
    val id = isIndonesian(lang)
    val sorted = remember(updates) {
        updates.sortedWith(compareBy<MtmUpdateEntity> { it.timestampMillis }.thenBy { it.id })
    }
    val stats = remember(sorted) { RiskCalculator.computeMtmStats(sorted) }

    val points = remember(trade.openTimeMillis, trade.entryPrice, sorted, lang) {
        buildList {
            add(
                MtmChartPoint(
                    label = "Entry",
                    timestampMillis = trade.openTimeMillis,
                    pnlDollar = 0.0,
                    pnlR = 0.0,
                    markPrice = trade.entryPrice,
                    note = if (id) "Posisi dibuka" else "Position opened"
                )
            )
            sorted.forEachIndexed { idx, u ->
                add(
                    MtmChartPoint(
                        label = "MTM #${idx + 1}",
                        timestampMillis = u.timestampMillis,
                        pnlDollar = u.unrealizedPnlDollar,
                        pnlR = u.unrealizedPnlR,
                        markPrice = u.markPrice,
                        note = u.note
                    )
                )
            }
        }
    }

    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val activePoint = selectedIdx?.let { points.getOrNull(it) } ?: points.lastOrNull()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ShowChart,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (id) "Progres Mark-to-Market" else "Mark-to-Market Progress",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (sorted.isEmpty()) {
                            if (id) "Belum ada snapshot dicatat" else "No snapshots logged yet"
                        } else {
                            if (id) {
                                "${sorted.size} snapshot MTM"
                            } else {
                                "${sorted.size} MTM snapshot${if (sorted.size == 1) "" else "s"}"
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (activePoint != null && sorted.isNotEmpty()) {
                    val activeColor = when {
                        activePoint.pnlDollar > 0.0 -> colors.profit
                        activePoint.pnlDollar < 0.0 -> colors.loss
                        else -> colors.gold
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = Formatters.formatUsd(activePoint.pnlDollar, showSign = true),
                            style = MonoTypography.Small.copy(fontWeight = FontWeight.Bold),
                            color = activeColor,
                            maxLines = 1
                        )
                        Text(
                            text = Formatters.formatR(activePoint.pnlR),
                            style = MonoTypography.Tiny,
                            color = activeColor.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }
            }

            if (points.size >= 2) {
                val minVal = minOf(0.0, points.minOf { it.pnlDollar })
                val maxVal = maxOf(0.0, points.maxOf { it.pnlDollar })
                val rawSpan = (maxVal - minVal).takeIf { it > 0.0 }
                    ?: abs(points.last().pnlDollar).coerceAtLeast(10.0)
                val padMin = minVal - rawSpan * 0.18
                val padMax = maxVal + rawSpan * 0.18
                val span = (padMax - padMin).coerceAtLeast(1.0)

                val latestPnl = points.last().pnlDollar
                val lineColor = when {
                    latestPnl > 0.0 -> colors.profit
                    latestPnl < 0.0 -> colors.loss
                    else -> colors.gold
                }
                val zeroLineColor = colors.textMuted.copy(alpha = 0.55f)
                val gridLineColor = colors.border.copy(alpha = 0.45f)
                val surfaceBg = colors.surface
                val goldColor = colors.gold
                val profitColor = colors.profit
                val lossColor = colors.loss

                val animProgress = remember(trade.id) { Animatable(0f) }
                LaunchedEffect(trade.id) {
                    animProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
                    )
                }

                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeightDp.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val leftPad = 10.dp.toPx()
                                val rightPad = 10.dp.toPx()
                                val usableW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                                val stepX = usableW / (points.size - 1).coerceAtLeast(1)
                                val idx = ((offset.x - leftPad) / stepX).roundToInt().coerceIn(0, points.lastIndex)
                                selectedIdx = idx
                            }
                        }
                        .drawWithCache {
                            val leftPad = 10.dp.toPx()
                            val rightPad = 10.dp.toPx()
                            val topPad = 10.dp.toPx()
                            val bottomPad = 10.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                            val endX = size.width - rightPad
                            val bottomY = size.height - bottomPad

                            fun yFor(value: Double): Float {
                                val norm = ((value - padMin) / span).toFloat().coerceIn(0f, 1f)
                                return topPad + chartH * (1f - norm)
                            }

                            val zeroY = yFor(0.0)
                            val gridStrokePx = 1.dp.toPx()
                            val zeroStrokePx = 1.2.dp.toPx()
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                            val coords = Array(points.size) { idx ->
                                val x = leftPad + (chartW * idx / (points.size - 1).coerceAtLeast(1))
                                Offset(x, yFor(points[idx].pnlDollar))
                            }

                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    lineTo(coords[i].x, coords[i].y)
                                }
                            }

                            val areaPath = Path().apply {
                                addPath(linePath)
                                lineTo(coords.last().x, zeroY)
                                lineTo(coords.first().x, zeroY)
                                close()
                            }

                            val areaBrush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.03f)),
                                startY = topPad,
                                endY = bottomY
                            )

                            val lineStroke = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )

                            val outerHaloPx = 9.dp.toPx()
                            val midRingPx = 5.dp.toPx()
                            val innerDotPx = 3.5.dp.toPx()
                            val normalDotPx = 3.dp.toPx()

                            onDrawBehind {
                                // Subtle top & bottom reference hairlines
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(leftPad, topPad),
                                    end = Offset(endX, topPad),
                                    strokeWidth = gridStrokePx
                                )
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(leftPad, bottomY),
                                    end = Offset(endX, bottomY),
                                    strokeWidth = gridStrokePx
                                )

                                // Dashed $0 breakeven baseline
                                drawLine(
                                    color = zeroLineColor,
                                    start = Offset(leftPad, zeroY),
                                    end = Offset(endX, zeroY),
                                    strokeWidth = zeroStrokePx,
                                    pathEffect = dashEffect
                                )

                                clipRect(right = size.width * animProgress.value) {
                                    drawPath(path = areaPath, brush = areaBrush)
                                    drawPath(path = linePath, color = lineColor, style = lineStroke)

                                    val highlightIdx = selectedIdx ?: coords.lastIndex
                                    for (idx in coords.indices) {
                                        val pt = coords[idx]
                                        val ptColor = when {
                                            idx == 0 -> goldColor
                                            points[idx].pnlDollar > 0.0 -> profitColor
                                            points[idx].pnlDollar < 0.0 -> lossColor
                                            else -> goldColor
                                        }
                                        if (idx == highlightIdx) {
                                            drawCircle(
                                                color = ptColor.copy(alpha = 0.25f),
                                                radius = outerHaloPx,
                                                center = pt
                                            )
                                            drawCircle(
                                                color = surfaceBg,
                                                radius = midRingPx,
                                                center = pt
                                            )
                                            drawCircle(
                                                color = ptColor,
                                                radius = innerDotPx,
                                                center = pt
                                            )
                                        } else {
                                            drawCircle(
                                                color = ptColor,
                                                radius = normalDotPx,
                                                center = pt
                                            )
                                        }
                                    }
                                }
                            }
                        }
                )

                // Unified Mark/Source + 3-Column Metrics Box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (activePoint != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                activePoint.pnlDollar > 0 -> colors.profit
                                                activePoint.pnlDollar < 0 -> colors.loss
                                                else -> colors.gold
                                            }
                                        )
                                )
                                Spacer(Modifier.width(7.dp))
                                val markInfo = if (activePoint.markPrice > 0.0) {
                                    "Mark ${Formatters.formatPrice(activePoint.markPrice)}"
                                } else {
                                    activePoint.label
                                }
                                val noteSuffix = if (activePoint.note.isNotBlank()) " · ${activePoint.note}" else ""
                                Text(
                                    text = "$markInfo$noteSuffix",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            HorizontalDivider(
                                thickness = 1.dp,
                                color = Color.White.copy(alpha = 0.06f)
                            )
                        }

                        // MFE / MAE / Latest 3-column summary
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            val latest = stats.latest
                            MtmMiniMetric(
                                label = if (id) "MTM Terakhir" else "Latest MTM",
                                value = latest?.let { Formatters.formatUsd(it.unrealizedPnlDollar, true) } ?: "—",
                                subValue = latest?.let { Formatters.formatR(it.unrealizedPnlR) } ?: "",
                                color = when {
                                    (latest?.unrealizedPnlDollar ?: 0.0) > 0.0 -> colors.profit
                                    (latest?.unrealizedPnlDollar ?: 0.0) < 0.0 -> colors.loss
                                    else -> colors.gold
                                },
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = Color.White.copy(alpha = 0.06f)
                            )
                            MtmMiniMetric(
                                label = if (id) "Puncak (MFE)" else "Peak (MFE)",
                                value = Formatters.formatUsd(stats.peakMfeDollar, showSign = stats.peakMfeDollar != 0.0),
                                subValue = Formatters.formatR(stats.peakMfeR),
                                color = colors.profit,
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = Color.White.copy(alpha = 0.06f)
                            )
                            MtmMiniMetric(
                                label = if (id) "DD Maks (MAE)" else "Max DD (MAE)",
                                value = Formatters.formatUsd(stats.maxMaeDollar, showSign = stats.maxMaeDollar != 0.0),
                                subValue = Formatters.formatR(stats.maxMaeR),
                                color = if (stats.maxMaeDollar < 0.0) colors.loss else colors.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MtmMiniMetric(
    label: String,
    value: String,
    subValue: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    Column(
        modifier = modifier
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MonoTypography.Tiny.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subValue.isNotBlank()) {
            Text(
                text = subValue,
                style = MonoTypography.Tiny,
                color = color.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
