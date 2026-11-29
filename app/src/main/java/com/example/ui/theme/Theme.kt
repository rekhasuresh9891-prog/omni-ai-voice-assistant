package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.PlatformAppearanceStyle

/**
 * Palette snapshot exposed via [OmniVoiceThemeTokens.colors] so screens read colors
 * from a single centralized theme without hardcoded per-screen Color literals.
 */
@Immutable
data class AppColorPalette(
    val background: Color = OmniThemeColors.background,
    val cardSurface: Color = OmniThemeColors.cardSurface,
    val cardSurfaceElevated: Color = OmniThemeColors.cardSurfaceElevated,
    val cardSurfaceNested: Color = Color(0xFF0A0F1C),
    val cardHeader: Color = OmniThemeColors.cardHeader,
    val cardActiveTint: Color = OmniThemeColors.cardActiveTint,
    val borderSubtle: Color = OmniThemeColors.borderSubtle,
    val glassSpecularBorder: Color = OmniThemeColors.glassSpecularBorder,
    val glassHighlightTop: Color = OmniThemeColors.glassHighlightTop,
    val bottomNavSurface: Color = OmniThemeColors.bottomNavSurface,
    val drawerSurface: Color = OmniThemeColors.drawerSurface,
    val sheetSurface: Color = OmniThemeColors.sheetSurface,
    val floatingOverlaySurface: Color = OmniThemeColors.floatingOverlaySurface,
    val textPrimary: Color = OmniThemeColors.textPrimary,
    val textSecondary: Color = OmniThemeColors.textSecondary,
    val ctaInkDark: Color = OmniThemeColors.ctaInkDark,
    val primaryAccent: Color = OmniThemeColors.primaryAccent,
    val primaryAccentPressed: Color = OmniThemeColors.primaryAccentPressed,
    val primaryAccentHover: Color = OmniThemeColors.primaryAccentHover,
    val secondaryHighlight: Color = OmniThemeColors.secondaryHighlight,
    val secondarySurface: Color = OmniThemeColors.secondarySurface,
    val dangerAccent: Color = OmniThemeColors.dangerAccent,
    val dangerSurface: Color = OmniThemeColors.dangerSurface,
    val acceptSurface: Color = OmniThemeColors.acceptSurface,
    val warningAccent: Color = OmniThemeColors.warningAccent,
    val googleBlue: Color = OmniThemeColors.googleBlue,
    val googleBlueSurface: Color = OmniThemeColors.googleBlueSurface,
    val googleCoral: Color = OmniThemeColors.googleCoral,
    val googleCoralSurface: Color = OmniThemeColors.googleCoralSurface,
    val disabledSurface: Color = OmniThemeColors.disabledSurface,
    val cardCornerDp: Int = 20,
    val cardElevationDp: Int = 7
)

fun paletteForAppearance(style: PlatformAppearanceStyle): AppColorPalette {
    return when (style) {
        PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL -> AppColorPalette(
            background = Color(0xFF05070A),
            cardSurface = Color(0xCC0D1016),
            cardSurfaceElevated = Color(0xE0151923),
            cardSurfaceNested = Color(0xA6080A0E),
            cardHeader = Color(0xD9090B10),
            cardActiveTint = Color(0xCC121A26),
            borderSubtle = Color(0x33FFFFFF),
            glassSpecularBorder = Color(0x52FFFFFF),
            glassHighlightTop = Color(0x1EFFFFFF),
            bottomNavSurface = Color(0xEB07080C),
            drawerSurface = Color(0xF5090B10),
            sheetSurface = Color(0xF70B0D12),
            floatingOverlaySurface = Color(0xF00E1219),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFD0D6E2),
            primaryAccent = OmniThemeColors.primaryAccent,
            secondaryHighlight = OmniThemeColors.secondaryHighlight,
            warningAccent = OmniThemeColors.warningAccent,
            googleBlue = OmniThemeColors.googleBlue,
            googleCoral = OmniThemeColors.googleCoral,
            cardCornerDp = 24,
            cardElevationDp = 6
        )
        PlatformAppearanceStyle.ANDROID_ADAPTIVE -> AppColorPalette(
            background = Color(0xFF05070A),
            cardSurface = Color(0xFF0D1016),
            cardSurfaceElevated = Color(0xFF151923),
            cardSurfaceNested = Color(0xFF090B0F),
            cardHeader = Color(0xFF090B0F),
            cardActiveTint = Color(0xFF131B26),
            borderSubtle = Color(0x24FFFFFF),
            glassSpecularBorder = Color(0x38FFFFFF),
            glassHighlightTop = Color(0x0DFFFFFF),
            bottomNavSurface = Color(0xFF07080C),
            drawerSurface = Color(0xFF0A0C10),
            sheetSurface = Color(0xFF0D1016),
            floatingOverlaySurface = Color(0xFF131720),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFC2C9D6),
            primaryAccent = OmniThemeColors.primaryAccent,
            secondaryHighlight = OmniThemeColors.secondaryHighlight,
            warningAccent = OmniThemeColors.warningAccent,
            googleBlue = OmniThemeColors.googleBlue,
            googleCoral = OmniThemeColors.googleCoral,
            cardCornerDp = 18,
            cardElevationDp = 2
        )
    }
}

val LocalAppColors = staticCompositionLocalOf { paletteForAppearance(PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL) }
val LocalPlatformAppearanceStyle = staticCompositionLocalOf { PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL }

private fun AppColorPalette.toMaterialDarkColorScheme() = darkColorScheme(
    primary = primaryAccent,
    onPrimary = ctaInkDark,
    primaryContainer = cardActiveTint,
    onPrimaryContainer = primaryAccent,
    secondary = secondaryHighlight,
    onSecondary = ctaInkDark,
    secondaryContainer = secondarySurface,
    onSecondaryContainer = secondaryHighlight,
    tertiary = warningAccent,
    onTertiary = ctaInkDark,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = warningAccent,
    error = dangerAccent,
    onError = textPrimary,
    errorContainer = dangerSurface,
    onErrorContainer = dangerAccent,
    background = background,
    onBackground = textPrimary,
    surface = cardSurface,
    onSurface = textPrimary,
    surfaceVariant = cardSurfaceElevated,
    onSurfaceVariant = textSecondary,
    surfaceContainerLowest = background,
    surfaceContainerLow = cardHeader,
    surfaceContainer = cardSurface,
    surfaceContainerHigh = cardSurfaceElevated,
    outline = borderSubtle,
    outlineVariant = borderSubtle
)

val OmniVoiceShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object OmniVoiceThemeTokens {
    val colors: AppColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current

    val appearanceStyle: PlatformAppearanceStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalPlatformAppearanceStyle.current
}

@Composable
fun OmniVoiceTheme(
    platformAppearanceStyle: PlatformAppearanceStyle = PlatformAppearanceStyle.IOS_LIQUID_CRYSTAL,
    palette: AppColorPalette = paletteForAppearance(platformAppearanceStyle),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalAppColors provides palette,
        LocalPlatformAppearanceStyle provides platformAppearanceStyle
    ) {
        MaterialTheme(
            colorScheme = palette.toMaterialDarkColorScheme(),
            typography = OmniVoiceTypography,
            shapes = OmniVoiceShapes,
            content = content
        )
    }
}
