package com.example.auto_scroll.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.auto_scroll.util.Constants

/**
 * Performs system-wide swipe/tap gestures on behalf of AirScroll. The detection
 * service does NOT touch this directly; it calls the static [instance] when connected.
 *
 * No accessibility events are read or stored — `canRetrieveWindowContent` is not
 * requested. The service only dispatches gestures (`canPerformGestures`).
 */
class AirScrollAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.i(TAG, "Accessibility service connected")
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* no-op: we don't read content */ }

    override fun onInterrupt() { /* no-op */ }

    // Swipe up: bottom-center → upper-center. Scrolls to the NEXT reel.
    fun scrollNext() {
        val m = resources.displayMetrics
        val x = m.widthPixels / 2f
        swipe(x, m.heightPixels * 0.75f, x, m.heightPixels * 0.25f)
    }

    // Swipe down: upper-center → bottom-center. Scrolls to the PREVIOUS reel.
    fun scrollPrevious() {
        val m = resources.displayMetrics
        val x = m.widthPixels / 2f
        swipe(x, m.heightPixels * 0.25f, x, m.heightPixels * 0.75f)
    }

    /**
     * Double-tap at the centre of the screen — the universal "like" gesture for Reels /
     * Shorts / Facebook video. Two quick taps in one dispatched gesture (second stroke
     * starts after a short gap so the system registers a double-tap, not a long press).
     */
    fun doubleTapCenter() {
        val m = resources.displayMetrics
        val x = m.widthPixels / 2f
        val y = m.heightPixels / 2f
        val path = Path().apply { moveTo(x, y) }
        val tap1 = GestureDescription.StrokeDescription(path, 0L, 50L)
        val tap2 = GestureDescription.StrokeDescription(path, 150L, 50L)
        dispatch(
            GestureDescription.Builder().addStroke(tap1).addStroke(tap2).build(),
            "double-tap",
        )
    }

    private fun swipe(x1: Float, y1: Float, x2: Float, y2: Float) {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, Constants.SCROLL_DURATION_MS)
        dispatch(GestureDescription.Builder().addStroke(stroke).build(), "swipe")
    }

    private fun dispatch(gesture: GestureDescription, label: String) {
        val ok = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCancelled(g: GestureDescription?) {
                Log.w(TAG, "$label gesture cancelled")
            }
        }, null)
        if (!ok) Log.w(TAG, "$label gesture not dispatched")
    }

    companion object {
        private const val TAG = "AirScrollA11y"

        //Set while the service is connected; null otherwise.
        @Volatile
        var instance: AirScrollAccessibilityService? = null
            private set

        val isConnected: Boolean get() = instance != null
    }
}
