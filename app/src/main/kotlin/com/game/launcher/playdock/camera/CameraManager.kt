package com.game.launcher.playdock.camera

import android.content.Context
import android.content.pm.PackageManager
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Manages CameraX lifecycle, lens selection (front/back with automatic fallback),
 * fast 640x480 ImageAnalysis pipeline using STRATEGY_KEEP_ONLY_LATEST, and resource teardown.
 */
class CameraManager(
    private val context: Context
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var analysisExecutor: ExecutorService? = null
    private var motionAnalyzer: MotionAnalyzer? = null

    fun hasAnyCamera(): Boolean {
        val pm = context.packageManager
        return pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) ||
            pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)
    }

    fun start(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView?,
        preferFrontCamera: Boolean,
        isMirroredProvider: () -> Boolean,
        onMotionFrame: (MotionFrame) -> Unit,
        onError: (Throwable?) -> Unit
    ) {
        stopAnalysis()

        if (!hasAnyCamera()) {
            onError(IllegalStateException("No camera hardware available"))
            return
        }

        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "MotionNinja-CameraAnalyzer").apply {
                priority = Thread.NORM_PRIORITY + 1
                isDaemon = true
            }
        }
        analysisExecutor = executor

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                try {
                    val provider = providerFuture.get()
                    cameraProvider = provider
                    provider.unbindAll()

                    val selector = pickAvailableSelector(provider, preferFrontCamera)
                        ?: throw IllegalStateException("No usable camera lens found")

                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()

                    val preview = Preview.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .build()
                        .also { p ->
                            if (previewView != null) {
                                p.surfaceProvider = previewView.surfaceProvider
                            }
                        }

                    val analyzer = MotionAnalyzer(
                        isMirroredProvider = isMirroredProvider,
                        onMotionFrame = onMotionFrame
                    )
                    motionAnalyzer = analyzer

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                        .build()
                        .also { it.setAnalyzer(executor, analyzer) }

                    provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageAnalysis
                    )
                } catch (t: Throwable) {
                    onError(t)
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    private fun pickAvailableSelector(
        provider: ProcessCameraProvider,
        preferFront: Boolean
    ): CameraSelector? {
        val preferred = if (preferFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        val fallback = if (preferFront) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
        return when {
            provider.hasCamera(preferred) -> preferred
            provider.hasCamera(fallback) -> fallback
            else -> null
        }
    }

    fun stopAnalysis() {
        try {
            cameraProvider?.unbindAll()
        } catch (_: Exception) {
            // Ignore unbind errors during teardown
        }
        motionAnalyzer?.close()
        motionAnalyzer = null
        analysisExecutor?.shutdownNow()
        analysisExecutor = null
    }

    fun release() {
        stopAnalysis()
        cameraProvider = null
    }
}
