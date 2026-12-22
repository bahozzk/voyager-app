package com.bahoz.voyager.core.theme

import androidx.compose.ui.graphics.Color

// ──────────────────────────────────────────────────────────────
// Brand Accent — Signal Orange (#FF5C39 / #E8481F)
// Kept for backward compatibility aliases
// ──────────────────────────────────────────────────────────────

val AccentBlue = Color(0xFFE8481F)
val AccentBlueDark = Color(0xFFFF5C39)
val AccentBlueGlow = Color(0x26FF5C39) // 15% opacity
val AccentBlueSubtle = Color(0x14FF5C39) // 8% opacity

// ──────────────────────────────────────────────────────────────
// Primary Tonal Palette — Signal Orange (Warm & Energetic Velocity)
// ──────────────────────────────────────────────────────────────

// Light
val PrimaryLight = Color(0xFFE8481F)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFFFD9C7)
val OnPrimaryContainerLight = Color(0xFF3D1002)

// Dark
val PrimaryDark = Color(0xFFFF5C39)
val OnPrimaryDark = Color(0xFF3D1002)
val PrimaryContainerDark = Color(0xFF7A2006)
val OnPrimaryContainerDark = Color(0xFFFFD9C7)

// ──────────────────────────────────────────────────────────────
// Secondary Tonal Palette — Slate Gray (Neutral & Refined)
// ──────────────────────────────────────────────────────────────

// Light
val SecondaryLight = Color(0xFF5C5957)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFE6E0DD)
val OnSecondaryContainerLight = Color(0xFF1C1A19)

// Dark
val SecondaryDark = Color(0xFFC9C3C1)
val OnSecondaryDark = Color(0xFF2E2C2B)
val SecondaryContainerDark = Color(0xFF454240)
val OnSecondaryContainerDark = Color(0xFFE6E0DD)

// ──────────────────────────────────────────────────────────────
// Tertiary Tonal Palette — Rail Teal for "Direct" & Info
// ──────────────────────────────────────────────────────────────

// Light
val TertiaryLight = Color(0xFF0F766E)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFCCFBF1)
val OnTertiaryContainerLight = Color(0xFF042F2E)

// Dark
val TertiaryDark = Color(0xFF5EEAD4)
val OnTertiaryDark = Color(0xFF042F2E)
val TertiaryContainerDark = Color(0xFF115E59)
val OnTertiaryContainerDark = Color(0xFFCCFBF1)

// ──────────────────────────────────────────────────────────────
// Error Tonal Palette
// ──────────────────────────────────────────────────────────────

// Light
val ErrorLight = Color(0xFFDC2626)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFEF2F2)
val OnErrorContainerLight = Color(0xFF991B1B)

// Dark
val ErrorDark = Color(0xFFF87171)
val OnErrorDark = Color(0xFF450A0A)
val ErrorContainerDark = Color(0xFF450A0A)
val OnErrorContainerDark = Color(0xFFFECACA)

// ──────────────────────────────────────────────────────────────
// Neutral / Surface — Light (#F8F9FA / Pure White)
// ──────────────────────────────────────────────────────────────

val BackgroundLight = Color(0xFFF8FAFC)
val OnBackgroundLight = Color(0xFF0F172A) // Deep slate
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF0F172A)
val SurfaceVariantLight = Color(0xFFF1F5F9)
val OnSurfaceVariantLight = Color(0xFF64748B) // Muted slate

// 5-tier tonal surface container ladder — light
val SurfaceDimLight = Color(0xFFE2E8F0)
val SurfaceBrightLight = Color(0xFFFFFFFF)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF8FAFC)
val SurfaceContainerLight = Color(0xFFF1F5F9)
val SurfaceContainerHighLight = Color(0xFFE2E8F0)
val SurfaceContainerHighestLight = Color(0xFFCBD5E1)

// Outline — light
val OutlineLight = Color(0xFF94A3B8)
val OutlineVariantLight = Color(0xFFE2E8F0)

// Inverse — light
val InverseSurfaceLight = Color(0xFF1C1C20)
val InverseOnSurfaceLight = Color(0xFFF8FAFC)
val InversePrimaryLight = Color(0xFFFFB08A)

// ──────────────────────────────────────────────────────────────
// Neutral / Surface — Dark (#0A0A0C Charcoal Obsidian & #121214 Graphite)
// ──────────────────────────────────────────────────────────────

val BackgroundDark = Color(0xFF0A0A0C) // Deep Charcoal Obsidian (Zero blue tint)
val OnBackgroundDark = Color(0xFFF8FAFC) // Off-white
val SurfaceDark = Color(0xFF0A0A0C)
val OnSurfaceDark = Color(0xFFF8FAFC) // Crisp white
val SurfaceVariantDark = Color(0xFF121214)
val OnSurfaceVariantDark = Color(0xFF8E8E93) // Pure neutral silver

// 5-tier tonal surface container ladder — dark (#121214 cards, #0C0C0E inner containers)
val SurfaceDimDark = Color(0xFF070709)
val SurfaceBrightDark = Color(0xFF1C1C20)
val SurfaceContainerLowestDark = Color(0xFF070709)
val SurfaceContainerLowDark = Color(0xFF0E0E10)
val SurfaceContainerDark = Color(0xFF121214)
val SurfaceContainerHighDark = Color(0xFF161619)
val SurfaceContainerHighestDark = Color(0xFF1C1C20)

// Outline — dark
val OutlineDark = Color(0xFF2C2C30)
val OutlineVariantDark = Color(0xFF1C1C20)

// Inverse — dark
val InverseSurfaceDark = Color(0xFFF8FAFC)
val InverseOnSurfaceDark = Color(0xFF0A0A0C)
val InversePrimaryDark = Color(0xFFE8481F)

// ──────────────────────────────────────────────────────────────
// Scrim
// ──────────────────────────────────────────────────────────────
val Scrim = Color(0xFF000000)

// ──────────────────────────────────────────────────────────────
// Glow & Illumination Helpers
// ──────────────────────────────────────────────────────────────
val GradientPrimaryStart = Color(0x2EFF5C39) // ~18% orange
val GradientPrimaryEnd = Color(0x00FF5C39)   // 0% transparent
val GradientSecondaryStart = Color(0x1FE8481F)
val GradientSecondaryEnd = Color(0x00E8481F)
val GlassSurface = Color(0xEEFFFFFF)
val GlassSurfaceDark = Color(0xEE121214)
