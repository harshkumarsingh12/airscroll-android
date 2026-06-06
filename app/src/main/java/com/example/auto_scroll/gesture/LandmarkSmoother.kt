package com.example.auto_scroll.gesture

import com.example.auto_scroll.domain.model.HandResult
import com.example.auto_scroll.domain.model.Landmark

/**
 * Exponential-moving-average smoother for landmark noise. Each incoming landmark is
 * blended with its previous smoothed value: out = prev*(1-α) + new*α.
 * Lower α => smoother but laggier. Reset when the hand is lost so a re-detected hand
 * doesn't drift from stale positions.
 */
class LandmarkSmoother(private val alpha: Float = 0.5f) {

    private var smoothed: List<Landmark>? = null

    fun reset() {
        smoothed = null
    }

    fun smooth(hand: HandResult): HandResult {
        val prev = smoothed
        val next: List<Landmark> = if (prev == null || prev.size != hand.landmarks.size) {
            hand.landmarks
        } else {
            hand.landmarks.mapIndexed { i, lm ->
                val p = prev[i]
                Landmark(
                    x = p.x + (lm.x - p.x) * alpha,
                    y = p.y + (lm.y - p.y) * alpha,
                    z = p.z + (lm.z - p.z) * alpha,
                )
            }
        }
        smoothed = next
        return hand.copy(landmarks = next)
    }
}
