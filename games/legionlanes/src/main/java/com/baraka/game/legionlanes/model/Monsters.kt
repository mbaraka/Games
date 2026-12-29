package com.baraka.game.legionlanes.model

/** Which drawing routine paints a monster. Bosses may reuse a regular monster's art at a larger size. */
enum class MonsterArt { SLIME, BAT, GOBLIN, SKELETON, BRUTE, DEMON }

/**
 * Every monster is data. `hp` is the base value at wave 1; the game scales it per wave.
 *
 * @param speed    lane-depths per second towards the squad
 * @param radius   half width for shot collisions (lane units)
 * @param bite     warriors killed per bite once it reaches the squad
 * @param size     drawing size in lane units (art is drawn ~1 unit tall then scaled by this)
 * @param sway     sideways wobble amplitude in lane units (bats)
 * @param minWave  first wave this type can appear in the normal spawn table
 * @param weight   relative spawn chance (0 = never in the normal table, e.g. bosses)
 */
enum class MonsterType(
    val label: String,
    val art: MonsterArt,
    val hp: Float,
    val speed: Float,
    val radius: Float,
    val bite: Int,
    val score: Int,
    val size: Float,
    val boss: Boolean = false,
    val flying: Boolean = false,
    val sway: Float = 0f,
    val minWave: Int = 1,
    val weight: Float = 0f
) {
    SLIME("Slime", MonsterArt.SLIME, 8f, 0.14f, 0.17f, 1, 10, 0.42f, minWave = 1, weight = 10f),
    BAT("Cave bat", MonsterArt.BAT, 5f, 0.24f, 0.15f, 1, 12, 0.50f, flying = true, sway = 0.10f, minWave = 2, weight = 5f),
    GOBLIN("Goblin", MonsterArt.GOBLIN, 18f, 0.16f, 0.17f, 1, 20, 0.52f, minWave = 3, weight = 6f),
    SKELETON("Skeleton", MonsterArt.SKELETON, 30f, 0.15f, 0.17f, 1, 30, 0.58f, minWave = 5, weight = 5f),
    BRUTE("Brute", MonsterArt.BRUTE, 90f, 0.10f, 0.26f, 2, 60, 0.80f, minWave = 7, weight = 2.5f),
    OGRE_CHIEF("Ogre chief", MonsterArt.BRUTE, 420f, 0.085f, 0.34f, 3, 400, 1.05f, boss = true),
    DEMON_LORD("Demon lord", MonsterArt.DEMON, 900f, 0.08f, 0.40f, 4, 900, 1.15f, boss = true);
}
