package com.baraka.game.legionlanes.data

import android.content.Context
import android.content.SharedPreferences
import com.baraka.game.legionlanes.model.Campaign
import com.baraka.game.legionlanes.model.Hero
import com.baraka.game.legionlanes.model.Level

/** Player-facing options. Immutable; changed copies are saved through [LaneRepository]. */
data class LaneSettings(
    val sfxVolume: Float = 0.8f,
    val screenShake: Boolean = true,
    val damageNumbers: Boolean = true,
    val showFps: Boolean = false,
    val hero: Hero = Hero.LEGIONNAIRE
)

/** SharedPreferences-backed settings and records (same pattern as the other games' repositories). */
class LaneRepository private constructor(private val prefs: SharedPreferences) {

    fun load(): LaneSettings {
        val hero = runCatching { Hero.valueOf(prefs.getString(K_HERO, "") ?: "") }.getOrDefault(Hero.LEGIONNAIRE)
        return LaneSettings(
            sfxVolume = prefs.getFloat(K_SFX, 0.8f),
            screenShake = prefs.getBoolean(K_SHAKE, true),
            damageNumbers = prefs.getBoolean(K_NUMS, true),
            showFps = prefs.getBoolean(K_FPS, false),
            hero = hero
        )
    }

    fun save(s: LaneSettings) {
        prefs.edit()
            .putFloat(K_SFX, s.sfxVolume).putBoolean(K_SHAKE, s.screenShake)
            .putBoolean(K_NUMS, s.damageNumbers).putBoolean(K_FPS, s.showFps).putString(K_HERO, s.hero.name)
            .apply()
    }

    fun bestScore(): Int = prefs.getInt(K_BEST_SCORE, 0)
    fun bestWave(): Int = prefs.getInt(K_BEST_WAVE, 0)

    /** Stores the run if it beats a record; returns true when the score is a new best. */
    fun recordRun(score: Int, wave: Int): Boolean {
        val newBest = score > bestScore()
        prefs.edit()
            .putInt(K_BEST_SCORE, maxOf(score, bestScore()))
            .putInt(K_BEST_WAVE, maxOf(wave, bestWave()))
            .putInt(K_RUNS, prefs.getInt(K_RUNS, 0) + 1)
            .apply()
        return newBest
    }

    fun resetRecords() {
        val e = prefs.edit().remove(K_BEST_SCORE).remove(K_BEST_WAVE).remove(K_RUNS).remove(K_ALL_UNLOCKED)
        for (lv in Campaign.all) e.remove("stars_${lv.id}")
        e.apply()
    }

    // ---- campaign

    fun levelStars(level: Level): Int = prefs.getInt("stars_${level.id}", 0)

    /** Keeps the best star count; returns true when this run improved it. */
    fun recordLevel(level: Level, stars: Int): Boolean {
        val old = levelStars(level)
        if (stars > old) { prefs.edit().putInt("stars_${level.id}", stars).apply(); return true }
        return false
    }

    fun totalStars(): Int { var n = 0; for (lv in Campaign.all) n += levelStars(lv); return n }

    /** Debug: open every level regardless of progress. */
    var allLevelsUnlocked: Boolean
        get() = prefs.getBoolean(K_ALL_UNLOCKED, false)
        set(v) { prefs.edit().putBoolean(K_ALL_UNLOCKED, v).apply() }

    /** A level opens once the one before it has been cleared (>= 1 star). */
    fun isUnlocked(level: Level): Boolean {
        if (allLevelsUnlocked) return true
        val prev = Campaign.previous(level) ?: return true
        return levelStars(prev) > 0
    }

    fun clearAllLevels() { val e = prefs.edit(); for (lv in Campaign.all) e.putInt("stars_${lv.id}", 3); e.apply() }
    fun resetLevels() { val e = prefs.edit(); for (lv in Campaign.all) e.remove("stars_${lv.id}"); e.apply() }

    companion object {
        private const val K_SFX = "sfx"; private const val K_SHAKE = "shake"
        private const val K_NUMS = "nums"; private const val K_FPS = "fps"; private const val K_HERO = "hero"
        private const val K_BEST_SCORE = "best_score"; private const val K_BEST_WAVE = "best_wave"; private const val K_RUNS = "runs"
        private const val K_ALL_UNLOCKED = "all_unlocked"

        @Volatile private var instance: LaneRepository? = null

        fun get(context: Context): LaneRepository = instance ?: synchronized(this) {
            instance ?: LaneRepository(context.applicationContext.getSharedPreferences("legion_lanes", Context.MODE_PRIVATE)).also { instance = it }
        }
    }
}
