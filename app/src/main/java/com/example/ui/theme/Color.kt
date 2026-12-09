package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// UI-NEUMORPHISM 3D SOFT-UI PALETTE (https://akaspanion.github.io/ui-neumorphism/)
// True 3D physical extrusion requires baseBg & surfaceRaised to sit at a cohesive
// mid-tone luminance so pure #FFFFFF top-left specular highlights and deep cool
// bottom-right ambient shadows create unmistakable 3D physical depth.
// ============================================================================

// 1. Signature ui-neumorphism Ice-Slate Clay (Exact Match to Paper Critic Reference Screenshots)
val NeuSkyBase = Color(0xFFDDE4EE)          // Cohesive cool ice-slate 3D neumorphic clay canvas
val NeuSkyRaised = Color(0xFFE1E8F2)        // Monochromatic sculpted 3D extruded clay surface
val NeuSkyInset = Color(0xFFD3DCE8)         // Deeply carved concave inset well & stadium trough surface
val NeuSkyShadowLight = Color(0xFFFFFFFF)   // Pure #FFFFFF top-left 3D specular light source
val NeuSkyShadowDark = Color(0xFF9BAAC2)    // Authentic ui-neumorphism cool slate bottom-right drop shadow
val NeuSkyBevel = Color(0xFFFFFFFF)         // Specular top-left 3D edge bevel highlight

// 2. Classic ui-neumorphism Pearl Alabaster (Authentic #E0E5EC Soft-UI Palette)
val NeuLightBase = Color(0xFFE0E5EC)        // Authentic ui-neumorphism #E0E5EC 3D base canvas
val NeuLightRaised = Color(0xFFE4E9F0)      // Sculpted pearl-alabaster raised surface
val NeuLightInset = Color(0xFFD6DCE5)       // Deep carved platinum inset well & stadium channel
val NeuLightShadowLight = Color(0xFFFFFFFF) // Pure #FFFFFF top-left specular highlight
val NeuLightShadowDark = Color(0xFFA3B1C6)  // Classic ui-neumorphism #A3B1C6 ambient cast shadow
val NeuLightBevel = Color(0xFFFFFFFF)       // Crisp 3D edge bevel

// Legacy aliases routed to Sky Blue 3D so any indirect reference stays harmonized
val NeuMintBase = NeuSkyBase
val NeuMintRaised = NeuSkyRaised
val NeuMintInset = NeuSkyInset
val NeuMintShadowLight = NeuSkyShadowLight
val NeuMintShadowDark = NeuSkyShadowDark
val NeuMintBevel = NeuSkyBevel

// 3. Dark Obsidian 3D Velvet Neumorphism (Pro Carbon-Obsidian Dark Mode)
val NeuDarkBase = Color(0xFF151C26)         // Mid-dark obsidian-slate 3D canvas (allows deep #05070B shadow contrast)
val NeuDarkRaised = Color(0xFF1A2330)       // Sculpted graphite-titanium raised card surface
val NeuDarkInset = Color(0xFF0E141C)        // Deep carved obsidian inset trough
val NeuDarkShadowLight = Color(0xFF2B394E)  // Luminous steel-blue top-left 3D highlight
val NeuDarkShadowDark = Color(0xFF05070B)   // Abyssal bottom-right 3D drop shadow
val NeuDarkBevel = Color(0xFF3D506E)        // Crisp top-left dark-mode specular rim

// Backward-compatible semantic aliases
val IosGroupedBgLight = NeuSkyBase
val IosSurfaceCardLight = NeuSkyRaised
val IosElevatedGlassLight = NeuSkyInset

val IosGroupedBgDark = NeuDarkBase
val IosSurfaceCardDark = NeuDarkRaised
val IosElevatedGlassDark = NeuDarkInset

// Core Brand & Authoritative Slate-Navy Soft-UI Tokens (Matching Paper Critic Slate-Blue #335C87)
val SapphirePrimary = Color(0xFF1E3A5F)
val SapphireAccent = Color(0xFF335C87)
val SkyPrimary = Color(0xFF335C87)
val SkyPrimaryDeep = Color(0xFF24466B)
val SkyPrimaryBright = Color(0xFF5B87B8)
val SkySoftBg = Color(0xFFD6E0F2)

// Semantic Verification / Healthy Status Emerald (Matching Paper Critic Mint-Emerald #1F7A54)
val EmeraldOptimal = Color(0xFF1E7E57)
val EmeraldSoftBg = Color(0xFFD2EAD9)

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
