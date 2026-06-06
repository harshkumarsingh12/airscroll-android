package com.example.auto_scroll.gesture

import com.example.auto_scroll.domain.model.HandResult
import com.example.auto_scroll.domain.model.Landmark
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Pure 2D geometry helpers used by the gesture classifier. Everything is computed
 * from normalised landmark coordinates so it is resolution-independent and unit-testable.
 * Z is ignored — it is the noisiest channel in the on-device model.
 */
object GestureGeometry {

    fun distance(a: Landmark, b: Landmark): Float = hypot(a.x - b.x, a.y - b.y)

    // Angle (degrees) at vertex [b] formed by points a-b-c. Range 0..180.
    fun angle(a: Landmark, b: Landmark, c: Landmark): Float {
        val v1x = a.x - b.x
        val v1y = a.y - b.y
        val v2x = c.x - b.x
        val v2y = c.y - b.y
        val dot = v1x * v2x + v1y * v2y
        val mag = sqrt(v1x * v1x + v1y * v1y) * sqrt(v2x * v2x + v2y * v2y)
        if (mag <= 1e-6f) return 0f
        val cos = (dot / mag).coerceIn(-1f, 1f)
        return Math.toDegrees(acos(cos).toDouble()).toFloat()
    }

    // A representative palm scale: wrist to middle-finger MCP distance.
    fun handScale(hand: HandResult): Float {
        return distance(
            hand.landmark(com.example.auto_scroll.domain.model.HandLandmark.WRIST),
            hand.landmark(com.example.auto_scroll.domain.model.HandLandmark.MIDDLE_MCP),
        ).coerceAtLeast(1e-4f)
    }
}
