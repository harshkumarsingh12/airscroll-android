package com.example.auto_scroll.camera

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import com.example.auto_scroll.domain.model.HandResult
import com.example.auto_scroll.domain.model.Landmark
import com.example.auto_scroll.util.Constants
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Reusable wrapper around MediaPipe's PRETRAINED Hand Landmarker. Runs in
 * LIVE_STREAM mode (async) so each camera frame is submitted with a timestamp and
 * results arrive on MediaPipe's callback thread.
 *
 * Lifecycle: call [setup] once before the first frame, [detectAsync] per frame,
 * and [close] when the pipeline stops. Not thread-safe across [setup]/[close];
 * call those from a single owner (the detection service).
 */
class HandDetectionManager(
    private val context: Context,
) {
    /** Invoked on the MediaPipe callback thread with the converted result + inference time. */
    var onResults: ((hands: List<HandResult>, inferenceMs: Long) -> Unit)? = null

    /** Invoked when initialisation or inference fails. */
    var onError: ((message: String) -> Unit)? = null

    private var landmarker: HandLandmarker? = null

    fun setup(
        minDetectionConfidence: Float = Constants.MIN_CONFIDENCE,
        minTrackingConfidence: Float = 0.5f,
        minPresenceConfidence: Float = 0.5f,
    ) {
        if (landmarker != null) return

        // Load the model bytes from assets into a direct ByteBuffer and use
        // setModelAssetBuffer. This avoids MediaPipe's asset-path resolver (which throws a
        // confusing "doesn't have a slash in it" RET_CHECK when the bare filename can't be
        // resolved) and lets us report a clean error if the model is missing.
        val modelBuffer = try {
            loadModelBuffer()
        } catch (e: Exception) {
            Log.e(TAG, "Hand model asset missing/unreadable", e)
            onError?.invoke(
                "Could not load hand model. Place '${Constants.MODEL_ASSET_PATH}' in app/src/main/assets. (${e.message})"
            )
            return
        }

        // Try GPU first for speed, then fall back to CPU.
        if (!tryCreate(Delegate.GPU, modelBuffer, minDetectionConfidence, minTrackingConfidence, minPresenceConfidence)) {
            if (!tryCreate(Delegate.CPU, modelBuffer, minDetectionConfidence, minTrackingConfidence, minPresenceConfidence)) {
                onError?.invoke("Could not initialise the hand model on GPU or CPU.")
            }
        }
    }

    private fun loadModelBuffer(): ByteBuffer {
        val bytes = context.assets.open(Constants.MODEL_ASSET_PATH).use { it.readBytes() }
        return ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).apply {
            put(bytes)
            rewind()
        }
    }

    private fun tryCreate(
        delegate: Delegate,
        modelBuffer: ByteBuffer,
        detConf: Float,
        trackConf: Float,
        presConf: Float,
    ): Boolean = try {
        modelBuffer.rewind()
        val baseOptions = BaseOptions.builder()
            .setModelAssetBuffer(modelBuffer)
            .setDelegate(delegate)
            .build()
        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(1)
            .setMinHandDetectionConfidence(detConf)
            .setMinTrackingConfidence(trackConf)
            .setMinHandPresenceConfidence(presConf)
            .setResultListener(::handleResult)
            .setErrorListener { e -> onError?.invoke(e.message ?: "MediaPipe error") }
            .build()
        landmarker = HandLandmarker.createFromOptions(context, options)
        true
    } catch (e: Exception) {
        Log.e(TAG, "HandLandmarker init failed on $delegate", e)
        false
    }

    /**
     * Submit an upright RGB [bitmap] for async detection. [timestampMs] MUST be monotonically
     * increasing across calls (MediaPipe rejects out-of-order frames). The bitmap is already
     * rotated to portrait by [com.example.auto_scroll.camera.CameraManager], so landmarks come
     * back in the same axes as the preview — no ImageProcessingOptions rotation needed.
     */
    fun detectAsync(bitmap: Bitmap, timestampMs: Long) {
        val lm = landmarker ?: return
        try {
            val mpImage = BitmapImageBuilder(bitmap).build()
            lm.detectAsync(mpImage, timestampMs)
        } catch (e: Exception) {
            // Stale/closed landmarker or out-of-order timestamp — drop the frame.
            Log.w(TAG, "detectAsync dropped a frame: ${e.message}")
        }
    }

    private fun handleResult(result: HandLandmarkerResult, input: com.google.mediapipe.framework.image.MPImage) {
        val finishedAt = SystemClock.uptimeMillis()
        val hands = convert(result, finishedAt)
        val inferenceMs = result.timestampMs().let { ts -> (finishedAt - ts).coerceAtLeast(0) }
        onResults?.invoke(hands, inferenceMs)
    }

    private fun convert(result: HandLandmarkerResult, timestampMs: Long): List<HandResult> {
        val allLandmarks = result.landmarks()
        if (allLandmarks.isEmpty()) return emptyList()

        return allLandmarks.mapIndexed { handIndex, landmarks ->
            val points = landmarks.map { Landmark(it.x(), it.y(), it.z()) }
            val handedness = result.handedness().getOrNull(handIndex)?.firstOrNull()
            val confidence = handedness?.score() ?: 0f
            // Note: front camera is mirrored, so MediaPipe's "Left"/"Right" is flipped
            // versus the user. We don't rely on handedness for gesture logic.
            val isRight = handedness?.categoryName()?.equals("Right", ignoreCase = true) ?: true
            HandResult(
                landmarks = points,
                confidence = confidence,
                isRightHand = isRight,
                timestampMs = timestampMs,
            )
        }
    }

    fun close() {
        runCatching { landmarker?.close() }
        landmarker = null
    }

    companion object {
        private const val TAG = "HandDetectionManager"
    }
}
