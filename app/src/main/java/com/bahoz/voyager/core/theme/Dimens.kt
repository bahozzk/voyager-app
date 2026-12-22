package com.bahoz.voyager.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ──────────────────────────────────────────────────────────────
// Spacing Scale (4dp grid)
// ──────────────────────────────────────────────────────────────

@Immutable
data class VoyagerSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp,
)

val LocalSpacing = staticCompositionLocalOf { VoyagerSpacing() }

// ──────────────────────────────────────────────────────────────
// Motion Tokens (durations in ms)
// ──────────────────────────────────────────────────────────────

@Immutable
data class VoyagerMotion(
    /** 100–150ms: swap rotation, press/ripple, chip selection */
    val quick: Int = 150,
    /** 250–300ms: expand/collapse, tab switch */
    val standard: Int = 300,
    /** 400–500ms spring-based: screen transitions, card morphs */
    val emphasized: Int = 450,
)

val LocalMotion = staticCompositionLocalOf { VoyagerMotion() }

// ──────────────────────────────────────────────────────────────
// Minimum Touch Target
// ──────────────────────────────────────────────────────────────

val MinTouchTarget = 48.dp

// ──────────────────────────────────────────────────────────────
// Tight Transfer Threshold (minutes)
// ──────────────────────────────────────────────────────────────

const val TightTransferThresholdMinutes = 7L
