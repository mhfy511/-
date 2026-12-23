package com.game.launcher.playdock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.game.launcher.playdock.game.BladeStyle
import com.game.launcher.playdock.game.GameMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.motionNinjaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "motion_ninja_prefs"
)

data class UserGameSettings(
    val bestClassic: Int = 0,
    val bestTimeAttack: Int = 0,
    val bestZen: Int = 0,
    val bestCombo: Int = 0,
    val selectedBlade: BladeStyle = BladeStyle.CYBER_CYAN,
    val selectedMode: GameMode = GameMode.CLASSIC,
    val sensitivity: Float = 1.0f,
    val mirrorHorizontal: Boolean = true,
    val useFrontCamera: Boolean = true,
    val reducedEffects: Boolean = false,
    val soundEnabled: Boolean = true,
    val totalGamesPlayed: Int = 0
) {
    fun bestScoreFor(mode: GameMode): Int = when (mode) {
        GameMode.CLASSIC -> bestClassic
        GameMode.TIME_ATTACK -> bestTimeAttack
        GameMode.ZEN -> bestZen
    }
}

/**
 * Jetpack DataStore persistence for high scores, best combo, selected blade,
 * motion sensitivity, mirroring, camera lens preference, and accessibility settings.
 */
class GamePreferences(private val context: Context) {

    val settingsFlow: Flow<UserGameSettings> = context.motionNinjaDataStore.data.map { prefs ->
        UserGameSettings(
            bestClassic = prefs[KEY_BEST_CLASSIC] ?: 0,
            bestTimeAttack = prefs[KEY_BEST_TIME_ATTACK] ?: 0,
            bestZen = prefs[KEY_BEST_ZEN] ?: 0,
            bestCombo = prefs[KEY_BEST_COMBO] ?: 0,
            selectedBlade = prefs[KEY_BLADE_STYLE]?.let { name ->
                BladeStyle.entries.firstOrNull { it.name == name }
            } ?: BladeStyle.CYBER_CYAN,
            selectedMode = prefs[KEY_GAME_MODE]?.let { name ->
                GameMode.entries.firstOrNull { it.name == name }
            } ?: GameMode.CLASSIC,
            sensitivity = (prefs[KEY_SENSITIVITY] ?: 1.0f).coerceIn(0.6f, 1.6f),
            mirrorHorizontal = prefs[KEY_MIRROR_HORIZONTAL] ?: true,
            useFrontCamera = prefs[KEY_FRONT_CAMERA] ?: true,
            reducedEffects = prefs[KEY_REDUCED_EFFECTS] ?: false,
            soundEnabled = prefs[KEY_SOUND_ENABLED] ?: true,
            totalGamesPlayed = prefs[KEY_GAMES_PLAYED] ?: 0
        )
    }

    suspend fun recordGameResult(mode: GameMode, score: Int, maxCombo: Int) {
        context.motionNinjaDataStore.edit { prefs ->
            val modeKey = when (mode) {
                GameMode.CLASSIC -> KEY_BEST_CLASSIC
                GameMode.TIME_ATTACK -> KEY_BEST_TIME_ATTACK
                GameMode.ZEN -> KEY_BEST_ZEN
            }
            val currentBest = prefs[modeKey] ?: 0
            if (score > currentBest) {
                prefs[modeKey] = score
            }
            val currentCombo = prefs[KEY_BEST_COMBO] ?: 0
            if (maxCombo > currentCombo) {
                prefs[KEY_BEST_COMBO] = maxCombo
            }
            prefs[KEY_GAMES_PLAYED] = (prefs[KEY_GAMES_PLAYED] ?: 0) + 1
        }
    }

    suspend fun setSelectedBlade(style: BladeStyle) {
        context.motionNinjaDataStore.edit { it[KEY_BLADE_STYLE] = style.name }
    }

    suspend fun setSelectedMode(mode: GameMode) {
        context.motionNinjaDataStore.edit { it[KEY_GAME_MODE] = mode.name }
    }

    suspend fun setSensitivity(value: Float) {
        context.motionNinjaDataStore.edit { it[KEY_SENSITIVITY] = value.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setMirrorHorizontal(enabled: Boolean) {
        context.motionNinjaDataStore.edit { it[KEY_MIRROR_HORIZONTAL] = enabled }
    }

    suspend fun setUseFrontCamera(front: Boolean) {
        context.motionNinjaDataStore.edit { it[KEY_FRONT_CAMERA] = front }
    }

    suspend fun setReducedEffects(enabled: Boolean) {
        context.motionNinjaDataStore.edit { it[KEY_REDUCED_EFFECTS] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.motionNinjaDataStore.edit { it[KEY_SOUND_ENABLED] = enabled }
    }

    companion object {
        private val KEY_BEST_CLASSIC = intPreferencesKey("best_classic")
        private val KEY_BEST_TIME_ATTACK = intPreferencesKey("best_time_attack")
        private val KEY_BEST_ZEN = intPreferencesKey("best_zen")
        private val KEY_BEST_COMBO = intPreferencesKey("best_combo")
        private val KEY_BLADE_STYLE = stringPreferencesKey("blade_style")
        private val KEY_GAME_MODE = stringPreferencesKey("game_mode")
        private val KEY_SENSITIVITY = floatPreferencesKey("sensitivity")
        private val KEY_MIRROR_HORIZONTAL = booleanPreferencesKey("mirror_horizontal")
        private val KEY_FRONT_CAMERA = booleanPreferencesKey("front_camera")
        private val KEY_REDUCED_EFFECTS = booleanPreferencesKey("reduced_effects")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val KEY_GAMES_PLAYED = intPreferencesKey("games_played")
    }
}
