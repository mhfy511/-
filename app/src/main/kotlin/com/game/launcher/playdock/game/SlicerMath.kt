package com.game.launcher.playdock.game

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Exact 2D collision and split-vector math for real-time blade slicing.
 */
object SlicerMath {

    /**
     * Returns true if segment (x1, y1)-(x2, y2) intersects the circle centered at (cx, cy) with radius r.
     */
    fun segmentIntersectsCircle(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        cx: Float,
        cy: Float,
        radius: Float
    ): Boolean {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 1e-6f) {
            return hypot(x1 - cx, y1 - cy) <= radius
        }
        val t = (((cx - x1) * dx + (cy - y1) * dy) / lenSq).coerceIn(0f, 1f)
        val closestX = x1 + t * dx
        val closestY = y1 + t * dy
        val distSq = (closestX - cx) * (closestX - cx) + (closestY - cy) * (closestY - cy)
        return distSq <= radius * radius
    }

    /**
     * Angle (radians) of the blade cut direction.
     */
    fun sliceAngleRad(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return atan2(y2 - y1, x2 - x1)
    }

    /**
     * Computes perpendicular unit normal vector pointing away from the cut line for fruit half separation.
     */
    fun separationNormal(cutAngleRad: Float): Pair<Float, Float> {
        val nx = -sin(cutAngleRad)
        val ny = cos(cutAngleRad)
        return nx to ny
    }

    /**
     * Distance between two world coordinates.
     */
    fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return hypot(x2 - x1, y2 - y1)
    }
}
