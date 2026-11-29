package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ============================================================================
 *  CUSTOMIZABLE THEME COLORS — Edit colors here to restyle the entire app
 * ============================================================================
 * Change any hex value below and every onboarding, voice, dialer, and settings
 * screen updates automatically from this single source of truth.
 */
object OmniThemeColors {
    // 1. Backgrounds & Surfaces (Deep Black Base & Crisp Obsidian)
    val midnightTop: Color = Color(0xFF05070A)          // Deep black top edge
    val midnightMid: Color = Color(0xFF020305)          // Pure obsidian mid
    val midnightBottom: Color = Color(0xFF000000)       // True deep black base
    val background: Color = Color(0xFF05070A)           // Deep Obsidian (#05070A) primary background
    val oledBlack: Color = Color(0xFF000000)            // Pure black canvas
    val cardSurface: Color = Color(0xFF0D0F14)          // Obsidian card & row surface
    val cardSurfaceElevated: Color = Color(0xFF151821)  // Elevated obsidian pill & key surface
    val cardHeader: Color = Color(0xFF090B0F)           // Deep obsidian header surface
    val cardActiveTint: Color = Color(0xFF131A24)       // Subtle active focal tint
    val borderSubtle: Color = Color(0x24FFFFFF)         // Crisp silver hairline border

    // 2. Typography & Ink (Crisp High-Contrast White & Silver)
    val textPrimary: Color = Color(0xFFFFFFFF)          // Crisp #FFFFFF headings & labels
    val textSecondary: Color = Color(0xFFC2C9D6)        // Crisp high-contrast silver secondary text
    val ctaInkDark: Color = Color(0xFF05070A)           // Deep Obsidian ink on bright accent CTA

    // 3. Targeted Subtle Lighting Accents
    val primaryAccent: Color = Color(0xFF00FFA3)        // Electric Mint (#00FFA3) focal CTA accent
    val primaryAccentPressed: Color = Color(0xFF00D98B) // Pressed accent button state
    val primaryAccentHover: Color = Color(0xFF42FFB9)   // Hovered accent button state
    val secondaryHighlight: Color = Color(0xFFFBBC04)   // Warm Amber (#FBBC04)
    val secondarySurface: Color = Color(0x1FFBBC04)     // Subtle Amber tint container
    val googleBlue: Color = Color(0xFF7CACF8)           // Refined Google Crystal Blue
    val googleBlueSurface: Color = Color(0x1E7CACF8)    // Subtle Blue focal tint container
    val googleCoral: Color = Color(0xFFFF6B6B)          // Vibrant Coral (#FF6B6B)
    val googleCoralSurface: Color = Color(0x1EFF6B6B)   // Subtle Coral tint container
    val glassHighlightTop: Color = Color(0x18FFFFFF)    // Subtle specular top sheen
    val glassSpecularBorder: Color = Color(0x3DFFFFFF)  // Crisp silver specular edge

    // 4. Semantic Status & Call Action Colors
    val infoAccent: Color = Color(0xFF7CACF8)           // Cohesive Blue info/target accent
    val warningAccent: Color = Color(0xFFFBBC04)        // Cohesive Amber (#FBBC04)
    val dangerAccent: Color = Color(0xFFFF6B6B)         // Cohesive Coral (#FF6B6B)
    val dangerSurface: Color = Color(0xFF221116)        // Decline / spam dark tint
    val acceptSurface: Color = Color(0xFF0B221B)        // Accept call dark emerald tint
    val disabledSurface: Color = Color(0xFF171A22)      // Disabled button fill
    val errorTextSoft: Color = Color(0xFFFFB4B4)        // High-contrast soft coral notice text
    val permanentErrorAccent: Color = Color(0xFFFF6B6B) // Permanently denied permission badge

    // 5. Navigation, Sheets & Overlay Containers
    val sheetSurface: Color = Color(0xFF0B0D12)         // Modal bottom sheets
    val drawerSurface: Color = Color(0xFF090B10)        // Left slide-out drawer ("Phone")
    val bottomNavSurface: Color = Color(0xFF06070A)     // Bottom navigation bar
    val floatingOverlaySurface: Color = Color(0xF20C0F16) // Floating live call pill
    val activeBannerSurface: Color = Color(0xFF121824)  // Granted permission / active alert card
    val highlightCardSurface: Color = Color(0xFF12161F) // Highlighted info card

    // 6. Stage & Showcase Accents
    val phoneBezelTop: Color = Color(0xFF333A48)
    val phoneBezelMid: Color = Color(0xFF161A22)
    val phoneBezelBottom: Color = Color(0xFF0A0C10)
    val phoneScreenTop: Color = Color(0x940D1017)
    val phoneScreenMid: Color = Color(0x85090B10)
    val phoneScreenBottom: Color = Color(0x9905070A)
    val summaryBoxBg: Color = Color(0x8210151F)
    val coinGoldLight: Color = Color(0xFFFFE57F)
    val coinGoldMid: Color = Color(0xFFFBC02D)
    val coinGoldDark: Color = Color(0xFFF57F17)
    val coinGoldRim: Color = Color(0xFFFFF59D)
    val coinGoldInk: Color = Color(0xFF7B3E00)
}

// ============================================================================
// Named aliases mapped to OmniThemeColors (legacy constants kept intact)
// ============================================================================
val OledBlack = OmniThemeColors.oledBlack
val DarkInk = Color(0xFF05070A)
val DisabledSurface = OmniThemeColors.disabledSurface
val GlassSurface = Color(0xCC121620)
val GlassSurfaceHigh = Color(0xE01A202D)
val GlassSurfaceSubtle = Color(0xB30D1119)
val GlassBorder = Color(0x2BFFFFFF)
val GlassBorderStrong = Color(0x47FFFFFF)

val PureWhite = Color(0xFFFFFFFF)
val SilverPrimary = Color(0xFFE8EAED)
val SilverSecondary = Color(0xFFB0B7C3)
val SilverMuted = Color(0xFFB0B7C3)

val NeonGreen = Color(0xFF00E676)
val NeonGreenContainer = Color(0x2400E676)

val ElectricCyan = OmniThemeColors.infoAccent
val ElectricCyanContainer = Color(0x2200E5FF)

val AmberReconnect = OmniThemeColors.warningAccent
val AmberContainer = Color(0x26FFB800)

val CrimsonEnd = Color(0xFFFF453A)
val CrimsonContainer = Color(0x29FF453A)

val ObsidianBg = OmniThemeColors.background
val DarkSlateSurface = OmniThemeColors.cardSurface
val DarkSlateElevated = OmniThemeColors.cardSurfaceElevated
val DarkSlateActive = OmniThemeColors.cardActiveTint
val SlateBorder = OmniThemeColors.borderSubtle
val OffWhitePrimary = OmniThemeColors.textPrimary
val CoolGraySecondary = OmniThemeColors.textSecondary
val CyberMint = OmniThemeColors.primaryAccent
val CyberMintPressed = OmniThemeColors.primaryAccentPressed
val CyberMintHover = OmniThemeColors.primaryAccentHover
val CyberMintInk = OmniThemeColors.ctaInkDark
val ChampagneGold = OmniThemeColors.secondaryHighlight
val ChampagneGoldSurface = OmniThemeColors.secondarySurface
val DangerCoral = OmniThemeColors.dangerAccent
val DangerSurface = OmniThemeColors.dangerSurface
val AcceptSurface = OmniThemeColors.acceptSurface
