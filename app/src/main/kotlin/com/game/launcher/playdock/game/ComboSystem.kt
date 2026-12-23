package com.game.launcher.playdock.game

data class ComboResult(
    val pointsAwarded: Int,
    val comboCount: Int,
    val triggeredComboBanner: Boolean,
    val comboBonusPoints: Int
)

/**
 * Tracks multi-fruit slice combos inside a rolling time window and applies Frenzy multipliers.
 */
class ComboSystem(
    private val comboWindowMs: Long = 680L
) {
    private var currentChain = 0
    private var lastSliceMs = 0L
    var maxCombo: Int = 0
        private set

    fun registerFruitSlice(
        basePoints: Int,
        nowMs: Long,
        frenzyMultiplier: Int
    ): ComboResult {
        if (lastSliceMs > 0L && nowMs - lastSliceMs <= comboWindowMs) {
            currentChain += 1
        } else {
            currentChain = 1
        }
        lastSliceMs = nowMs

        if (currentChain > maxCombo) {
            maxCombo = currentChain
        }

        val scaledBase = basePoints * frenzyMultiplier
        val triggeredCombo = currentChain >= 3
        val comboBonus = if (triggeredCombo) {
            (currentChain * 8) * frenzyMultiplier
        } else {
            0
        }

        return ComboResult(
            pointsAwarded = scaledBase + comboBonus,
            comboCount = currentChain,
            triggeredComboBanner = triggeredCombo,
            comboBonusPoints = comboBonus
        )
    }

    fun decayIfExpired(nowMs: Long): Int {
        if (currentChain > 0 && nowMs - lastSliceMs > comboWindowMs) {
            currentChain = 0
        }
        return currentChain
    }

    fun reset() {
        currentChain = 0
        lastSliceMs = 0L
        maxCombo = 0
    }
}
