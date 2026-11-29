package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Neutral Obsidian Monochrome Palette (Default)
val DarkBackground = Color(0xFF09090B)
val DarkSurface = Color(0xFF141417)
val DarkSurfaceElevated = Color(0xFF1D1D22)
val DarkSurfaceHigh = Color(0xFF25252B)
val DarkDockSurface = Color(0xFF141417)
val DarkDockBorder = Color(0x14FFFFFF)
val DarkDockActivePill = Color(0xFF25252B)
val DarkFloatingTopBarSurface = Color(0xDD141417)
val DarkFloatingBottomBarSurface = Color(0xE0141417)
val DarkFloatingBarBorder = Color(0x1EFFFFFF)
val DarkSnackbarSurface = Color(0xEE1A1A20)
val DarkSnackbarBorder = Color(0x24FFFFFF)
val DarkPillSurface = Color(0xFF101013)
val DarkBorder = Color(0x14FFFFFF)
val DarkTextPrimary = Color(0xFFF4F4F5)
val DarkTextSecondary = Color(0xFFA1A1AA)
val DarkTextMuted = Color(0xFF71717A)
val DarkOnAccent = Color(0xFF090B0E)

val DarkProfit = Color(0xFF10B981)
val DarkProfitContainer = Color(0x1A10B981)
val DarkLoss = Color(0xFFF43F5E)
val DarkLossContainer = Color(0x1AF43F5E)
val DarkGold = Color(0xFFF4F4F5)
val DarkGoldContainer = Color(0x1FFFFFFF)
val DarkWarning = Color(0xFFF59E0B)

// Light Minimalist Executive Palette
val LightBackground = Color(0xFFF4F6F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFEEF2F7)
val LightSurfaceHigh = Color(0xFFE2E8F0)
val LightBorder = Color(0xFFD8E0EA)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF526071)
val LightTextMuted = Color(0xFF94A3B8)

val LightProfit = Color(0xFF059669)
val LightProfitContainer = Color(0x1F059669)
val LightLoss = Color(0xFFE11D48)
val LightLossContainer = Color(0x1FE11D48)
val LightGold = Color(0xFFD97706)
val LightGoldContainer = Color(0x1FD97706)
val LightWarning = Color(0xFFD97706)

// Cohesive Balanced Chart Palette
val ChartEmerald = Color(0xFF10B981)
val ChartCyan = Color(0xFF38BDF8)
val ChartAmber = Color(0xFFF59E0B)
val ChartZinc = Color(0xFFA1A1AA)
val ChartTeal = Color(0xFF2DD4BF)
val ChartCrimson = Color(0xFFF43F5E)
val ChartIndigo = Color(0xFF818CF8)
val ChartOrange = Color(0xFFFB923C)

val LightChartEmerald = Color(0xFF10B981)
val LightChartCrimson = Color(0xFFF43F5E)
val LightChartGold = Color(0xFFF59E0B)
val LightChartCyan = Color(0xFF0EA5E9)
val LightChartViolet = Color(0xFF818CF8)
val LightChartOrange = Color(0xFFF97316)
val LightChartTeal = Color(0xFF14B8A6)
val LightChartZinc = Color(0xFF64748B)

@Immutable
data class TradingColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val dockSurface: Color,
    val dockBorder: Color,
    val dockActivePill: Color,
    val floatingTopBarSurface: Color,
    val floatingBottomBarSurface: Color,
    val floatingBarBorder: Color,
    val snackbarSurface: Color,
    val snackbarBorder: Color,
    val pillSurface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val onAccent: Color,
    val profit: Color,
    val profitContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val gold: Color,
    val goldContainer: Color,
    val warning: Color,
    val chartPalette: List<Color>
)

val DarkTradingColors = TradingColors(
    isDark = true,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    dockSurface = DarkDockSurface,
    dockBorder = DarkDockBorder,
    dockActivePill = DarkDockActivePill,
    floatingTopBarSurface = DarkFloatingTopBarSurface,
    floatingBottomBarSurface = DarkFloatingBottomBarSurface,
    floatingBarBorder = DarkFloatingBarBorder,
    snackbarSurface = DarkSnackbarSurface,
    snackbarBorder = DarkSnackbarBorder,
    pillSurface = DarkPillSurface,
    border = DarkBorder,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    onAccent = DarkOnAccent,
    profit = DarkProfit,
    profitContainer = DarkProfitContainer,
    loss = DarkLoss,
    lossContainer = DarkLossContainer,
    gold = DarkGold,
    goldContainer = DarkGoldContainer,
    warning = DarkWarning,
    chartPalette = listOf(
        ChartEmerald,
        ChartCyan,
        ChartAmber,
        ChartZinc,
        ChartTeal,
        ChartCrimson,
        ChartIndigo,
        ChartOrange
    )
)

val LightTradingColors = TradingColors(
    isDark = false,
    background = LightBackground,
    surface = LightSurface,
    surfaceElevated = LightSurfaceElevated,
    dockSurface = LightSurface,
    dockBorder = LightBorder,
    dockActivePill = LightSurfaceHigh,
    floatingTopBarSurface = LightSurface.copy(alpha = 0.87f),
    floatingBottomBarSurface = LightSurface.copy(alpha = 0.88f),
    floatingBarBorder = LightBorder,
    snackbarSurface = LightSurface.copy(alpha = 0.94f),
    snackbarBorder = LightBorder,
    pillSurface = LightSurfaceElevated,
    border = LightBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    onAccent = Color.White,
    profit = LightProfit,
    profitContainer = LightProfitContainer,
    loss = LightLoss,
    lossContainer = LightLossContainer,
    gold = LightGold,
    goldContainer = LightGoldContainer,
    warning = LightWarning,
    chartPalette = listOf(
        LightChartEmerald,
        LightChartCyan,
        LightChartGold,
        LightChartZinc,
        LightChartTeal,
        LightChartCrimson,
        LightChartViolet,
        LightChartOrange
    )
)

val LocalTradingColors = staticCompositionLocalOf { DarkTradingColors }
