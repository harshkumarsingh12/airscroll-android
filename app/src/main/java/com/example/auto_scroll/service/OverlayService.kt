package com.example.auto_scroll.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.auto_scroll.data.repository.DetectionStateRepository
import com.example.auto_scroll.di.ServiceLocator
import com.example.auto_scroll.domain.model.DetectionStatus
import com.example.auto_scroll.presentation.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Floating, draggable overlay bubble shown over any app. Mirrors the live detection
 * state and exposes Start/Pause/Stop/Settings controls. Drawn with classic Views so it
 * does not need a Compose lifecycle/saved-state owner.
 */
class OverlayService : Service() {

    private val stateRepository: DetectionStateRepository = ServiceLocator.detectionStateRepository

    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private var rootView: View? = null

    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var gestureText: TextView
    private lateinit var toggleButton: Button

    private lateinit var layoutParams: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        buildBubble()
        observeState()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun buildBubble() {
        val gold = Color.parseColor("#8B6CFF") // accent (violet)
        val darkGray = Color.parseColor("#20232B")

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#F00E0F13"))
                setStroke(dp(1), gold)
            }
        }

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).also { it.rightMargin = dp(8) }
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.GRAY) }
        }
        statusText = TextView(this).apply {
            text = "AirScroll"
            setTextColor(gold)
            textSize = 14f
        }
        statusRow.addView(statusDot)
        statusRow.addView(statusText)

        gestureText = TextView(this).apply {
            text = "Idle"
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(0, dp(4), 0, dp(8))
        }

        val buttonRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        toggleButton = smallButton("Pause", darkGray, gold) { onToggle() }
        val stopButton = smallButton("Stop", darkGray, gold) {
            DetectionService.stop(this)
            stopSelf()
        }
        val settingsButton = smallButton("⚙", darkGray, gold) { openSettings() }

        buttonRow.addView(toggleButton)
        buttonRow.addView(stopButton)
        buttonRow.addView(settingsButton)

        container.addView(statusRow)
        container.addView(gestureText)
        container.addView(buttonRow)

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(120)
        }

        makeDraggable(container)
        windowManager.addView(container, layoutParams)
        rootView = container
    }

    private fun smallButton(label: String, bg: Int, fg: Int, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 12f
            setTextColor(fg)
            setPadding(dp(10), dp(2), dp(10), dp(2))
            minWidth = 0
            minimumWidth = 0
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(bg)
                setStroke(dp(1), fg)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).also { it.rightMargin = dp(6) }
            setOnClickListener { onClick() }
        }

    private fun makeDraggable(view: View) {
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var dragging = false
        val touchSlop = dp(6)

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    dragging = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX)
                    val dy = (event.rawY - touchY)
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) dragging = true
                    if (dragging) {
                        layoutParams.x = initialX + dx.toInt()
                        layoutParams.y = initialY + dy.toInt()
                        windowManager.updateViewLayout(view, layoutParams)
                    }
                    dragging
                }
                else -> false
            }
        }
    }

    private fun observeState() {
        stateRepository.state.onEach { state ->
            val (dotColor, label) = when (state.status) {
                DetectionStatus.RUNNING -> Color.parseColor("#4CAF50") to "Active"
                DetectionStatus.PAUSED -> Color.parseColor("#FFC107") to "Paused"
                DetectionStatus.STOPPED -> Color.GRAY to "Stopped"
            }
            (statusDot.background as? GradientDrawable)?.setColor(dotColor)
            statusText.text = "AirScroll · $label"
            gestureText.text = buildString {
                append(if (state.handPresent) state.currentGesture.displayName else "No hand")
                if (state.fps > 0) append("  ·  ${state.fps} fps")
            }
            toggleButton.text = if (state.isPaused) "Resume" else "Pause"
        }.launchIn(scope)
    }

    private fun onToggle() {
        if (stateRepository.state.value.isPaused) {
            DetectionService.resume(this)
        } else {
            DetectionService.pause(this)
        }
    }

    private fun openSettings() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(MainActivity.EXTRA_NAVIGATE_TO, MainActivity.NAV_SETTINGS)
        startActivity(intent)
    }

    override fun onDestroy() {
        scope.cancel()
        rootView?.let { runCatching { windowManager.removeView(it) } }
        rootView = null
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            context.startService(Intent(context, OverlayService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }
    }
}
