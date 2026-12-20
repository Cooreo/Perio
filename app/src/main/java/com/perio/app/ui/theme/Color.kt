package com.perio.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Core brand palette
val CobaltTopLight = Color(0xFF0B63E5)
val CobaltMidLight = Color(0xFF3F8EF5)
val SkyBottomLight = Color(0xFFA8D2FF)

val NavyTopDark = Color(0xFF061838)
val NavyMidDark = Color(0xFF0D2C5C)
val InkBottomDark = Color(0xFF173A6B)

// Surfaces
val PureWhite = Color(0xFFFFFFFF)
val SoftScreenLight = Color(0xFFF6F8FB)
val RowSurfaceLight = Color(0xFFF1F3F6)
val SoftBorderLight = Color(0xFFE6EAF0)

val DeepNavySurfaceDark = Color(0xFF11161D)
val SoftScreenDark = Color(0xFF0B0F15)
val RowSurfaceDark = Color(0xFF1A222D)
val SoftBorderDark = Color(0xFF253142)

// Text / Ink
val InkPrimaryLight = Color(0xFF0E0E10)
val InkSecondaryLight = Color(0xFF626A77)
val InkPrimaryDark = Color(0xFFF3F6FA)
val InkSecondaryDark = Color(0xFF97A4B6)

// Interactive tokens
val PrimaryBlackPill = Color(0xFF0E0E10)
val PillSelectedFillLight = Color(0xFFCFE6FF)
val PillSelectedBorderLight = Color(0xFF2C7EF0)
val PillSelectedFillDark = Color(0xFF1F4475)
val PillSelectedBorderDark = Color(0xFF6BB1FF)

// Accents — strictly scoped per design system
// Rose: ONLY for period-related markers (calendar, week strip, current cycle highlight)
val PeriodRose = Color(0xFFFF6B81)
// Mint: ONLY for the glow in the final onboarding animation
val OnboardingMint = Color(0xFF2FE3A5)

@Immutable
data class PerioColors(
    val isDark: Boolean,
    val gradientTop: Color,
    val gradientMid: Color,
    val gradientBottom: Color,
    val surface: Color,
    val screenBackground: Color,
    val rowBackground: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val onGradientPrimary: Color,
    val onGradientSecondary: Color,
    val primaryPillContainer: Color,
    val primaryPillContent: Color,
    val pillSelectedFill: Color,
    val pillSelectedBorder: Color,
    val dashedBorderOnLight: Color,
    val dashedBorderOnGradient: Color,
    val periodRose: Color,
    val onboardingMint: Color,
    val navBarContainer: Color,
    val cancelButtonContainer: Color,
    val cancelButtonContent: Color,
)

val LightPerioColors = PerioColors(
    isDark = false,
    gradientTop = CobaltTopLight,
    gradientMid = CobaltMidLight,
    gradientBottom = SkyBottomLight,
    surface = PureWhite,
    screenBackground = SoftScreenLight,
    rowBackground = RowSurfaceLight,
    cardBorder = SoftBorderLight,
    textPrimary = InkPrimaryLight,
    textSecondary = InkSecondaryLight,
    onGradientPrimary = PureWhite,
    onGradientSecondary = PureWhite.copy(alpha = 0.72f),
    primaryPillContainer = PrimaryBlackPill,
    primaryPillContent = PureWhite,
    pillSelectedFill = PillSelectedFillLight,
    pillSelectedBorder = PillSelectedBorderLight,
    dashedBorderOnLight = InkPrimaryLight.copy(alpha = 0.30f),
    dashedBorderOnGradient = PureWhite.copy(alpha = 0.60f),
    periodRose = PeriodRose,
    onboardingMint = OnboardingMint,
    navBarContainer = PrimaryBlackPill,
    cancelButtonContainer = PureWhite,
    cancelButtonContent = InkPrimaryLight,
)

val DarkPerioColors = PerioColors(
    isDark = true,
    gradientTop = NavyTopDark,
    gradientMid = NavyMidDark,
    gradientBottom = InkBottomDark,
    surface = DeepNavySurfaceDark,
    screenBackground = SoftScreenDark,
    rowBackground = RowSurfaceDark,
    cardBorder = SoftBorderDark,
    textPrimary = InkPrimaryDark,
    textSecondary = InkSecondaryDark,
    onGradientPrimary = PureWhite,
    onGradientSecondary = PureWhite.copy(alpha = 0.70f),
    primaryPillContainer = PrimaryBlackPill,
    primaryPillContent = PureWhite,
    pillSelectedFill = PillSelectedFillDark,
    pillSelectedBorder = PillSelectedBorderDark,
    dashedBorderOnLight = InkPrimaryDark.copy(alpha = 0.30f),
    dashedBorderOnGradient = PureWhite.copy(alpha = 0.55f),
    periodRose = PeriodRose,
    onboardingMint = OnboardingMint,
    navBarContainer = Color(0xFF0A0D12),
    cancelButtonContainer = Color(0xFF1E2733),
    cancelButtonContent = PureWhite,
)
