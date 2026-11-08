package com.baraka.game.lighthousekeeper.model

/**
 * Everything the menu, logbook and repository need to know about a level without caring which
 * puzzle type it is. [LightLevel] (mirror/beam) and [RescueLevel] (pin-pull) both implement this
 * so [GAME_LEVELS] can interleave them into one story sequence and one save-progress index.
 */
sealed interface AnyLevel {
    val name: String
    val islandIndex: Int
    val introText: String
    val logTitle: String?
    val logBody: String?
}
