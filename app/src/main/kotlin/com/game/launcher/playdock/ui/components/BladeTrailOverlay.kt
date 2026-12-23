package com.game.launcher.playdock.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.game.launcher.playdock.game.BladePoint

/**
 * Draws multi-layered glowing neon katana ribbon trails (outer bloom + plasma stroke + razor white core)
 * plus glowing cursor reticles so both hands and fallback pointer stay unmistakably visible.
 */
object BladeTrailOverlay {

    fun DrawScope.drawBladeRibbon(
        trail: List<BladePoint>,
        unitScalePx: Float,
        primaryColor: Color,
        glowColor: Color,
        reducedEffects: Boolean
    ) {
        val count = trail.size
        if (count < 2) return

        for (i in 1 until count) {
            val prev = trail[i - 1]
            val curr = trail[i]
            val progress = i.toFloat() / (count - 1).coerceAtLeast(1).toFloat()
            val alpha = progress * progress
            val start = Offset(prev.x * unitScalePx, prev.y * unitScalePx)
            val end = Offset(curr.x * unitScalePx, curr.y * unitScalePx)

            if (!reducedEffects) {
                // Wide neon bloom
                drawLine(
                    color = glowColor.copy(alpha = alpha * 0.36f),
                    start = start,
                    end = end,
                    strokeWidth = 34f * progress,
                    cap = StrokeCap.Round
                )
            }
            // Mid plasma blade edge
            drawLine(
                color = primaryColor.copy(alpha = alpha * 0.85f),
                start = start,
                end = end,
                strokeWidth = 15f * progress,
                cap = StrokeCap.Round
            )
            // Razor white core
            drawLine(
                color = Color.White.copy(alpha = alpha * 0.96f),
                start = start,
                end = end,
                strokeWidth = 5.5f * progress,
                cap = StrokeCap.Round
            )
        }
    }

    fun DrawScope.drawHandCursor(
        worldX: Float,
        worldY: Float,
        unitScalePx: Float,
        color: Color,
        reducedEffects: Boolean
    ) {
        val center = Offset(worldX * unitScalePx, worldY * unitScalePx)
        if (!reducedEffects) {
            drawCircle(
                color = color.copy(alpha = 0.25f),
                radius = 28f,
                center = center
            )
        }
        drawCircle(
            color = color.copy(alpha = 0.85f),
            radius = 12f,
            center = center
        )
        drawCircle(
            color = Color.White,
            radius = 5f,
            center = center
        )
    }
}
