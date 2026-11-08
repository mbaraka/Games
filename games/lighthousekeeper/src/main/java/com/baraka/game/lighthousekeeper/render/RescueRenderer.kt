package com.baraka.game.lighthousekeeper.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.baraka.game.lighthousekeeper.model.RescueCell
import com.baraka.game.lighthousekeeper.model.RescueLevel
import com.baraka.game.lighthousekeeper.systems.RescueGame
import com.baraka.game.lighthousekeeper.ui.LightColors
import kotlin.math.sin

/**
 * Draws one frame of a rescue level: the stone shaft, every pin's hazard or plank, and the
 * keeper. [cell] is the pixel size of one grid cell; [ox]/[oy] place the grid inside the canvas.
 * [heroRow]/[heroCol] are fractional - the play screen interpolates them while the keeper walks
 * the solved path, instead of the character just teleporting to the goal.
 */
fun DrawScope.drawRescueScene(
    game: RescueGame,
    level: RescueLevel,
    cell: Float,
    ox: Float,
    oy: Float,
    canvasSize: Size,
    heroRow: Float,
    heroCol: Float,
    animPhase: Float
) {
    drawRect(Brush.verticalGradient(listOf(LightColors.Shaft, LightColors.WaterDeep)), Offset.Zero, canvasSize)

    for (r in 0 until level.rows) {
        for (c in 0 until level.columns) {
            val cellType = level.grid[r][c]
            val pin = level.pins.firstOrNull { it.row == r && it.col == c }
            val covered = pin != null && game.isPulled(pin.id)
            val topLeft = Offset(ox + c * cell, oy + r * cell)
            when {
                cellType == RescueCell.SOLID -> drawLedge(topLeft, cell)
                cellType == RescueCell.WALL -> drawRubble(topLeft, cell)
                covered -> drawPlank(topLeft, cell)
                cellType == RescueCell.HAZARD_FIRE -> drawFirePit(topLeft, cell, animPhase)
                cellType == RescueCell.HAZARD_WATER -> drawWaterPit(topLeft, cell, animPhase)
            }
            if (pin != null && !covered) drawPinRing(topLeft, cell, animPhase)
        }
    }

    drawHero(ox + (heroCol + 0.5f) * cell, oy + (heroRow + 0.5f) * cell, cell, animPhase)
}

private fun DrawScope.drawLedge(topLeft: Offset, cell: Float) {
    drawRect(LightColors.StoneLedgeDark, topLeft, Size(cell, cell))
    drawRect(LightColors.StoneLedge, topLeft, Size(cell, cell * 0.82f))
    drawRect(Color.White.copy(alpha = 0.08f), topLeft, Size(cell, cell * 0.1f))
}

/** A permanently blocked column - rubble with no plank ever coming, so a dead end reads as one at a glance. */
private fun DrawScope.drawRubble(topLeft: Offset, cell: Float) {
    drawRect(Color(0xFF14202B), topLeft, Size(cell, cell))
    val c = Color(0xFF2B3A48)
    drawCircle(c, cell * 0.16f, topLeft + Offset(cell * 0.3f, cell * 0.35f))
    drawCircle(c, cell * 0.12f, topLeft + Offset(cell * 0.62f, cell * 0.6f))
    drawCircle(c, cell * 0.14f, topLeft + Offset(cell * 0.68f, cell * 0.25f))
    drawRect(Color.Black.copy(alpha = 0.4f), topLeft, Size(cell, cell), style = androidx.compose.ui.graphics.drawscope.Stroke(width = cell * 0.04f))
}

private fun DrawScope.drawPlank(topLeft: Offset, cell: Float) {
    drawRect(LightColors.PlankDark, topLeft, Size(cell, cell))
    val plankCount = 3
    val h = cell / plankCount
    for (i in 0 until plankCount) {
        drawRect(
            LightColors.Plank,
            Offset(topLeft.x + 2f, topLeft.y + i * h + 1f),
            Size(cell - 4f, h - 2f)
        )
    }
}

private fun DrawScope.drawFirePit(topLeft: Offset, cell: Float, animPhase: Float) {
    val center = topLeft + Offset(cell / 2f, cell / 2f)
    drawRect(Color(0xFF1A0E08), topLeft, Size(cell, cell))
    val pulse = 0.8f + 0.2f * (0.5f + 0.5f * sin(animPhase * 6f))
    drawCircle(
        Brush.radialGradient(listOf(LightColors.Fire.copy(alpha = 0.8f * pulse), Color.Transparent), center = center, radius = cell * 0.6f),
        radius = cell * 0.55f,
        center = center
    )
    drawCircle(LightColors.Fire, cell * 0.16f, center - Offset(cell * 0.12f, cell * 0.05f * pulse))
    drawCircle(Color(0xFFFFE082), cell * 0.1f, center + Offset(cell * 0.1f, cell * 0.08f * pulse))
}

private fun DrawScope.drawWaterPit(topLeft: Offset, cell: Float, animPhase: Float) {
    val center = topLeft + Offset(cell / 2f, cell / 2f)
    drawRect(Color(0xFF071622), topLeft, Size(cell, cell))
    val wobble = sin(animPhase * 4f) * cell * 0.04f
    drawRect(
        Brush.verticalGradient(listOf(LightColors.WaterHazard.copy(alpha = 0.75f), Color(0xFF0D2A40))),
        topLeft + Offset(cell * 0.08f, cell * 0.18f + wobble),
        Size(cell * 0.84f, cell * 0.74f)
    )
    drawCircle(Color.White.copy(alpha = 0.35f), cell * 0.06f, center + Offset(-cell * 0.1f, wobble))
}

private fun DrawScope.drawPinRing(topLeft: Offset, cell: Float, animPhase: Float) {
    val center = topLeft + Offset(cell / 2f, cell * 0.18f)
    val bob = sin(animPhase * 3f) * cell * 0.02f
    drawLine(LightColors.PinRing.copy(alpha = 0.6f), topLeft + Offset(cell / 2f, 0f), center + Offset(0f, bob), strokeWidth = cell * 0.04f)
    drawCircle(Color.Black.copy(alpha = 0.3f), cell * 0.15f, center + Offset(1f, 1f + bob))
    drawCircle(LightColors.PinRing, cell * 0.14f, center + Offset(0f, bob))
    drawCircle(LightColors.Shaft, cell * 0.08f, center + Offset(0f, bob))
}

private fun DrawScope.drawHero(cx: Float, cy: Float, cell: Float, animPhase: Float) {
    val bob = sin(animPhase * 8f) * cell * 0.03f
    val center = Offset(cx, cy + bob)
    drawCircle(Color.Black.copy(alpha = 0.3f), cell * 0.22f, Offset(cx, cy + cell * 0.34f))
    drawRoundRect(
        LightColors.Hero,
        topLeft = center - Offset(cell * 0.16f, cell * 0.02f),
        size = Size(cell * 0.32f, cell * 0.3f),
        cornerRadius = CornerRadius(cell * 0.08f)
    )
    drawCircle(Color(0xFFE8C19A), cell * 0.13f, center - Offset(0f, cell * 0.2f))
    drawCircle(LightColors.Accent, cell * 0.14f, center - Offset(0f, cell * 0.24f))
}
