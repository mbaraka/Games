package com.baraka.game.legionlanes.model

import androidx.compose.ui.graphics.Color

/**
 * The game's one palette (AGENTS.md requirement 4). Nothing else in the game hard-codes a colour for
 * UI. In-world art colours live with the art in render/.
 */
object LaneColors {
    val background = Color(0xFF0A0D1A)
    val card = Color(0xFF141A2E)
    val bar = Color(0xB30A0C1E)
    val accent = Color(0xFFFFC23D)
    /** Text/icon colour that sits ON [accent] fills. */
    val onAccent = Color(0xFF241800)
    val text = Color(0xFFEEF1FF)
    val muted = Color(0xFF9AA5C9)
    val good = Color(0xFF3DDC97)
    val bad = Color(0xFFFF5A5F)
    val danger = Color(0xFFE53935)
    val recruit = Color(0xFF58B8FF)
    val armoury = Color(0xFFFFC23D)
    val outline = Color(0xFF120D1F)
}
