package com.baraka.game.legionlanes.model

/** One scripted thing that happens at [t] seconds into a level. */
sealed interface LevelEvent { val t: Float }
class SpawnMonsterEvent(override val t: Float, val type: MonsterType, val x: Float) : LevelEvent
/** A gate in lane -1 (left) or +1 (right), optionally behind a wall that takes [wallHits] hits. */
class SpawnGateEvent(override val t: Float, val lane: Int, val kind: GateKind, val amount: Int, val wallHits: Int) : LevelEvent
class BannerEvent(override val t: Float, val text: String) : LevelEvent

/**
 * A campaign level: a fixed, solvable script. The goal is checked when the script is finished and the
 * field is clear: the squad must have at least [goalWarriors] (and [goalWeapon] or better). Extra
 * stars reward a bigger squad at the end ([star2], [star3]), which is where the routing puzzle lives.
 *
 * @param tier difficulty tier: scales monster HP like a wave number does in endless mode
 */
class Level(
    val world: Int,
    val index: Int,
    val name: String,
    val hint: String,
    val tier: Int,
    val startWarriors: Int,
    val startWeapon: Weapon,
    val goalWarriors: Int,
    val goalWeapon: Weapon?,
    val star2: Int,
    val star3: Int,
    val events: List<LevelEvent>,
    /** Monster toughness for this level (see the simulator: tuned so a casual player barely wins). */
    var hpMult: Float = 1.5f
) {
    /** Stable save key, e.g. level 2-3 -> 23. */
    val id: Int get() = world * 10 + index
    val label: String = "LEVEL $world-$index"

    fun goalText(): String {
        val w = if (goalWeapon != null) " and the ${goalWeapon.label} or better" else ""
        return "Finish with $goalWarriors or more warriors$w."
    }

    fun starText(): String = "1 star: finish    2 stars: $star2+ warriors    3 stars: $star3+ warriors"
}

class World(val id: Int, val name: String, val blurb: String, val levels: List<Level>)

/** Small authoring kit so a level reads like its design. */
private class LevelBuilder {
    val events = ArrayList<LevelEvent>()

    fun mon(t: Float, type: MonsterType, x: Float = 0f) { events.add(SpawnMonsterEvent(t, type, x)) }

    /** [n] monsters, one every [gap] seconds, zig-zagging across the middle lane. */
    fun swarm(t: Float, type: MonsterType, n: Int, gap: Float) {
        for (i in 0 until n) events.add(SpawnMonsterEvent(t + i * gap, type, (((i * 3) % 5) - 2) * 0.15f))
    }

    fun gate(t: Float, lane: Int, kind: GateKind, amount: Int, wall: Int = 0) { events.add(SpawnGateEvent(t, lane, kind, amount, wall)) }
    fun plus(t: Float, n: Int, wall: Int = 0) = gate(t, -1, GateKind.RECRUIT, n, wall)
    fun times(t: Float, n: Int, wall: Int = 0) = gate(t, -1, GateKind.MULTIPLY, n, wall)
    fun trap(t: Float, n: Int, wall: Int = 0) = gate(t, -1, GateKind.PENALTY, n, wall)
    fun weapon(t: Float, wall: Int = 0) = gate(t, 1, GateKind.WEAPON, 1, wall)
    fun banner(t: Float, text: String) { events.add(BannerEvent(t, text)) }
}

/**
 * Monster toughness per level, found with the balance simulator (tools/balance-sim, `calibrate`): roughly the
 * highest value at which a scripted bot still wins, eased down on the early tutorial levels. Re-run the tool
 * after changing a level's script and paste the new numbers here. [LaneGame.LEVEL_DIFFICULTY] scales all of them.
 */
private val CALIBRATED_HP = mapOf(
    11 to 2.4f, 12 to 2.7f, 13 to 2.0f, 14 to 2.1f, 15 to 5.4f, 16 to 7.3f,
    21 to 2.5f, 22 to 6.0f, 23 to 3.0f, 24 to 6.1f, 25 to 4.9f, 26 to 2.0f
)

private fun level(
    world: Int, index: Int, name: String, hint: String, tier: Int,
    warriors: Int, weapon: Weapon, goal: Int, star2: Int, star3: Int,
    goalWeapon: Weapon? = null, build: LevelBuilder.() -> Unit
): Level {
    val b = LevelBuilder()
    b.build()
    b.events.sortBy { it.t }
    return Level(world, index, name, hint, tier, warriors, weapon, goal, goalWeapon, star2, star3, b.events, CALIBRATED_HP[world * 10 + index] ?: 1.5f)
}

object Campaign {
    private val world1 = World(1, "Training Fields", "Learn the lanes: recruit, arm, and break walls.", listOf(
        level(1, 1, "First Steps", "Drag left and right to move your squad. Monsters walk down the middle. Stand in the left lane when a blue gate reaches you to recruit.", 1, 3, Weapon.SLING, 3, 4, 5) {
            plus(0.5f, 1)
            swarm(1f, MonsterType.SLIME, 5, 1.8f)
            plus(7f, 1)
        },
        level(1, 2, "Break Through", "Walls block gates. Stand in the wall's lane and shoot: every shot is one hit. The number on the wall is the hits left.", 1, 3, Weapon.SLING, 4, 5, 6) {
            plus(0.5f, 1, wall = 6)
            swarm(3f, MonsterType.SLIME, 6, 2f)
            plus(8f, 2, wall = 10)
        },
        level(1, 3, "Sharper Steel", "Gold gates in the right lane upgrade your weapon. Finish with a Dagger or better.", 1, 3, Weapon.SLING, 3, 4, 5, goalWeapon = Weapon.DAGGER) {
            weapon(0.5f)
            plus(5f, 1)
            swarm(2f, MonsterType.SLIME, 5, 2f)
            weapon(9f, wall = 8)
            swarm(13f, MonsterType.GOBLIN, 3, 2.5f)
            plus(14f, 1)
        },
        level(1, 4, "Two Fronts", "Two walls, two side lanes. Your shots only hit your own lane: the goblins arrive while the second wall is still standing.", 2, 3, Weapon.DAGGER, 4, 5, 6) {
            weapon(0.5f, wall = 10)
            plus(6f, 2, wall = 12)
            swarm(3f, MonsterType.GOBLIN, 4, 2.2f)
            swarm(10f, MonsterType.BAT, 4, 1.6f)
            swarm(14f, MonsterType.GOBLIN, 3, 2f)
            plus(18f, 1)
        },
        level(1, 5, "The Horde", "A big wave. Fight in the middle, then slip out to the side lanes between bites.", 2, 4, Weapon.DAGGER, 5, 6, 7) {
            plus(0.5f, 1, wall = 8)
            weapon(9f, wall = 10)
            swarm(4f, MonsterType.SLIME, 10, 1.4f)
            plus(16f, 2, wall = 14)
            swarm(20f, MonsterType.GOBLIN, 5, 2f)
            swarm(26f, MonsterType.BAT, 5, 1.8f)
        },
        level(1, 6, "Ogre Chief", "Boss level. Arm up first: the Ogre Chief bites 3 warriors at a time, so shoot him down before he reaches you.", 3, 4, Weapon.BOW, 5, 6, 7) {
            weapon(0.5f)
            plus(2f, 2, wall = 10)
            swarm(3f, MonsterType.SLIME, 6, 1.6f)
            plus(10f, 1)
            swarm(12f, MonsterType.GOBLIN, 4, 2f)
            weapon(14f, wall = 12)
            banner(22f, "OGRE CHIEF")
            mon(24f, MonsterType.OGRE_CHIEF)
            swarm(26f, MonsterType.SLIME, 4, 2f)
        }
    ))

    private val world2 = World(2, "Crossroads of Numbers", "Math gates: multiply your squad, and dodge the traps.", listOf(
        level(2, 1, "Times Two", "Purple gates multiply your squad. Take the +1 first, then the x2, to turn 4 into 10.", 3, 4, Weapon.DAGGER, 7, 8, 10) {
            plus(0.5f, 1)
            times(3f, 2, wall = 12)
            swarm(2f, MonsterType.SLIME, 6, 2f)
            swarm(9f, MonsterType.GOBLIN, 3, 2.4f)
        },
        level(2, 2, "Bad Math", "Red gates are traps: they take warriors away. Leave the lane before the trap reaches you, then come back for the x2.", 3, 4, Weapon.DAGGER, 8, 9, 10) {
            trap(0.5f, 3)
            times(4f, 2)
            swarm(1.5f, MonsterType.SLIME, 8, 1.4f)
            plus(8f, 2)
        },
        level(2, 3, "Pick and Skip", "Five gates in a row, some good, some traps. Work out which to take: the best path reaches 16 before the monsters bite.", 4, 4, Weapon.BOW, 10, 12, 14) {
            plus(0.5f, 3)
            trap(4f, 2)
            times(8f, 2)
            trap(12f, 1)
            plus(16f, 2)
            weapon(6f, wall = 10)
            swarm(2f, MonsterType.GOBLIN, 5, 2.4f)
            swarm(10f, MonsterType.SKELETON, 4, 2.5f)
            swarm(14f, MonsterType.BAT, 4, 1.6f)
        },
        level(2, 4, "Wall Math", "A x3 gate sits behind a huge wall while monsters pour in. Is a better weapon worth the detour first?", 4, 4, Weapon.SWORD, 10, 12, 14) {
            weapon(0.5f, wall = 8)
            times(6f, 3, wall = 18)
            swarm(6f, MonsterType.GOBLIN, 5, 2.4f)
            plus(14f, 3, wall = 12)
            swarm(15f, MonsterType.SKELETON, 4, 2.4f)
            mon(24f, MonsterType.BRUTE)
        },
        level(2, 5, "Crossfire", "Two chains of gates and two weapon gates. Do the sums: the trap in the middle of the chain is not worth taking.", 4, 4, Weapon.SWORD, 10, 16, 20, goalWeapon = Weapon.CROSSBOW) {
            plus(0.5f, 2, wall = 10)
            weapon(7f, wall = 10)
            times(12f, 2, wall = 14)
            trap(17f, 4)
            times(20f, 2, wall = 16)
            swarm(8f, MonsterType.SKELETON, 5, 2.4f)
            swarm(18f, MonsterType.GOBLIN, 6, 1.8f)
            swarm(26f, MonsterType.BAT, 6, 1.4f)
            mon(30f, MonsterType.BRUTE)
            mon(34f, MonsterType.BRUTE)
        },
        level(2, 6, "Demon Sums", "Boss level. The Demon Lord needs a huge squad and a strong weapon: chain the gates and skip the trap.", 5, 5, Weapon.BOW, 6, 12, 20) {
            weapon(0.5f)
            plus(1f, 2, wall = 12)
            times(5f, 2, wall = 18)
            weapon(6f, wall = 12)
            trap(9f, 5)
            times(12f, 2, wall = 20)
            weapon(13f, wall = 16)
            swarm(2f, MonsterType.GOBLIN, 6, 2f)
            swarm(8f, MonsterType.SKELETON, 6, 2f)
            swarm(14f, MonsterType.BRUTE, 2, 5f)
            banner(24f, "DEMON LORD")
            mon(26f, MonsterType.DEMON_LORD)
            swarm(28f, MonsterType.SLIME, 6, 1.5f)
        }
    ))

    val worlds: List<World> = listOf(world1, world2)
    val all: List<Level> = worlds.flatMap { it.levels }

    fun next(level: Level): Level? {
        val i = all.indexOfFirst { it.id == level.id }
        return if (i >= 0) all.getOrNull(i + 1) else null
    }

    fun previous(level: Level): Level? {
        val i = all.indexOfFirst { it.id == level.id }
        return if (i > 0) all[i - 1] else null
    }
}
