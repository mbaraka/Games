package com.baraka.game.lighthousekeeper.systems

import com.baraka.game.lighthousekeeper.model.RescueCell
import com.baraka.game.lighthousekeeper.model.RescueLevel

/**
 * Pure puzzle state for one rescue level: which pins have been pulled (each one safe-ifies its
 * own fixed cell - see [RescueLevel.pins]) and whether a path from the top to the bottom row
 * exists yet. No input or drawing lives here.
 */
class RescueGame(val level: RescueLevel) {
    private val pulled = HashSet<Int>()
    var pullsUsed = 0
        private set

    fun isPulled(id: Int): Boolean = id in pulled

    /** Pulls the pin with this id. Returns true if it was available to pull. */
    fun pull(id: Int): Boolean {
        if (id in pulled) return false
        val pin = level.pins.firstOrNull { it.id == id } ?: return false
        pulled.add(pin.id)
        pullsUsed++
        return true
    }

    private fun walkable(r: Int, c: Int): Boolean {
        if (level.grid[r][c] == RescueCell.SOLID) return true
        val pin = level.pins.firstOrNull { it.row == r && it.col == c } ?: return false
        return pin.id in pulled
    }

    val solved: Boolean get() = solvedPath() != null

    /** The walked path from the start to the bottom row, for the keeper's walk animation - or null if no path exists yet. */
    fun solvedPath(): List<Pair<Int, Int>>? {
        val rows = level.rows
        val cols = level.columns
        if (!walkable(0, level.heroCol)) return null
        val seen = Array(rows) { BooleanArray(cols) }
        val parent = HashMap<Pair<Int, Int>, Pair<Int, Int>>()
        val queue = ArrayDeque<Pair<Int, Int>>()
        seen[0][level.heroCol] = true
        queue.add(0 to level.heroCol)
        var goal: Pair<Int, Int>? = null
        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            if (r == rows - 1) {
                goal = r to c
                break
            }
            val moves = arrayOf(r + 1 to c, r - 1 to c, r to c + 1, r to c - 1)
            for (next in moves) {
                val (nr, nc) = next
                if (nr in 0 until rows && nc in 0 until cols && !seen[nr][nc] && walkable(nr, nc)) {
                    seen[nr][nc] = true
                    parent[next] = r to c
                    queue.add(next)
                }
            }
        }
        val end = goal ?: return null
        val path = ArrayList<Pair<Int, Int>>()
        var cur: Pair<Int, Int>? = end
        while (cur != null) {
            path.add(cur)
            cur = parent[cur]
        }
        path.reverse()
        return path
    }

    /** Debug cheat: pulls every pin, always enough to reach the bottom by construction. */
    fun solveInstantly() {
        for (pin in level.pins) pull(pin.id)
    }
}
