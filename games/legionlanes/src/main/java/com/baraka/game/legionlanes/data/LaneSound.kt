package com.baraka.game.legionlanes.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import com.baraka.game.legionlanes.systems.Ev
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class LaneCue { SHOOT, HIT, KILL, GATE_WARRIOR, GATE_WEAPON, WALL_HIT, WALL_BREAK, BITE, WAVE, BOSS, OVER, MISSED }

/**
 * Procedural sound effects (no asset files), one static [AudioTrack] per cue. Frequent
 * cues are rate-limited so a squad of eight does not machine-gun the speaker.
 */
class LaneSound(context: Context) {
    private val rate = 44_100
    private val rng = Random(7)
    private val tracks = LaneCue.entries.associateWith { build(synth(it)) }
    private val lastPlayed = LongArray(LaneCue.entries.size)

    var volume = 0.8f
        set(v) { field = v.coerceIn(0f, 1f); tracks.values.forEach { it.setVolume(field) } }

    init { volume = 0.8f }

    fun play(cue: LaneCue) {
        if (volume <= 0.01f) return
        val now = System.nanoTime() / 1_000_000L
        val gap = when (cue) { LaneCue.SHOOT -> 110L; LaneCue.HIT -> 55L; LaneCue.WALL_HIT -> 60L; LaneCue.KILL -> 70L; else -> 0L }
        if (now - lastPlayed[cue.ordinal] < gap) return
        lastPlayed[cue.ordinal] = now
        val t = tracks[cue] ?: return
        runCatching { t.pause(); t.setPlaybackHeadPosition(0); t.play() }
    }

    /** Plays the sounds for the [Ev] bits raised during the last frame. */
    fun handle(events: Int) {
        if (events == 0) return
        if (events and Ev.SHOOT != 0) play(LaneCue.SHOOT)
        if (events and Ev.HIT != 0) play(LaneCue.HIT)
        if (events and Ev.WALL_HIT != 0) play(LaneCue.WALL_HIT)
        if (events and Ev.KILL != 0) play(LaneCue.KILL)
        if (events and Ev.WALL_BREAK != 0) play(LaneCue.WALL_BREAK)
        if (events and Ev.GATE_WARRIOR != 0) { play(LaneCue.GATE_WARRIOR) }
        if (events and Ev.GATE_WEAPON != 0) { play(LaneCue.GATE_WEAPON) }
        if (events and Ev.GATE_MISSED != 0) play(LaneCue.MISSED)
        if (events and Ev.BITE != 0) { play(LaneCue.BITE) }
        if (events and Ev.WAVE != 0) play(LaneCue.WAVE)
        if (events and Ev.BOSS != 0) { play(LaneCue.BOSS) }
        if (events and Ev.OVER != 0) { play(LaneCue.OVER) }
    }

    fun release() = tracks.values.forEach { runCatching { it.release() } }

    // ------------------------------------------------------------------ synthesis

    private fun build(data: ShortArray): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(data.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(data, 0, data.size)
        return t
    }

    /** One decaying voice: frequency sweeps f0 -> f1, optional noise mix, exponential-ish decay. */
    private fun voice(ms: Int, f0: Double, f1: Double, vol: Float, noise: Float = 0f, square: Boolean = false, decay: Double = 5.0): FloatArray {
        val n = rate * ms / 1000
        val out = FloatArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val p = i.toDouble() / n
            val f = f0 + (f1 - f0) * p
            phase += 2 * PI * f / rate
            var s = sin(phase)
            if (square) s = if (s > 0) 0.6 else -0.6
            val nz = (rng.nextFloat() * 2f - 1f) * noise
            out[i] = ((s * (1 - noise) + nz) * exp(-decay * p) * vol).toFloat()
        }
        return out
    }

    private fun seq(vararg parts: FloatArray): FloatArray {
        val out = FloatArray(parts.sumOf { it.size })
        var o = 0
        for (p in parts) { p.copyInto(out, o); o += p.size }
        return out
    }

    private fun mix(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(maxOf(a.size, b.size))
        for (i in out.indices) out[i] = (if (i < a.size) a[i] else 0f) + (if (i < b.size) b[i] else 0f)
        return out
    }

    private fun synth(c: LaneCue): ShortArray {
        val f: FloatArray = when (c) {
            LaneCue.SHOOT -> voice(45, 780.0, 420.0, 0.10f, 0.15f, decay = 4.0)
            LaneCue.HIT -> voice(35, 320.0, 200.0, 0.16f, 0.5f, decay = 6.0)
            LaneCue.KILL -> mix(voice(130, 520.0, 140.0, 0.22f, 0.1f), voice(90, 160.0, 70.0, 0.2f, 0.6f))
            LaneCue.GATE_WARRIOR -> seq(voice(70, 523.0, 523.0, 0.25f, decay = 2.5), voice(70, 659.0, 659.0, 0.25f, decay = 2.5), voice(130, 784.0, 784.0, 0.28f, decay = 3.5))
            LaneCue.GATE_WEAPON -> seq(voice(60, 392.0, 392.0, 0.25f, decay = 2.0), voice(60, 523.0, 523.0, 0.25f, decay = 2.0), voice(60, 659.0, 659.0, 0.25f, decay = 2.0), voice(180, 880.0, 1000.0, 0.3f, decay = 3.5))
            LaneCue.WALL_HIT -> voice(50, 150.0, 90.0, 0.2f, 0.55f, decay = 6.0)
            LaneCue.WALL_BREAK -> mix(voice(260, 220.0, 50.0, 0.3f, 0.7f, decay = 3.5), voice(160, 110.0, 45.0, 0.3f, 0.2f, square = true))
            LaneCue.BITE -> mix(voice(150, 210.0, 70.0, 0.3f, 0.1f, square = true), voice(90, 100.0, 60.0, 0.25f, 0.6f))
            LaneCue.WAVE -> seq(voice(110, 330.0, 440.0, 0.25f, decay = 2.5), voice(190, 440.0, 660.0, 0.28f, decay = 3.5))
            LaneCue.BOSS -> mix(voice(700, 95.0, 55.0, 0.4f, 0.1f, square = true, decay = 2.5), voice(500, 190.0, 110.0, 0.2f, decay = 3.0))
            LaneCue.OVER -> voice(750, 420.0, 60.0, 0.34f, 0.08f, square = true, decay = 3.0)
            LaneCue.MISSED -> voice(130, 220.0, 130.0, 0.2f, 0.05f, decay = 4.0)
        }
        return ShortArray(f.size) { (f[it].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort() }
    }
}
