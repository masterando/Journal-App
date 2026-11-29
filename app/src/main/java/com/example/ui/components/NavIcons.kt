package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.MainTab
import com.example.ui.theme.LocalTradingColors

@Composable
fun TabNavIcon(
    tab: MainTab,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val scaleState = animateFloatAsState(
        targetValue = if (selected) 1.1f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "nav_tab_icon_scale"
    )
    val animatedModifier = modifier.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }

    when (tab) {
        MainTab.RULES -> RulesTabIcon(
            selected = selected,
            contentDescription = tab.label,
            modifier = animatedModifier
        )

        MainTab.FUTURE -> FutureTabIcon(
            selected = selected,
            contentDescription = tab.label,
            modifier = animatedModifier
        )

        MainTab.SPOT -> SpotTabIcon(
            selected = selected,
            contentDescription = tab.label,
            modifier = animatedModifier
        )

        MainTab.RECAP -> RecapTabIcon(
            selected = selected,
            contentDescription = tab.label,
            modifier = animatedModifier
        )
    }
}

/**
 * Custom Rules icon: solid rounded clipboard/notepad with top pill clip,
 * curved collar cutout, and 6 evenly spaced horizontal line cutouts.
 */
@Composable
fun RulesTabIcon(
    selected: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val tint = if (selected) colors.gold else colors.textSecondary

    Canvas(
        modifier = modifier
            .size(24.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val u = size.minDimension / 24f

        // 1. Main rounded notepad body
        val boardPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 4.6f * u,
                    top = 4.3f * u,
                    right = 19.4f * u,
                    bottom = 21.6f * u,
                    cornerRadius = CornerRadius(2.5f * u, 2.5f * u)
                )
            )
        }

        // 2. True transparent cutouts: top clip collar gap + 6 horizontal checklist lines
        val cutoutsPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 8.4f * u,
                    top = 2.0f * u,
                    right = 15.6f * u,
                    bottom = 5.7f * u,
                    cornerRadius = CornerRadius(1.85f * u, 1.85f * u)
                )
            )
            val lineHeight = 0.95f * u
            val lineSpacing = 2.05f * u
            val startY = 7.8f * u
            val lineRadius = CornerRadius(0.48f * u, 0.48f * u)
            for (i in 0 until 6) {
                val topY = startY + i * lineSpacing
                addRoundRect(
                    RoundRect(
                        left = 7.4f * u,
                        top = topY,
                        right = 16.6f * u,
                        bottom = topY + lineHeight,
                        cornerRadius = lineRadius
                    )
                )
            }
        }

        val finalBoard = Path.combine(PathOperation.Difference, boardPath, cutoutsPath)
        drawPath(path = finalBoard, color = tint)

        // 3. Top center pill clip
        drawRoundRect(
            color = tint,
            topLeft = Offset(9.3f * u, 2.6f * u),
            size = Size(5.4f * u, 2.2f * u),
            cornerRadius = CornerRadius(1.1f * u, 1.1f * u)
        )
    }
}

/**
 * Custom Spot icon: diagonal upward-right arrow flanked by two hollow diamonds.
 */
@Composable
fun SpotTabIcon(
    selected: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val tint = if (selected) colors.gold else colors.textSecondary

    Canvas(
        modifier = modifier
            .size(24.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val u = size.minDimension / 24f
        val strokeW = (if (selected) 2.2f else 1.95f) * u
        val diamondStrokeW = (if (selected) 2.0f else 1.85f) * u

        // Diagonal arrow shaft (bottom-left to top-right)
        drawLine(
            color = tint,
            start = Offset(5.2f * u, 18.8f * u),
            end = Offset(18.6f * u, 5.4f * u),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Arrowhead (right-angle top-right chevron)
        val headPath = Path().apply {
            moveTo(12.2f * u, 5.4f * u)
            lineTo(18.6f * u, 5.4f * u)
            lineTo(18.6f * u, 11.8f * u)
        }
        drawPath(
            path = headPath,
            color = tint,
            style = Stroke(
                width = strokeW,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Upper-left hollow diamond
        val topLeftDiamond = Path().apply {
            val cx = 8.1f * u
            val cy = 8.1f * u
            val r = 2.75f * u
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(
            path = topLeftDiamond,
            color = tint,
            style = Stroke(width = diamondStrokeW, join = StrokeJoin.Miter)
        )

        // Lower-right hollow diamond
        val bottomRightDiamond = Path().apply {
            val cx = 15.9f * u
            val cy = 15.9f * u
            val r = 2.75f * u
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(
            path = bottomRightDiamond,
            color = tint,
            style = Stroke(width = diamondStrokeW, join = StrokeJoin.Miter)
        )
    }
}

/**
 * Custom Futures icon: folded perpetual contract document with left curl flap,
 * circular coin emblem with diamond center, and bottom horizontal bar.
 */
@Composable
fun FutureTabIcon(
    selected: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val sheetColor = if (selected) colors.gold else colors.textSecondary
    val flapColor = if (selected) colors.textSecondary else colors.textMuted.copy(alpha = 0.72f)
    val detailColor = if (selected) colors.textSecondary else colors.surface

    Canvas(
        modifier = modifier
            .size(24.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val u = size.minDimension / 24f

        // 1. Left curled flap (bottom-left folded edge)
        val flapPath = Path().apply {
            moveTo(3.6f * u, 11.4f * u)
            lineTo(8.4f * u, 11.4f * u)
            lineTo(8.4f * u, 20.6f * u)
            lineTo(6.1f * u, 20.6f * u)
            arcTo(
                rect = Rect(3.6f * u, 15.6f * u, 8.6f * u, 20.6f * u),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(path = flapPath, color = flapColor)

        // 2. Main contract sheet (right page with rounded bottom-right corner)
        val sheetPath = Path().apply {
            moveTo(8.0f * u, 3.4f * u)
            lineTo(20.4f * u, 3.4f * u)
            lineTo(20.4f * u, 17.8f * u)
            arcTo(
                rect = Rect(14.8f * u, 15.0f * u, 20.4f * u, 20.6f * u),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            lineTo(6.1f * u, 20.6f * u)
            // Subtle inner fold curve where the main sheet meets the left flap
            quadraticTo(8.0f * u, 20.6f * u, 8.0f * u, 18.6f * u)
            close()
        }
        drawPath(path = sheetPath, color = sheetColor)

        // 3. Circular coin emblem in upper half of contract sheet
        val coinCenter = Offset(14.3f * u, 10.0f * u)
        drawCircle(
            color = detailColor,
            radius = 3.75f * u,
            center = coinCenter
        )

        // 4. Center 4-point diamond inside the circular emblem
        val centerDiamond = Path().apply {
            val r = 1.65f * u
            moveTo(coinCenter.x, coinCenter.y - r)
            lineTo(coinCenter.x + r, coinCenter.y)
            lineTo(coinCenter.x, coinCenter.y + r)
            lineTo(coinCenter.x - r, coinCenter.y)
            close()
        }
        drawPath(path = centerDiamond, color = sheetColor)

        // 5. Horizontal bar near bottom of contract sheet
        drawRoundRect(
            color = detailColor,
            topLeft = Offset(10.6f * u, 15.8f * u),
            size = Size(7.4f * u, 2.0f * u),
            cornerRadius = CornerRadius(0.75f * u, 0.75f * u)
        )
    }
}

/**
 * Custom Recap icon: 3-column vertical bar chart (short left, tall center, medium right)
 * with dual-tone upper highlight and lower muted base segments.
 */
@Composable
fun RecapTabIcon(
    selected: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTradingColors.current
    val upperColor = if (selected) colors.gold else colors.textPrimary.copy(alpha = 0.72f)
    val lowerColor = if (selected) colors.textSecondary else colors.textMuted

    Canvas(
        modifier = modifier
            .size(24.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val u = size.minDimension / 24f
        val barWidth = 3.8f * u
        val baseline = 20.0f * u
        val radius = CornerRadius(0.5f * u, 0.5f * u)

        fun drawDualToneBar(leftX: Float, topY: Float, splitY: Float) {
            // Lower base segment
            drawRoundRect(
                color = lowerColor,
                topLeft = Offset(leftX, splitY),
                size = Size(barWidth, baseline - splitY),
                cornerRadius = radius
            )
            // Upper highlight segment
            drawRoundRect(
                color = upperColor,
                topLeft = Offset(leftX, topY),
                size = Size(barWidth, splitY - topY),
                cornerRadius = radius
            )
        }

        // Left bar (short)
        drawDualToneBar(leftX = 4.3f * u, topY = 11.4f * u, splitY = 17.4f * u)
        // Center bar (tallest)
        drawDualToneBar(leftX = 10.1f * u, topY = 4.0f * u, splitY = 11.6f * u)
        // Right bar (medium)
        drawDualToneBar(leftX = 15.9f * u, topY = 8.6f * u, splitY = 15.6f * u)
    }
}
