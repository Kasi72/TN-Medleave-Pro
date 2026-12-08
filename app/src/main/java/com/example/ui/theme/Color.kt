package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// UI-NEUMORPHISM 3D SOFT-UI PALETTE (https://akaspanion.github.io/ui-neumorphism/)
// True 3D physical extrusion requires baseBg & surfaceRaised to sit at a cohesive
// mid-tone luminance so pure #FFFFFF top-left specular highlights and deep cool
// bottom-right ambient shadows create unmistakable 3D physical depth.
// ============================================================================

// 1. Sky-Azure 3D Neumorphism (Signature 3D Clinical Sky Soft-UI — Luminous Porcelain-Azure)
val NeuSkyBase = Color(0xFFE6F0FA)          // Sculpted Sky-Porcelain 3D canvas (#FFFFFF highlight pops vividly)
val NeuSkyRaised = Color(0xFFF3F8FF)        // Crisp ceramic-glass 3D extruded dome (145deg convex highlight -> shadow)
val NeuSkyInset = Color(0xFFD6E6F7)         // Carved 3D inset wells, gauge channels & recessed input troughs
val NeuSkyShadowLight = Color(0xFFFFFFFF)   // Pure specular white top-left 3D light source (-offset, -offset)
val NeuSkyShadowDark = Color(0xFFA9C3E0)    // Refined cool-cerulean bottom-right 3D depth shadow (+offset, +offset)
val NeuSkyBevel = Color(0xFFFFFFFF)         // Specular top-left 3D edge bevel highlight

// 2. Classic ui-neumorphism Pearl Ice (Luxury Pearl-Alabaster Soft-UI)
val NeuLightBase = Color(0xFFECF1F7)        // Canonical cool pearl-alabaster base
val NeuLightRaised = Color(0xFFF7FAFE)      // High-luminance 3D raised surface for dual-shadow relief
val NeuLightInset = Color(0xFFDEE7F2)       // Deep carved inset well & progress channel surface
val NeuLightShadowLight = Color(0xFFFFFFFF) // Pure #FFFFFF top-left specular highlight
val NeuLightShadowDark = Color(0xFFBCC8DB)  // Cool slate-blue bottom-right shadow
val NeuLightBevel = Color(0xFFFFFFFF)       // Crisp 3D edge bevel

// Legacy aliases routed to Sky Blue 3D so any indirect reference stays harmonized
val NeuMintBase = NeuSkyBase
val NeuMintRaised = NeuSkyRaised
val NeuMintInset = NeuSkyInset
val NeuMintShadowLight = NeuSkyShadowLight
val NeuMintShadowDark = NeuSkyShadowDark
val NeuMintBevel = NeuSkyBevel

// 3. Dark Obsidian 3D Velvet Neumorphism (Pro Titanium-Obsidian Dark Mode)
val NeuDarkBase = Color(0xFF151A24)         // Sculpted titanium-obsidian 3D canvas
val NeuDarkRaised = Color(0xFF1E2533)       // 3D raised obsidian card surface with rich separation
val NeuDarkInset = Color(0xFF0E121A)        // Deep carved obsidian inset trough
val NeuDarkShadowLight = Color(0xFF2F3A4E)  // Luminous steel-blue top-left 3D highlight
val NeuDarkShadowDark = Color(0xFF07090E)   // Deep abyssal bottom-right 3D drop shadow
val NeuDarkBevel = Color(0xFF3E4B63)        // Crisp top-left dark-mode specular rim

// Backward-compatible semantic aliases
val IosGroupedBgLight = NeuSkyBase
val IosSurfaceCardLight = NeuSkyRaised
val IosElevatedGlassLight = NeuSkyInset

val IosGroupedBgDark = NeuDarkBase
val IosSurfaceCardDark = NeuDarkRaised
val IosElevatedGlassDark = NeuDarkInset

// Core Brand & Clinical Sky Tokens
val SapphirePrimary = Color(0xFF0D253F)
val SapphireAccent = Color(0xFF0284C7)
val SkyPrimary = Color(0xFF0284C7)
val SkyPrimaryDeep = Color(0xFF0369A1)
val SkyPrimaryBright = Color(0xFF38BDF8)
val SkySoftBg = Color(0xFFD8ECFD)

// Semantic Verification / Healthy Status Emerald (reserved for Verify/Approve/Claim/+1 COL)
val EmeraldOptimal = Color(0xFF059669)
val EmeraldSoftBg = Color(0xFFD1FAE5)

// ============================================================================
// 7-ROLE FUNCTIONAL 3D KEYCAP BUTTON TOKENS (IDENTICAL FUNCTION = SAME COLOR)
// ============================================================================

// 1. CREATE / LOG / ADD / SAVE / APPLY — Royal Sky-Azure 3D Keycap
val ActionCreateLight = Color(0xFF0284C7)
val ActionCreateDark = Color(0xFF0EA5E9)

// 2. VERIFY / APPROVE / PAIR / CLAIM +1 COL — Clinical Emerald 3D Keycap
val ActionVerifyLight = Color(0xFF059669)
val ActionVerifyDark = Color(0xFF10B981)

// 3. AI INTELLIGENCE / OPTIMIZE / SMART BRIDGES / ASK AI — Royal Indigo-Violet 3D Keycap
val ActionAiLight = Color(0xFF4F46E5)
val ActionAiDark = Color(0xFF6366F1)

// 4. EXPORT / OFFICIAL PDF / JOINING REPORT / CALENDAR SYNC — Warm Amber-Gold 3D Keycap
val ActionExportLight = Color(0xFFD97706)
val ActionExportDark = Color(0xFFF59E0B)

// 5. SHARE / WHATSAPP HANDOVER / COPY MEMO / SLIP PHOTO — Deep Clinical Teal 3D Keycap
val ActionShareLight = Color(0xFF0D9488)
val ActionShareDark = Color(0xFF14B8A6)

// 6. EDIT / FILTER / SYNC HOLIDAYS / UTILITY — Royal Cobalt Blue 3D Keycap
val ActionEditLight = Color(0xFF2563EB)
val ActionEditDark = Color(0xFF3B82F6)

// 7. DELETE / CLEAR / CANCEL / URGENT ALERT — Crisp Crimson Red 3D Keycap
val ActionDestructiveLight = Color(0xFFDC2626)
val ActionDestructiveDark = Color(0xFFEF4444)

// Spreadsheet Category Authentic Colors (tuned for high contrast on 3D Neumorphic surfaces)
val BadgeClGreen = Color(0xFF0284C7)      // Harmonized Clinical Sky-Blue for CL primary leave
val BadgeColCyan = Color(0xFF0E7490)
val BadgeInLieuLavender = Color(0xFF6D28D9)
val BadgePlGold = Color(0xFFB45309)
val BadgeGhLime = Color(0xFF059669)       // Clinical Emerald for GH Worked / Earned Credit
val BadgeMlOrange = Color(0xFFC2410C)
val BadgeRhSlate = Color(0xFF334155)
val BadgeElNeutral = Color(0xFF475569)
val BadgeOnDutyBlue = Color(0xFF1D4ED8)
val BadgeWeekOffTeal = Color(0xFF0F766E)
val BadgeMaternityRose = Color(0xFFBE185D)
val BadgePaternityIndigo = Color(0xFF4338CA)
val BadgeAdoptionPurple = Color(0xFF7E22CE)
val BadgeSclTeal = Color(0xFF0F766E)
val BadgeUelPaBronze = Color(0xFF92400E)

val StatusAlertRed = Color(0xFFDC2626)
val StatusVerifiedGreen = Color(0xFF059669)
val StatusPendingOrange = Color(0xFFD97706)

// High-Contrast Accent Tokens
val NeonCyanText = Color(0xFF0284C7)
val NeonCyanBright = Color(0xFF38BDF8)
val NeonAquaAccent = Color(0xFF0EA5E9)
val IosDarkDockSurface = NeuDarkRaised
val IosSquircleGlassFill = NeuDarkInset
