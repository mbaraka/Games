package com.baraka.game.basedefender.model

import androidx.compose.ui.graphics.Color

/**
 * Base Defender content is DATA. The engine and renderer read these flags and never switch on a specific
 * entry, so a new weapon, enemy, power-up, upgrade or turret role is one enum entry (plus art for a new
 * [EnemyShape]). See `EnemyArts.kt` for drawing and `Waves.kt` for when things appear.
 */
object Tuning {
    /** Logical world width. The world is always 400 wide; the screen scales it, so nothing depends on pixels. */
    const val WORLD_W = 400f
    const val GROUND_H = 64f
    const val START_MONEY = 100
    const val START_LIVES = 3
    const val MAX_LIVES = 5
    const val TOTAL_WAVES = 20
    const val MAX_BASES = 5
    const val TICKS_PER_SECOND = 60f

    // Hard caps so a late wave can never grow a collection without bound.
    const val MAX_ENEMIES = 80
    const val MAX_BULLETS = 220
    const val MAX_PICKUPS = 6
    const val MAX_PARTICLES = 320
    const val MAX_TEXTS = 40

    const val BASE_DAMAGE = 25f
    const val DAMAGE_PER_LEVEL = 10f
    const val BASE_BULLET_SPEED = 8f
    const val SPEED_PER_LEVEL = 2f
    const val BASE_FIRE_INTERVAL = 28f
    const val FIRE_RATE_FACTOR = 0.85f
    const val MIN_FIRE_INTERVAL = 5f

    // Overheating: every shot adds heat, resting turrets cool, and a turret at 100 jams until the player vents it.
    const val MAX_HEAT = 100f
    const val BASE_COOLING = 0.3f
    const val COOLING_PER_LEVEL = 0.08f
    const val JAM_TICKS = 240
    const val JAM_RESTART_HEAT = 60f
    const val VENT_MIN_HEAT = 55f
    const val VENT_RESULT_HEAT = 15f
    const val OVERDRIVE_TICKS = 180
    const val OVERDRIVE_DAMAGE = 1.3f
    const val EMP_TICKS = 180
    /** Turrets the engine aims for you hit softer than turrets you aim yourself, so leaving the phone alone is a losing plan. */
    const val AUTO_DAMAGE_MULT = 0.75f

    /** Damage multipliers when a weapon hits an enemy it is strong or weak against (see EnemyType.weakTo / resists). */
    const val WEAK_MULT = 1.6f
    const val RESIST_MULT = 0.5f
}

enum class GameStatus { PLAYING, GAME_OVER, VICTORY }

/** What a shot does. [burnTicks]/[freezeTicks] are status durations; [splash] is an explosion radius (0 = none). */
enum class WeaponType(
    val label: String,
    val color: Color,
    val damageMult: Float,
    val speedMult: Float,
    val burnTicks: Int = 0,
    val freezeTicks: Int = 0,
    val splash: Float = 0f
) {
    BASIC("Basic", Color(0xFFFFD54F), 1f, 1f),
    FIRE("Fire", Color(0xFFFF7043), 0.9f, 1.2f, burnTicks = 120),
    ICE("Ice", Color(0xFF4DD0E1), 0.7f, 1.5f, freezeTicks = 90),
    EXPLOSIVE("Blast", Color(0xFFFFA726), 1.2f, 0.75f, splash = 46f)
}

/**
 * Each extra base gets the next role, so more turrets means different turrets, not copies.
 * [fireMult] scales the reload time, [damageMult] each pellet, [pierce] extra enemies a shot passes through.
 */
enum class TurretRole(
    val label: String,
    val color: Color,
    val fireMult: Float,
    val damageMult: Float,
    val pellets: Int = 1,
    val spread: Float = 0f,
    val jitter: Float = 0f,
    val pierce: Int = 0,
    val barrel: Float = 26f,
    val barrelWidth: Float = 7f,
    /** Heat added per shot; tuned so every role overheats after roughly the same time of steady fire. */
    val heat: Float = 14f,
    /** What its shots look like and how they fly, so each turret is recognisable at a glance. */
    val bulletSize: Float = 4.5f,
    val bulletSpeed: Float = 1f,
    /** Length of the glowing tail, in frames of travel. */
    val trail: Float = 3f,
    /** Shot lifetime in ticks (0 = flies until it leaves the screen). Short = a close-range weapon. */
    val range: Int = 0
) {
    /** One heavy, slow, fat shell. */
    CANNON("Cannon", Color(0xFFFFC107), 1f, 1f, heat = 14f, bulletSize = 6f, bulletSpeed = 0.9f, trail = 2f),
    /** A fast stream of tiny tracers with a little wobble. */
    GATLING("Gatling", Color(0xFF66BB6A), 0.4f, 0.45f, jitter = 0.07f, barrel = 24f, barrelWidth = 6f, heat = 5f, bulletSize = 2.4f, bulletSpeed = 1.3f, trail = 4.5f),
    /** A wide five-pellet shotgun fan that only reaches part of the way up the screen. */
    SCATTER("Scatter", Color(0xFFFF8A65), 1.4f, 0.4f, pellets = 5, spread = 0.17f, barrel = 20f, barrelWidth = 10f, heat = 18f, bulletSize = 2.8f, bulletSpeed = 0.85f, trail = 1.5f, range = 38),
    /** One needle-thin, very fast round with a long tail that pierces. */
    SNIPER("Sniper", Color(0xFF64B5F6), 2.2f, 2.4f, pierce = 2, barrel = 34f, barrelWidth = 5f, heat = 30f, bulletSize = 2.2f, bulletSpeed = 2.2f, trail = 10f);

    companion object {
        /** The role of the n-th base bought (0 = the starting base). */
        fun forSlot(slot: Int): TurretRole = entries[slot % entries.size]
    }
}

/** Art families. A new family needs one entry in `EnemyArts.artFor` (the `when` there is exhaustive on purpose). */
enum class EnemyShape { BLOB, DART, TANK, HULL, ORB }

/**
 * @property minWave first wave it can spawn in; @property weight relative spawn chance (0 = scripted: boss, summons, splits).
 * @property sway sideways wobble; @property leakDamage lives lost if it reaches the ground.
 * Behaviour flags (all optional, all read by the engine, never switched on by name):
 * @property support auto-aim ignores it, so the player must drag onto it; @property emp ticks between EMP pulses that
 * disable the nearest turret; @property healPct/@property healRadius heal nearby enemies each second;
 * @property splitInto/@property splitCount what it breaks into; @property summon/@property summonEvery what it calls in.
 * @property weakTo/@property resists the weapon matchup, shown on the enemy and in the pause menu.
 * Order matters: a type must be declared after any type it refers to.
 */
enum class EnemyType(
    val label: String,
    val shape: EnemyShape,
    val color: Color,
    val minWave: Int,
    val weight: Int,
    val hpMult: Float,
    val speedMult: Float,
    val rewardMult: Float,
    val size: Float,
    val sway: Float = 0.2f,
    val leakDamage: Int = 1,
    val support: Boolean = false,
    val emp: Int = 0,
    val healPct: Float = 0f,
    val healRadius: Float = 0f,
    val splitInto: EnemyType? = null,
    val splitCount: Int = 0,
    val summon: EnemyType? = null,
    val summonEvery: Int = 0,
    /** Takes [Tuning.WEAK_MULT] from this weapon and [Tuning.RESIST_MULT] (and no status effect) from [resists]. */
    val weakTo: WeaponType? = null,
    val resists: WeaponType? = null
) {
    BASIC("Grunt", EnemyShape.BLOB, Color(0xFFEF5350), 1, 10, 1f, 1f, 1f, 28f),
    FAST("Raider", EnemyShape.DART, Color(0xFF26C6DA), 3, 4, 0.7f, 1.8f, 1.2f, 22f, sway = 0.7f, weakTo = WeaponType.ICE, resists = WeaponType.EXPLOSIVE),
    ARMORED("Tank", EnemyShape.TANK, Color(0xFFAB47BC), 5, 3, 2.5f, 0.6f, 1.8f, 34f, sway = 0.05f, weakTo = WeaponType.FIRE, resists = WeaponType.BASIC),
    SWARMLING("Swarmling", EnemyShape.BLOB, Color(0xFFFF8A65), 99, 0, 0.25f, 1.6f, 0.3f, 16f, sway = 0.5f, weakTo = WeaponType.EXPLOSIVE, resists = WeaponType.ICE),
    JAMMER("Jammer", EnemyShape.ORB, Color(0xFFD4E157), 6, 2, 0.9f, 0.7f, 2.2f, 26f, sway = 0.4f, support = true, emp = 240, weakTo = WeaponType.BASIC, resists = WeaponType.FIRE),
    HEALER("Medic", EnemyShape.ORB, Color(0xFF69F0AE), 8, 2, 1.1f, 0.55f, 2.2f, 26f, sway = 0.3f, support = true, healPct = 0.05f, healRadius = 80f, weakTo = WeaponType.FIRE, resists = WeaponType.ICE),
    SPLITTER("Splitter", EnemyShape.BLOB, Color(0xFFFFB74D), 10, 3, 2f, 0.8f, 1.5f, 36f, splitInto = SWARMLING, splitCount = 3, weakTo = WeaponType.ICE, resists = WeaponType.BASIC),
    BOSS("Overlord", EnemyShape.HULL, Color(0xFFFF7043), 99, 0, 14f, 0.35f, 12f, 56f, sway = 0.05f, leakDamage = 3, summon = SWARMLING, summonEvery = 300, weakTo = WeaponType.EXPLOSIVE, resists = WeaponType.ICE);

    /** Damage multiplier of [w] against this enemy. */
    fun multiplier(w: WeaponType): Float = when {
        w == weakTo -> Tuning.WEAK_MULT
        w == resists -> Tuning.RESIST_MULT
        else -> 1f
    }
}

enum class PowerUpType(val label: String, val letter: String, val color: Color, val duration: Int) {
    RAPID_FIRE("Rapid", "R", Color(0xFF42A5F5), 600),
    SHIELD("Shield", "S", Color(0xFF66BB6A), 480),
    TIME_SLOW("Slow", "T", Color(0xFFBA68C8), 720),
    /** Duration 0 = instant: grants one big piercing shot per turret. */
    MEGA_SHOT("Mega", "M", Color(0xFFEF5350), 0)
}

/** Shop items. Cost of the next level = baseCost * growth^level. The engine applies the effect in `buy`. */
enum class UpgradeType(
    val title: String,
    val description: String,
    val baseCost: Int,
    val growth: Float,
    val maxLevel: Int
) {
    DAMAGE("Damage", "+10 damage on every shot", 100, 1.35f, 15),
    FIRE_RATE("Fire rate", "Every turret reloads 15% faster", 150, 1.4f, 12),
    BULLET_SPEED("Bullet speed", "Shots fly faster and miss less", 120, 1.3f, 10),
    EXTRA_BASE("New turret", "Adds a turret with a new role", 120, 1.7f, Tuning.MAX_BASES - 1),
    COOLANT("Coolant", "Turrets cool 25% faster and overheat later", 90, 1.3f, 8),
    REPAIR("Repair", "Restore one life", 80, 1.2f, 20)
}
