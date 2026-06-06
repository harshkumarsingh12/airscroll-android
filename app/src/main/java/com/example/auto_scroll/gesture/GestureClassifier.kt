package com.example.auto_scroll.gesture

import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.domain.model.HandLandmark
import com.example.auto_scroll.domain.model.HandResult
import com.example.auto_scroll.gesture.GestureGeometry.distance

/**
 * Classifies a single static hand pose from landmark geometry — NO ML classification.
 *
 * A finger is considered "extended" when its TIP is farther from the wrist than its PIP
 * joint, and "folded" when the tip curls back closer to the wrist than the PIP. This
 * distance-from-wrist test is far more tolerant of a tilted / slightly-bent hand than an
 * angle-straightness test (which previously failed for natural poses), while still being
 * orientation-independent.
 */
object GestureClassifier {

    data class FingerStates(
        val thumb: Boolean,
        val index: Boolean,
        val middle: Boolean,
        val ring: Boolean,
        val pinky: Boolean,
    ) {
        val nonThumbExtendedCount = listOf(index, middle, ring, pinky).count { it }
        val nonThumbAllFolded = !index && !middle && !ring && !pinky
        val nonThumbAllExtended = index && middle && ring && pinky
    }

    fun fingerStates(hand: HandResult): FingerStates {
        val wrist = hand.landmark(HandLandmark.WRIST)

        // A finger is extended when its tip reaches farther from the wrist than its PIP joint.
        fun extended(tip: Int, pip: Int): Boolean =
            distance(hand.landmark(tip), wrist) > distance(hand.landmark(pip), wrist)

        // The thumb is short; compare its tip against the MCP knuckle.
        val thumb = distance(hand.landmark(HandLandmark.THUMB_TIP), wrist) >
            distance(hand.landmark(HandLandmark.THUMB_MCP), wrist)

        return FingerStates(
            thumb = thumb,
            index = extended(HandLandmark.INDEX_TIP, HandLandmark.INDEX_PIP),
            middle = extended(HandLandmark.MIDDLE_TIP, HandLandmark.MIDDLE_PIP),
            ring = extended(HandLandmark.RING_TIP, HandLandmark.RING_PIP),
            pinky = extended(HandLandmark.PINKY_TIP, HandLandmark.PINKY_PIP),
        )
    }

    /**
     * Returns the recognised static pose, or [GestureType.NONE].
     *
     * Static poses used: OPEN_PALM (toggles pause/resume), THUMBS_UP (like) and VICTORY
     * (previous reel). Next-reel scrolling is motion-based and handled by the engine, not
     * here. Checked in priority order so overlapping conditions resolve deterministically.
     */
    fun classify(hand: HandResult): GestureType {
        if (!hand.isValid) return GestureType.NONE
        val f = fingerStates(hand)

        // All four fingers folded → either a thumbs-up or a fist.
        if (f.nonThumbAllFolded) {
            // THUMBS_UP needs the thumb EXTENDED and the clear topmost point. A fist tucks the
            // thumb level with the fingers, so it falls through to CLOSED_FIST instead.
            if (f.thumb && isThumbPointingUp(hand)) return GestureType.THUMBS_UP
            return GestureType.CLOSED_FIST
        }

        // OPEN_PALM: all four fingers AND the thumb extended (a deliberate full palm).
        // Requiring the thumb keeps a single-finger swipe or a partly-open hand from being
        // read as an open palm, so it won't pause on its own.
        if (f.nonThumbAllExtended && f.thumb) {
            return GestureType.OPEN_PALM
        }

        // VICTORY: index + middle extended, ring + pinky folded (the classic peace sign).
        if (f.index && f.middle && !f.ring && !f.pinky) {
            return GestureType.VICTORY
        }

        return GestureType.NONE
    }

    /**
     * True when the hand is a "pointing" index finger: index extended, middle folded
     * (ring/pinky ignored). Used to gate swipe detection so that *raising the hand* into a
     * Victory / Thumbs-up / Open-palm pose never registers as an upward flick. Victory has
     * the middle finger up, thumbs-up has the index down, open palm has the middle up — all
     * fail this test, so only a genuine index-finger flick can scroll.
     */
    fun isPointingIndex(hand: HandResult): Boolean {
        if (!hand.isValid) return false
        val f = fingerStates(hand)
        return f.index && !f.middle
    }

    private fun isThumbPointingUp(hand: HandResult): Boolean {
        val tip = hand.landmark(HandLandmark.THUMB_TIP)
        val wrist = hand.landmark(HandLandmark.WRIST)
        val indexMcp = hand.landmark(HandLandmark.INDEX_MCP)
        // The thumb must be the clear topmost point: above the wrist, above the index
        // knuckle, and above EVERY folded fingertip. In a fist the thumb sits level with the
        // folded fingers, so it fails this — which is what stops a fist reading as thumbs-up.
        val fingertips = listOf(
            hand.landmark(HandLandmark.INDEX_TIP),
            hand.landmark(HandLandmark.MIDDLE_TIP),
            hand.landmark(HandLandmark.RING_TIP),
            hand.landmark(HandLandmark.PINKY_TIP),
        )
        return tip.y < wrist.y - 0.05f &&
            tip.y < indexMcp.y &&
            fingertips.all { tip.y < it.y - 0.02f }
    }
}
