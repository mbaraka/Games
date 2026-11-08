package com.baraka.game.lighthousekeeper.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.baraka.game.lighthousekeeper.model.Dir
import com.baraka.game.lighthousekeeper.model.LightLevel
import com.baraka.game.lighthousekeeper.model.MirrorOrientation
import com.baraka.game.lighthousekeeper.model.delta
import com.baraka.game.lighthousekeeper.systems.BeamGame
import com.baraka.game.lighthousekeeper.ui.LightColors
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Draws one frame of a Lighthouse Keeper level: water, mirrors, lamps, buoys and the traced
 * beams. [cell] is the pixel size of one grid cell; [ox]/[oy] place the grid inside the canvas.
 * [animPhase] (seconds, ever increasing) drives the flowing-light animation on lit beams.
 * [reveal] (0..1) is how far each beam has travelled from its lamp so far - a mirror flip resets
 * this to 0 and it animates back to 1, so a tap visibly re-lights the beam instead of snapping
 * the whole path on instantly, which made it hard to tell what a tap had actually changed.
 */
fun DrawScope.drawBeamScene(
    game: BeamGame,
    level: LightLevel,
    cell: Float,
    ox: Float,
    oy: Float,
    canvasSize: Size,
    animPhase: Float,
    reveal: Float = 1f
) {
    drawRect(
        Brush.verticalGradient(listOf(LightColors.WaterDeep, LightColors.Water)),
        Offset.Zero, canvasSize
    )

    // Subtle checkerboard tiling so the water doesn't read as one flat rectangle.
    for (gy in 0 until level.height) {
        for (gx in 0 until level.width) {
            if ((gx + gy) % 2 == 0) {
                drawRect(
                    Color.White.copy(alpha = 0.025f),
                    Offset(ox + gx * cell, oy + gy * cell),
                    Size(cell, cell)
                )
            }
        }
    }
    val gridLine = Color.White.copy(alpha = 0.06f)
    for (gx in 0..level.width) drawLine(gridLine, Offset(ox + gx * cell, oy), Offset(ox + gx * cell, oy + level.height * cell), 1f)
    for (gy in 0..level.height) drawLine(gridLine, Offset(ox, oy + gy * cell), Offset(ox + level.width * cell, oy + gy * cell), 1f)

    val paths = game.beamPaths()
    // Draw each source's own beam starting from its own lamp cell, clipped to `reveal` so it
    // visibly travels out from the lamp instead of snapping fully lit the instant a mirror flips.
    for ((i, source) in level.sources.withIndex()) {
        val path = paths[i]
        val pts = ArrayList<Offset>(path.cells.size + 1)
        pts.add(Offset(ox + (source.x + 0.5f) * cell, oy + (source.y + 0.5f) * cell))
        for ((cx, cy) in path.cells) pts.add(Offset(ox + (cx + 0.5f) * cell, oy + (cy + 0.5f) * cell))
        val shown = clipPolyline(pts, reveal)
        val color = if (path.hit) LightColors.Beam else LightColors.BeamDim
        val glowAlpha = 0.25f + 0.12f * (0.5f + 0.5f * sin(animPhase * 3f + i))
        for (j in 0 until shown.size - 1) {
            drawLine(color.copy(alpha = glowAlpha), shown[j], shown[j + 1], strokeWidth = cell * 0.34f, cap = StrokeCap.Round)
        }
        for (j in 0 until shown.size - 1) {
            drawLine(
                color,
                shown[j], shown[j + 1],
                strokeWidth = cell * 0.1f,
                cap = StrokeCap.Round,
                pathEffect = if (path.hit) null else PathEffect.dashPathEffect(floatArrayOf(cell * 0.18f, cell * 0.14f), animPhase * 18f % (cell * 0.32f))
            )
        }
        // A bright travelling tip while the beam is still extending, so the eye has something to follow.
        if (reveal < 0.999f && shown.isNotEmpty()) {
            drawCircle(Color.White, cell * 0.08f, shown.last())
        }
    }

    for (m in level.mirrors) {
        drawMirror(m.x, m.y, m.orientation.let { game.orientationAt(m.x, m.y) ?: it }, m.rotatable, cell, ox, oy)
    }
    for (source in level.sources) drawLamp(source.x, source.y, source.dir, cell, ox, oy, animPhase)
    for (target in level.targets) {
        val lit = reveal >= 0.999f && paths.any { it.hit && it.cells.isNotEmpty() && it.cells.last() == target.x to target.y }
        drawBuoy(target.x, target.y, lit, cell, ox, oy)
    }
}

/** Returns the prefix of [points] reached after travelling [fraction] of its total length. */
private fun clipPolyline(points: List<Offset>, fraction: Float): List<Offset> {
    if (fraction >= 0.999f || points.size < 2) return points
    val lengths = FloatArray(points.size - 1)
    var total = 0f
    for (i in lengths.indices) {
        val d = hypot(points[i + 1].x - points[i].x, points[i + 1].y - points[i].y)
        lengths[i] = d
        total += d
    }
    var remaining = total * fraction.coerceIn(0f, 1f)
    val out = ArrayList<Offset>(points.size)
    out.add(points[0])
    for (i in lengths.indices) {
        val segLen = lengths[i]
        if (remaining >= segLen) {
            out.add(points[i + 1])
            remaining -= segLen
        } else {
            val t = if (segLen > 0f) remaining / segLen else 0f
            out.add(Offset(points[i].x + (points[i + 1].x - points[i].x) * t, points[i].y + (points[i + 1].y - points[i].y) * t))
            break
        }
    }
    return out
}

private fun DrawScope.drawMirror(gx: Int, gy: Int, orientation: MirrorOrientation, rotatable: Boolean, cell: Float, ox: Float, oy: Float) {
    val center = Offset(ox + (gx + 0.5f) * cell, oy + (gy + 0.5f) * cell)
    val size = cell * 0.62f
    val base = if (rotatable) LightColors.Mirror else LightColors.MirrorFixed
    rotate(degrees = if (orientation == MirrorOrientation.SLASH) -45f else 45f, pivot = center) {
        drawRoundRect(
            Brush.linearGradient(listOf(Color.White.copy(alpha = if (rotatable) 0.95f else 0.5f), base)),
            topLeft = Offset(center.x - size / 2f, center.y - size / 8f),
            size = Size(size, size / 4f),
            cornerRadius = CornerRadius(size / 8f, size / 8f)
        )
        drawRoundRect(
            Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(center.x - size / 2f, center.y - size / 8f),
            size = Size(size, size / 4f),
            cornerRadius = CornerRadius(size / 8f, size / 8f),
            style = Stroke(width = 1.6f)
        )
    }
    if (!rotatable) {
        // A couple of rust rivets so a fixed mirror visually reads as "stuck", not just a dimmer tile.
        drawCircle(Color(0xFF4A3118), size * 0.06f, center + Offset(-size * 0.28f, 0f))
        drawCircle(Color(0xFF4A3118), size * 0.06f, center + Offset(size * 0.28f, 0f))
    }
}

private fun DrawScope.drawLamp(gx: Int, gy: Int, dir: Dir, cell: Float, ox: Float, oy: Float, animPhase: Float) {
    val center = Offset(ox + (gx + 0.5f) * cell, oy + (gy + 0.5f) * cell)
    val pulse = 0.85f + 0.15f * (0.5f + 0.5f * sin(animPhase * 4f))
    drawCircle(
        Brush.radialGradient(listOf(LightColors.Source.copy(alpha = 0.45f * pulse), Color.Transparent), center = center, radius = cell * 0.9f),
        radius = cell * 0.9f,
        center = center
    )
    drawCircle(Color(0xFF2A2117), cell * 0.34f, center)
    drawCircle(
        Brush.radialGradient(listOf(Color.White, LightColors.Source), center = center - Offset(cell * 0.06f, cell * 0.06f), radius = cell * 0.26f),
        radius = cell * 0.24f,
        center = center
    )
    val (dx, dy) = dir.delta()
    drawLine(
        LightColors.Source,
        center + Offset(dx * cell * 0.3f, dy * cell * 0.3f),
        center + Offset(dx * cell * 0.46f, dy * cell * 0.46f),
        strokeWidth = cell * 0.08f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawBuoy(gx: Int, gy: Int, lit: Boolean, cell: Float, ox: Float, oy: Float) {
    val center = Offset(ox + (gx + 0.5f) * cell, oy + (gy + 0.5f) * cell)
    val color = if (lit) LightColors.TargetLit else LightColors.TargetUnlit
    if (lit) {
        drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = 0.5f), Color.Transparent), center = center, radius = cell * 0.8f),
            radius = cell * 0.8f,
            center = center
        )
    }
    drawCircle(Color(0xFF17222C), cell * 0.33f, center)
    drawCircle(color, cell * 0.24f, center)
    drawCircle(Color.White.copy(alpha = 0.5f), cell * 0.08f, center - Offset(cell * 0.06f, cell * 0.06f))
}
