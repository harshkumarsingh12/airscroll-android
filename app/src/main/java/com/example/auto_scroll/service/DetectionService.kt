package com.example.auto_scroll.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.example.auto_scroll.R
import com.example.auto_scroll.camera.CameraManager
import com.example.auto_scroll.camera.HandDetectionManager
import com.example.auto_scroll.data.repository.AnalyticsRepository
import com.example.auto_scroll.data.repository.DetectionStateRepository
import com.example.auto_scroll.data.repository.SettingsRepository
import com.example.auto_scroll.di.ServiceLocator
import com.example.auto_scroll.domain.model.AppSettings
import com.example.auto_scroll.domain.model.DetectionStatus
import com.example.auto_scroll.domain.model.GestureEvent
import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.domain.model.HandResult
import com.example.auto_scroll.gesture.GestureEngine
import com.example.auto_scroll.presentation.MainActivity
import com.example.auto_scroll.util.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the camera + gesture pipeline running while the user
 * is inside Instagram / YouTube / Facebook / any other app. Shows a persistent
 * notification with Pause/Resume and Stop actions.
 *
 * Implements [LifecycleOwner] so CameraX can bind its use cases to this service's
 * lifecycle (a plain Service is not lifecycle-aware on its own).
 */
class DetectionService : Service(), LifecycleOwner {

    private lateinit var cameraManager: CameraManager
    private lateinit var handDetectionManager: HandDetectionManager
    private lateinit var gestureEngine: GestureEngine
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var analyticsRepository: AnalyticsRepository
    private lateinit var stateRepository: DetectionStateRepository

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var currentSettings = AppSettings()
    @Volatile private var running = false
    private var sessionStartMs = 0L

    // FPS bookkeeping (updated on the MediaPipe callback thread).
    private var frameCount = 0
    private var fpsWindowStart = 0L
    private var fps = 0

    override fun onCreate() {
        super.onCreate()
        // Manual DI: pull shared singletons + fresh per-service components.
        cameraManager = ServiceLocator.newCameraManager()
        handDetectionManager = ServiceLocator.newHandDetectionManager()
        gestureEngine = ServiceLocator.newGestureEngine()
        settingsRepository = ServiceLocator.settingsRepository
        analyticsRepository = ServiceLocator.analyticsRepository
        stateRepository = ServiceLocator.detectionStateRepository

        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        // Keep settings hot so the pipeline always uses the latest values.
        settingsRepository.settings
            .onEach { currentSettings = it }
            .launchIn(scope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            Constants.ACTION_START -> start()
            Constants.ACTION_PAUSE -> pause()
            Constants.ACTION_RESUME -> resume()
            Constants.ACTION_STOP -> stopDetection()
            else -> start()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    //Lifecycle of detection

    private fun start() {
        if (running) return
        running = true
        sessionStartMs = System.currentTimeMillis()
        gestureEngine.reset()

        startForegroundWithNotification()
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        stateRepository.setStatus(DetectionStatus.RUNNING)

        handDetectionManager.onError = { msg ->
            stateRepository.setCameraError(msg)
        }
        handDetectionManager.onResults = ::onHandResults
        handDetectionManager.setup(minDetectionConfidence = Constants.MIN_CONFIDENCE)

        mainHandler.post {
            cameraManager.start(
                lifecycleOwner = this,
                surfaceProvider = null,
                onFrame = { bitmap, ts -> handDetectionManager.detectAsync(bitmap, ts) },
                onError = { msg ->
                    stateRepository.setCameraError(msg)
                    stopDetection()
                },
            )
        }
    }

    private fun pause() {
        gestureEngine.setPaused(true)
        stateRepository.setStatus(DetectionStatus.PAUSED)
        updateNotification()
    }

    private fun resume() {
        gestureEngine.setPaused(false)
        stateRepository.setStatus(DetectionStatus.RUNNING)
        updateNotification()
    }

    private fun stopDetection() {
        if (!running) {
            stopSelf()
            return
        }
        running = false
        // Persist the session.
        val start = sessionStartMs
        val end = System.currentTimeMillis()
        scope.launch { runCatching { analyticsRepository.recordSession(start, end) } }

        mainHandler.post { cameraManager.stop() }
        handDetectionManager.onResults = null
        handDetectionManager.close()
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        stateRepository.reset()

        stopForeground(Service.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    //Frame handling (MediaPipe callback thread)

    private fun onHandResults(hands: List<HandResult>, inferenceMs: Long) {
        updateFps()
        // numHands == 1, but be defensive, pick the most confident hand.
        val hand = hands.maxByOrNull { it.confidence }
        val now = SystemClock.uptimeMillis()
        val out = gestureEngine.process(hand, currentSettings, now)

        stateRepository.updateFrame(
            handPresent = hand != null,
            gesture = out.gesture,
            confidence = out.confidence,
            fps = fps,
        )

        if (out.event != GestureEvent.NONE) {
            handleEvent(out.event)
        }
    }

    private fun handleEvent(event: GestureEvent) {
        stateRepository.setLastEvent(event)
        val sourceGesture = gestureEngine.lastActionGesture

        when (event) {
            GestureEvent.NEXT_REEL -> performA11y { it.scrollNext() }
            GestureEvent.PREVIOUS_REEL -> performA11y { it.scrollPrevious() }
            GestureEvent.LIKE -> performA11y { it.doubleTapCenter() }
            GestureEvent.PAUSE -> { stateRepository.setStatus(DetectionStatus.PAUSED); updateNotification() }
            GestureEvent.RESUME -> { stateRepository.setStatus(DetectionStatus.RUNNING); updateNotification() }
            GestureEvent.NONE -> Unit
        }

        if (sourceGesture != GestureType.NONE) {
            scope.launch { runCatching { analyticsRepository.recordGesture(sourceGesture) } }
        }
    }

    private inline fun performA11y(crossinline action: (AirScrollAccessibilityService) -> Unit) {
        val svc = AirScrollAccessibilityService.instance
        if (svc == null) {
            stateRepository.setCameraError("Accessibility service is not enabled")
            return
        }
        mainHandler.post { action(svc) }
    }

    private fun updateFps() {
        val now = SystemClock.uptimeMillis()
        if (fpsWindowStart == 0L) fpsWindowStart = now
        frameCount++
        val elapsed = now - fpsWindowStart
        if (elapsed >= 1000L) {
            fps = (frameCount * 1000L / elapsed).toInt()
            frameCount = 0
            fpsWindowStart = now
        }
    }

    //Notification

    private fun startForegroundWithNotification() {
        createChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                Constants.DETECTION_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA,
            )
        } else {
            startForeground(Constants.DETECTION_NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(Constants.DETECTION_NOTIFICATION_ID, buildNotification())
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                Constants.DETECTION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = getString(R.string.notification_channel_desc) }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val paused = gestureEngine.isPaused()
        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val statusText = if (paused) "Paused" else "Detecting gestures"

        val builder = NotificationCompat.Builder(this, Constants.DETECTION_CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_splash_logo)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)

        if (paused) {
            builder.addAction(0, getString(R.string.notification_resume), action(Constants.ACTION_RESUME))
        } else {
            builder.addAction(0, getString(R.string.notification_pause), action(Constants.ACTION_PAUSE))
        }
        builder.addAction(0, getString(R.string.notification_stop), action(Constants.ACTION_STOP))
        return builder.build()
    }

    private fun action(actionName: String): PendingIntent {
        val intent = Intent(this, DetectionService::class.java).setAction(actionName)
        return PendingIntent.getService(
            this, actionName.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    override fun onDestroy() {
        scope.cancel()
        runCatching { cameraManager.stop() }
        runCatching { handDetectionManager.close() }
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) = send(context, Constants.ACTION_START)
        fun stop(context: Context) = send(context, Constants.ACTION_STOP)
        fun pause(context: Context) = send(context, Constants.ACTION_PAUSE)
        fun resume(context: Context) = send(context, Constants.ACTION_RESUME)

        private fun send(context: Context, action: String) {
            val intent = Intent(context, DetectionService::class.java).setAction(action)
            if (action == Constants.ACTION_START) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
