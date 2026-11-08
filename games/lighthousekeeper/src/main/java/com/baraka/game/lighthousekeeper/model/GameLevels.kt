package com.baraka.game.lighthousekeeper.model

/**
 * The whole story, in play order: every [LightLevel] (mirror/beam) and [RescueLevel] (pin-pull)
 * level interleaved into one sequence. The menu, repository and logbook all key off this single
 * list's index - a level's type never changes what "level 7" means to save data or navigation.
 */
val GAME_LEVELS: List<AnyLevel> = buildList {
    addAll(LIGHT_LEVELS.filter { it.islandIndex <= 1 })
    addAll(RESCUE_LEVELS)
    addAll(LIGHT_LEVELS.filter { it.islandIndex >= 3 })
}
