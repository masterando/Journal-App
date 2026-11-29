package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val DarkColorScheme = darkColorScheme(
    primary = DarkGold,
    onPrimary = DarkOnAccent,
    primaryContainer = DarkGoldContainer,
    onPrimaryContainer = DarkGold,
    secondary = DarkProfit,
    onSecondary = DarkOnAccent,
    secondaryContainer = DarkProfitContainer,
    onSecondaryContainer = DarkProfit,
    tertiary = ChartCyan,
    onTertiary = DarkOnAccent,
    error = DarkLoss,
    onError = Color.White,
    errorContainer = DarkLossContainer,
    onErrorContainer = DarkLoss,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkBorder,
    outlineVariant = Color(0x0DFFFFFF)
)

private val LightColorScheme = lightColorScheme(
    primary = LightGold,
    onPrimary = Color.White,
    primaryContainer = LightGoldContainer,
    onPrimaryContainer = LightGold,
    secondary = LightProfit,
    onSecondary = Color.White,
    secondaryContainer = LightProfitContainer,
    onSecondaryContainer = LightProfit,
    tertiary = LightChartCyan,
    onTertiary = Color.White,
    error = LightLoss,
    onError = Color.White,
    errorContainer = LightLossContainer,
    onErrorContainer = LightLoss,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightBorder,
    outlineVariant = Color(0xFFE5EAF2)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TradeLedgerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val tradingColors = if (darkTheme) DarkTradingColors else LightTradingColors

    CompositionLocalProvider(LocalTradingColors provides tradingColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
