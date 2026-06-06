package com.example.auto_scroll.domain.model

/**
 * All user-configurable settings, persisted via DataStore.
 *
 * Gesture map:
 *  - swipe up    → next reel
 *  - victory     → previous reel
 *  - open palm   → toggle pause / resume
 *  - thumbs up   → like (double-tap at screen centre)
 */
data class AppSettings(
    val openPalmEnabled: Boolean = true,   // toggle pause / resume
    val thumbsUpEnabled: Boolean = true,   // like
    val swipeUpEnabled: Boolean = true,    // next reel
    val victoryEnabled: Boolean = true,    // previous reel

    val sensitivity: Sensitivity = Sensitivity.MEDIUM,
    val cooldownMs: Long = 600L,

    // Custom sensitivity raw values (used only when sensitivity == CUSTOM)
    val customStabilityFrames: Int = 10,
    val customSwipeDistance: Float = 0.20f,
    val customSwipeVelocity: Float = 0.022f,
) {
    // Whether a given gesture type is currently enabled by the user.
    fun isEnabled(type: GestureType): Boolean = when (type) {
        GestureType.OPEN_PALM -> openPalmEnabled
        GestureType.THUMBS_UP -> thumbsUpEnabled
        GestureType.SWIPE_UP -> swipeUpEnabled
        GestureType.VICTORY -> victoryEnabled
        GestureType.CLOSED_FIST -> false // idle on its own; only used to arm resume while paused
        GestureType.NONE -> false
    }

    val effectiveStabilityFrames: Int
        get() = if (sensitivity == Sensitivity.CUSTOM) customStabilityFrames else sensitivity.stabilityFrames

    val effectiveSwipeDistance: Float
        get() = if (sensitivity == Sensitivity.CUSTOM) customSwipeDistance else sensitivity.swipeDistance

    val effectiveSwipeVelocity: Float
        get() = if (sensitivity == Sensitivity.CUSTOM) customSwipeVelocity else sensitivity.swipeVelocity
}
