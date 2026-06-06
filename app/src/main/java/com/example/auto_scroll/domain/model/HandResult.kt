package com.example.auto_scroll.domain.model

/** A single normalised 3D landmark. x/y are in [0..1] image space, z is relative depth. */
data class Landmark(val x: Float, val y: Float, val z: Float)

/**
 * Decoupled representation of one detected hand. We translate MediaPipe's
 * HandLandmarkerResult into this so the gesture engine has no MediaPipe dependency
 * and can be unit-tested with plain data.
 *
 * @param landmarks the 21 hand landmarks (see [HandLandmark] indices).
 * @param confidence hand-presence / handedness score in [0..1].
 * @param timestampMs frame timestamp used for hold-duration and velocity math.
 */
data class HandResult(
    val landmarks: List<Landmark>,
    val confidence: Float,
    val isRightHand: Boolean,
    val timestampMs: Long,
) {
    fun landmark(index: Int): Landmark = landmarks[index]
    val isValid: Boolean get() = landmarks.size == 21
}

/**
 * Empty / no-hand result. The gesture engine treats this as "hand lost".
 */
val EMPTY_HAND_RESULTS: List<HandResult> = emptyList()

/** Canonical MediaPipe hand landmark indices (21-point model). */
object HandLandmark {
    const val WRIST = 0

    const val THUMB_CMC = 1
    const val THUMB_MCP = 2
    const val THUMB_IP = 3
    const val THUMB_TIP = 4

    const val INDEX_MCP = 5
    const val INDEX_PIP = 6
    const val INDEX_DIP = 7
    const val INDEX_TIP = 8

    const val MIDDLE_MCP = 9
    const val MIDDLE_PIP = 10
    const val MIDDLE_DIP = 11
    const val MIDDLE_TIP = 12

    const val RING_MCP = 13
    const val RING_PIP = 14
    const val RING_DIP = 15
    const val RING_TIP = 16

    const val PINKY_MCP = 17
    const val PINKY_PIP = 18
    const val PINKY_DIP = 19
    const val PINKY_TIP = 20

    // Connections used to draw the hand skeleton overlay.
    val CONNECTIONS: List<Pair<Int, Int>> = listOf(
        // Thumb
        WRIST to THUMB_CMC, THUMB_CMC to THUMB_MCP, THUMB_MCP to THUMB_IP, THUMB_IP to THUMB_TIP,
        // Index
        WRIST to INDEX_MCP, INDEX_MCP to INDEX_PIP, INDEX_PIP to INDEX_DIP, INDEX_DIP to INDEX_TIP,
        // Middle
        INDEX_MCP to MIDDLE_MCP, MIDDLE_MCP to MIDDLE_PIP, MIDDLE_PIP to MIDDLE_DIP, MIDDLE_DIP to MIDDLE_TIP,
        // Ring
        MIDDLE_MCP to RING_MCP, RING_MCP to RING_PIP, RING_PIP to RING_DIP, RING_DIP to RING_TIP,
        // Pinky
        RING_MCP to PINKY_MCP, PINKY_MCP to PINKY_PIP, PINKY_PIP to PINKY_DIP, PINKY_DIP to PINKY_TIP,
        // Palm base
        WRIST to PINKY_MCP,
    )
}
