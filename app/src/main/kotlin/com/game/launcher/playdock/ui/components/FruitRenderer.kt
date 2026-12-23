package com.game.launcher.playdock.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import com.game.launcher.playdock.game.FruitEntity
import com.game.launcher.playdock.game.FruitHalfEntity
import com.game.launcher.playdock.game.FruitType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-craft procedural Canvas artwork for all Motion Ninja fruits, power-ups, bombs,
 * and split halves so visuals remain razor sharp on phones, tablets, and 4K TVs.
 */
object FruitRenderer {

    fun DrawScope.drawWholeFruit(
        fruit: FruitEntity,
        unitScalePx: Float,
        timeSec: Float
    ) {
        val cx = fruit.x * unitScalePx
        val cy = fruit.y * unitScalePx
        val r = fruit.radius * unitScalePx

        // Subtle dark drop halo so fruit pops over live camera feed
        drawCircle(
            color = Color.Black.copy(alpha = 0.36f),
            radius = r * 1.14f,
            center = Offset(cx, cy + r * 0.08f)
        )

        rotate(degrees = fruit.rotationDeg, pivot = Offset(cx, cy)) {
            drawFruitGraphic(
                type = fruit.type,
                center = Offset(cx, cy),
                radius = r,
                alpha = 1f,
                timeSec = timeSec
            )
        }
    }

    fun DrawScope.drawSlicedHalf(
        half: FruitHalfEntity,
        unitScalePx: Float,
        timeSec: Float
    ) {
        val cx = half.x * unitScalePx
        val cy = half.y * unitScalePx
        val r = half.radius * unitScalePx
        val cutDeg = Math.toDegrees(half.cutAngleRad.toDouble()).toFloat()

        rotate(degrees = half.rotationDeg, pivot = Offset(cx, cy)) {
            rotate(degrees = cutDeg, pivot = Offset(cx, cy)) {
                val clipTop = if (half.isUpperHalf) cy - r * 1.6f else cy
                val clipBottom = if (half.isUpperHalf) cy else cy + r * 1.6f
                clipRect(
                    left = cx - r * 1.6f,
                    top = clipTop,
                    right = cx + r * 1.6f,
                    bottom = clipBottom
                ) {
                    drawFruitGraphic(
                        type = half.type,
                        center = Offset(cx, cy),
                        radius = r,
                        alpha = half.alpha,
                        timeSec = timeSec
                    )
                    // Bright juicy cross-section edge
                    drawLine(
                        color = half.type.fleshColor.copy(alpha = half.alpha * 0.95f),
                        start = Offset(cx - r * 0.92f, cy),
                        end = Offset(cx + r * 0.92f, cy),
                        strokeWidth = r * 0.14f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }

    private fun DrawScope.drawFruitGraphic(
        type: FruitType,
        center: Offset,
        radius: Float,
        alpha: Float,
        timeSec: Float
    ) {
        when (type) {
            FruitType.WATERMELON -> drawWatermelon(center, radius, alpha)
            FruitType.ORANGE -> drawOrange(center, radius, alpha)
            FruitType.APPLE -> drawApple(center, radius, alpha)
            FruitType.STRAWBERRY -> drawStrawberry(center, radius, alpha)
            FruitType.PINEAPPLE -> drawPineapple(center, radius, alpha)
            FruitType.FREEZE_BERRY -> drawFreezeBerry(center, radius, alpha, timeSec)
            FruitType.FRENZY_STAR -> drawFrenzyStar(center, radius, alpha, timeSec)
            FruitType.BOMB -> drawBomb(center, radius, alpha, timeSec)
        }
    }

    private fun DrawScope.drawWatermelon(c: Offset, r: Float, a: Float) {
        // Outer dark green rind
        drawCircle(color = Color(0xFF137333).copy(alpha = a), radius = r, center = c)
        // Bright stripe arcs
        drawCircle(
            color = Color(0xFF39FF14).copy(alpha = a * 0.5f),
            radius = r * 0.94f,
            center = c,
            style = Stroke(width = r * 0.12f)
        )
        // White inner pith
        drawCircle(color = Color(0xFFEAFCEB).copy(alpha = a), radius = r * 0.80f, center = c)
        // Vivid red juicy flesh
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF4F72).copy(alpha = a),
                    Color(0xFFE51A3E).copy(alpha = a)
                ),
                center = Offset(c.x - r * 0.18f, c.y - r * 0.18f),
                radius = r * 0.9f
            ),
            radius = r * 0.72f,
            center = c
        )
        // Seeds arranged cleanly
        for (i in 0 until 8) {
            val ang = (i * 45.0) * PI / 180.0
            val sx = c.x + cos(ang).toFloat() * r * 0.43f
            val sy = c.y + sin(ang).toFloat() * r * 0.43f
            drawCircle(color = Color(0xFF1B1B1B).copy(alpha = a), radius = r * 0.065f, center = Offset(sx, sy))
        }
        drawGloss(c, r, a)
    }

    private fun DrawScope.drawOrange(c: Offset, r: Float, a: Float) {
        drawCircle(color = Color(0xFFFF6D00).copy(alpha = a), radius = r, center = c)
        drawCircle(color = Color(0xFFFFF3CC).copy(alpha = a), radius = r * 0.84f, center = c)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFC93C).copy(alpha = a),
                    Color(0xFFFF8C00).copy(alpha = a)
                ),
                center = c,
                radius = r * 0.8f
            ),
            radius = r * 0.76f,
            center = c
        )
        for (i in 0 until 6) {
            val ang = (i * 60.0) * PI / 180.0
            drawLine(
                color = Color(0xFFFFF3CC).copy(alpha = a * 0.85f),
                start = c,
                end = Offset(c.x + cos(ang).toFloat() * r * 0.74f, c.y + sin(ang).toFloat() * r * 0.74f),
                strokeWidth = r * 0.07f
            )
        }
        drawCircle(color = Color(0xFFFFF3CC).copy(alpha = a), radius = r * 0.12f, center = c)
        drawGloss(c, r, a)
    }

    private fun DrawScope.drawApple(c: Offset, r: Float, a: Float) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF3855).copy(alpha = a),
                    Color(0xFFA80024).copy(alpha = a)
                ),
                center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
                radius = r * 1.15f
            ),
            radius = r * 0.94f,
            center = c
        )
        // Inner ring highlight
        drawCircle(
            color = Color(0xFFFFF5D6).copy(alpha = a * 0.25f),
            radius = r * 0.72f,
            center = c
        )
        // Stem
        drawLine(
            color = Color(0xFF6D4C41).copy(alpha = a),
            start = Offset(c.x, c.y - r * 0.8f),
            end = Offset(c.x + r * 0.15f, c.y - r * 1.24f),
            strokeWidth = r * 0.14f,
            cap = StrokeCap.Round
        )
        // Crisp leaf
        drawOval(
            color = Color(0xFF39FF14).copy(alpha = a),
            topLeft = Offset(c.x + r * 0.04f, c.y - r * 1.2f),
            size = Size(r * 0.50f, r * 0.26f)
        )
        drawGloss(c, r, a)
    }

    private fun DrawScope.drawStrawberry(c: Offset, r: Float, a: Float) {
        val path = Path().apply {
            moveTo(c.x, c.y + r * 1.05f)
            cubicTo(c.x - r * 1.05f, c.y + r * 0.25f, c.x - r * 0.95f, c.y - r * 0.85f, c.x, c.y - r * 0.65f)
            cubicTo(c.x + r * 0.95f, c.y - r * 0.85f, c.x + r * 1.05f, c.y + r * 0.25f, c.x, c.y + r * 1.05f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF175A).copy(alpha = a), Color(0xFFC2003A).copy(alpha = a)),
                startY = c.y - r,
                endY = c.y + r
            )
        )
        // Golden seeds
        val offsets = listOf(
            Offset(-0.32f, -0.18f), Offset(0.32f, -0.18f), Offset(0f, 0.05f),
            Offset(-0.28f, 0.28f), Offset(0.28f, 0.28f), Offset(0f, 0.54f)
        )
        for (o in offsets) {
            drawCircle(
                color = Color(0xFFFFE566).copy(alpha = a),
                radius = r * 0.065f,
                center = Offset(c.x + o.x * r, c.y + o.y * r)
            )
        }
        // Green crown
        val crown = Path().apply {
            moveTo(c.x - r * 0.52f, c.y - r * 0.58f)
            lineTo(c.x - r * 0.2f, c.y - r * 0.98f)
            lineTo(c.x, c.y - r * 0.72f)
            lineTo(c.x + r * 0.2f, c.y - r * 0.98f)
            lineTo(c.x + r * 0.52f, c.y - r * 0.58f)
            close()
        }
        drawPath(crown, color = Color(0xFF00E676).copy(alpha = a))
        drawGloss(c, r * 0.85f, a)
    }

    private fun DrawScope.drawPineapple(c: Offset, r: Float, a: Float) {
        // Spiky crown leaves
        for (dx in listOf(-0.36f, -0.12f, 0.12f, 0.36f)) {
            val leaf = Path().apply {
                moveTo(c.x + dx * r * 0.6f, c.y - r * 0.5f)
                lineTo(c.x + dx * r * 1.15f, c.y - r * 1.32f)
                lineTo(c.x + dx * r * 0.1f, c.y - r * 0.58f)
                close()
            }
            drawPath(leaf, color = Color(0xFF00C853).copy(alpha = a))
        }
        // Body oval
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFE44D).copy(alpha = a), Color(0xFFD48806).copy(alpha = a)),
                center = Offset(c.x - r * 0.2f, c.y - r * 0.2f),
                radius = r * 1.1f
            ),
            topLeft = Offset(c.x - r * 0.78f, c.y - r * 0.72f),
            size = Size(r * 1.56f, r * 1.64f),
            cornerRadius = CornerRadius(r * 0.62f, r * 0.62f)
        )
        // Crosshatch diamonds
        for (offset in listOf(-0.35f, 0f, 0.35f)) {
            drawLine(
                color = Color(0xFF8C5800).copy(alpha = a * 0.55f),
                start = Offset(c.x - r * 0.52f + offset * r, c.y - r * 0.4f),
                end = Offset(c.x + r * 0.32f + offset * r, c.y + r * 0.62f),
                strokeWidth = r * 0.06f
            )
            drawLine(
                color = Color(0xFF8C5800).copy(alpha = a * 0.55f),
                start = Offset(c.x + r * 0.52f - offset * r, c.y - r * 0.4f),
                end = Offset(c.x - r * 0.32f - offset * r, c.y + r * 0.62f),
                strokeWidth = r * 0.06f
            )
        }
        drawGloss(c, r, a)
    }

    private fun DrawScope.drawFreezeBerry(c: Offset, r: Float, a: Float, timeSec: Float) {
        val pulse = 1.0f + sin(timeSec * 8f) * 0.08f
        // Glowing frost aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF66E8FF).copy(alpha = a * 0.75f), Color.Transparent),
                center = c,
                radius = r * 1.55f * pulse
            ),
            radius = r * 1.55f * pulse,
            center = c
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = a), Color(0xFF00B8FF).copy(alpha = a)),
                center = Offset(c.x - r * 0.2f, c.y - r * 0.2f),
                radius = r * 1.1f
            ),
            radius = r * 0.92f,
            center = c
        )
        // Snowflake star
        for (i in 0 until 6) {
            val ang = (i * 60.0 + timeSec * 45.0) * PI / 180.0
            drawLine(
                color = Color.White.copy(alpha = a),
                start = c,
                end = Offset(c.x + cos(ang).toFloat() * r * 0.64f, c.y + sin(ang).toFloat() * r * 0.64f),
                strokeWidth = r * 0.09f,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawFrenzyStar(c: Offset, r: Float, a: Float, timeSec: Float) {
        val pulse = 1.0f + sin(timeSec * 10f) * 0.1f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFD600).copy(alpha = a * 0.75f), Color.Transparent),
                center = c,
                radius = r * 1.6f * pulse
            ),
            radius = r * 1.6f * pulse,
            center = c
        )
        val starPath = Path()
        val points = 5
        for (i in 0 until points * 2) {
            val radius = if (i % 2 == 0) r * 1.04f else r * 0.48f
            val angle = (i * PI / points) - PI / 2.0
            val px = c.x + cos(angle).toFloat() * radius
            val py = c.y + sin(angle).toFloat() * radius
            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
        }
        starPath.close()
        drawPath(
            path = starPath,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFFB3).copy(alpha = a), Color(0xFFFF9100).copy(alpha = a)),
                center = c,
                radius = r * 1.1f
            )
        )
        drawPath(
            path = starPath,
            color = Color.White.copy(alpha = a * 0.9f),
            style = Stroke(width = r * 0.08f)
        )
    }

    private fun DrawScope.drawBomb(c: Offset, r: Float, a: Float, timeSec: Float) {
        // Warning crimson glow
        val pulse = 0.65f + 0.35f * sin(timeSec * 14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF3D3D).copy(alpha = a * 0.65f * pulse), Color.Transparent),
                center = c,
                radius = r * 1.55f
            ),
            radius = r * 1.55f,
            center = c
        )
        // Metallic sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF475068).copy(alpha = a), Color(0xFF10131C).copy(alpha = a)),
                center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
                radius = r * 1.2f
            ),
            radius = r * 0.92f,
            center = c
        )
        // Danger crimson X emblem
        drawLine(
            color = Color(0xFFFF3D3D).copy(alpha = a),
            start = Offset(c.x - r * 0.36f, c.y - r * 0.36f),
            end = Offset(c.x + r * 0.36f, c.y + r * 0.36f),
            strokeWidth = r * 0.16f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFF3D3D).copy(alpha = a),
            start = Offset(c.x + r * 0.36f, c.y - r * 0.36f),
            end = Offset(c.x - r * 0.36f, c.y + r * 0.36f),
            strokeWidth = r * 0.16f,
            cap = StrokeCap.Round
        )
        // Fuse cap and spark
        drawRect(
            color = Color(0xFF6E7DA8).copy(alpha = a),
            topLeft = Offset(c.x - r * 0.22f, c.y - r * 1.08f),
            size = Size(r * 0.44f, r * 0.24f)
        )
        drawLine(
            color = Color(0xFFD7CCC8).copy(alpha = a),
            start = Offset(c.x, c.y - r * 1.08f),
            end = Offset(c.x + r * 0.28f, c.y - r * 1.38f),
            strokeWidth = r * 0.1f,
            cap = StrokeCap.Round
        )
        // Live glowing spark tip
        drawCircle(
            color = Color(0xFFFFD600).copy(alpha = a),
            radius = r * (0.16f + 0.08f * pulse),
            center = Offset(c.x + r * 0.28f, c.y - r * 1.38f)
        )
        drawCircle(
            color = Color.White.copy(alpha = a),
            radius = r * 0.09f,
            center = Offset(c.x + r * 0.28f, c.y - r * 1.38f)
        )
    }

    private fun DrawScope.drawGloss(c: Offset, r: Float, a: Float) {
        drawCircle(
            color = Color.White.copy(alpha = a * 0.32f),
            radius = r * 0.20f,
            center = Offset(c.x - r * 0.32f, c.y - r * 0.32f)
        )
    }
}
