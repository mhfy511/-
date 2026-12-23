package com.game.launcher.playdock.game

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.game.launcher.playdock.R

enum class GamePhase {
    MENU,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class GameMode(@StringRes val titleRes: Int, @StringRes val descRes: Int) {
    CLASSIC(R.string.mode_classic, R.string.mode_classic_desc),
    TIME_ATTACK(R.string.mode_time_attack, R.string.mode_time_attack_desc),
    ZEN(R.string.mode_zen, R.string.mode_zen_desc)
}

enum class BladeStyle(
    @StringRes val titleRes: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color
) {
    CYBER_CYAN(
        titleRes = R.string.blade_cyan,
        primaryColor = Color(0xFF00F0FF),
        secondaryColor = Color(0xFFFF2E88),
        glowColor = Color(0xFF0088FF)
    ),
    PLASMA_FIRE(
        titleRes = R.string.blade_plasma,
        primaryColor = Color(0xFFFF2E88),
        secondaryColor = Color(0xFFFFB800),
        glowColor = Color(0xFFFF5E00)
    ),
    EMERALD_WIND(
        titleRes = R.string.blade_emerald,
        primaryColor = Color(0xFF39FF14),
        secondaryColor = Color(0xFF00F0FF),
        glowColor = Color(0xFF00C853)
    ),
    SOLAR_GOLD(
        titleRes = R.string.blade_solar,
        primaryColor = Color(0xFFFFD600),
        secondaryColor = Color(0xFFFF5722),
        glowColor = Color(0xFFFF9100)
    )
}

enum class FruitType(
    val basePoints: Int,
    val radiusWorld: Float,
    val rindColor: Color,
    val fleshColor: Color,
    val seedColor: Color,
    val juiceColor: Color,
    val isBomb: Boolean = false,
    val isPowerUp: Boolean = false
) {
    WATERMELON(
        basePoints = 10,
        radiusWorld = 0.088f,
        rindColor = Color(0xFF1F9D45),
        fleshColor = Color(0xFFFF3355),
        seedColor = Color(0xFF1B1B1B),
        juiceColor = Color(0xFFFF3355)
    ),
    ORANGE(
        basePoints = 10,
        radiusWorld = 0.072f,
        rindColor = Color(0xFFFF7A00),
        fleshColor = Color(0xFFFFB800),
        seedColor = Color(0xFFFFF3CC),
        juiceColor = Color(0xFFFF9500)
    ),
    APPLE(
        basePoints = 12,
        radiusWorld = 0.068f,
        rindColor = Color(0xFFD91E36),
        fleshColor = Color(0xFFFFF5D6),
        seedColor = Color(0xFF4B2B14),
        juiceColor = Color(0xFFFF5566)
    ),
    STRAWBERRY(
        basePoints = 15,
        radiusWorld = 0.064f,
        rindColor = Color(0xFFE6004C),
        fleshColor = Color(0xFFFF6688),
        seedColor = Color(0xFFFFE566),
        juiceColor = Color(0xFFFF2E6E)
    ),
    PINEAPPLE(
        basePoints = 18,
        radiusWorld = 0.084f,
        rindColor = Color(0xFFC88A00),
        fleshColor = Color(0xFFFFE44D),
        seedColor = Color(0xFF8C5800),
        juiceColor = Color(0xFFFFD600)
    ),
    FREEZE_BERRY(
        basePoints = 20,
        radiusWorld = 0.074f,
        rindColor = Color(0xFF00B8FF),
        fleshColor = Color(0xFFB3F5FF),
        seedColor = Color(0xFFFFFFFF),
        juiceColor = Color(0xFF66E8FF),
        isPowerUp = true
    ),
    FRENZY_STAR(
        basePoints = 25,
        radiusWorld = 0.078f,
        rindColor = Color(0xFFFFB800),
        fleshColor = Color(0xFFFFF176),
        seedColor = Color(0xFFFF6D00),
        juiceColor = Color(0xFFFFD700),
        isPowerUp = true
    ),
    BOMB(
        basePoints = 0,
        radiusWorld = 0.076f,
        rindColor = Color(0xFF1F2433),
        fleshColor = Color(0xFFFF3D3D),
        seedColor = Color(0xFFFFB800),
        juiceColor = Color(0xFFFF4500),
        isBomb = true
    )
}

enum class TrackingQuality(@StringRes val labelRes: Int) {
    BOTH_HANDS(R.string.status_both_hands),
    ONE_HAND(R.string.status_one_hand),
    NO_PERSON(R.string.status_no_person),
    TOO_CLOSE(R.string.status_too_close),
    TOO_DARK(R.string.status_too_dark),
    TOUCH_FALLBACK(R.string.status_touch_mode),
    CAMERA_ERROR(R.string.status_camera_error)
}

enum class InputMode {
    CAMERA,
    TOUCH_FALLBACK
}

class FruitEntity(
    var id: Long = 0L,
    var type: FruitType = FruitType.WATERMELON,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var rotationDeg: Float = 0f,
    var angularVelDeg: Float = 0f,
    var radius: Float = 0.08f,
    var sliced: Boolean = false,
    var enteredArena: Boolean = false,
    var active: Boolean = false
)

class FruitHalfEntity(
    var type: FruitType = FruitType.WATERMELON,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var rotationDeg: Float = 0f,
    var angularVelDeg: Float = 0f,
    var cutAngleRad: Float = 0f,
    var isUpperHalf: Boolean = true,
    var radius: Float = 0.08f,
    var alpha: Float = 1f,
    var lifeSeconds: Float = 0f,
    var active: Boolean = false
)

class ParticleEntity(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var size: Float = 0.01f,
    var color: Color = Color.White,
    var lifeSeconds: Float = 0f,
    var maxLifeSeconds: Float = 0.5f,
    var active: Boolean = false
)

class FloatingTextEntity(
    var text: String = "",
    var x: Float = 0f,
    var y: Float = 0f,
    var vy: Float = -0.18f,
    var color: Color = Color.White,
    var scale: Float = 1f,
    var lifeSeconds: Float = 0f,
    var maxLifeSeconds: Float = 0.85f,
    var active: Boolean = false
)

data class BladePoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long
)

data class GameHudState(
    val phase: GamePhase = GamePhase.MENU,
    val mode: GameMode = GameMode.CLASSIC,
    val bladeStyle: BladeStyle = BladeStyle.CYBER_CYAN,
    val score: Int = 0,
    val bestScore: Int = 0,
    val isNewRecord: Boolean = false,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val timeRemainingSeconds: Float = 60f,
    val countdownValue: Int = 3,
    val comboCount: Int = 0,
    val maxCombo: Int = 0,
    val slicedFruits: Int = 0,
    val totalFruitsSpawned: Int = 0,
    val freezeTimerSeconds: Float = 0f,
    val frenzyTimerSeconds: Float = 0f,
    val waveNumber: Int = 1,
    val trackingQuality: TrackingQuality = TrackingQuality.NO_PERSON,
    val inputMode: InputMode = InputMode.CAMERA,
    val cameraAvailable: Boolean = true,
    val soundEnabled: Boolean = true,
    val reducedEffects: Boolean = false
) {
    val accuracyPercent: Int
        get() = if (totalFruitsSpawned <= 0) 0 else ((slicedFruits * 100f) / totalFruitsSpawned).toInt().coerceIn(0, 100)
}

/**
 * Mutable render frame state read inside Compose Canvas draw block each tick without allocating lists.
 */
class GameRenderSnapshot(
    val fruits: List<FruitEntity>,
    val halves: List<FruitHalfEntity>,
    val particles: List<ParticleEntity>,
    val floatingTexts: List<FloatingTextEntity>,
    val rightTrail: List<BladePoint>,
    val leftTrail: List<BladePoint>,
    val touchTrail: List<BladePoint>,
    var aspectRatio: Float = 16f / 9f,
    var rightCursorX: Float = -1f,
    var rightCursorY: Float = -1f,
    var rightCursorActive: Boolean = false,
    var leftCursorX: Float = -1f,
    var leftCursorY: Float = -1f,
    var leftCursorActive: Boolean = false,
    var touchCursorX: Float = -1f,
    var touchCursorY: Float = -1f,
    var touchCursorActive: Boolean = false,
    var screenShakeX: Float = 0f,
    var screenShakeY: Float = 0f,
    var bombFlashAlpha: Float = 0f,
    var freezeOverlayAlpha: Float = 0f,
    var frenzyOverlayAlpha: Float = 0f,
    var frameRevision: Long = 0L
)
