package com.game.launcher.playdock.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency SoundPool audio engine using procedurally synthesized PCM WAV assets
 * written cleanly into cacheDir on startup so every game action has crisp, real sound effects.
 */
class SoundEngine(context: Context) {

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val sampleRate = 22050
    private val tempDir = File(context.cacheDir, "sfx_v1").apply { mkdirs() }

    private val whooshId: Int
    private val sliceId: Int
    private val comboId: Int
    private val freezeId: Int
    private val frenzyId: Int
    private val bombId: Int
    private val countdownId: Int
    private val goId: Int
    private val gameOverId: Int

    @Volatile
    private var enabled: Boolean = true

    init {
        whooshId = loadOrSynthesize("whoosh.wav") { generateWhoosh() }
        sliceId = loadOrSynthesize("slice.wav") { generateSlice() }
        comboId = loadOrSynthesize("combo.wav") { generateCombo() }
        freezeId = loadOrSynthesize("freeze.wav") { generateFreeze() }
        frenzyId = loadOrSynthesize("frenzy.wav") { generateFrenzy() }
        bombId = loadOrSynthesize("bomb.wav") { generateBomb() }
        countdownId = loadOrSynthesize("tick.wav") { generateTone(520.0, 0.14, 0.55) }
        goId = loadOrSynthesize("go.wav") { generateChime(doubleArrayOf(523.25, 783.99, 1046.5), 0.34) }
        gameOverId = loadOrSynthesize("gameover.wav") { generateChime(doubleArrayOf(392.0, 329.63, 246.94), 0.55) }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
    }

    fun playWhoosh() = play(whooshId, volume = 0.38f, rate = 0.92f + Random.nextFloat() * 0.2f)
    fun playSlice() = play(sliceId, volume = 0.85f, rate = 0.92f + Random.nextFloat() * 0.18f)
    fun playCombo() = play(comboId, volume = 0.95f, rate = 1.0f)
    fun playFreeze() = play(freezeId, volume = 0.9f, rate = 1.0f)
    fun playFrenzy() = play(frenzyId, volume = 0.95f, rate = 1.0f)
    fun playBomb() = play(bombId, volume = 1.0f, rate = 1.0f)
    fun playCountdownTick() = play(countdownId, volume = 0.6f, rate = 1.0f)
    fun playGo() = play(goId, volume = 0.85f, rate = 1.0f)
    fun playGameOver() = play(gameOverId, volume = 0.85f, rate = 1.0f)

    private fun play(id: Int, volume: Float, rate: Float) {
        if (!enabled || id <= 0) return
        soundPool.play(id, volume, volume, 1, 0, rate)
    }

    fun release() {
        soundPool.release()
    }

    private fun loadOrSynthesize(fileName: String, generator: () -> ShortArray): Int {
        return try {
            val file = File(tempDir, fileName)
            if (!file.exists() || file.length() < 44L) {
                writeWav(file, generator())
            }
            soundPool.load(file.absolutePath, 1)
        } catch (_: Exception) {
            0
        }
    }

    private fun generateWhoosh(): ShortArray {
        val count = (sampleRate * 0.16).toInt()
        val data = ShortArray(count)
        var last = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = sin(t * PI)
            val noise = Random.nextDouble(-1.0, 1.0)
            // Swept low-pass filter creates crisp air-slash whoosh
            val alpha = 0.10 + 0.35 * env
            last = last * (1.0 - alpha) + noise * alpha
            data[i] = (last * env * 18000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun generateSlice(): ShortArray {
        val count = (sampleRate * 0.14).toInt()
        val data = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 28.0)
            val sweepFreq = 980.0 - t * 3200.0
            val tone = sin(2.0 * PI * sweepFreq.coerceAtLeast(180.0) * t)
            val splash = Random.nextDouble(-0.55, 0.55) * exp(-t * 42.0)
            data[i] = ((tone * 0.65 + splash * 0.45) * env * 24000)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun generateCombo(): ShortArray {
        return generateChime(doubleArrayOf(587.33, 880.0, 1174.66), 0.32)
    }

    private fun generateFreeze(): ShortArray {
        return generateChime(doubleArrayOf(1046.5, 1318.5, 1567.98, 2093.0), 0.48)
    }

    private fun generateFrenzy(): ShortArray {
        return generateChime(doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.5), 0.46)
    }

    private fun generateBomb(): ShortArray {
        val count = (sampleRate * 0.55).toInt()
        val data = ShortArray(count)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 5.2)
            val rumble = sin(2.0 * PI * (95.0 - t * 90.0).coerceAtLeast(32.0) * t)
            val noise = Random.nextDouble(-1.0, 1.0)
            lp = lp * 0.88 + noise * 0.12
            data[i] = ((rumble * 0.55 + lp * 0.85) * env * 29000)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun generateTone(freqHz: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 14.0)
            val sample = sin(2.0 * PI * freqHz * t) * env * volume
            data[i] = (sample * 24000).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun generateChime(freqs: DoubleArray, durationSec: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            var sum = 0.0
            for (idx in freqs.indices) {
                val start = idx * 0.055
                if (t >= start) {
                    val lt = t - start
                    sum += sin(2.0 * PI * freqs[idx] * lt) * exp(-lt * 8.5)
                }
            }
            data[i] = ((sum / freqs.size.coerceAtLeast(1)) * 27000)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val byteDataLen = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(36 + byteDataLen)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(1) // Mono
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray())
        header.putInt(byteDataLen)

        val pcmBytes = ByteBuffer.allocate(byteDataLen).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in pcm) {
            pcmBytes.putShort(sample)
        }

        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcmBytes.array())
        }
    }
}
