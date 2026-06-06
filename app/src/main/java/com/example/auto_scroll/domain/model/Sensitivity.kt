package com.example.auto_scroll.domain.model

/**
 * Detection sensitivity preset. Controls how aggressively the gesture engine
 * accepts poses and swipes. CUSTOM lets the user drive the raw values directly
 * (persisted separately in settings).
 */
enum class Sensitivity(
    val displayName: String,
    // Required consecutive stable frames before a static pose is accepted.
    val stabilityFrames: Int,
    // Normalised vertical distance the index tip must travel for a swipe.
    val swipeDistance: Float,
    // Minimum normalised velocity (per frame) for a swipe to count.
    val swipeVelocity: Float,
) {
    LOW("Low", stabilityFrames = 5, swipeDistance = 0.20f, swipeVelocity = 0.020f),
    MEDIUM("Medium", stabilityFrames = 3, swipeDistance = 0.14f, swipeVelocity = 0.015f),
    HIGH("High", stabilityFrames = 2, swipeDistance = 0.10f, swipeVelocity = 0.010f),
    CUSTOM("Custom", stabilityFrames = 3, swipeDistance = 0.14f, swipeVelocity = 0.015f);
}
