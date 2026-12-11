package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// LobbyX — Saturated 2-Theme Pro Esports Palette (Free Fire & BGMI Only)
// ---------------------------------------------------------------------------

// Universal Vivid Financial & Alert Semantics (Consistent across both themes)
val EsportsEmerald = Color(0xFF00E676)              // Vivid Electric Emerald (Verified, +₹ Credits, Winnings)
val EsportsOnEmerald = Color(0xFF031A0D)            // Deep Crisp Ink on Emerald
val DarkEmeraldContainer = Color(0xFF083D24)        // Rich Emerald Wash

val SemanticCrimson = Color(0xFFFF3B57)             // Vivid Crimson (Errors, Rejections, Sign Out)
val DarkCrimsonContainer = Color(0xFF45101B)        // Rich Crimson Wash

val DarkInfo = Color(0xFF38BDF8)                    // Vivid Electric Sky Blue
val DarkInfoContainer = Color(0xFF0B2C42)           // Rich Sky Wash

val DarkShadow = Color(0x00000000)                  // Layered dark cards (no drop shadow)

// ---------------------------------------------------------------------------
// 1. FREE FIRE — Booyah Blaze (Default Saturated Dark)
// ---------------------------------------------------------------------------
val FreeFireBackdropTop = Color(0xFF3B0B14)         // Deep Crimson Blaze
val FreeFireBackdropMid = Color(0xFF1E0911)         // Volcanic Maroon-Obsidian
val FreeFireBackdropBottom = Color(0xFF381408)      // Rich Molten Ember
val FreeFireBackdropGlow = Color(0x47FF5500)        // Vivid Booyah Flame Radial Glow (28% alpha)
val FreeFireBackdropCounterGlow = Color(0x29FF3B00) // Fiery Bottom-Left Depth Glow (16% alpha)
val FreeFireBackdropPattern = Color(0x14FF8C42)     // Warm-Tinted Hex Grid (8% alpha)

val FreeFireBackground = FreeFireBackdropMid        // Fallback base canvas
val FreeFireSurface = Color(0xFF2A1118)             // Solid deep ember surface (dialogs/sheets)
val FreeFireCardSurface = Color(0xE62A1118)         // Deep tinted matte card (90% alpha)
val FreeFireSurfaceElevated = Color(0xFF381922)     // Rich Inner Strip / Pill Well
val FreeFireCardBorder = Color(0x59FF5E00)          // Brighter 1dp Booyah Orange Border (35% alpha)
val FreeFireBorder = Color(0x1FFFFFFF)              // Crisp Internal Divider (White @ 12%)
val FreeFireBorderStrong = Color(0x38FF8533)        // Tinted Input Outline
val FreeFireChromeSurface = Color(0xE0220B12)       // Translucent Crimson Nav / Top Bar (88% alpha)

val FreeFirePrimary = Color(0xFFFF5E00)             // Hyper-Vivid Booyah Orange
val FreeFireOnPrimary = Color(0xFFFFFFFF)           // Crisp Pure White on Orange
val FreeFirePrimaryContainer = Color(0xFF4A1E08)    // Rich Booyah Orange Wash

val FreeFireSecondary = Color(0xFFFFC400)           // Vivid Solar Gold Highlight
val FreeFireOnSecondary = Color(0xFF1C1200)         // Deep Espresso on Gold
val FreeFireSecondaryContainer = Color(0xFF422E06)  // Rich Gold Wash

val FreeFireTextPrimary = Color(0xFFFFF8F9)         // Pure Crisp White
val FreeFireTextSecondary = Color(0xFFCBB8BE)       // Warm Smoked Mist
val FreeFireTextMuted = Color(0xFF947D84)           // Muted Ember Rose-Slate

// ---------------------------------------------------------------------------
// 2. BGMI — Battleground Gold (Saturated Tactical Dark)
// ---------------------------------------------------------------------------
val BgmiBackdropTop = Color(0xFF0B2B1F)             // Deep Emerald-Forest Tactical
val BgmiBackdropMid = Color(0xFF0C1F1A)             // Rich Tactical Gunmetal
val BgmiBackdropBottom = Color(0xFF2B2208)          // Warm Desert Amber-Shadow
val BgmiBackdropGlow = Color(0x40FFB800)            // Vivid Tactical Gold Radial Glow (25% alpha)
val BgmiBackdropCounterGlow = Color(0x2665A30D)     // Tactical Olive-Emerald Depth Glow (15% alpha)
val BgmiBackdropPattern = Color(0x14FFD166)         // Gold-Tinted Military Crosshair Grid (8% alpha)

val BgmiBackground = BgmiBackdropMid                // Fallback base canvas
val BgmiSurface = Color(0xFF132922)                 // Solid tactical jungle surface (dialogs/sheets)
val BgmiCardSurface = Color(0xE6132922)             // Deep tinted tactical card (90% alpha)
val BgmiSurfaceElevated = Color(0xFF1B382E)         // Rich Inner Strip / Pill Well
val BgmiCardBorder = Color(0x59FFB800)              // Brighter 1dp Tactical Gold Border (35% alpha)
val BgmiBorder = Color(0x1FFFFFFF)                  // Crisp Internal Divider (White @ 12%)
val BgmiBorderStrong = Color(0x38FFD166)            // Tinted Input Outline
val BgmiChromeSurface = Color(0xE00D201A)           // Translucent Tactical Nav / Top Bar (88% alpha)

val BgmiPrimary = Color(0xFFFFB800)                 // Saturated Tactical Gold
val BgmiOnPrimary = Color(0xFF0B120E)               // High-Contrast Dark Charcoal on Gold
val BgmiPrimaryContainer = Color(0xFF423106)        // Rich Gold Wash

val BgmiSecondary = Color(0xFF8BC34A)               // Vivid Tactical Olive-Lime
val BgmiOnSecondary = Color(0xFF0C1706)             // Deep Ink on Olive
val BgmiSecondaryContainer = Color(0xFF1E3314)      // Rich Olive Tint

val BgmiTextPrimary = Color(0xFFF6FBF8)             // Pure Crisp Tactical White
val BgmiTextSecondary = Color(0xFFB0C7BC)           // Soft Sage Mist
val BgmiTextMuted = Color(0xFF7B9489)               // Muted Tactical Sage

// Banner Overlay Scrims & Leaderboard Medals
val BannerOverlayWhite = Color(0xFFFFFFFF)
val BannerScrimTop = Color(0x1A090B10)
val BannerScrimMid = Color(0x66090B10)
val BannerScrimBottom = Color(0xF0090B10)
val BannerChipDarkScrim = Color(0xCC0D0A0E)
val BannerChipAmberScrim = Color(0xD9382204)

val MedalSilverDark = Color(0xFFDCE4EE)
val MedalBronzeDark = Color(0xFFFFA726)

// ---------------------------------------------------------------------------
// Shared High-Contrast Light Card, Input & Frosted Chrome Tokens
// (Used across Light + Solar Yellow, Electric Blue, Turf Green, Blaze Orange)
// ---------------------------------------------------------------------------
val PureWhiteSurface = Color(0xFFFFFFFF)            // Crisp solid white card surface
val LightCardTextPrimary = Color(0xFF111827)        // Deep Charcoal (titles, balances, input text)
val LightCardTextSecondary = Color(0xFF4B5563)      // Dark Slate (subtitles, timestamps, labels)
val LightInputFill = Color(0xFFF3F4F6)              // Neutral light grey input well & inset strip
val LightInputPlaceholder = Color(0xFF6B7280)       // Crisp legible placeholder text
val LightBorder = Color(0x1A111827)                 // Clean hairline internal divider (10% charcoal)
val LightBorderStrong = Color(0xFFD1D5DB)           // Crisp neutral input border
val LightChromeSurface = Color(0xF5FFFFFF)          // Frosted White Nav Bar & Top App Bar (96% alpha)
val LightChromeBorder = Color(0x1F111827)           // Crisp top/bottom chrome hairline (12% charcoal)
val LightShadowInk = Color(0x240F172A)              // Soft elevation shadow ink

// Financial & Status Semantics on White Cards (High contrast against #FFFFFF)
val LightEmerald = Color(0xFF00A854)                // Crisp Verified / +₹ Credits Emerald
val LightEmeraldContainer = Color(0xFFE6F9EF)       // Clean soft emerald tint
val LightCrimson = Color(0xFFDC2626)                // Crisp Error / Sign Out Crimson
val LightCrimsonContainer = Color(0xFFFEE2E2)       // Clean soft crimson tint
val LightAmber = Color(0xFFD97706)                  // Crisp Pending / Warning Amber
val LightAmberContainer = Color(0xFFFEF3C7)         // Clean soft amber tint
val LightInfo = Color(0xFF0284C7)                   // Crisp Info Blue
val LightInfoContainer = Color(0xFFE0F2FE)          // Clean soft info tint
val MedalSilverLight = Color(0xFF64748B)
val MedalBronzeLight = Color(0xFFB45309)

// ---------------------------------------------------------------------------
// 3. LIGHT — Clean Daytime (Restored)
// ---------------------------------------------------------------------------
val LightBackdropTop = Color(0xFFEEF2F6)            // Soft Cool Slate Top
val LightBackdropMid = Color(0xFFF4F7FA)            // Clean Off-White Center
val LightBackdropBottom = Color(0xFFF8FAFC)         // Crisp Bright Slate Bottom
val LightOnBackdrop = Color(0xFF0F172A)             // Deep Slate Ink on Light Backdrop
val LightOnBackdropMuted = Color(0xFF475569)        // Muted Slate Subtitle on Light Backdrop
val LightPrimary = Color(0xFF00B368)                // Clean Fintech Emerald CTA
val LightOnPrimary = Color(0xFFFFFFFF)              // Pure White on Emerald
val LightPrimaryContainer = Color(0xFFE6F9EF)       // Soft Emerald Pill Tint

// ---------------------------------------------------------------------------
// 4. SOLAR YELLOW — Pure Vibrant Yellow (Zero Black in Backdrop)
// ---------------------------------------------------------------------------
val SolarYellowBackdropTop = Color(0xFFFFD600)      // Pure Vibrant Yellow Top
val SolarYellowBackdropMid = Color(0xFFFFC400)      // Pure Golden Yellow Mid
val SolarYellowBackdropBottom = Color(0xFFFFB300)   // Pure Warm Yellow Bottom
val SolarYellowOnBackdrop = Color(0xFF0F172A)       // Deep Black on Yellow Backdrop
val SolarYellowOnBackdropMuted = Color(0xCC0F172A)  // Crisp Dark Slate on Yellow Backdrop (80%)
val SolarYellowPrimary = Color(0xFF111827)          // Deep Charcoal Primary CTA
val SolarYellowOnPrimary = Color(0xFFFFFFFF)        // Pure White on Charcoal
val SolarYellowPrimaryContainer = Color(0xFFE5E7EB) // Neutral Charcoal Tint

// ---------------------------------------------------------------------------
// 5. ELECTRIC BLUE — Pure Vibrant Blue (Zero Black in Backdrop)
// ---------------------------------------------------------------------------
val ElectricBlueBackdropTop = Color(0xFF0066FF)     // Pure Electric Blue Top
val ElectricBlueBackdropMid = Color(0xFF0088FF)     // Pure Vivid Azure Mid
val ElectricBlueBackdropBottom = Color(0xFF00A8E8)  // Pure Cyan-Blue Bottom
val ElectricBlueOnBackdrop = Color(0xFFFFFFFF)      // Pure White on Blue Backdrop
val ElectricBlueOnBackdropMuted = Color(0xE0FFFFFF) // Crisp Frosted White on Blue Backdrop (88%)
val ElectricBluePrimary = Color(0xFF003D99)         // Deep Royal Blue Primary CTA
val ElectricBlueOnPrimary = Color(0xFFFFFFFF)       // Pure White on Royal Blue
val ElectricBluePrimaryContainer = Color(0xFFDBEAFE)// Soft Royal Blue Tint

// ---------------------------------------------------------------------------
// 6. TURF GREEN — Pure Vibrant Green (Zero Black in Backdrop)
// ---------------------------------------------------------------------------
val TurfGreenBackdropTop = Color(0xFF00B84B)        // Pure Vivid Green Top
val TurfGreenBackdropMid = Color(0xFF00C853)        // Pure Turf Green Mid
val TurfGreenBackdropBottom = Color(0xFF00D664)     // Pure Bright Green Bottom
val TurfGreenOnBackdrop = Color(0xFFFFFFFF)         // Pure White on Green Backdrop
val TurfGreenOnBackdropMuted = Color(0xE0FFFFFF)    // Crisp Frosted White on Green Backdrop (88%)
val TurfGreenPrimary = Color(0xFF006B2B)            // Deep Forest Green Primary CTA
val TurfGreenOnPrimary = Color(0xFFFFFFFF)          // Pure White on Forest Green
val TurfGreenPrimaryContainer = Color(0xFFDCFCE7)   // Soft Forest Green Tint

// ---------------------------------------------------------------------------
// 7. BLAZE ORANGE — Pure Vibrant Orange (Zero Black in Backdrop)
// ---------------------------------------------------------------------------
val BlazeOrangeBackdropTop = Color(0xFFFF5500)      // Pure Fiery Orange Top
val BlazeOrangeBackdropMid = Color(0xFFFF6D00)      // Pure Blaze Orange Mid
val BlazeOrangeBackdropBottom = Color(0xFFFF8800)   // Pure Bright Orange Bottom
val BlazeOrangeOnBackdrop = Color(0xFFFFFFFF)       // Pure White on Orange Backdrop
val BlazeOrangeOnBackdropMuted = Color(0xE0FFFFFF)  // Crisp Frosted White on Orange Backdrop (88%)
val BlazeOrangePrimary = Color(0xFFBF360C)          // Deep Burnt Crimson-Orange Primary CTA
val BlazeOrangeOnPrimary = Color(0xFFFFFFFF)        // Pure White on Burnt Orange
val BlazeOrangePrimaryContainer = Color(0xFFFFEDD5) // Soft Burnt Orange Tint
