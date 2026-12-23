package com.game.launcher.playdock

import com.game.launcher.playdock.game.ComboSystem
import com.game.launcher.playdock.game.GameMode
import com.game.launcher.playdock.game.SlicerMath
import com.game.launcher.playdock.game.WaveDirector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MotionNinjaCoreTest {

    @Test
    fun `segment intersecting fruit circle returns true`() {
        assertTrue(
            SlicerMath.segmentIntersectsCircle(
                x1 = 0.2f, y1 = 0.5f,
                x2 = 0.8f, y2 = 0.5f,
                cx = 0.5f, cy = 0.52f,
                radius = 0.08f
            )
        )
    }

    @Test
    fun `segment missing fruit circle returns false`() {
        assertFalse(
            SlicerMath.segmentIntersectsCircle(
                x1 = 0.1f, y1 = 0.1f,
                x2 = 0.9f, y2 = 0.1f,
                cx = 0.5f, cy = 0.6f,
                radius = 0.08f
            )
        )
    }

    @Test
    fun `combo system awards bonus on three rapid slices`() {
        val combo = ComboSystem(comboWindowMs = 700L)
        val r1 = combo.registerFruitSlice(basePoints = 10, nowMs = 1000L, frenzyMultiplier = 1)
        val r2 = combo.registerFruitSlice(basePoints = 10, nowMs = 1200L, frenzyMultiplier = 1)
        val r3 = combo.registerFruitSlice(basePoints = 10, nowMs = 1400L, frenzyMultiplier = 1)
        assertFalse(r1.triggeredComboBanner)
        assertFalse(r2.triggeredComboBanner)
        assertTrue(r3.triggeredComboBanner)
        assertEquals(3, r3.comboCount)
        assertTrue(r3.comboBonusPoints > 0)
        assertEquals(3, combo.maxCombo)
    }

    @Test
    fun `zen mode wave director never spawns bombs`() {
        val director = WaveDirector(Random(42))
        repeat(20) {
            val wave = director.update(dtSeconds = 3.0f, mode = GameMode.ZEN, isFrenzy = false)
            assertTrue("Zen mode should never spawn bombs", wave.none { it.type.isBomb })
        }
    }
}
