package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ThemeMode

@Immutable
data class ClutchGridExtendedColors(
    val themeMode: ThemeMode = ThemeMode.FREE_FIRE,
    val isDark: Boolean = true,
    val hasBackdropPattern: Boolean = true,
    // Backdrop Gradient & Optional Pattern Tokens
    val backdropTop: Color = FreeFireBackdropTop,
    val backdropMid: Color = FreeFireBackdropMid,
    val backdropBottom: Color = FreeFireBackdropBottom,
    val backdropGlow: Color = FreeFireBackdropGlow,
    val backdropCounterGlow: Color = FreeFireBackdropCounterGlow,
    val backdropPattern: Color = FreeFireBackdropPattern,
    // Three-Layer Contrast Tokens: Backdrop vs Chrome vs Cards/Inputs
    val onBackdrop: Color = FreeFireTextPrimary,
    val onBackdropMuted: Color = FreeFireTextMuted,
    val onChrome: Color = FreeFireTextPrimary,
    val onChromeMuted: Color = FreeFireTextSecondary,
    val inputPlaceholder: Color = FreeFireTextMuted,
    val backdropPillSurface: Color = FreeFireSurfaceElevated,
    // Card & Navigation Chrome Surfaces
    val cardSurface: Color = FreeFireCardSurface,
    val cardBorder: Color = FreeFireCardBorder,
    val chromeSurface: Color = FreeFireChromeSurface,
    val chromeBorder: Color = FreeFireCardBorder,
    val border: Color = FreeFireBorder,
    val borderStrong: Color = FreeFireBorderStrong,
    val shadowInk: Color = DarkShadow,
    val inkBorderWidth: Dp = 1.dp,
    val cardElevation: Dp = 0.dp,
    val surfaceElevated: Color = FreeFireSurfaceElevated,
    // Theme-specific Primary & Secondary Accents (CTAs, active tabs, progress bars)
    val accent: Color = FreeFirePrimary,
    val onAccent: Color = FreeFireOnPrimary,
    val accentContainer: Color = FreeFirePrimaryContainer,
    val secondaryAccent: Color = FreeFireSecondary,
    val secondaryAccentContainer: Color = FreeFireSecondaryContainer,
    // Universal Financial / Verification / Status Semantics (always Emerald & Crimson)
    val emerald: Color = EsportsEmerald,
    val emeraldContainer: Color = DarkEmeraldContainer,
    val amber: Color = FreeFireSecondary,
    val amberContainer: Color = FreeFireSecondaryContainer,
    val danger: Color = SemanticCrimson,
    val dangerContainer: Color = DarkCrimsonContainer,
    val info: Color = DarkInfo,
    val infoContainer: Color = DarkInfoContainer,
    val textMuted: Color = FreeFireTextMuted,
    val bannerOverlayText: Color = BannerOverlayWhite,
    val bannerScrimTop: Color = BannerScrimTop,
    val bannerScrimMid: Color = BannerScrimMid,
    val bannerScrimBottom: Color = BannerScrimBottom,
    val bannerChipScrim: Color = BannerChipDarkScrim,
    val bannerChipAmberScrim: Color = BannerChipAmberScrim,
    val medalSilver: Color = MedalSilverDark,
    val medalBronze: Color = MedalBronzeDark
)

// 1. FREE FIRE — Booyah Blaze (Preserved Untouched)
val FreeFireExtendedColors = ClutchGridExtendedColors(
    themeMode = ThemeMode.FREE_FIRE,
    isDark = true,
    hasBackdropPattern = true,
    backdropTop = FreeFireBackdropTop,
    backdropMid = FreeFireBackdropMid,
    backdropBottom = FreeFireBackdropBottom,
    backdropGlow = FreeFireBackdropGlow,
    backdropCounterGlow = FreeFireBackdropCounterGlow,
    backdropPattern = FreeFireBackdropPattern,
    onBackdrop = FreeFireTextPrimary,
    onBackdropMuted = FreeFireTextMuted,
    onChrome = FreeFireTextPrimary,
    onChromeMuted = FreeFireTextSecondary,
    inputPlaceholder = FreeFireTextMuted,
    backdropPillSurface = FreeFireSurfaceElevated,
    cardSurface = FreeFireCardSurface,
    cardBorder = FreeFireCardBorder,
    chromeSurface = FreeFireChromeSurface,
    chromeBorder = FreeFireCardBorder,
    border = FreeFireBorder,
    borderStrong = FreeFireBorderStrong,
    shadowInk = DarkShadow,
    inkBorderWidth = 1.dp,
    cardElevation = 0.dp,
    surfaceElevated = FreeFireSurfaceElevated,
    accent = FreeFirePrimary,
    onAccent = FreeFireOnPrimary,
    accentContainer = FreeFirePrimaryContainer,
    secondaryAccent = FreeFireSecondary,
    secondaryAccentContainer = FreeFireSecondaryContainer,
    emerald = EsportsEmerald,
    emeraldContainer = DarkEmeraldContainer,
    amber = FreeFireSecondary,
    amberContainer = FreeFireSecondaryContainer,
    danger = SemanticCrimson,
    dangerContainer = DarkCrimsonContainer,
    info = DarkInfo,
    infoContainer = DarkInfoContainer,
    textMuted = FreeFireTextMuted,
    bannerOverlayText = BannerOverlayWhite,
    bannerScrimTop = BannerScrimTop,
    bannerScrimMid = BannerScrimMid,
    bannerScrimBottom = BannerScrimBottom,
    bannerChipScrim = BannerChipDarkScrim,
    bannerChipAmberScrim = BannerChipAmberScrim,
    medalSilver = MedalSilverDark,
    medalBronze = MedalBronzeDark
)

// 2. BGMI — Battleground Gold (Preserved Untouched)
val BgmiExtendedColors = ClutchGridExtendedColors(
    themeMode = ThemeMode.BGMI,
    isDark = true,
    hasBackdropPattern = true,
    backdropTop = BgmiBackdropTop,
    backdropMid = BgmiBackdropMid,
    backdropBottom = BgmiBackdropBottom,
    backdropGlow = BgmiBackdropGlow,
    backdropCounterGlow = BgmiBackdropCounterGlow,
    backdropPattern = BgmiBackdropPattern,
    onBackdrop = BgmiTextPrimary,
    onBackdropMuted = BgmiTextMuted,
    onChrome = BgmiTextPrimary,
    onChromeMuted = BgmiTextSecondary,
    inputPlaceholder = BgmiTextMuted,
    backdropPillSurface = BgmiSurfaceElevated,
    cardSurface = BgmiCardSurface,
    cardBorder = BgmiCardBorder,
    chromeSurface = BgmiChromeSurface,
    chromeBorder = BgmiCardBorder,
    border = BgmiBorder,
    borderStrong = BgmiBorderStrong,
    shadowInk = DarkShadow,
    inkBorderWidth = 1.dp,
    cardElevation = 0.dp,
    surfaceElevated = BgmiSurfaceElevated,
    accent = BgmiPrimary,
    onAccent = BgmiOnPrimary,
    accentContainer = BgmiPrimaryContainer,
    secondaryAccent = BgmiSecondary,
    secondaryAccentContainer = BgmiSecondaryContainer,
    emerald = EsportsEmerald,
    emeraldContainer = DarkEmeraldContainer,
    amber = BgmiPrimary,
    amberContainer = BgmiPrimaryContainer,
    danger = SemanticCrimson,
    dangerContainer = DarkCrimsonContainer,
    info = DarkInfo,
    infoContainer = DarkInfoContainer,
    textMuted = BgmiTextMuted,
    bannerOverlayText = BannerOverlayWhite,
    bannerScrimTop = BannerScrimTop,
    bannerScrimMid = BannerScrimMid,
    bannerScrimBottom = BannerScrimBottom,
    bannerChipScrim = BannerChipDarkScrim,
    bannerChipAmberScrim = BannerChipAmberScrim,
    medalSilver = MedalSilverDark,
    medalBronze = MedalBronzeDark
)

private fun buildLightCardExtendedColors(
    themeMode: ThemeMode,
    backdropTop: Color,
    backdropMid: Color,
    backdropBottom: Color,
    onBackdrop: Color,
    onBackdropMuted: Color,
    accent: Color,
    onAccent: Color,
    accentContainer: Color
): ClutchGridExtendedColors = ClutchGridExtendedColors(
    themeMode = themeMode,
    isDark = false,
    hasBackdropPattern = false,
    backdropTop = backdropTop,
    backdropMid = backdropMid,
    backdropBottom = backdropBottom,
    backdropGlow = Color.Transparent,
    backdropCounterGlow = Color.Transparent,
    backdropPattern = Color.Transparent,
    onBackdrop = onBackdrop,
    onBackdropMuted = onBackdropMuted,
    onChrome = LightCardTextPrimary,
    onChromeMuted = LightCardTextSecondary,
    inputPlaceholder = LightInputPlaceholder,
    backdropPillSurface = PureWhiteSurface,
    cardSurface = PureWhiteSurface,
    cardBorder = LightBorder,
    chromeSurface = LightChromeSurface,
    chromeBorder = LightChromeBorder,
    border = LightBorder,
    borderStrong = LightBorderStrong,
    shadowInk = LightShadowInk,
    inkBorderWidth = 1.dp,
    cardElevation = 4.dp,
    surfaceElevated = LightInputFill,
    accent = accent,
    onAccent = onAccent,
    accentContainer = accentContainer,
    secondaryAccent = LightAmber,
    secondaryAccentContainer = LightAmberContainer,
    emerald = LightEmerald,
    emeraldContainer = LightEmeraldContainer,
    amber = LightAmber,
    amberContainer = LightAmberContainer,
    danger = LightCrimson,
    dangerContainer = LightCrimsonContainer,
    info = LightInfo,
    infoContainer = LightInfoContainer,
    textMuted = LightCardTextSecondary,
    bannerOverlayText = BannerOverlayWhite,
    bannerScrimTop = BannerScrimTop,
    bannerScrimMid = BannerScrimMid,
    bannerScrimBottom = BannerScrimBottom,
    bannerChipScrim = BannerChipDarkScrim,
    bannerChipAmberScrim = BannerChipAmberScrim,
    medalSilver = MedalSilverLight,
    medalBronze = MedalBronzeLight
)

val LightExtendedColors = buildLightCardExtendedColors(
    themeMode = ThemeMode.LIGHT,
    backdropTop = LightBackdropTop,
    backdropMid = LightBackdropMid,
    backdropBottom = LightBackdropBottom,
    onBackdrop = LightOnBackdrop,
    onBackdropMuted = LightOnBackdropMuted,
    accent = LightPrimary,
    onAccent = LightOnPrimary,
    accentContainer = LightPrimaryContainer
)

val SolarYellowExtendedColors = buildLightCardExtendedColors(
    themeMode = ThemeMode.SOLAR_YELLOW,
    backdropTop = SolarYellowBackdropTop,
    backdropMid = SolarYellowBackdropMid,
    backdropBottom = SolarYellowBackdropBottom,
    onBackdrop = SolarYellowOnBackdrop,
    onBackdropMuted = SolarYellowOnBackdropMuted,
    accent = SolarYellowPrimary,
    onAccent = SolarYellowOnPrimary,
    accentContainer = SolarYellowPrimaryContainer
)

val ElectricBlueExtendedColors = buildLightCardExtendedColors(
    themeMode = ThemeMode.ELECTRIC_BLUE,
    backdropTop = ElectricBlueBackdropTop,
    backdropMid = ElectricBlueBackdropMid,
    backdropBottom = ElectricBlueBackdropBottom,
    onBackdrop = ElectricBlueOnBackdrop,
    onBackdropMuted = ElectricBlueOnBackdropMuted,
    accent = ElectricBluePrimary,
    onAccent = ElectricBlueOnPrimary,
    accentContainer = ElectricBluePrimaryContainer
)

val TurfGreenExtendedColors = buildLightCardExtendedColors(
    themeMode = ThemeMode.TURF_GREEN,
    backdropTop = TurfGreenBackdropTop,
    backdropMid = TurfGreenBackdropMid,
    backdropBottom = TurfGreenBackdropBottom,
    onBackdrop = TurfGreenOnBackdrop,
    onBackdropMuted = TurfGreenOnBackdropMuted,
    accent = TurfGreenPrimary,
    onAccent = TurfGreenOnPrimary,
    accentContainer = TurfGreenPrimaryContainer
)

val BlazeOrangeExtendedColors = buildLightCardExtendedColors(
    themeMode = ThemeMode.BLAZE_ORANGE,
    backdropTop = BlazeOrangeBackdropTop,
    backdropMid = BlazeOrangeBackdropMid,
    backdropBottom = BlazeOrangeBackdropBottom,
    onBackdrop = BlazeOrangeOnBackdrop,
    onBackdropMuted = BlazeOrangeOnBackdropMuted,
    accent = BlazeOrangePrimary,
    onAccent = BlazeOrangeOnPrimary,
    accentContainer = BlazeOrangePrimaryContainer
)

val LocalClutchGridColors = staticCompositionLocalOf { FreeFireExtendedColors }

private val FreeFireColorScheme = darkColorScheme(
    primary = FreeFirePrimary,
    onPrimary = FreeFireOnPrimary,
    primaryContainer = FreeFirePrimaryContainer,
    onPrimaryContainer = FreeFirePrimary,
    secondary = FreeFireSecondary,
    onSecondary = FreeFireOnSecondary,
    secondaryContainer = FreeFireSecondaryContainer,
    onSecondaryContainer = FreeFireSecondary,
    tertiary = DarkInfo,
    onTertiary = FreeFireBackground,
    tertiaryContainer = DarkInfoContainer,
    onTertiaryContainer = DarkInfo,
    background = FreeFireBackground,
    onBackground = FreeFireTextPrimary,
    surface = FreeFireSurface,
    onSurface = FreeFireTextPrimary,
    surfaceVariant = FreeFireSurfaceElevated,
    onSurfaceVariant = FreeFireTextSecondary,
    outline = FreeFireBorder,
    outlineVariant = FreeFireBorderStrong,
    error = SemanticCrimson,
    onError = Color.White,
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = SemanticCrimson
)

private val BgmiColorScheme = darkColorScheme(
    primary = BgmiPrimary,
    onPrimary = BgmiOnPrimary,
    primaryContainer = BgmiPrimaryContainer,
    onPrimaryContainer = BgmiPrimary,
    secondary = BgmiSecondary,
    onSecondary = BgmiOnSecondary,
    secondaryContainer = BgmiSecondaryContainer,
    onSecondaryContainer = BgmiSecondary,
    tertiary = DarkInfo,
    onTertiary = BgmiBackground,
    tertiaryContainer = DarkInfoContainer,
    onTertiaryContainer = DarkInfo,
    background = BgmiBackground,
    onBackground = BgmiTextPrimary,
    surface = BgmiSurface,
    onSurface = BgmiTextPrimary,
    surfaceVariant = BgmiSurfaceElevated,
    onSurfaceVariant = BgmiTextSecondary,
    outline = BgmiBorder,
    outlineVariant = BgmiBorderStrong,
    error = SemanticCrimson,
    onError = Color.White,
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = SemanticCrimson
)

private fun buildLightCardColorScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    background: Color,
    onBackground: Color
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = primary,
    secondary = LightAmber,
    onSecondary = Color.White,
    secondaryContainer = LightAmberContainer,
    onSecondaryContainer = LightAmber,
    tertiary = LightInfo,
    onTertiary = Color.White,
    tertiaryContainer = LightInfoContainer,
    onTertiaryContainer = LightInfo,
    background = background,
    onBackground = onBackground,
    surface = PureWhiteSurface,
    onSurface = LightCardTextPrimary,
    surfaceVariant = LightInputFill,
    onSurfaceVariant = LightCardTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorderStrong,
    error = LightCrimson,
    onError = Color.White,
    errorContainer = LightCrimsonContainer,
    onErrorContainer = LightCrimson
)

private val LightColorScheme = buildLightCardColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    background = LightBackdropMid,
    onBackground = LightOnBackdrop
)

private val SolarYellowColorScheme = buildLightCardColorScheme(
    primary = SolarYellowPrimary,
    onPrimary = SolarYellowOnPrimary,
    primaryContainer = SolarYellowPrimaryContainer,
    background = SolarYellowBackdropMid,
    onBackground = SolarYellowOnBackdrop
)

private val ElectricBlueColorScheme = buildLightCardColorScheme(
    primary = ElectricBluePrimary,
    onPrimary = ElectricBlueOnPrimary,
    primaryContainer = ElectricBluePrimaryContainer,
    background = ElectricBlueBackdropMid,
    onBackground = ElectricBlueOnBackdrop
)

private val TurfGreenColorScheme = buildLightCardColorScheme(
    primary = TurfGreenPrimary,
    onPrimary = TurfGreenOnPrimary,
    primaryContainer = TurfGreenPrimaryContainer,
    background = TurfGreenBackdropMid,
    onBackground = TurfGreenOnBackdrop
)

private val BlazeOrangeColorScheme = buildLightCardColorScheme(
    primary = BlazeOrangePrimary,
    onPrimary = BlazeOrangeOnPrimary,
    primaryContainer = BlazeOrangePrimaryContainer,
    background = BlazeOrangeBackdropMid,
    onBackground = BlazeOrangeOnBackdrop
)

val ClutchGridShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun resolveIsDarkTheme(themeMode: ThemeMode): Boolean =
    themeMode == ThemeMode.FREE_FIRE || themeMode == ThemeMode.BGMI

/**
 * True when status bar icons should be light/white (over dark or vivid blue/green/orange backdrops).
 * False when status bar icons should be dark/charcoal (over bright Solar Yellow or Light backdrops).
 */
fun resolveUseDarkStatusBar(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.FREE_FIRE,
    ThemeMode.BGMI,
    ThemeMode.ELECTRIC_BLUE,
    ThemeMode.TURF_GREEN,
    ThemeMode.BLAZE_ORANGE -> true
    ThemeMode.LIGHT,
    ThemeMode.SOLAR_YELLOW -> false
}

/**
 * True when system navigation bar icons should be light/white (over dark chrome).
 * False when system navigation bar icons should be dark/charcoal (over frosted white chrome).
 */
fun resolveUseDarkNavBar(themeMode: ThemeMode): Boolean =
    themeMode == ThemeMode.FREE_FIRE || themeMode == ThemeMode.BGMI

@Composable
fun ClutchGridTheme(
    themeMode: ThemeMode = ThemeMode.FREE_FIRE,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        ThemeMode.FREE_FIRE -> FreeFireColorScheme
        ThemeMode.BGMI -> BgmiColorScheme
        ThemeMode.LIGHT -> LightColorScheme
        ThemeMode.SOLAR_YELLOW -> SolarYellowColorScheme
        ThemeMode.ELECTRIC_BLUE -> ElectricBlueColorScheme
        ThemeMode.TURF_GREEN -> TurfGreenColorScheme
        ThemeMode.BLAZE_ORANGE -> BlazeOrangeColorScheme
    }
    val extendedColors = when (themeMode) {
        ThemeMode.FREE_FIRE -> FreeFireExtendedColors
        ThemeMode.BGMI -> BgmiExtendedColors
        ThemeMode.LIGHT -> LightExtendedColors
        ThemeMode.SOLAR_YELLOW -> SolarYellowExtendedColors
        ThemeMode.ELECTRIC_BLUE -> ElectricBlueExtendedColors
        ThemeMode.TURF_GREEN -> TurfGreenExtendedColors
        ThemeMode.BLAZE_ORANGE -> BlazeOrangeExtendedColors
    }

    CompositionLocalProvider(LocalClutchGridColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ClutchGridTypography,
            shapes = ClutchGridShapes,
            content = content
        )
    }
}
