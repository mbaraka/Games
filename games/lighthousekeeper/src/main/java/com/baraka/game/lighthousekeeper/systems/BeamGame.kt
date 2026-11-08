package com.baraka.game.lighthousekeeper.systems

import com.baraka.game.lighthousekeeper.model.Dir
import com.baraka.game.lighthousekeeper.model.LightLevel
import com.baraka.game.lighthousekeeper.model.MirrorOrientation
import com.baraka.game.lighthousekeeper.model.delta

/** One traced beam: the cells it passes through, in order, and whether it ended on its target. */
class BeamPath(val cells: List<Pair<Int, Int>>, val hit: Boolean)

/**
 * Pure puzzle state for one level: which way every rotatable mirror currently points, how many
 * times the player has tapped a mirror, and beam tracing. No input or drawing lives here.
 */
class BeamGame(val level: LightLevel) {
    private val orientation = HashMap<Pair<Int, Int>, MirrorOrientation>().apply {
        for (m in level.mirrors) if (m.rotatable) put(m.x to m.y, m.orientation)
    }
    private val fixed = HashMap<Pair<Int, Int>, MirrorOrientation>().apply {
        for (m in level.mirrors) if (!m.rotatable) put(m.x to m.y, m.orientation)
    }
    private val rotatableCells: Set<Pair<Int, Int>> = level.mirrors.filter { it.rotatable }.map { it.x to it.y }.toSet()

    var taps = 0
        private set

    fun orientationAt(x: Int, y: Int): MirrorOrientation? = orientation[x to y] ?: fixed[x to y]
    fun isRotatable(x: Int, y: Int): Boolean = (x to y) in rotatableCells

    /** Flips the mirror at (x, y) if one is there and rotatable. Returns true if anything changed. */
    fun rotate(x: Int, y: Int): Boolean {
        val key = x to y
        val current = orientation[key] ?: return false
        orientation[key] = current.flipped()
        taps++
        return true
    }

    /** Traces every source's beam through the current mirror layout. Cheap - called once per tap, not per frame. */
    fun beamPaths(): List<BeamPath> = level.sources.map { source ->
        val cells = ArrayList<Pair<Int, Int>>(level.width + level.height)
        var (dx, dy) = source.dir.delta()
        var x = source.x
        var y = source.y
        var dir = source.dir
        var hit = false
        var steps = 0
        val maxSteps = level.width * level.height + 4
        while (steps < maxSteps) {
            steps++
            x += dx
            y += dy
            if (x < 0 || y < 0 || x >= level.width || y >= level.height) break
            cells.add(x to y)
            if (level.targets.any { it.x == x && it.y == y }) {
                hit = true
                break
            }
            val mirror = orientationAt(x, y)
            if (mirror != null) {
                dir = mirror.reflect(dir)
                val d = dir.delta()
                dx = d.first
                dy = d.second
            }
        }
        BeamPath(cells, hit)
    }

    val solved: Boolean get() {
        val paths = beamPaths()
        val hitTargets = HashSet<Pair<Int, Int>>()
        for (p in paths) if (p.hit) hitTargets.add(p.cells.last())
        return level.targets.all { (it.x to it.y) in hitTargets }
    }

    /** Debug cheat: snaps every rotatable mirror to its one known-good orientation. */
    fun solveInstantly() {
        // Brute force every orientation combo - levels are small (<=10 rotatable mirrors) so this is instant,
        // and it goes through the same `orientation` map the player's taps use, never a special win path.
        val cells = rotatableCells.toList()
        val n = cells.size
        for (mask in 0 until (1 shl n)) {
            for (i in cells.indices) {
                orientation[cells[i]] = if ((mask shr i) and 1 == 1) MirrorOrientation.BACKSLASH else MirrorOrientation.SLASH
            }
            if (solved) return
        }
    }
}
