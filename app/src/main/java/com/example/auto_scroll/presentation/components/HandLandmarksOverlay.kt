package com.example.auto_scroll.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.auto_scroll.domain.model.HandLandmark
import com.example.auto_scroll.domain.model.HandResult
import com.example.auto_scroll.ui.theme.AirCyan
import com.example.auto_scroll.ui.theme.AirGreen
import com.example.auto_scroll.ui.theme.AirViolet
import kotlin.math.max

/**
 * Draws the hand skeleton, landmark points and a bounding box over the camera preview.
 *
 * Landmarks are normalised [0..1] in the upright analysis frame (size [srcWidth] x
 * [srcHeight]). The preview uses FILL_CENTER, so it is scaled to cover the view and the
 * overflow is cropped — we replicate that transform here so the skeleton lands on the hand.
 * The front camera preview is mirrored, so X is flipped too.
 */
@Composable
fun HandLandmarksOverlay(
    hands: List<HandResult>,
    srcWidth: Int,
    srcHeight: Int,
    modifier: Modifier = Modifier,
    mirrorX: Boolean = true,
) {
    Canvas(modifier = modifier) {
        val cw = size.width
        val ch = size.height
        if (cw <= 0f || ch <= 0f) return@Canvas

        // FILL_CENTER transform: scale to cover, centre, crop the overflow.
        val sw = if (srcWidth > 0) srcWidth.toFloat() else cw
        val sh = if (srcHeight > 0) srcHeight.toFloat() else ch
        val scale = max(cw / sw, ch / sh)
        val dispW = sw * scale
        val dispH = sh * scale
        val offsetX = (cw - dispW) / 2f
        val offsetY = (ch - dispH) / 2f

        fun mapX(x: Float): Float = offsetX + (if (mirrorX) 1f - x else x) * dispW
        fun mapY(y: Float): Float = offsetY + y * dispH

        hands.forEach { hand ->
            if (!hand.isValid) return@forEach

            // Bounding box.
            val xs = hand.landmarks.map { mapX(it.x) }
            val ys = hand.landmarks.map { mapY(it.y) }
            val left = xs.min(); val right = xs.max()
            val top = ys.min(); val bottom = ys.max()
            drawRect(
                color = AirViolet.copy(alpha = 0.7f),
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                style = Stroke(width = 2.5f),
            )

            // Skeleton connections.
            HandLandmark.CONNECTIONS.forEach { (a, b) ->
                val pa = hand.landmark(a)
                val pb = hand.landmark(b)
                drawLine(
                    color = AirCyan,
                    start = Offset(mapX(pa.x), mapY(pa.y)),
                    end = Offset(mapX(pb.x), mapY(pb.y)),
                    strokeWidth = 4f,
                )
            }

            // Landmark points.
            hand.landmarks.forEach { lm ->
                drawCircle(
                    color = AirGreen,
                    radius = 5f,
                    center = Offset(mapX(lm.x), mapY(lm.y)),
                )
            }
        }
    }
}
