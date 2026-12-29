package com.baraka.game.legionlanes.systems

import com.baraka.game.legionlanes.model.Campaign
import com.baraka.game.legionlanes.model.GateKind
import com.baraka.game.legionlanes.model.Hero
import com.baraka.game.legionlanes.model.Level

/**
 * Headless balance calculator: plays every campaign level with a scripted bot on the real [LaneGame]
 * (same rules, no drawing) and reports numbers, so levels are tuned from data instead of one at a time.
 *
 * Two bots bracket a human: PRO reacts every 0.2 s and picks the best lane; CASUAL decides every 0.9 s and
 * is slow to leave a lane, which is closer to a first try. A level is healthy when PRO wins comfortably but
 * not trivially (monsters get close) and CASUAL wins sometimes.
 */
internal object LevelSim {

    class Result(
        val level: Level,
        val proWin: Float, val casualWin: Float,
        val proStars: Float, val casualStars: Float,
        /** Average warriors left at the end vs the goal. */
        val proLeft: Float, val casualLeft: Float,
        /** Closest a monster ever got to the line (0.03 = reached it, 1 = never came near). */
        val proClosest: Float, val casualClosest: Float,
        val casualBites: Float,
        /** Total monster HP in the script, and the squad's damage per second at the start. */
        val totalHp: Float, val startDps: Float
    ) {
        /** Rough verdict from the numbers. */
        fun verdict(): String {
            val best = maxOf(proWin, casualWin)
            val closest = minOf(proClosest, casualClosest)
            return when {
                best < 0.9f -> "TOO HARD (no bot wins)"
                closest > 0.5f -> "TOO EASY (monsters never get close)"
                proWin >= 0.9f && casualWin >= 0.9f && closest > 0.2f -> "EASY (both bots win, monsters stay far)"
                proWin < 0.9f || casualWin < 0.9f -> "OK (only one style of play wins)"
                else -> "OK (monsters reach the line, both bots still win)"
            }
        }
    }

    fun runAll(seeds: Int = 5): List<Result> = Campaign.all.map { analyse(it, seeds) }

    fun analyse(level: Level, seeds: Int): Result {
        var pw = 0f; var cw = 0f; var ps = 0f; var cs = 0f; var pl = 0f; var cl = 0f; var pc = 0f; var cc = 0f; var cb = 0f
        for (sd in 0 until seeds) {
            val p = play(level, 0.2f, sd.toLong()); val c = play(level, 0.9f, 100L + sd)
            if (p.won) pw++; if (c.won) cw++
            ps += p.stars; cs += c.stars; pl += p.left; cl += c.left; pc += p.closest; cc += c.closest; cb += c.bites
        }
        val n = seeds.toFloat()
        var hp = 0f
        for (e in level.events) if (e is com.baraka.game.legionlanes.model.SpawnMonsterEvent) {
            val tier = level.tier
            hp += e.type.hp * (1f + 0.22f * (tier - 1) + 0.012f * (tier - 1) * (tier - 1)) * level.hpMult
        }
        val g = LaneGame(hero = Hero.LEGIONNAIRE, level = level)
        val dps = g.shooters() * level.startWeapon.damage * g.damageMultiplier() / level.startWeapon.interval
        return Result(level, pw / n, cw / n, ps / n, cs / n, pl / n, cl / n, pc / n, cc / n, cb / n, hp, dps)
    }

    /** Harness only: plays one level with the log switched on. */
    fun playDebug(level: Level, thinkEvery: Float) { play(level, thinkEvery, 0L) }

    private class Run(val won: Boolean, val stars: Int, val left: Int, val closest: Float, val bites: Int)

    private fun play(level: Level, thinkEvery: Float, seed: Long): Run {
        val g = LaneGame(hero = Hero.LEGIONNAIRE, seed = seed, level = level)
        val dt = 1f / 30f
        var think = 0f
        var steps = 0
        while (g.phase != LaneGame.Phase.OVER && steps < 30 * 240) {
            think -= dt
            if (think <= 0f) { think = thinkEvery; g.targetX = chooseLane(g, thinkEvery > 0.5f).toFloat() }
            g.update(dt)
            g.events = 0
            steps++
        }
        return Run(g.levelResult == 1, g.stars, g.warriors, g.closestMonsterY, g.bites)
    }

    /** Where the bot wants to stand. [casual] ignores walls while any monster is on screen. */
    private fun chooseLane(g: LaneGame, casual: Boolean): Int {
        // Nearest gate per lane (ignoring ones still behind a live wall): is it worth taking, or a trap?
        val nearY = floatArrayOf(9f, 9f, 9f)
        val nearTrap = booleanArrayOf(false, false, false)
        val nearKind = arrayOfNulls<GateKind>(3)
        for (i in g.gates.indices) {
            val gt = g.gates[i]
            if (!gt.active || gt.state != 0 || wallInFront(g, gt.group)) continue
            val k = gt.lane + 1
            if (gt.y < nearY[k]) { nearY[k] = gt.y; nearTrap[k] = gt.kind == GateKind.PENALTY; nearKind[k] = gt.kind }
        }
        var gateLane = 99; var gateY = 9f
        for (k in 0..2) {
            if (nearTrap[k] || nearY[k] >= 0.30f) continue
            // simultaneous gates: the better one first (multiply > recruit > weapon)
            val rank = when (nearKind[k]) { GateKind.MULTIPLY -> 0; GateKind.RECRUIT -> 1; else -> 2 }
            val score = nearY[k] + rank * 0.03f
            if (score < gateY) { gateY = score; gateLane = k - 1 }
        }
        if (gateLane != 99) return gateLane
        // Lanes with a trap about to land are off limits.
        fun banned(lane: Int) = nearTrap[lane + 1] && nearY[lane + 1] < 0.40f
        var threat = false; var anyMonster = false
        for (i in g.monsters.indices) {
            val m = g.monsters[i]
            if (!m.active || m.dying > 0f) continue
            anyMonster = true
            if (m.y < 0.55f) threat = true
        }
        if (threat) return 0
        if (!(casual && anyMonster)) {
            var wl = 99; var wy = 9f
            for (i in g.walls.indices) {
                val w = g.walls[i]
                if (w.active && w.crumble <= 0f && w.y < wy && w.y > 0.12f && !banned(w.lane)) { wy = w.y; wl = w.lane }
            }
            if (wl != 99) return wl
        }
        return 0
    }

    private fun wallInFront(g: LaneGame, group: Int): Boolean {
        for (i in g.walls.indices) { val w = g.walls[i]; if (w.active && w.group == group && w.crumble <= 0f) return true }
        return false
    }

    /** One line per level for the log / debug panel. */
    fun format(r: Result): String =
        "${r.level.label.removePrefix("LEVEL ")} ${r.level.name.take(14).padEnd(14)} " +
            "pro ${pct(r.proWin)} ${one(r.proStars)}* left ${one(r.proLeft)} near ${two(r.proClosest)} | " +
            "casual ${pct(r.casualWin)} ${one(r.casualStars)}* left ${one(r.casualLeft)} near ${two(r.casualClosest)} bites ${one(r.casualBites)} | " +
            "need ${r.level.goalWarriors} hp ${r.totalHp.toInt()} dps ${r.startDps.toInt()} -> ${r.verdict()}"

    private fun pct(v: Float) = "${(v * 100).toInt()}%"
    private fun one(v: Float) = (Math.round(v * 10f) / 10f).toString()
    private fun two(v: Float) = (Math.round(v * 100f) / 100f).toString()
}

/** Finds, per level, the monster toughness at which the best bot only just wins, (best of the two bots), to be scaled down for humans. */
internal fun calibrate(): List<Pair<Level, Float>> = Campaign.all.map { lv ->
    val keep = lv.hpMult
    var lo = 0.3f; var hi = 40f
    repeat(14) {
        val mid = (lo + hi) / 2f
        lv.hpMult = mid
        val r = LevelSim.analyse(lv, 3)
        if (maxOf(r.casualWin, r.proWin) >= 0.99f) lo = mid else hi = mid
    }
    lv.hpMult = keep
    lv to lo
}
