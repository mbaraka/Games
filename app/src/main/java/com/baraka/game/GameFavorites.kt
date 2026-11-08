package com.baraka.game

import android.content.Context

/**
 * Tracks which games the player has starred so the home screen can surface a "Favorites"
 * section. Keyed by [GameCatalogEntry.id] rather than any enum/ordinal so entries can be
 * added, removed, or reordered in [GAME_CATALOG] without invalidating stored favorites.
 */
object GameFavorites {
    private const val PREFS_NAME = "game_favorites"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isFavorite(context: Context, gameId: String): Boolean =
        prefs(context).getBoolean(gameId, false)

    fun toggleFavorite(context: Context, gameId: String): Boolean {
        val next = !isFavorite(context, gameId)
        prefs(context).edit().putBoolean(gameId, next).apply()
        return next
    }

    fun getFavorites(context: Context, gameIds: List<String>): Set<String> {
        val p = prefs(context)
        return gameIds.filterTo(mutableSetOf()) { p.getBoolean(it, false) }
    }
}
