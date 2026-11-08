package com.baraka.game.lighthousekeeper.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.VibrationEffect
import android.os.Vibrator
import com.baraka.game.lighthousekeeper.model.GAME_LEVELS
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Every player-facing option of Lighthouse Keeper. Volume is 0..1. */
data class LightSettings(
    val sfxVolume: Float = 0.8f,
    val vibration: Boolean = true,
    val showFps: Boolean = false
)

/** Settings plus level progress, stored in the `lighthouse_keeper` SharedPreferences file. Missing keys fall back to defaults. */
class LightRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("lighthouse_keeper", Context.MODE_PRIVATE)

    fun loadSettings(): LightSettings {
        val d = LightSettings()
        return LightSettings(
            sfxVolume = prefs.getFloat("sfx", d.sfxVolume),
            vibration = prefs.getBoolean("vibration", d.vibration),
            showFps = prefs.getBoolean("fps", d.showFps)
        )
    }

    fun saveSettings(s: LightSettings) {
        prefs.edit().putFloat("sfx", s.sfxVolume).putBoolean("vibration", s.vibration).putBoolean("fps", s.showFps).apply()
    }

    /** How many levels (from the first) the player may open. */
    fun unlockedCount(): Int = prefs.getInt("unlocked", 1).coerceIn(1, GAME_LEVELS.size)

    /** Fewest moves (mirror taps, or pin pulls) this level has ever been solved in; 0 when never completed. */
    fun bestMoves(level: Int): Int = prefs.getInt("best_$level", 0)

    /** Every level index whose logbook page has been read (the page unlocks the moment the level is won). */
    fun unlockedPages(): Set<Int> =
        (0 until GAME_LEVELS.size).filter { prefs.getBoolean("page_$it", false) }.toSet()

    fun recordResult(level: Int, moves: Int) {
        val best = bestMoves(level)
        val e = prefs.edit()
        if (best == 0 || moves < best) e.putInt("best_$level", moves)
        if (GAME_LEVELS[level].logTitle != null) e.putBoolean("page_$level", true)
        e.putInt("unlocked", max(unlockedCount(), min(GAME_LEVELS.size, level + 2)))
        e.apply()
    }

    fun unlockAll() {
        prefs.edit().putInt("unlocked", GAME_LEVELS.size).apply()
    }

    fun completeAll() {
        val e = prefs.edit().putInt("unlocked", GAME_LEVELS.size)
        for (i in GAME_LEVELS.indices) {
            if (bestMoves(i) == 0) e.putInt("best_$i", 1)
            if (GAME_LEVELS[i].logTitle != null) e.putBoolean("page_$i", true)
        }
        e.apply()
    }

    fun resetProgress() {
        val e = prefs.edit().putInt("unlocked", 1)
        for (i in GAME_LEVELS.indices) {
            e.remove("best_$i")
            e.remove("page_$i")
        }
        e.apply()
    }
}

enum class LightCue { ROTATE, SOLVED, PAGE_FOUND, BLOCKED }

/** Procedurally synthesised sound effects (no asset files), one preloaded [AudioTrack] per [LightCue]. */
class LightAudio {
    private val rate = 44_100
    var volume = 0.8f
    private val tracks: Map<LightCue, AudioTrack> = LightCue.entries.associateWith { buildTrack(synth(it)) }

    fun play(cue: LightCue) {
        if (volume <= 0.01f) return
        val t = tracks[cue] ?: return
        t.setVolume(volume)
        t.pause()
        t.setPlaybackHeadPosition(0)
        t.play()
    }

    fun release() = tracks.values.forEach { it.release() }

    private fun synth(cue: LightCue): ShortArray = when (cue) {
        LightCue.ROTATE -> sweep(500.0, 760.0, 55, 0.22f)
        LightCue.SOLVED -> notes(listOf(523.25, 659.25, 783.99, 1046.5), 120, 0.32f)
        LightCue.PAGE_FOUND -> notes(listOf(440.0, 554.37, 659.25), 160, 0.28f)
        LightCue.BLOCKED -> sweep(180.0, 120.0, 70, 0.22f)
    }

    private fun sweep(startHz: Double, endHz: Double, ms: Int, vol: Float): ShortArray {
        val n = count(ms)
        var phase = 0.0
        return ShortArray(n) { i ->
            phase += (startHz + (endHz - startHz) * i / n) / rate
            pcm(sin(2 * PI * phase) * vol * envelope(i, n))
        }
    }

    private fun notes(hz: List<Double>, ms: Int, vol: Float): ShortArray =
        hz.map { f ->
            val n = count(ms)
            ShortArray(n) { i -> pcm(sin(2 * PI * f * i / rate) * vol * envelope(i, n)) }
        }.reduce { a, b -> a + b }

    private fun count(ms: Int) = (rate * ms / 1000.0).roundToInt().coerceAtLeast(1)

    private fun envelope(i: Int, n: Int): Float {
        val attack = max(1, (n * 0.1f).toInt())
        val releaseStart = n - max(1, (n * 0.3f).toInt())
        return when {
            i < attack -> i / attack.toFloat()
            i > releaseStart -> (n - i) / (n - releaseStart).toFloat()
            else -> 1f
        }.coerceIn(0f, 1f)
    }

    private fun pcm(v: Double): Short = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()

    private fun buildTrack(samples: ShortArray): AudioTrack {
        val bytes = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val v = samples[i].toInt()
            bytes[i * 2] = (v and 0xFF).toByte()
            bytes[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bytes.size)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(bytes, 0, bytes.size)
        return track
    }
}

/** Short vibration pulses for rotating a mirror and for solving a level; silent when [enabled] is false. */
class LightHaptics(context: Context) {
    @Suppress("DEPRECATION")
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    var enabled = true

    fun cue(cue: LightCue) {
        if (!enabled) return
        when (cue) {
            LightCue.ROTATE -> pulse(12, 70)
            LightCue.SOLVED -> pulse(70, 170)
            LightCue.PAGE_FOUND -> pulse(40, 130)
            else -> {}
        }
    }

    private fun pulse(ms: Long, amplitude: Int) {
        val v = vibrator ?: return
        runCatching { v.vibrate(VibrationEffect.createOneShot(ms, amplitude)) }
    }
}
