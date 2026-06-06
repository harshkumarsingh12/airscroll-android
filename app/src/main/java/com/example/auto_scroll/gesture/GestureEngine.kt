package com.example.auto_scroll.gesture

import com.example.auto_scroll.domain.model.AppSettings
import com.example.auto_scroll.domain.model.GestureEvent
import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.domain.model.HandLandmark
import com.example.auto_scroll.domain.model.HandResult
import com.example.auto_scroll.util.Constants

/**
 * The heart of AirScroll. Consumes one [HandResult] per frame and applies the full
 * safety pipeline before emitting a [GestureEvent]:
 *
 *  1. Confidence gate   — frames below [Constants.MIN_CONFIDENCE] are ignored.
 *  2. Smoothing         — landmarks are EMA-smoothed to kill jitter.
 *  3. Detection         — index-finger swipe (motion) + static pose (open palm / thumbs up).
 *  4. Stability         — a pose must persist N consecutive frames to be accepted.
 *  5. Hold              — open palm must be held >= 500ms before it toggles pause/resume.
 *  6. Cooldown          — after any action, ignore triggers for the configured window.
 *  7. Latch             — a held pose fires once; the hand must leave the pose to re-arm.
 *
 * Gesture map:
 *  - swipe up (index tip down→up)   -> NEXT_REEL
 *  - swipe down (index tip up→down) -> PREVIOUS_REEL
 *  - open palm (held)               -> toggle PAUSE / RESUME
 *  - thumbs up                      -> LIKE
 *
 * Pause/resume is internal state: while paused only an Open Palm (held) is watched, which
 * resumes. Stateful and single-threaded by design — owned by the analysis loop.
 */
class GestureEngine {

    data class Output(
        val gesture: GestureType,
        val confidence: Float,
        val event: GestureEvent,
        val paused: Boolean,
    )

    // Higher alpha = more responsive (less lag), still enough to suppress jitter.
    private val smoother = LandmarkSmoother(alpha = 0.6f)

    private var paused = false
    private var resumeArmed = false // set when a fist is seen while paused (clench before open)
    private var cooldownUntilMs = 0L

    private var lastPose = GestureType.NONE
    private var poseFrameCount = 0
    private var lastFiredPose = GestureType.NONE

    // Index-tip vertical trail for swipe detection: (y, timestampMs).
    private val trail = ArrayDeque<Pair<Float, Long>>()

    fun reset() {
        smoother.reset()
        paused = false
        resumeArmed = false
        cooldownUntilMs = 0L
        lastPose = GestureType.NONE
        poseFrameCount = 0
        lastFiredPose = GestureType.NONE
        trail.clear()
    }

    fun setPaused(value: Boolean) {
        paused = value
    }

    fun isPaused(): Boolean = paused

    /**
     * Process one frame. Pass the most-confident hand, or null when no hand is present.
     */
    fun process(hand: HandResult?, settings: AppSettings, nowMs: Long): Output {
        // 1. Confidence / presence gate.
        if (hand == null || !hand.isValid || hand.confidence < Constants.MIN_CONFIDENCE) {
            onHandLost()
            return Output(GestureType.NONE, hand?.confidence ?: 0f, GestureEvent.NONE, paused)
        }

        // 2. Smoothing.
        val smoothed = smoother.smooth(hand)

        // 3. Classification (static) + motion trail update.
        val pose = GestureClassifier.classify(smoothed)
        updateStability(pose)

        // Only accumulate the swipe trail while the hand is a pointing index finger.
        // Otherwise clear it, so raising the hand into Victory / Thumbs-up / Open-palm
        // never builds an upward motion that fires a phantom scroll.
        val pointing = GestureClassifier.isPointingIndex(smoothed)
        if (pointing) updateTrail(smoothed, nowMs) else trail.clear()

        val confidence = hand.confidence

        // 6. Cooldown gate — still report what we see, but emit nothing.
        if (nowMs < cooldownUntilMs) {
            return Output(pose, confidence, GestureEvent.NONE, paused)
        }

        val stabilityFrames = settings.effectiveStabilityFrames

        // Paused: detection ONLY pauses via the manual Pause control (overlay /
        // notification)
        if (paused) {
            if (pose == GestureType.CLOSED_FIST && poseFrameCount >= stabilityFrames) {
                resumeArmed = true
            }
            if (resumeArmed && pose == GestureType.OPEN_PALM && poseFrameCount >= stabilityFrames) {
                resumeArmed = false
                paused = false
                fire(GestureType.OPEN_PALM, settings, nowMs)
                return Output(pose, confidence, GestureEvent.RESUME, paused)
            }
            return Output(pose, confidence, GestureEvent.NONE, paused)
        }

        //Running (never auto-pauses)

        // Motion: an upward flick of a pointing index finger scrolls to the next reel.
        if (settings.swipeUpEnabled && pointing && detectSwipe(settings) == SwipeDirection.UP) {
            trail.clear()
            fire(GestureType.SWIPE_UP, settings, nowMs)
            return Output(GestureType.SWIPE_UP, confidence, GestureEvent.NEXT_REEL, paused)
        }

        // Static poses (stable, re-armed): victory = previous reel, thumbs up = like.
        // Open palm and closed fist do nothing here — they are idle while running.
        if (poseFrameCount >= stabilityFrames && lastFiredPose != pose) {
            when (pose) {
                GestureType.VICTORY -> if (settings.victoryEnabled) {
                    fire(GestureType.VICTORY, settings, nowMs)
                    return Output(pose, confidence, GestureEvent.PREVIOUS_REEL, paused)
                }
                GestureType.THUMBS_UP -> if (settings.thumbsUpEnabled) {
                    fire(GestureType.THUMBS_UP, settings, nowMs)
                    return Output(pose, confidence, GestureEvent.LIKE, paused)
                }
                else -> Unit
            }
        }

        return Output(pose, confidence, GestureEvent.NONE, paused)
    }

    private enum class SwipeDirection { NONE, UP, DOWN }

    //The [GestureType] that produced the most recent fired event (for analytics).
    var lastActionGesture: GestureType = GestureType.NONE
        private set

    private fun fire(pose: GestureType, settings: AppSettings, nowMs: Long) {
        cooldownUntilMs = nowMs + settings.cooldownMs
        lastFiredPose = pose
        lastActionGesture = pose
    }

    private fun onHandLost() {
        smoother.reset()
        lastPose = GestureType.NONE
        poseFrameCount = 0
        lastFiredPose = GestureType.NONE
        trail.clear()
        resumeArmed = false
    }

    private fun updateStability(pose: GestureType) {
        if (pose == lastPose) {
            poseFrameCount++
        } else {
            lastPose = pose
            poseFrameCount = 1
            lastFiredPose = GestureType.NONE
        }
    }

    private fun updateTrail(hand: HandResult, nowMs: Long) {
        val tipY = hand.landmark(HandLandmark.INDEX_TIP).y
        trail.addLast(tipY to nowMs)
        while (trail.size > Constants.HISTORY_SIZE) trail.removeFirst()
        while (trail.size > 2 && nowMs - trail.first().second > 500L) trail.removeFirst()
    }

    /**
     * Detects an index-finger swipe over the recent trail. The tip must travel more than
     * [AppSettings.effectiveSwipeDistance] (normalised) with per-frame velocity above
     * [AppSettings.effectiveSwipeVelocity]. Micro movements fail both thresholds.
     *
     * Up   = tip y decreased (moved up)   -> [SwipeDirection.UP].
     * Down = tip y increased (moved down) -> [SwipeDirection.DOWN].
     */
    private fun detectSwipe(settings: AppSettings): SwipeDirection {
        if (trail.size < 4) return SwipeDirection.NONE
        val first = trail.first().first
        val last = trail.last().first
        val signedUp = first - last // positive == moved up
        val magnitude = kotlin.math.abs(signedUp)
        val perFrameVelocity = magnitude / (trail.size - 1)
        if (magnitude < settings.effectiveSwipeDistance ||
            perFrameVelocity < settings.effectiveSwipeVelocity
        ) {
            return SwipeDirection.NONE
        }
        return if (signedUp > 0f) SwipeDirection.UP else SwipeDirection.DOWN
    }
}
