package com.game.launcher.playdock.ui.components

import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Renders the CameraX PreviewView with optional horizontal mirroring for natural mirror gameplay.
 */
@Composable
fun CameraPreviewLayer(
    mirrored: Boolean,
    modifier: Modifier = Modifier,
    onPreviewViewReady: (PreviewView) -> Unit
) {
    AndroidView(
        factory = { context ->
            PreviewView(context).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                onPreviewViewReady(this)
            }
        },
        update = { view ->
            onPreviewViewReady(view)
        },
        modifier = modifier.graphicsLayer {
            scaleX = if (mirrored) -1f else 1f
        }
    )
}
