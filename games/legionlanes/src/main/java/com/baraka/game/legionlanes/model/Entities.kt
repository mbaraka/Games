package com.baraka.game.legionlanes.model

/*
 * Pooled, mutable entities. The simulation pre-allocates fixed arrays of these and recycles them via
 * `active`, so the frame loop never allocates. Coordinates are WORLD units:
 *   x: lane units, -1 / 0 / +1 are the lane centres (left recruit lane, battle lane, right armoury lane)
 *   y: depth, 0 = the squad's line (near), 1 = the horizon (far spawn point)
 */

class Monster {
    var active = false
    var uid = 0
    var type = MonsterType.SLIME
    var x = 0f
    var baseX = 0f
    var y = 1f
    var hp = 0f
    var maxHp = 1f
    /** Hit flash, 1 -> 0. */
    var flash = 0f
    var phase = 0f
    /** Seconds until the next bite once at the squad line. */
    var biteTimer = 0f
    /** Lunge animation, 1 -> 0, set when it bites. */
    var lunge = 0f
    /** > 0 while playing the death animation (not targetable). */
    var dying = 0f
    var atLine = false
}

class Shot {
    var active = false
    var x = 0f
    var y = 0f
    var vy = 0f
    var damage = 0f
    var pierceLeft = 0
    var weapon = Weapon.SLING
    var spin = 0f
    var age = 0f
    val hitIds = IntArray(6)
    var hitCount = 0
}

/** A breakable wall in a side lane. It takes one "hit" per shot, regardless of damage. */
class Wall {
    var active = false
    var uid = 0
    var group = 0
    var lane = 1
    var y = 1f
    var hits = 0
    var maxHits = 1
    var flash = 0f
    /** Counts up while it crumbles after being broken or after reaching the line. */
    var crumble = 0f
}

/** RECRUIT +n warriors, WEAPON next tier, MULTIPLY squad x n, PENALTY -n warriors (a trap). */
enum class GateKind { RECRUIT, WEAPON, MULTIPLY, PENALTY }

/** state: 0 = live, 1 = collected, 2 = missed, 3 = sealed (its wall reached the squad line). */
class Gate {
    var active = false
    var group = 0
    var lane = -1
    var y = 1f
    var kind = GateKind.RECRUIT
    var amount = 1
    var state = 0
    var anim = 0f
    /** Seconds since [state] left 0 (drives the collect / fade animations). */
    var stateTime = 0f
}
