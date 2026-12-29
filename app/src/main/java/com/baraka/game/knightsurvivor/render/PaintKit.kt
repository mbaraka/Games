package com.baraka.game.knightsurvivor.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp

/**
 * Shared "painterly" look for every hand-drawn knight design in this file: a dark outline
 * instead of a flat white one, a highlight-to-shadow gradient brush derived from one base
 * color (so a design only has to pick colors, not re-derive shading), a soft glow halo, and
 * a ground shadow. Local to Knight Survivor's own render/ - deliberately NOT built into the
 * shared :core VectorIcon renderer, since that's drawn by Clash Decks/Space Invaders/Breakout
 * too and changing its look there wasn't asked for.
 */
internal val PAINT_OUTLINE = Color(0xFF14101F)

internal fun lightenColor(c: Color, amount: Float): Color = lerp(c, Color.White, amount)
internal fun darkenColor(c: Color, amount: Float): Color = lerp(c, Color.Black, amount)

/** A highlight-to-shadow radial gradient for a shape roughly centered at [center] with [radius]. */
internal fun shadedBrush(base: Color, center: Offset, radius: Float): Brush = Brush.radialGradient(
    0f to lightenColor(base, 0.55f),
    0.55f to base,
    1f to darkenColor(base, 0.3f),
    center = Offset(center.x - radius * 0.3f, center.y - radius * 0.35f),
    radius = radius * 1.4f
)

internal fun DrawScope.paintedPath(path: Path, base: Color, center: Offset, radius: Float, outlineWidth: Float = 2.5f) {
    drawPath(path, brush = shadedBrush(base, center, radius))
    drawPath(path, color = PAINT_OUTLINE, style = Stroke(width = outlineWidth))
}

internal fun DrawScope.paintedCircle(center: Offset, radius: Float, base: Color, outlineWidth: Float = 2.5f) {
    drawCircle(brush = shadedBrush(base, center, radius), radius = radius, center = center)
    drawCircle(color = PAINT_OUTLINE, radius = radius, center = center, style = Stroke(width = outlineWidth))
}

internal fun DrawScope.paintedRect(topLeft: Offset, size: Size, base: Color, outlineWidth: Float = 2.5f) {
    val center = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
    val radius = maxOf(size.width, size.height) / 2f
    drawRect(brush = shadedBrush(base, center, radius), topLeft = topLeft, size = size)
    drawRect(color = PAINT_OUTLINE, topLeft = topLeft, size = size, style = Stroke(width = outlineWidth))
}

/** A soft dark ellipse under a character's feet, grounding it instead of it floating on flat color. */
internal fun DrawScope.groundShadow(center: Offset, rx: Float, ry: Float, alpha: Float = 0.32f) {
    drawOval(color = Color.Black.copy(alpha = alpha), topLeft = Offset(center.x - rx, center.y - ry), size = Size(rx * 2f, ry * 2f))
}

/** A soft radial glow halo behind a character, tinted to its accent color. */
internal fun DrawScope.glowHalo(center: Offset, radius: Float, color: Color, alpha: Float = 0.4f) {
    val brush = Brush.radialGradient(0f to color.copy(alpha = alpha), 1f to color.copy(alpha = 0f), center = center, radius = radius)
    drawCircle(brush = brush, radius = radius, center = center)
}
