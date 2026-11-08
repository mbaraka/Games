package com.baraka.game.lighthousekeeper.ui

import com.baraka.game.lighthousekeeper.data.LightRepository
import com.baraka.game.lighthousekeeper.model.GAME_LEVELS
import com.baraka.game.lighthousekeeper.systems.BeamGame
import com.baraka.game.lighthousekeeper.systems.RescueGame
import com.baraka.game.ui.debug.DebugItem
import com.baraka.game.ui.debug.DebugSection

/** Progress cheats, available from the level select. They edit the real save data. */
fun menuDebugSections(repo: LightRepository, onChanged: () -> Unit, onJump: (Int) -> Unit): List<DebugSection> = listOf(
    DebugSection(
        "Progress",
        listOf(
            DebugItem.Action("Unlock all levels") { repo.unlockAll(); onChanged() },
            DebugItem.Action("Complete every level (all logbook pages)") { repo.completeAll(); onChanged() },
            DebugItem.Action("RESET ALL PROGRESS") { repo.resetProgress(); onChanged() }
        )
    ),
    DebugSection(
        "Jump to level",
        GAME_LEVELS.mapIndexed { i, level -> DebugItem.Action("${i + 1}. ${level.name}") { onJump(i) } }
    )
)

private fun progressSection(repo: LightRepository, onJump: (Int) -> Unit): DebugSection = DebugSection(
    "Progress",
    listOf(
        DebugItem.Action("Unlock all levels") { repo.unlockAll() },
        DebugItem.Action("RESET ALL PROGRESS") { repo.resetProgress() }
    ) + GAME_LEVELS.mapIndexed { i, level -> DebugItem.Action("Go to ${i + 1}. ${level.name}") { onJump(i) } }
)

/** In-level cheats: solving instantly goes through the same mirror-orientation state the player's taps use. */
fun beamDebugSections(
    game: BeamGame,
    repo: LightRepository,
    levelIndex: Int,
    onChanged: () -> Unit,
    onJump: (Int) -> Unit
): List<DebugSection> = listOf(
    DebugSection(
        "Level",
        listOf(
            DebugItem.Action("Solve instantly") { game.solveInstantly(); onChanged() },
            DebugItem.Info("Taps: ${game.taps}  -  mirrors ${game.level.mirrors.count { it.rotatable }}")
        )
    ),
    progressSection(repo, onJump)
)

/** In-level cheats: solving instantly pulls every pin, which is always enough by construction. */
fun rescueDebugSections(
    game: RescueGame,
    repo: LightRepository,
    levelIndex: Int,
    onChanged: () -> Unit,
    onJump: (Int) -> Unit
): List<DebugSection> = listOf(
    DebugSection(
        "Level",
        listOf(
            DebugItem.Action("Solve instantly") { game.solveInstantly(); onChanged() },
            DebugItem.Info("Pulls: ${game.pullsUsed}  -  pins ${game.level.pins.size}")
        )
    ),
    progressSection(repo, onJump)
)
