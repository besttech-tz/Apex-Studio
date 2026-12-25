package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(
    val id: String,
    val label: String
) {
    SYSTEM("SYSTEM", "System"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromId(raw: String?): AppThemeMode =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: DARK
    }
}

data class ApexColorPalette(
    val isDark: Boolean,
    val homeBackground: Color,
    val pureWhiteCard: Color,
    val softCardSurface: Color,
    val softPillSurface: Color,
    val innerFrameSurface: Color,
    val softSurfaceTint: Color,
    val neutralToggleTrack: Color,
    val textPrimarySlate: Color,
    val textSecondarySlate: Color,
    val textMutedSlate: Color,
    val onInvertedInk: Color,
    val subtleDivider: Color,
    val cardBorderLight: Color,
    val innerFrameBorder: Color,
    val hairlineBorderStrong: Color,
    val primaryActionBlue: Color,
    val royalBlueDark: Color,
    val royalBlueLight: Color,
    val timerAmberLight: Color,
    val energeticOrangeLight: Color,
    val emeraldSuccessLight: Color,
    val hazardCrimsonDim: Color
)

val LightApexPalette = ApexColorPalette(
    isDark = false,
    homeBackground = Color(0xFFF3F5F8),
    pureWhiteCard = Color(0xFFFFFFFF),
    softCardSurface = Color(0xFFE6EBF2),
    softPillSurface = Color(0xFFE2E8F0),
    innerFrameSurface = Color(0xFFF8FAFC),
    softSurfaceTint = Color(0xFFF1F5F9),
    neutralToggleTrack = Color(0xFFE2E8F0),
    textPrimarySlate = Color(0xFF0F172A),
    textSecondarySlate = Color(0xFF475569),
    textMutedSlate = Color(0xFF64748B),
    onInvertedInk = Color(0xFFFFFFFF),
    subtleDivider = Color(0xFFE2E8F0),
    cardBorderLight = Color(0xFFE2E8F0),
    innerFrameBorder = Color(0xFFE2E8F0),
    hairlineBorderStrong = Color(0xFFCBD5E1),
    primaryActionBlue = Color(0xFF2563EB),
    royalBlueDark = Color(0xFF1D4ED8),
    royalBlueLight = Color(0xFFDBEAFE),
    timerAmberLight = Color(0xFFFEF3C7),
    energeticOrangeLight = Color(0xFFFFEDE8),
    emeraldSuccessLight = Color(0xFFD1FAE5),
    hazardCrimsonDim = Color(0xFFFEE2E2)
)

// Flagship Matte Obsidian + Elevated Carbon Studio + Whisper-Thin Hairline Borders + Alabaster Ink
val DarkApexPalette = ApexColorPalette(
    isDark = true,
    homeBackground = Color(0xFF06080C),
    pureWhiteCard = Color(0xFF0F131B),
    softCardSurface = Color(0xFF151B26),
    softPillSurface = Color(0xFF1A2230),
    innerFrameSurface = Color(0xFF131823),
    softSurfaceTint = Color(0xFF0B0E15),
    neutralToggleTrack = Color(0xFF1B2331),
    textPrimarySlate = Color(0xFFF3F6FA),
    textSecondarySlate = Color(0xFF8E99AB),
    textMutedSlate = Color(0xFF606B7D),
    onInvertedInk = Color(0xFF06080C),
    subtleDivider = Color(0xFF181F2C),
    cardBorderLight = Color(0xFF1C2433),
    innerFrameBorder = Color(0xFF212A3B),
    hairlineBorderStrong = Color(0xFF2E3A4E),
    primaryActionBlue = Color(0xFF3B82F6),
    royalBlueDark = Color(0xFF93C5FD),
    royalBlueLight = Color(0xFF14223B),
    timerAmberLight = Color(0xFF261D0D),
    energeticOrangeLight = Color(0xFF2B180F),
    emeraldSuccessLight = Color(0xFF0B241B),
    hazardCrimsonDim = Color(0xFF2B1217)
)

object ApexThemeState {
    var activePalette: ApexColorPalette by mutableStateOf(DarkApexPalette)
}

val IsApexDarkTheme: Boolean
    get() = ApexThemeState.activePalette.isDark

// Reactive Canvas & Surface Tokens
val HomeBackground: Color
    get() = ApexThemeState.activePalette.homeBackground
val PureWhiteCard: Color
    get() = ApexThemeState.activePalette.pureWhiteCard
val SoftCardSurface: Color
    get() = ApexThemeState.activePalette.softCardSurface
val SoftPillSurface: Color
    get() = ApexThemeState.activePalette.softPillSurface

// Unified Primary Action Color — Reserved EXCLUSIVELY for Primary Progression CTAs
val PrimaryActionBlue: Color
    get() = ApexThemeState.activePalette.primaryActionBlue
val RoyalBlue: Color
    get() = ApexThemeState.activePalette.primaryActionBlue
val RoyalBlueDark: Color
    get() = ApexThemeState.activePalette.royalBlueDark
val CrispRoyalBlue: Color
    get() = ApexThemeState.activePalette.primaryActionBlue
val RoyalBlueLight: Color
    get() = ApexThemeState.activePalette.royalBlueLight

// Functional Status Accents
val TimerAmber = Color(0xFFFF9F0A)
val TimerAmberLight: Color
    get() = ApexThemeState.activePalette.timerAmberLight
val EnergeticOrange = Color(0xFFEA580C)
val EnergeticOrangeLight: Color
    get() = ApexThemeState.activePalette.energeticOrangeLight
val EmeraldSuccess = Color(0xFF10B981)
val EmeraldSuccessLight: Color
    get() = ApexThemeState.activePalette.emeraldSuccessLight
val CoralRed = Color(0xFFEF4444)

// Quiet Neutral Typography, Secondary Controls & Hairline Borders
val TextPrimarySlate: Color
    get() = ApexThemeState.activePalette.textPrimarySlate
val TextSecondarySlate: Color
    get() = ApexThemeState.activePalette.textSecondarySlate
val TextMutedSlate: Color
    get() = ApexThemeState.activePalette.textMutedSlate
val OnInvertedInk: Color
    get() = ApexThemeState.activePalette.onInvertedInk
val SubtleDivider: Color
    get() = ApexThemeState.activePalette.subtleDivider
val CardBorderLight: Color
    get() = ApexThemeState.activePalette.cardBorderLight
val InnerFrameSurface: Color
    get() = ApexThemeState.activePalette.innerFrameSurface
val InnerFrameBorder: Color
    get() = ApexThemeState.activePalette.innerFrameBorder
val NeutralToggleTrack: Color
    get() = ApexThemeState.activePalette.neutralToggleTrack
val RoyalBlueSoft: Color
    get() = ApexThemeState.activePalette.royalBlueLight
val EnergeticOrangeSoft: Color
    get() = ApexThemeState.activePalette.timerAmberLight
val SoftSurfaceTint: Color
    get() = ApexThemeState.activePalette.softSurfaceTint

// Compatibility aliases
val ObsidianBackground: Color
    get() = HomeBackground
val AvionicsSurface: Color
    get() = PureWhiteCard
val AvionicsSurfaceElevated: Color
    get() = InnerFrameSurface
val AvionicsSurfaceRecessed: Color
    get() = NeutralToggleTrack
val HairlineBorder: Color
    get() = CardBorderLight
val HairlineBorderStrong: Color
    get() = ApexThemeState.activePalette.hairlineBorderStrong
val HairlineGrid: Color
    get() = SubtleDivider
val AlertAmber: Color
    get() = PrimaryActionBlue
val AlertAmberDim: Color
    get() = RoyalBlueLight
val HazardCrimson = CoralRed
val HazardCrimsonDim: Color
    get() = ApexThemeState.activePalette.hazardCrimsonDim
val TelemetryWhite: Color
    get() = TextPrimarySlate
val TelemetryMuted: Color
    get() = TextSecondarySlate
val TelemetryDim: Color
    get() = TextSecondarySlate
val NominalGreen = EmeraldSuccess
val NominalGreenDim: Color
    get() = EmeraldSuccessLight
