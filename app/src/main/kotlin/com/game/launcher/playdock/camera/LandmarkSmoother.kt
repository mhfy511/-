package com.game.launcher.playdock.camera

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Low-latency One Euro Filter implementation for real-time 2D hand/wrist landmark smoothing.
 * Strongly dampens jitter when the player's hand is steady while preserving instant responsiveness
 * during fast slicing strokes.
 */
class OneEuroFilter1D(
    private val minCutoff: Float = 1.6f,
    private val beta: Float = 0.035f,
    private val dCutoff: Float = 1.0f
) {
    private var prevValue: Float = 0f
    private var prevDeriv: Float = 0f
    private var initialized: Boolean = false

    fun filter(value: Float, dtSeconds: Float): Float {
        val dt = dtSeconds.coerceIn(0.001f, 0.2f)
        if (!initialized) {
            prevValue = value
            prevDeriv = 0f
            initialized = true
            return value
        }

        val rawDeriv = (value - prevValue) / dt
        val alphaD = smoothingFactor(dt, dCutoff)
        val filteredDeriv = exponentialSmoothing(alphaD, rawDeriv, prevDeriv)

        val cutoff = minCutoff + beta * abs(filteredDeriv)
        val alpha = smoothingFactor(dt, cutoff)
        val filtered = exponentialSmoothing(alpha, value, prevValue)

        prevDeriv = filteredDeriv
        prevValue = filtered
        return filtered
    }

    fun reset() {
        initialized = false
        prevValue = 0f
        prevDeriv = 0f
    }

    private fun smoothingFactor(dt: Float, cutoff: Float): Float {
        val r = 2.0f * PI.toFloat() * cutoff * dt
        return r / (r + 1.0f)
    }

    private fun exponentialSmoothing(alpha: Float, current: Float, previous: Float): Float {
        return alpha * current + (1.0f - alpha) * previous
    }
}

data class SmoothedPoint(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val speedNormPerSec: Float,
    val timestampNs: Long,
    val isActive: Boolean
)

/**
 * Smooths a single normalized (0..1) 2D hand point and calculates instantaneous velocity.
 * Also supports brief occlusion grace periods so fast swipes don't drop mid-arc.
 */
class HandTrackerSmoother(
    minCutoff: Float = 1.9f,
    beta: Float = 0.055f,
    private val maxOcclusionMs: Long = 160L
) {
    private val xFilter = OneEuroFilter1D(minCutoff = minCutoff, beta = beta)
    private val yFilter = OneEuroFilter1D(minCutoff = minCutoff, beta = beta)

    private var lastX = 0.5f
    private var lastY = 0.5f
    private var lastVx = 0f
    private var lastVy = 0f
    private var lastSeenNs = 0L
    private var hasSeen = false

    fun update(normX: Float, normY: Float, timestampNs: Long): SmoothedPoint {
        val dt = if (hasSeen && timestampNs > lastSeenNs) {
            ((timestampNs - lastSeenNs) / 1_000_000_000.0).toFloat().coerceIn(0.008f, 0.12f)
        } else {
            1f / 30f
        }

        val clampedX = normX.coerceIn(-0.08f, 1.08f)
        val clampedY = normY.coerceIn(-0.08f, 1.08f)

        val sx = xFilter.filter(clampedX, dt)
        val sy = yFilter.filter(clampedY, dt)

        val vx = if (hasSeen) (sx - lastX) / dt else 0f
        val vy = if (hasSeen) (sy - lastY) / dt else 0f
        val smoothVx = lastVx * 0.25f + vx * 0.75f
        val smoothVy = lastVy * 0.25f + vy * 0.75f
        val speed = hypot(smoothVx, smoothVy)

        lastX = sx
        lastY = sy
        lastVx = smoothVx
        lastVy = smoothVy
        lastSeenNs = timestampNs
        hasSeen = true

        return SmoothedPoint(
            x = sx,
            y = sy,
            vx = smoothVx,
            vy = smoothVy,
            speedNormPerSec = speed,
            timestampNs = timestampNs,
            isActive = true
        )
    }

    fun markMissing(timestampNs: Long): SmoothedPoint {
        if (!hasSeen) {
            return SmoothedPoint(0f, 0f, 0f, 0f, 0f, timestampNs, isActive = false)
        }
        val elapsedMs = (timestampNs - lastSeenNs) / 1_000_000L
        if (elapsedMs > maxOcclusionMs) {
            reset()
            return SmoothedPoint(lastX, lastY, 0f, 0f, 0f, timestampNs, isActive = false)
        }
        // Gentle velocity coasting for brief wrist occlusion
        val dt = 0.016f
        lastX = (lastX + lastVx * dt * 0.35f).coerceIn(0f, 1f)
        lastY = (lastY + lastVy * dt * 0.35f).coerceIn(0f, 1f)
        lastVx *= 0.8f
        lastVy *= 0.8f
        return SmoothedPoint(
            x = lastX,
            y = lastY,
            vx = lastVx,
            vy = lastVy,
            speedNormPerSec = hypot(lastVx, lastVy),
            timestampNs = timestampNs,
            isActive = true
        )
    }

    fun reset() {
        xFilter.reset()
        yFilter.reset()
        hasSeen = false
        lastVx = 0f
        lastVy = 0f
        lastSeenNs = 0L
    }
}
