package com.baraka.game.ui.icons

/**
 * One tiny flat-vector scene per game, drawn on the hub's launcher tile (see
 * [drawHubTileArt] in HubTileArtShapes.kt) instead of a single generic glyph. Each entry
 * is a self-contained recipe — no parameters — so a new game just adds one object here and
 * a matching `is HubTileArt.NewGame ->` branch in the drawing dispatcher.
 */
sealed class HubTileArt {
    data object RoadRush : HubTileArt()
    data object Breakout : HubTileArt()
    data object SpaceInvaders : HubTileArt()
    data object MissileCommand : HubTileArt()
    data object Snake : HubTileArt()
    data object Asteroids : HubTileArt()
    data object KnightSurvivor : HubTileArt()
    data object NumberCorridor : HubTileArt()
    data object ClashDecks : HubTileArt()
    data object MemoryMatch : HubTileArt()
    data object NumberCruncher : HubTileArt()
    data object SnakesLadders : HubTileArt()
    data object BaseDefender : HubTileArt()
    data object Battleship : HubTileArt()
    data object TrainSurvivor : HubTileArt()
    data object Dreadnought : HubTileArt()
    data object TunnelCrew : HubTileArt()
    data object Minesweeper : HubTileArt()
    data object CrateCrew : HubTileArt()
    data object ArcShot : HubTileArt()
    data object LighthouseKeeper : HubTileArt()
    data object LegionLanes : HubTileArt()
}
