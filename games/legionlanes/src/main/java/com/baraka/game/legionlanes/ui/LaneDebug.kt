package com.baraka.game.legionlanes.ui

import com.baraka.game.legionlanes.data.LaneRepository
import com.baraka.game.legionlanes.model.MonsterType
import com.baraka.game.legionlanes.model.Weapon
import com.baraka.game.legionlanes.systems.LaneGame
import com.baraka.game.ui.debug.DebugItem
import com.baraka.game.ui.debug.DebugSection

/** Developer cheats (AGENTS.md): every action goes through the game's real state, so nothing can be left impossible. */
internal fun laneDebugSections(
    game: LaneGame,
    repo: LaneRepository,
    god: Boolean,
    onGod: (Boolean) -> Unit,
    timeScale: Float,
    onTimeScale: (Float) -> Unit
): List<DebugSection> = listOf(
    DebugSection("Run", listOf(
        DebugItem.Info("Wave ${game.wave}  -  ${game.warriors} warriors  -  ${game.weapon.label}  -  power +${game.power}  -  score ${game.score}"),
        DebugItem.Toggle("God mode (no losses)", god, onGod),
        DebugItem.Action("Kill all monsters") { game.killAll() },
        DebugItem.Action("Skip to next wave") { game.skipWaves(1) },
        DebugItem.Action("Skip 5 waves") { game.skipWaves(5) },
        DebugItem.Action("Skip 10 waves") { game.skipWaves(10) }
    )),
    DebugSection("Squad", listOf(
        DebugItem.Action("+1 warrior") { game.addWarriors(1) },
        DebugItem.Action("+5 warriors") { game.addWarriors(5) },
        DebugItem.Action("Max warriors (${LaneGame.MAX_WARRIORS})") { game.addWarriors(LaneGame.MAX_WARRIORS) },
        DebugItem.Action("+1 power level") { game.addPower(1) },
        DebugItem.Action("Reset power") { game.addPower(-game.power) }
    )),
    DebugSection("Weapons", Weapon.entries.map { w -> DebugItem.Action("Equip ${w.label}") { game.setWeapon(w) } }),
    DebugSection("Monsters", MonsterType.entries.map { t -> DebugItem.Action("Spawn ${t.label}") { game.spawnMonster(t) } } +
        listOf(DebugItem.Action("Spawn boss for this wave") { game.spawnBossNow() })),
    DebugSection("Gates and walls", listOf(
        DebugItem.Action("Recruit gate") { game.spawnGatePair(-1, forceWall = false) },
        DebugItem.Action("Recruit gate + wall") { game.spawnGatePair(-1, forceWall = true) },
        DebugItem.Action("Weapon gate") { game.spawnGatePair(1, forceWall = false) },
        DebugItem.Action("Weapon gate + wall") { game.spawnGatePair(1, forceWall = true) },
        DebugItem.Action("Clear gates and walls") { game.clearGround() }
    )),
    DebugSection("Time", listOf(
        DebugItem.Info("Speed is x$timeScale"),
        DebugItem.Action("Slow motion x0.3") { onTimeScale(0.3f) },
        DebugItem.Action("Normal x1") { onTimeScale(1f) },
        DebugItem.Action("Fast x2") { onTimeScale(2f) },
        DebugItem.Action("Very fast x4") { onTimeScale(4f) }
    )),
    DebugSection("Progress", listOf(
        DebugItem.Info("Best score ${repo.bestScore()}  -  best wave ${repo.bestWave()}"),
        DebugItem.Action("Reset best score and wave") { repo.resetRecords() }
    )),
    DebugSection("Campaign", listOf(
        DebugItem.Info(if (game.level != null) "Playing ${game.level.label}: ${game.level.name}" else "Endless run (no level)"),
        DebugItem.Toggle("Unlock every level", repo.allLevelsUnlocked) { repo.allLevelsUnlocked = it },
        DebugItem.Action("Clear every level with 3 stars") { repo.clearAllLevels() },
        DebugItem.Action("Reset all level stars") { repo.resetLevels() },
        DebugItem.Action("Give +10 warriors") { game.addWarriors(10) },
        DebugItem.Action("Kill everything on the field") { game.killAll() }
    ))
)
