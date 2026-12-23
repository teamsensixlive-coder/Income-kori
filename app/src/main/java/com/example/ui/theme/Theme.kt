package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class IncomeKoriExtendedColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val bkash: Color,
    val nagad: Color,
    val rocket: Color,
    val isDark: Boolean,
)

private val LightExtendedColors = IncomeKoriExtendedColors(
    success = KoriSuccess,
    successContainer = KoriSuccessSoft,
    warning = KoriWarning,
    warningContainer = KoriWarningSoft,
    danger = KoriDanger,
    dangerContainer = KoriDangerSoft,
    info = KoriInfo,
    infoContainer = KoriInfoSoft,
    cardBorder = LightOutline,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    heroStart = KoriPrimaryDark,
    heroEnd = KoriSecondary,
    bkash = BkashColor,
    nagad = NagadColor,
    rocket = RocketColor,
    isDark = false,
)

private val DarkExtendedColors = IncomeKoriExtendedColors(
    success = KoriSuccess,
    successContainer = KoriSuccessSoftDark,
    warning = KoriWarning,
    warningContainer = KoriWarningSoftDark,
    danger = KoriDanger,
    dangerContainer = KoriDangerSoftDark,
    info = KoriInfo,
    infoContainer = KoriInfoSoftDark,
    cardBorder = DarkOutline,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    heroStart = Color(0xFF3E26B8),
    heroEnd = KoriPrimary,
    bkash = BkashColor,
    nagad = NagadColor,
    rocket = RocketColor,
    isDark = true,
)

val LocalKoriColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = KoriPrimary,
    onPrimary = Color.White,
    primaryContainer = KoriPrimarySoft,
    onPrimaryContainer = KoriPrimaryDark,
    secondary = KoriSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1EDFF),
    onSecondaryContainer = KoriPrimaryDark,
    tertiary = KoriSuccess,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = KoriDanger,
    onError = Color.White,
    errorContainer = KoriDangerSoft,
    onErrorContainer = KoriDanger,
)

private val DarkColorScheme = darkColorScheme(
    primary = KoriPrimary,
    onPrimary = Color.White,
    primaryContainer = KoriPrimarySoftDark,
    onPrimaryContainer = Color(0xFFD6CCFF),
    secondary = KoriSecondary,
    onSecondary = Color(0xFF141028),
    secondaryContainer = Color(0xFF28214F),
    onSecondaryContainer = Color(0xFFE3DCFF),
    tertiary = KoriSuccess,
    onTertiary = Color(0xFF062519),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = KoriDanger,
    onError = Color.White,
    errorContainer = KoriDangerSoftDark,
    onErrorContainer = Color(0xFFFFB4C0),
)

val KoriShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun IncomeKoriTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalKoriColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = KoriShapes,
            content = content
        )
    }
}

object KoriTheme {
    val colors: IncomeKoriExtendedColors
        @Composable get() = LocalKoriColors.current
}
