package com.game.launcher.playdock.camera

import android.annotation.SuppressLint
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.game.launcher.playdock.game.TrackingQuality
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/**
 * Snapshot produced for every analyzed camera frame in normalized viewport coordinates [0..1].
 */
data class MotionFrame(
    val rightHand: SmoothedPoint,
    val leftHand: SmoothedPoint,
    val quality: TrackingQuality,
    val timestampNs: Long,
    val averageLuma: Float
)

/**
 * Real-time CameraX ImageAnalysis.Analyzer backed by ML Kit Pose Detection (STREAM_MODE).
 * Extracts LEFT_WRIST, RIGHT_WRIST, elbows, shoulders, and nose, applies rotation normalization
 * and horizontal mirroring, estimates frame luminance, and smooths both hands independently.
 */
class MotionAnalyzer(
    private val isMirroredProvider: () -> Boolean,
    private val onMotionFrame: (MotionFrame) -> Unit
) : ImageAnalysis.Analyzer {

    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
    )

    private val rightSmoother = HandTrackerSmoother(minCutoff = 2.0f, beta = 0.06f)
    private val leftSmoother = HandTrackerSmoother(minCutoff = 2.0f, beta = 0.06f)
    private val isClosed = AtomicBoolean(false)

    @Volatile
    private var frameCounter = 0

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        if (isClosed.get()) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val isRotated = rotationDegrees == 90 || rotationDegrees == 270
        val effectiveWidth = if (isRotated) imageProxy.height.toFloat() else imageProxy.width.toFloat()
        val effectiveHeight = if (isRotated) imageProxy.width.toFloat() else imageProxy.height.toFloat()
        val timestampNs = System.nanoTime()

        // Fast Y-plane luminance sampling every 6th frame to detect low lighting without overhead
        val luma = if (frameCounter++ % 6 == 0) computeSampledLuma(imageProxy) else lastLuma
        lastLuma = luma

        val inputImage = try {
            InputImage.fromMediaImage(mediaImage, rotationDegrees)
        } catch (_: Exception) {
            imageProxy.close()
            return
        }

        val mirror = isMirroredProvider()

        detector.process(inputImage)
            .addOnSuccessListener { pose ->
                if (!isClosed.get()) {
                    val frame = extractMotionFrame(
                        pose = pose,
                        frameWidth = effectiveWidth.coerceAtLeast(1f),
                        frameHeight = effectiveHeight.coerceAtLeast(1f),
                        mirror = mirror,
                        luma = luma,
                        timestampNs = timestampNs
                    )
                    onMotionFrame(frame)
                }
            }
            .addOnFailureListener {
                if (!isClosed.get()) {
                    onMotionFrame(
                        MotionFrame(
                            rightHand = rightSmoother.markMissing(timestampNs),
                            leftHand = leftSmoother.markMissing(timestampNs),
                            quality = if (luma < LOW_LUMA_THRESHOLD) TrackingQuality.TOO_DARK else TrackingQuality.NO_PERSON,
                            timestampNs = timestampNs,
                            averageLuma = luma
                        )
                    )
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    @Volatile
    private var lastLuma: Float = 128f

    private fun extractMotionFrame(
        pose: Pose,
        frameWidth: Float,
        frameHeight: Float,
        mirror: Boolean,
        luma: Float,
        timestampNs: Long
    ): MotionFrame {
        val rightWrist = pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST)
        val leftWrist = pose.getPoseLandmark(PoseLandmark.LEFT_WRIST)
        val rightElbow = pose.getPoseLandmark(PoseLandmark.RIGHT_ELBOW)
        val leftElbow = pose.getPoseLandmark(PoseLandmark.LEFT_ELBOW)
        val rightShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER)
        val leftShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER)
        val nose = pose.getPoseLandmark(PoseLandmark.NOSE)

        val rightIndex = pose.getPoseLandmark(PoseLandmark.RIGHT_INDEX)
        val leftIndex = pose.getPoseLandmark(PoseLandmark.LEFT_INDEX)

        // Blend index + wrist for a slightly extended katana tip when visible
        val rightCandidate = resolveHandPosition(
            wrist = rightWrist,
            index = rightIndex,
            elbow = rightElbow,
            frameWidth = frameWidth,
            frameHeight = frameHeight,
            mirror = mirror
        )
        val leftCandidate = resolveHandPosition(
            wrist = leftWrist,
            index = leftIndex,
            elbow = leftElbow,
            frameWidth = frameWidth,
            frameHeight = frameHeight,
            mirror = mirror
        )

        val smoothedRight = if (rightCandidate != null) {
            rightSmoother.update(rightCandidate.first, rightCandidate.second, timestampNs)
        } else {
            rightSmoother.markMissing(timestampNs)
        }

        val smoothedLeft = if (leftCandidate != null) {
            leftSmoother.update(leftCandidate.first, leftCandidate.second, timestampNs)
        } else {
            leftSmoother.markMissing(timestampNs)
        }

        val quality = evaluateTrackingQuality(
            rightActive = smoothedRight.isActive,
            leftActive = smoothedLeft.isActive,
            leftShoulder = leftShoulder,
            rightShoulder = rightShoulder,
            nose = nose,
            frameWidth = frameWidth,
            luma = luma
        )

        return MotionFrame(
            rightHand = smoothedRight,
            leftHand = smoothedLeft,
            quality = quality,
            timestampNs = timestampNs,
            averageLuma = luma
        )
    }

    private fun resolveHandPosition(
        wrist: PoseLandmark?,
        index: PoseLandmark?,
        elbow: PoseLandmark?,
        frameWidth: Float,
        frameHeight: Float,
        mirror: Boolean
    ): Pair<Float, Float>? {
        val rawX: Float
        val rawY: Float

        when {
            wrist != null && wrist.inFrameLikelihood >= WRIST_CONFIDENCE -> {
                if (index != null && index.inFrameLikelihood >= INDEX_CONFIDENCE) {
                    // Bias 35% toward index finger so blade tracks the natural hand swing tip
                    rawX = wrist.position.x * 0.65f + index.position.x * 0.35f
                    rawY = wrist.position.y * 0.65f + index.position.y * 0.35f
                } else {
                    rawX = wrist.position.x
                    rawY = wrist.position.y
                }
            }
            elbow != null && elbow.inFrameLikelihood >= ELBOW_FALLBACK_CONFIDENCE -> {
                // Keep hand tracking alive during rapid motion blur if elbow is still clear
                rawX = elbow.position.x
                rawY = elbow.position.y
            }
            else -> return null
        }

        val nx = (rawX / frameWidth).let { if (mirror) 1f - it else it }
        val ny = rawY / frameHeight
        return nx to ny
    }

    private fun evaluateTrackingQuality(
        rightActive: Boolean,
        leftActive: Boolean,
        leftShoulder: PoseLandmark?,
        rightShoulder: PoseLandmark?,
        nose: PoseLandmark?,
        frameWidth: Float,
        luma: Float
    ): TrackingQuality {
        if (luma < LOW_LUMA_THRESHOLD && !rightActive && !leftActive) {
            return TrackingQuality.TOO_DARK
        }
        val shoulderSpanNorm = if (
            leftShoulder != null && rightShoulder != null &&
            leftShoulder.inFrameLikelihood > 0.45f && rightShoulder.inFrameLikelihood > 0.45f
        ) {
            abs(leftShoulder.position.x - rightShoulder.position.x) / frameWidth
        } else {
            0f
        }
        if (shoulderSpanNorm > 0.68f) {
            return TrackingQuality.TOO_CLOSE
        }
        return when {
            rightActive && leftActive -> TrackingQuality.BOTH_HANDS
            rightActive || leftActive -> TrackingQuality.ONE_HAND
            nose != null && nose.inFrameLikelihood > 0.45f -> TrackingQuality.ONE_HAND
            luma < LOW_LUMA_THRESHOLD -> TrackingQuality.TOO_DARK
            else -> TrackingQuality.NO_PERSON
        }
    }

    private fun computeSampledLuma(imageProxy: ImageProxy): Float {
        return try {
            val plane = imageProxy.planes.firstOrNull() ?: return 128f
            val buffer = plane.buffer
            val remaining = buffer.remaining()
            if (remaining <= 0) return 128f
            val step = (remaining / 128).coerceAtLeast(1)
            var sum = 0L
            var count = 0
            var i = 0
            while (i < remaining) {
                sum += buffer.get(i).toInt() and 0xFF
                count++
                i += step
            }
            if (count > 0) sum.toFloat() / count else 128f
        } catch (_: Exception) {
            128f
        }
    }

    fun close() {
        if (isClosed.compareAndSet(false, true)) {
            rightSmoother.reset()
            leftSmoother.reset()
            try {
                detector.close()
            } catch (_: Exception) {
                // Safe shutdown
            }
        }
    }

    companion object {
        private const val WRIST_CONFIDENCE = 0.35f
        private const val INDEX_CONFIDENCE = 0.40f
        private const val ELBOW_FALLBACK_CONFIDENCE = 0.55f
        private const val LOW_LUMA_THRESHOLD = 42f
    }
}
