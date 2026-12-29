package com.baraka.game.legionlanes.model

/**
 * Playable heroes. The whole squad wears the chosen hero's look. Each hero is data: a look (drawn by
 * the renderer from [look]) and a small perk applied by the simulation. Adding a hero is one entry here
 * plus its colours/head in the renderer's hero table.
 *
 * @param fireRate        multiplier on volleys per second (1.1 = 10% faster)
 * @param damage          multiplier on all damage
 * @param startWarriors   warriors at the start of a run
 * @param blockChance     chance that a monster bite is blocked entirely
 */
enum class Hero(
    val label: String,
    val perk: String,
    val look: HeroLook,
    val fireRate: Float = 1f,
    val damage: Float = 1f,
    val startWarriors: Int = 3,
    val blockChance: Float = 0f
) {
    LEGIONNAIRE("Legionnaire", "Balanced. No weaknesses.", HeroLook.HELM),
    RANGER("Ranger", "+12% fire rate.", HeroLook.HOOD, fireRate = 1.12f),
    PYROMANCER("Pyromancer", "+15% damage.", HeroLook.HAT, damage = 1.15f),
    BERSERKER("Berserker", "Starts with 5 warriors.", HeroLook.HORNED, startWarriors = 5),
    PHARAOH("Pharaoh", "25% of bites are blocked.", HeroLook.NEMES, blockChance = 0.25f)
}

/** Which head/outfit family the renderer draws. */
enum class HeroLook { HELM, HOOD, HAT, HORNED, NEMES }

/** The numbers behind a hero's perk, as readable lines for the hero-select and pause screens. */
fun Hero.statLines(): List<String> = listOf(
    "Starts with $startWarriors warriors",
    "Fire rate ${(fireRate * 100).toInt()}%",
    "Damage ${(damage * 100).toInt()}%",
    "Blocks ${(blockChance * 100).toInt()}% of bites"
)
