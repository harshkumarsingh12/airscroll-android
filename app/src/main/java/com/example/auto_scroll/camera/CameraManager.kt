package com.example.auto_scroll.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors

/**
 * Wraps CameraX. Binds the FRONT camera to an [ImageAnalysis] use case (and an
 * optional [Preview]) on a lifecycle. Each analysed frame is rotated upright,
 * converted to an ARGB [Bitmap] and delivered to [onFrame] on a background thread.
 *
 * The same instance can be reused: call [start] to (re)bind and [stop] to unbind.
 */
class CameraManager(
    private val context: Context,
) {
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private var cameraProvider: ProcessCameraProvider? = null
    private var lastTimestamp = 0L

    /**
     * @param surfaceProvider non-null to also show a live preview (Calibration screen).
     *                        Null in the background service where no preview is needed.
     * @param onFrame upright RGB bitmap (rotated to portrait) + monotonic timestamp (ms).
     *                Rotating here guarantees landmarks share the preview's coordinate axes,
     *                which the gesture engine (vertical swipe) and overlay rely on.
     */
    fun start(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider?,
        onFrame: (bitmap: Bitmap, timestampMs: Long) -> Unit,
        onError: (String) -> Unit = {},
    ) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            android.util.Size(640, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                        )
                    )
                    .build()

                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                    .apply {
                        setAnalyzer(analysisExecutor) { proxy -> analyze(proxy, onFrame) }
                    }

                val useCases = mutableListOf<androidx.camera.core.UseCase>(analysis)
                if (surfaceProvider != null) {
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(surfaceProvider)
                    }
                    useCases.add(preview)
                }

                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    *useCases.toTypedArray(),
                )
            } catch (e: Exception) {
                Log.e(TAG, "Camera bind failed", e)
                onError(e.message ?: "Camera unavailable")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun analyze(proxy: ImageProxy, onFrame: (Bitmap, Long) -> Unit) {
        try {
            val bitmap = proxy.toBitmap()
            val rotation = proxy.imageInfo.rotationDegrees
            val upright = if (rotation != 0) rotateBitmap(bitmap, rotation) else bitmap
            // Guarantee strictly increasing timestamps for MediaPipe LIVE_STREAM.
            val ts = SystemClock.uptimeMillis().let { now ->
                if (now <= lastTimestamp) lastTimestamp + 1 else now
            }
            lastTimestamp = ts
            onFrame(upright, ts)
        } catch (e: Exception) {
            Log.w(TAG, "Frame analyze error: ${e.message}")
        } finally {
            proxy.close()
        }
    }

    private fun rotateBitmap(src: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    fun stop() {
        runCatching { cameraProvider?.unbindAll() }
    }

    fun shutdown() {
        stop()
        analysisExecutor.shutdown()
    }

    companion object {
        private const val TAG = "CameraManager"
    }
}
