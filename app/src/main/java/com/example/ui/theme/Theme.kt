package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class RupeeFlowExtendedColors(
    val canvas: Color,
    val card: Color,
    val pill: Color,
    val border: Color,
    val accentSoft: Color,
    val accentChipBg: Color,
    val mintChipBg: Color,
    val mintSoftSurface: Color,
    val mintHeroAura: Color,
    val mintAccent: Color,
    val positive: Color,
    val negative: Color,
    val negativeSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val transfer: Color,
    val transferSoft: Color,
    val mutedText: Color,
    val isDark: Boolean
)

val LightExtendedColors = RupeeFlowExtendedColors(
    canvas = LightCanvas,
    card = LightCardSurface,
    pill = LightPillSurface,
    border = LightBorderSubtle,
    accentSoft = OrangeSoftSurface,
    accentChipBg = OrangeChipBg,
    mintChipBg = MintChipBg,
    mintSoftSurface = MintSoftSurface,
    mintHeroAura = OrangeHeroAura,
    mintAccent = OrangePrimaryBright,
    positive = EmeraldPrimary,
    negative = ExpenseCrimson,
    negativeSoft = ExpenseCrimsonSoft,
    warning = WarningAmber,
    warningSoft = WarningAmberSoft,
    transfer = TransferBlue,
    transferSoft = TransferBlueSoft,
    mutedText = LightInkMuted,
    isDark = false
)

val DarkExtendedColors = RupeeFlowExtendedColors(
    canvas = DarkCanvas,
    card = DarkCardSurface,
    pill = DarkPillSurface,
    border = DarkBorderSubtle,
    accentSoft = DarkOrangeSoftSurface,
    accentChipBg = DarkOrangeChipBg,
    mintChipBg = DarkMintChipBg,
    mintSoftSurface = DarkMintSoftSurface,
    mintHeroAura = DarkOrangeSoftSurface,
    mintAccent = DarkOrangePrimary,
    positive = DarkEmeraldPrimary,
    negative = ExpenseCrimsonDark,
    negativeSoft = Color(0xFF3B1A1D),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF3A2D10),
    transfer = Color(0xFF60A5FA),
    transferSoft = Color(0xFF172842),
    mutedText = DarkInkMuted,
    isDark = true
)

val LocalRupeeFlowColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = OrangePrimary,
    onPrimary = Color.White,
    primaryContainer = OrangeChipBg,
    onPrimaryContainer = OrangePrimaryDeep,
    secondary = EmeraldPrimary,
    onSecondary = Color.White,
    secondaryContainer = LightPillSurface,
    onSecondaryContainer = LightInkPrimary,
    tertiary = WarningAmber,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightInkPrimary,
    surface = LightCardSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = LightPillSurface,
    onSurfaceVariant = LightInkSecondary,
    outline = LightBorderSubtle,
    error = ExpenseCrimson,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkOrangePrimary,
    onPrimary = Color(0xFF281004),
    primaryContainer = DarkOrangeChipBg,
    onPrimaryContainer = Color(0xFFFFD8C2),
    secondary = DarkEmeraldPrimary,
    onSecondary = Color(0xFF042611),
    secondaryContainer = DarkPillSurface,
    onSecondaryContainer = DarkInkPrimary,
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF2B1B00),
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkCardSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkPillSurface,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkBorderSubtle,
    error = ExpenseCrimsonDark,
    onError = Color(0xFF3B0B0B)
)

val RupeeFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RupeeFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = Color.Transparent.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalRupeeFlowColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RupeeFlowTypography,
            shapes = RupeeFlowShapes,
            content = content
        )
    }
}

object RupeeFlowThemeTokens {
    val colors: RupeeFlowExtendedColors
        @Composable get() = LocalRupeeFlowColors.current
}
