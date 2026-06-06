package com.example.auto_scroll

import com.example.auto_scroll.domain.model.AppSettings
import com.example.auto_scroll.domain.model.GestureEvent
import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.domain.model.HandResult
import com.example.auto_scroll.domain.model.Landmark
import com.example.auto_scroll.gesture.GestureClassifier
import com.example.auto_scroll.gesture.GestureEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM unit tests for the gesture recognition logic. They build synthetic 21-point
 * hands and verify classification + the safety pipeline (stability, hold, cooldown) for
 * the current scheme:
 *   swipe up = next, swipe down = previous, open palm = toggle pause/resume, thumbs up = like.
 */
class GestureLogicTest {

    // ---- landmark builders ----

    private fun lm(x: Float, y: Float) = Landmark(x, y, 0f)

    /** Straight finger pointing up (extended). Returns MCP, PIP, DIP, TIP. */
    private fun straight(mx: Float, my: Float) =
        listOf(lm(mx, my), lm(mx, my - 0.08f), lm(mx, my - 0.14f), lm(mx, my - 0.20f))

    /** Curled finger (folded back toward the palm). */
    private fun curled(mx: Float, my: Float) =
        listOf(lm(mx, my), lm(mx, my - 0.08f), lm(mx, my - 0.03f), lm(mx, my + 0.02f))

    private val thumbExtended =
        listOf(lm(0.44f, 0.80f), lm(0.40f, 0.72f), lm(0.36f, 0.64f), lm(0.32f, 0.56f))
    private val thumbFolded =
        listOf(lm(0.44f, 0.80f), lm(0.40f, 0.74f), lm(0.42f, 0.70f), lm(0.44f, 0.71f))
    private val thumbUp =
        listOf(lm(0.44f, 0.80f), lm(0.42f, 0.70f), lm(0.40f, 0.58f), lm(0.38f, 0.46f))

    private fun hand(
        thumb: List<Landmark>,
        index: List<Landmark>,
        middle: List<Landmark>,
        ring: List<Landmark>,
        pinky: List<Landmark>,
        ts: Long = 0L,
    ): HandResult {
        val pts = ArrayList<Landmark>(21)
        pts.add(lm(0.5f, 0.9f)) // wrist
        pts.addAll(thumb)
        pts.addAll(index)
        pts.addAll(middle)
        pts.addAll(ring)
        pts.addAll(pinky)
        return HandResult(landmarks = pts, confidence = 0.95f, isRightHand = true, timestampMs = ts)
    }

    private fun openPalm(ts: Long = 0L) = hand(
        thumbExtended, straight(0.40f, 0.60f), straight(0.50f, 0.60f),
        straight(0.58f, 0.60f), straight(0.66f, 0.60f), ts,
    )

    private fun thumbsUp(ts: Long = 0L) = hand(
        thumbUp, curled(0.40f, 0.60f), curled(0.50f, 0.60f),
        curled(0.58f, 0.60f), curled(0.66f, 0.60f), ts,
    )

    private fun victory(ts: Long = 0L) = hand(
        thumbFolded, straight(0.40f, 0.60f), straight(0.50f, 0.60f),
        curled(0.58f, 0.60f), curled(0.66f, 0.60f), ts,
    )

    private fun fist(ts: Long = 0L) = hand(
        thumbFolded, curled(0.40f, 0.60f), curled(0.50f, 0.60f),
        curled(0.58f, 0.60f), curled(0.66f, 0.60f), ts,
    )

    /**
     * A realistic "pointing index finger" hand (index extended, others folded), translated
     * up by [shiftUp]. The whole hand moves, so the finger stays pointing throughout — this
     * is what a genuine upward flick looks like and what the swipe detector expects.
     */
    private fun pointingHand(shiftUp: Float, ts: Long): HandResult {
        fun p(x: Float, y: Float) = lm(x, y - shiftUp)
        val pts = listOf(
            p(0.50f, 0.80f),                                              // wrist
            p(0.44f, 0.78f), p(0.42f, 0.74f), p(0.44f, 0.72f), p(0.46f, 0.72f), // thumb (tucked)
            p(0.48f, 0.70f), p(0.48f, 0.60f), p(0.48f, 0.52f), p(0.48f, 0.45f), // index extended
            p(0.52f, 0.70f), p(0.52f, 0.62f), p(0.52f, 0.66f), p(0.52f, 0.68f), // middle curled
            p(0.56f, 0.70f), p(0.56f, 0.62f), p(0.56f, 0.66f), p(0.56f, 0.68f), // ring curled
            p(0.60f, 0.70f), p(0.60f, 0.62f), p(0.60f, 0.66f), p(0.60f, 0.68f), // pinky curled
        )
        return HandResult(landmarks = pts, confidence = 0.95f, isRightHand = true, timestampMs = ts)
    }

    // ---- classifier ----

    @Test fun classifies_open_palm() =
        assertEquals(GestureType.OPEN_PALM, GestureClassifier.classify(openPalm()))

    @Test fun classifies_thumbs_up() =
        assertEquals(GestureType.THUMBS_UP, GestureClassifier.classify(thumbsUp()))

    @Test fun classifies_victory() =
        assertEquals(GestureType.VICTORY, GestureClassifier.classify(victory()))

    @Test fun fist_classifies_as_fist_not_thumbs_up() =
        assertEquals(GestureType.CLOSED_FIST, GestureClassifier.classify(fist()))

    @Test fun pointing_hand_is_none() =
        assertEquals(GestureType.NONE, GestureClassifier.classify(pointingHand(0f, 0L)))

    @Test fun pointing_hand_is_recognised_as_pointing() =
        assertTrue(GestureClassifier.isPointingIndex(pointingHand(0f, 0L)))

    @Test fun raising_victory_does_not_scroll() {
        // Moving a Victory pose upward must NOT fire a swipe (the bug being fixed).
        val engine = GestureEngine()
        val settings = AppSettings()
        var ts = 0L
        var scrolls = 0
        // Victory hand translated upward over several frames.
        for (shift in listOf(0f, 0.06f, 0.12f, 0.18f, 0.24f)) {
            val v = victory(ts).let { h -> h.copy(landmarks = h.landmarks.map { it.copy(y = it.y - shift) }) }
            val out = engine.process(v, settings, ts)
            if (out.event == GestureEvent.NEXT_REEL) scrolls++
            ts += 50
        }
        assertEquals("Raising a Victory must not scroll up", 0, scrolls)
    }

    // ---- engine: motion ----

    @Test fun swipe_up_fires_next_reel() {
        val engine = GestureEngine()
        val settings = AppSettings()
        var next = 0
        var prev = 0
        var ts = 0L
        // A pointing hand flicked upward (whole hand translates up).
        for (shift in listOf(0f, 0.06f, 0.12f, 0.18f, 0.24f, 0.30f)) {
            val out = engine.process(pointingHand(shift, ts), settings, ts)
            if (out.event == GestureEvent.NEXT_REEL) next++
            if (out.event == GestureEvent.PREVIOUS_REEL) prev++
            ts += 50
        }
        assertEquals(1, next)
        assertEquals(0, prev)
    }

    @Test fun victory_fires_previous_reel() {
        val engine = GestureEngine()
        val settings = AppSettings()
        var prev = 0
        var ts = 0L
        repeat(16) {
            val out = engine.process(victory(ts), settings, ts)
            if (out.event == GestureEvent.PREVIOUS_REEL) prev++
            ts += 60
        }
        assertEquals(1, prev)
    }

    // ---- engine: poses ----

    @Test fun fist_triggers_nothing_while_running() {
        val engine = GestureEngine()
        val settings = AppSettings()
        var ts = 0L
        var events = 0
        repeat(20) {
            val out = engine.process(fist(ts), settings, ts)
            if (out.event != GestureEvent.NONE) events++
            ts += 60
        }
        assertEquals("A fist must be idle while running", 0, events)
        assertTrue(!engine.isPaused())
    }

    @Test fun open_palm_never_pauses() {
        val engine = GestureEngine()
        val settings = AppSettings()
        var ts = 0L
        var events = 0
        repeat(40) {
            val out = engine.process(openPalm(ts), settings, ts)
            if (out.event != GestureEvent.NONE) events++
            ts += 60
        }
        assertEquals("No gesture may pause detection", 0, events)
        assertTrue("Detection must stay running", !engine.isPaused())
    }

    @Test fun manual_pause_then_fist_open_resumes() {
        val engine = GestureEngine()
        val settings = AppSettings()
        var ts = 0L

        engine.setPaused(true)

        // A lone open palm must NOT resume.
        var early = 0
        repeat(6) {
            val out = engine.process(openPalm(ts), settings, ts)
            if (out.event == GestureEvent.RESUME) early++
            ts += 60
        }
        assertEquals("Open palm alone must not resume", 0, early)
        assertTrue(engine.isPaused())

        // Clench a fist...
        repeat(6) { engine.process(fist(ts), settings, ts); ts += 60 }
        // ...then open the hand -> resume.
        var resumeCount = 0
        repeat(10) {
            val out = engine.process(openPalm(ts), settings, ts)
            if (out.event == GestureEvent.RESUME) resumeCount++
            ts += 60
        }
        assertEquals(1, resumeCount)
        assertTrue(!engine.isPaused())
    }

    @Test fun manual_pause_blocks_gestures_until_resumed() {
        val engine = GestureEngine()
        val settings = AppSettings()
        var ts = 0L

        engine.setPaused(true)
        var blocked = 0
        repeat(16) {
            val out = engine.process(victory(ts), settings, ts)
            if (out.event != GestureEvent.NONE) blocked++
            ts += 60
        }
        assertEquals("Paused detection ignores gestures", 0, blocked)

        engine.setPaused(false)
        var prev = 0
        repeat(16) {
            val out = engine.process(victory(ts), settings, ts)
            if (out.event == GestureEvent.PREVIOUS_REEL) prev++
            ts += 60
        }
        assertEquals("Resumed detection acts again", 1, prev)
    }

    @Test fun thumbs_up_fires_like_once() {
        val engine = GestureEngine()
        val settings = AppSettings()
        var likes = 0
        var ts = 0L
        repeat(16) {
            val out = engine.process(thumbsUp(ts), settings, ts)
            if (out.event == GestureEvent.LIKE) likes++
            ts += 60
        }
        assertEquals(1, likes)
    }

    @Test fun low_confidence_is_ignored() {
        val engine = GestureEngine()
        val settings = AppSettings()
        val weak = openPalm().copy(confidence = 0.4f)
        val out = engine.process(weak, settings, 100L)
        assertEquals(GestureType.NONE, out.gesture)
        assertEquals(GestureEvent.NONE, out.event)
    }
}
