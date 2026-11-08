package com.baraka.game.lighthousekeeper.model

/** One cell of a rescue shaft. [SOLID] is always safe to stand on; a hazard cell only becomes
 * safe once the [RescuePin] targeting it has been pulled. */
enum class RescueCell { SOLID, HAZARD_FIRE, HAZARD_WATER }

/**
 * A pin that, when pulled, drops a plank exactly onto ([row], [col]) - which must be a hazard
 * cell in the level's [RescueLevel.grid] - turning it safe to stand on. Unlike the beam puzzle's
 * mirrors, a pin always targets one fixed cell: pulling it is never ambiguous, so the *puzzle*
 * is entirely about which pins to pull (some columns are free, some pins are decoys), not about
 * guessing an effect.
 */
data class RescuePin(val id: Int, val row: Int, val col: Int)

/**
 * One pin-pull rescue level: a vertical shaft the keeper climbs down, row by row, from
 * ([heroCol], 0) to anywhere on the bottom row. Rows alternate between full ledges (every
 * column [RescueCell.SOLID], free to cross) and hazard rows (every column needs a pin, except
 * any column already [RescueCell.SOLID] there, which is a free pass). Every level here is
 * solvable by construction - each hazard row only needs one of its pins - and verified with a
 * reachability search before being added.
 */
data class RescueLevel(
    override val name: String,
    val columns: Int,
    val rows: Int,
    val grid: List<List<RescueCell>>,
    val heroCol: Int,
    val pins: List<RescuePin>,
    override val islandIndex: Int,
    override val introText: String,
    override val logTitle: String?,
    override val logBody: String?
) : AnyLevel

private val S = RescueCell.SOLID
private val F = RescueCell.HAZARD_FIRE
private val W = RescueCell.HAZARD_WATER

/** Builds a level from text rows (top to bottom) of 'S'/'F'/'W', auto-numbering a pin for every hazard cell. */
private fun rescue(
    name: String,
    rowsText: List<String>,
    heroCol: Int,
    islandIndex: Int,
    introText: String,
    logTitle: String? = null,
    logBody: String? = null
): RescueLevel {
    val columns = rowsText[0].length
    val grid = rowsText.map { row -> row.map { ch -> if (ch == 'F') F else if (ch == 'W') W else S } }
    var nextId = 0
    val pins = ArrayList<RescuePin>()
    for (r in grid.indices) {
        for (c in 0 until columns) {
            if (grid[r][c] != S) pins.add(RescuePin(nextId++, r, c))
        }
    }
    return RescueLevel(name, columns, rowsText.size, grid, heroCol, pins, islandIndex, introText, logTitle, logBody)
}

val RESCUE_LEVELS: List<RescueLevel> = listOf(
    rescue(
        name = "The Stairwell Gives Way",
        rowsText = listOf(
            "SSS",
            "FWF",
            "SSS",
            "SFW",
            "SSS"
        ),
        heroCol = 1,
        islandIndex = 2,
        introText = "The watchtower stairs rotted out years ago. Pull a pin, drop a plank, and climb down - the fire won't wait.",
        logTitle = "A Stranger's Pack",
        logBody = "Found a half-burned rucksack wedged in the stairwell. Fresh tinder, a tin cup still warm. Whoever it was, they came this way not long before me."
    ),
    rescue(
        name = "Smoke and Tide",
        rowsText = listOf(
            "SSS",
            "FWF",
            "SSS",
            "FFF",
            "SSS",
            "SFW",
            "SSS"
        ),
        heroCol = 0,
        islandIndex = 2,
        introText = "Fire above, the tide coming in below. Every floor down is a fresh choice - choose the column that still holds.",
        logTitle = null, logBody = null
    ),
    rescue(
        name = "Where the Watchman Fell",
        rowsText = listOf(
            "SSS",
            "WFW",
            "SSS",
            "FWF",
            "SSS",
            "SWF",
            "SSS",
            "FFF",
            "SSS"
        ),
        heroCol = 1,
        islandIndex = 2,
        introText = "This is where the stairs finally gave out. If someone fell here, they'd have landed on the floor below - or further.",
        logTitle = "His Notebook",
        logBody = "A boy's handwriting, shaky: 'Found Mr. Elias's notes in the Fogbank gearhouse. He's been lighting these alone for years. I can help - I just have to reach the Choir before he does something foolish.' - signed, Finn."
    ),
    rescue(
        name = "Finn",
        rowsText = listOf(
            "SSS",
            "FWF",
            "SSS",
            "WFW",
            "SSS",
            "FFF",
            "SSS",
            "SFW",
            "SSS"
        ),
        heroCol = 2,
        islandIndex = 2,
        introText = "A voice calls up from the dark below. One more floor. Hold on, Finn - I'm almost there.",
        logTitle = "Finn, Safe",
        logBody = "He's just a lamplighter's apprentice from the mainland - fifteen years old, half-starved, and stubborn enough to have walked this whole broken chain alone looking for Grandpa Elias. He's coming with me the rest of the way."
    )
)
