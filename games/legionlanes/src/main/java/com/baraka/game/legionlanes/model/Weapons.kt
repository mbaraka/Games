package com.baraka.game.legionlanes.model

/** How a weapon's shot is drawn. The renderer owns one drawing routine per kind. */
enum class ShotKind { PEBBLE, DAGGER, ARROW, SLASH, BOLT, AXE, FIREBALL, SPEAR, STAR }

/**
 * The weapon ladder. A right-lane gate upgrades the squad one rung. Everything the engine needs to
 * know about a weapon is data here, so a new rung is one entry (plus art keyed by [shot]/ordinal).
 *
 * @param damage    damage per hit, per shooting warrior
 * @param interval  seconds between volleys
 * @param pierce    how many monsters one shot passes through (walls always stop a shot)
 * @param splash    radius of splash damage around a hit (0 = none)
 * @param hitRadius half width of the shot in lane units
 * @param speed     lane-depths per second
 */
enum class Weapon(
    val label: String,
    val shortName: String,
    val damage: Float,
    val interval: Float,
    val pierce: Int,
    val splash: Float,
    val hitRadius: Float,
    val speed: Float,
    val shot: ShotKind
) {
    SLING("Pebble Sling", "SLING", 3f, 0.50f, 1, 0f, 0.07f, 1.5f, ShotKind.PEBBLE),
    DAGGER("Dagger", "DAGGER", 5f, 0.42f, 1, 0f, 0.08f, 1.7f, ShotKind.DAGGER),
    BOW("Short Bow", "BOW", 8f, 0.42f, 1, 0f, 0.08f, 2.0f, ShotKind.ARROW),
    SWORD("Sword", "SWORD", 12f, 0.40f, 2, 0f, 0.16f, 1.8f, ShotKind.SLASH),
    CROSSBOW("Crossbow", "XBOW", 20f, 0.46f, 2, 0f, 0.09f, 2.4f, ShotKind.BOLT),
    AXE("Battle Axe", "AXE", 30f, 0.52f, 2, 0f, 0.15f, 1.7f, ShotKind.AXE),
    FIRE_STAFF("Fire Staff", "FIRE", 34f, 0.55f, 1, 0.38f, 0.12f, 1.6f, ShotKind.FIREBALL),
    THUNDER_SPEAR("Thunder Spear", "THUNDER", 48f, 0.50f, 4, 0f, 0.10f, 2.6f, ShotKind.SPEAR),
    STAR_BLADE("Star Blade", "STAR", 70f, 0.50f, 5, 0f, 0.18f, 2.4f, ShotKind.STAR);

    val next: Weapon? get() = entries.getOrNull(ordinal + 1)
}
