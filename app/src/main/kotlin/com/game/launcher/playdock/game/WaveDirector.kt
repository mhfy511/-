package com.game.launcher.playdock.game

import kotlin.random.Random

data class WaveSpawnInstruction(
    val type: FruitType,
    val spawnXRatio: Float,
    val targetXRatio: Float,
    val peakHeightRatio: Float,
    val delaySeconds: Float
)

/**
 * Schedules progressive arcade waves, balancing regular fruits, bombs, Freeze berries,
 * and Frenzy stars across Classic, Time Attack, and Zen modes.
 */
class WaveDirector(
    private val random: Random = Random.Default
) {
    private val regularFruits = listOf(
        FruitType.WATERMELON,
        FruitType.ORANGE,
        FruitType.APPLE,
        FruitType.STRAWBERRY,
        FruitType.PINEAPPLE
    )

    var waveNumber: Int = 1
        private set
    private var nextWaveTimer: Float = 0.7f
    private var elapsedPlaySeconds: Float = 0f

    fun reset() {
        waveNumber = 1
        nextWaveTimer = 0.6f
        elapsedPlaySeconds = 0f
    }

    /**
     * Advances the director clock and returns a list of spawn instructions when a wave triggers.
     */
    fun update(dtSeconds: Float, mode: GameMode, isFrenzy: Boolean): List<WaveSpawnInstruction> {
        elapsedPlaySeconds += dtSeconds
        nextWaveTimer -= dtSeconds
        if (nextWaveTimer > 0f) return emptyList()

        val difficulty = (elapsedPlaySeconds / 38f).coerceIn(0f, 1.8f)
        val count = when (mode) {
            GameMode.CLASSIC -> (2 + (difficulty * 2.2f).toInt() + random.nextInt(0, 2)).coerceIn(2, 6)
            GameMode.TIME_ATTACK -> (3 + (difficulty * 2.0f).toInt() + if (isFrenzy) 2 else 0).coerceIn(3, 7)
            GameMode.ZEN -> (2 + random.nextInt(0, 3)).coerceIn(2, 4)
        }

        val instructions = ArrayList<WaveSpawnInstruction>(count)
        for (i in 0 until count) {
            val spread = (i + 0.5f) / count.toFloat()
            val spawnX = (0.14f + spread * 0.72f + (random.nextFloat() - 0.5f) * 0.14f).coerceIn(0.10f, 0.90f)
            val targetX = (0.5f + (spawnX - 0.5f) * -0.55f + (random.nextFloat() - 0.5f) * 0.25f).coerceIn(0.14f, 0.86f)
            val peakHeight = 0.66f + random.nextFloat() * 0.24f
            val delay = if (isFrenzy) i * 0.08f else i * (0.10f + random.nextFloat() * 0.16f)

            instructions.add(
                WaveSpawnInstruction(
                    type = pickType(mode, isFrenzy),
                    spawnXRatio = spawnX,
                    targetXRatio = targetX,
                    peakHeightRatio = peakHeight,
                    delaySeconds = delay
                )
            )
        }

        waveNumber += 1
        nextWaveTimer = when {
            isFrenzy -> 1.15f + random.nextFloat() * 0.4f
            mode == GameMode.TIME_ATTACK -> (1.65f - difficulty * 0.35f).coerceAtLeast(1.05f) + random.nextFloat() * 0.45f
            mode == GameMode.ZEN -> 2.15f + random.nextFloat() * 0.65f
            else -> (2.35f - difficulty * 0.55f).coerceAtLeast(1.15f) + random.nextFloat() * 0.55f
        }
        return instructions
    }

    private fun pickType(mode: GameMode, isFrenzy: Boolean): FruitType {
        val roll = random.nextFloat()
        if (mode != GameMode.ZEN && waveNumber >= 2) {
            val bombChance = when {
                isFrenzy -> 0.04f
                mode == GameMode.TIME_ATTACK -> 0.13f
                else -> (0.10f + (waveNumber * 0.008f)).coerceAtMost(0.22f)
            }
            if (roll < bombChance) return FruitType.BOMB
        }
        if (waveNumber >= 3 && roll > 0.945f) {
            return FruitType.FRENZY_STAR
        }
        if (waveNumber >= 2 && roll in 0.895f..0.945f) {
            return FruitType.FREEZE_BERRY
        }
        return regularFruits[random.nextInt(regularFruits.size)]
    }
}
