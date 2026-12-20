package com.perio.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class ThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

val LocalPerioColors = staticCompositionLocalOf { LightPerioColors }

object PerioThemeTokens {
    val colors: PerioColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPerioColors.current
}

private val LightMaterialColorScheme = lightColorScheme(
    primary = CobaltTopLight,
    onPrimary = PureWhite,
    secondary = CobaltMidLight,
    onSecondary = PureWhite,
    background = SoftScreenLight,
    onBackground = InkPrimaryLight,
    surface = PureWhite,
    onSurface = InkPrimaryLight,
    surfaceVariant = RowSurfaceLight,
    onSurfaceVariant = InkSecondaryLight,
    outline = SoftBorderLight,
)

private val DarkMaterialColorScheme = darkColorScheme(
    primary = CobaltMidLight,
    onPrimary = PureWhite,
    secondary = SkyBottomLight,
    onSecondary = InkPrimaryLight,
    background = SoftScreenDark,
    onBackground = InkPrimaryDark,
    surface = DeepNavySurfaceDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = RowSurfaceDark,
    onSurfaceVariant = InkSecondaryDark,
    outline = SoftBorderDark,
)

@Composable
fun PerioTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val perioColors = if (useDark) DarkPerioColors else LightPerioColors
    val materialScheme = if (useDark) DarkMaterialColorScheme else LightMaterialColorScheme

    CompositionLocalProvider(LocalPerioColors provides perioColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = PerioTypography,
            content = content,
        )
    }
}
