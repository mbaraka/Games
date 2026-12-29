package com.baraka.game.knightsurvivor.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.baraka.game.knightsurvivor.model.KnightDesign

/** The Sworn Blade's default shield tint — used whenever a caller doesn't need to override it (e.g. an invulnerability flash). */
val KNIGHT_DEFAULT_BODY_COLOR = Color(0xFF42A5F5)

private val HELMET_COLOR = Color(0xFFB0BEC5)
private val PLUME_COLOR = Color(0xFFEF5350)
private val VISOR_COLOR = Color(0xFF12141A)
private val BLADE_COLOR = Color(0xFFCFD8DC)
private val GRIP_COLOR_KNIGHT = Color(0xFF6D4C41)

/** Angle the Sworn Blade's held-out sword is drawn at, relative to the knight facing "up." */
private const val BLADE_ANGLE_DEGREES = -69.2f

/**
 * Draws the knight's visual identity for whichever [KnightDesign] is selected — a purely
 * cosmetic dispatch, same shape as [drawVectorIcon]'s `when`, but kept in its own file
 * since each knight design is a small hand-built scene (multiple shapes) rather than one
 * [com.baraka.game.ui.icons.VectorIcon]. Every design is drawn with the shared painterly
 * look in PaintKit.kt: gradient-shaded shapes, a dark outline, a ground shadow and a soft
 * glow halo, instead of flat fills with a thin white outline. [bodyColor] only affects
 * Sworn Blade (its shield tints with invulnerability-flash/knight-preview color); the other
 * designs have their own fixed palettes since a shield-tint doesn't make sense on a robe or
 * a vest.
 */
fun DrawScope.drawKnightIcon(center: Offset, radius: Float, design: KnightDesign, bodyColor: Color = KNIGHT_DEFAULT_BODY_COLOR) {
    when (design) {
        KnightDesign.SWORN_BLADE -> drawSwornBlade(center, radius, bodyColor)
        KnightDesign.BERSERKER -> drawBerserker(center, radius)
        KnightDesign.BATTLEMAGE -> drawBattlemage(center, radius)
        KnightDesign.GUNNER -> drawGunner(center, radius)
    }
}

// --- Design 1: Sworn Blade — helmet, shield body, held sword. The original/default look. ---

private fun DrawScope.drawSwornBlade(center: Offset, radius: Float, bodyColor: Color) {
    groundShadow(Offset(center.x, center.y + radius * 1.05f), radius * 0.95f, radius * 0.22f)
    glowHalo(center, radius * 2.1f, bodyColor, alpha = 0.3f)

    drawPaintedShield(center = Offset(center.x, center.y + radius * 0.32f), radius = radius * 0.82f, color = bodyColor)
    drawHelmet(center = Offset(center.x, center.y - radius * 0.62f), radius = radius * 0.5f)

    val bladeCenter = Offset(center.x + radius * 1.05f, center.y + radius * 0.55f)
    rotate(degrees = BLADE_ANGLE_DEGREES, pivot = bladeCenter) {
        drawPaintedBlade(center = bladeCenter, radius = radius * 0.62f, lengthRatio = 2.3f, bladeColor = BLADE_COLOR)
    }
}

private fun DrawScope.drawPaintedShield(center: Offset, radius: Float, color: Color) {
    val height = radius * 1.15f
    val path = Path().apply {
        moveTo(center.x - radius, center.y - height * 0.5f)
        lineTo(center.x - radius, center.y - height * 0.1f)
        lineTo(center.x, center.y + height * 0.6f)
        lineTo(center.x + radius, center.y - height * 0.1f)
        lineTo(center.x + radius, center.y - height * 0.5f)
        lineTo(center.x, center.y - height * 0.8f)
        close()
    }
    paintedPath(path, color, center, radius)
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(center.x - radius * 0.4f, center.y - height * 0.3f),
        end = Offset(center.x - radius * 0.1f, center.y - height * 0.5f),
        strokeWidth = radius * 0.12f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawPaintedBlade(center: Offset, radius: Float, lengthRatio: Float, bladeColor: Color) {
    val tipY = center.y - radius * lengthRatio
    val shoulderY = center.y - radius * 0.35f
    val bladeHalfWidth = radius * 0.26f

    val bladePath = Path().apply {
        moveTo(center.x, tipY)
        lineTo(center.x + bladeHalfWidth, shoulderY)
        lineTo(center.x, shoulderY + radius * 0.16f)
        lineTo(center.x - bladeHalfWidth, shoulderY)
        close()
    }
    paintedPath(bladePath, bladeColor, Offset(center.x, (tipY + shoulderY) / 2f), radius * 0.9f, outlineWidth = 2f)
    drawLine(Color.White.copy(alpha = 0.55f), Offset(center.x, tipY + radius * 0.25f), Offset(center.x, shoulderY), strokeWidth = radius * 0.07f, cap = StrokeCap.Round)

    val guardY = shoulderY + radius * 0.2f
    drawLine(color = PAINT_OUTLINE, start = Offset(center.x - radius * 0.5f, guardY), end = Offset(center.x + radius * 0.5f, guardY), strokeWidth = radius * 0.2f, cap = StrokeCap.Round)
    drawLine(color = HELMET_COLOR, start = Offset(center.x - radius * 0.46f, guardY), end = Offset(center.x + radius * 0.46f, guardY), strokeWidth = radius * 0.13f, cap = StrokeCap.Round)

    val gripBottom = center.y + radius * 0.55f
    drawLine(color = GRIP_COLOR_KNIGHT, start = Offset(center.x, guardY + radius * 0.08f), end = Offset(center.x, gripBottom), strokeWidth = radius * 0.22f, cap = StrokeCap.Round)

    val pommelCenter = Offset(center.x, gripBottom + radius * 0.12f)
    paintedCircle(pommelCenter, radius * 0.16f, Color(0xFFFFC23D), outlineWidth = 1.5f)
}

private fun DrawScope.drawHelmet(center: Offset, radius: Float) {
    val domePath = Path().apply {
        addArc(androidx.compose.ui.geometry.Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius), 180f, 180f)
        lineTo(center.x + radius, center.y + radius * 0.55f)
        lineTo(center.x - radius, center.y + radius * 0.55f)
        close()
    }
    paintedPath(domePath, HELMET_COLOR, Offset(center.x, center.y - radius * 0.1f), radius)

    val plumePath = Path().apply {
        moveTo(center.x, center.y - radius * 1.05f)
        lineTo(center.x - radius * 0.22f, center.y - radius * 0.5f)
        lineTo(center.x + radius * 0.22f, center.y - radius * 0.5f)
        close()
    }
    paintedPath(plumePath, PLUME_COLOR, Offset(center.x, center.y - radius * 0.8f), radius * 0.5f, outlineWidth = 2f)

    drawLine(
        color = VISOR_COLOR,
        start = Offset(center.x - radius * 0.42f, center.y + radius * 0.2f),
        end = Offset(center.x + radius * 0.42f, center.y + radius * 0.2f),
        strokeWidth = radius * 0.2f,
        cap = StrokeCap.Round
    )
    drawCircle(color = Color(0xFF7CF3FF), radius = radius * 0.08f, center = Offset(center.x - radius * 0.22f, center.y + radius * 0.2f))
    drawCircle(color = Color(0xFF7CF3FF), radius = radius * 0.08f, center = Offset(center.x + radius * 0.22f, center.y + radius * 0.2f))
}

// --- Design 2: Berserker — no helmet, wild hair, war paint, two-handed axe raised overhead. ---

private val BERSERKER_SKIN = Color(0xFFC48958)
private val BERSERKER_AXE_HEAD = Color(0xFFB0BEC5)

private fun DrawScope.drawBerserker(center: Offset, radius: Float) {
    groundShadow(Offset(center.x, center.y + radius * 0.95f), radius * 0.85f, radius * 0.2f)
    glowHalo(center, radius * 1.9f, Color(0xFFE53935), alpha = 0.2f)

    val torsoPath = Path().apply {
        moveTo(center.x - radius * 0.95f, center.y - radius * 0.15f)
        lineTo(center.x - radius * 0.5f, center.y + radius * 0.85f)
        lineTo(center.x + radius * 0.5f, center.y + radius * 0.85f)
        lineTo(center.x + radius * 0.95f, center.y - radius * 0.15f)
        lineTo(center.x + radius * 0.5f, center.y - radius * 0.3f)
        lineTo(center.x - radius * 0.5f, center.y - radius * 0.3f)
        close()
    }
    paintedPath(torsoPath, BERSERKER_SKIN, Offset(center.x, center.y + radius * 0.2f), radius)

    paintedRect(
        topLeft = Offset(center.x - radius * 0.55f, center.y + radius * 0.55f),
        size = Size(radius * 1.1f, radius * 0.18f),
        base = Color(0xFF4E342E),
        outlineWidth = 1.5f
    )

    val paintColor = Color(0xFF2E2E2E)
    listOf(-0.2f, 0.05f, 0.3f).forEach { t ->
        drawLine(
            color = paintColor,
            start = Offset(center.x + t * radius - radius * 0.15f, center.y - radius * 0.1f),
            end = Offset(center.x + t * radius + radius * 0.15f, center.y + radius * 0.35f),
            strokeWidth = radius * 0.06f
        )
    }

    val headCenter = Offset(center.x, center.y - radius * 0.55f)
    paintedCircle(headCenter, radius * 0.32f, BERSERKER_SKIN, outlineWidth = 2f)

    val beardPath = Path().apply {
        moveTo(headCenter.x - radius * 0.3f, headCenter.y + radius * 0.1f)
        quadraticBezierTo(headCenter.x, headCenter.y + radius * 0.65f, headCenter.x + radius * 0.3f, headCenter.y + radius * 0.1f)
        close()
    }
    paintedPath(beardPath, Color(0xFF5D4037), headCenter, radius * 0.4f, outlineWidth = 1.5f)

    listOf(-1f, -0.3f, 0.5f).forEach { t ->
        val spikePath = Path().apply {
            moveTo(headCenter.x + t * radius * 0.3f, headCenter.y - radius * 0.22f)
            lineTo(headCenter.x + t * radius * 0.3f - radius * 0.1f, headCenter.y - radius * 0.65f - kotlin.math.abs(t) * radius * 0.1f)
            lineTo(headCenter.x + t * radius * 0.3f + radius * 0.1f, headCenter.y - radius * 0.22f)
            close()
        }
        paintedPath(spikePath, Color(0xFF3E2723), headCenter, radius * 0.35f, outlineWidth = 1f)
    }

    drawLine(Color(0xFF1A1A1A), Offset(headCenter.x - radius * 0.18f, headCenter.y - radius * 0.08f), Offset(headCenter.x - radius * 0.04f, headCenter.y - radius * 0.02f), strokeWidth = 2f)
    drawLine(Color(0xFF1A1A1A), Offset(headCenter.x + radius * 0.18f, headCenter.y - radius * 0.08f), Offset(headCenter.x + radius * 0.04f, headCenter.y - radius * 0.02f), strokeWidth = 2f)

    drawPaintedAxe(center = Offset(center.x + radius * 0.15f, center.y - radius * 1.35f), radius = radius * 0.85f, lengthRatio = 1.9f, headColor = BERSERKER_AXE_HEAD)
}

/** Haft + curved crescent axe-head, painted — used by the Berserker's two-handed axe. */
private fun DrawScope.drawPaintedAxe(center: Offset, radius: Float, lengthRatio: Float, headColor: Color) {
    val handleTop = center.y - radius * lengthRatio * 0.5f
    val handleBottom = center.y + radius * 0.6f
    drawLine(color = GRIP_COLOR_KNIGHT, start = Offset(center.x, handleTop), end = Offset(center.x, handleBottom), strokeWidth = radius * 0.16f, cap = StrokeCap.Round)

    val headCenter = Offset(center.x + radius * 0.1f, handleTop)
    val headRadius = radius * 0.6f
    val headPath = Path().apply {
        moveTo(headCenter.x, headCenter.y - headRadius * 0.9f)
        quadraticBezierTo(headCenter.x + headRadius * 1.5f, headCenter.y - headRadius * 1.1f, headCenter.x + headRadius * 1.3f, headCenter.y + headRadius * 0.1f)
        quadraticBezierTo(headCenter.x + headRadius * 0.6f, headCenter.y + headRadius * 0.15f, headCenter.x, headCenter.y + headRadius * 0.6f)
        close()
    }
    paintedPath(headPath, headColor, headCenter, headRadius)
    drawLine(Color.White.copy(alpha = 0.5f), Offset(headCenter.x + headRadius * 0.2f, headCenter.y - headRadius * 0.4f), Offset(headCenter.x + headRadius * 0.8f, headCenter.y - headRadius * 0.1f), strokeWidth = headRadius * 0.12f, cap = StrokeCap.Round)
}

// --- Design 3: Battlemage — hooded robe, glowing orb-staff. ---

private val ROBE_COLOR = Color(0xFF5E35B1)
private val HOOD_COLOR = Color(0xFF4527A0)
private val ORB_COLOR = Color(0xFF80DEEA)

private fun DrawScope.drawBattlemage(center: Offset, radius: Float) {
    groundShadow(Offset(center.x, center.y + radius * 1.0f), radius * 0.9f, radius * 0.2f)
    glowHalo(center, radius * 2f, ORB_COLOR, alpha = 0.28f)

    val robePath = Path().apply {
        moveTo(center.x, center.y - radius * 0.15f)
        lineTo(center.x - radius * 0.85f, center.y + radius * 0.95f)
        lineTo(center.x + radius * 0.85f, center.y + radius * 0.95f)
        close()
    }
    paintedPath(robePath, ROBE_COLOR, Offset(center.x, center.y + radius * 0.4f), radius)
    drawLine(
        color = Color(0xFFB39DDB),
        start = Offset(center.x - radius * 0.85f, center.y + radius * 0.95f),
        end = Offset(center.x + radius * 0.85f, center.y + radius * 0.95f),
        strokeWidth = 2f
    )

    val hoodCenterY = center.y - radius * 0.4f
    val hoodPath = Path().apply {
        moveTo(center.x, hoodCenterY - radius * 0.95f)
        quadraticBezierTo(center.x - radius * 0.55f, hoodCenterY - radius * 0.1f, center.x - radius * 0.4f, hoodCenterY + radius * 0.35f)
        lineTo(center.x + radius * 0.4f, hoodCenterY + radius * 0.35f)
        quadraticBezierTo(center.x + radius * 0.55f, hoodCenterY - radius * 0.1f, center.x, hoodCenterY - radius * 0.95f)
        close()
    }
    paintedPath(hoodPath, HOOD_COLOR, Offset(center.x, hoodCenterY - radius * 0.2f), radius * 0.8f)

    drawOval(
        color = Color(0xFF1A1A1A),
        topLeft = Offset(center.x - radius * 0.3f, hoodCenterY + radius * 0.1f - radius * 0.28f),
        size = Size(radius * 0.6f, radius * 0.56f)
    )
    drawCircle(color = ORB_COLOR, radius = radius * 0.07f, center = Offset(center.x - radius * 0.12f, hoodCenterY + radius * 0.08f))
    drawCircle(color = ORB_COLOR, radius = radius * 0.07f, center = Offset(center.x + radius * 0.12f, hoodCenterY + radius * 0.08f))

    val staffBase = Offset(center.x + radius * 1.05f, center.y + radius * 0.9f)
    val staffTop = Offset(center.x + radius * 0.85f, center.y - radius * 0.55f)
    drawLine(color = GRIP_COLOR_KNIGHT, start = staffBase, end = staffTop, strokeWidth = radius * 0.1f, cap = StrokeCap.Round)
    glowHalo(staffTop, radius * 0.5f, ORB_COLOR, alpha = 0.55f)
    paintedCircle(staffTop, radius * 0.18f, ORB_COLOR, outlineWidth = 1.5f)
}

// --- Design 4: Gunner — tactical helmet, flak vest, machine gun. Deliberately anachronistic. ---

private val VEST_COLOR = Color(0xFF6D7A5C)
private val GUNNER_HELMET_COLOR = Color(0xFF556052)
private val GUNMETAL = Color(0xFF37474F)

private fun DrawScope.drawGunner(center: Offset, radius: Float) {
    groundShadow(Offset(center.x, center.y + radius * 0.98f), radius * 0.85f, radius * 0.2f)

    val vestPath = Path().apply {
        moveTo(center.x - radius * 0.6f, center.y - radius * 0.2f)
        lineTo(center.x - radius * 0.68f, center.y + radius * 0.9f)
        lineTo(center.x + radius * 0.68f, center.y + radius * 0.9f)
        lineTo(center.x + radius * 0.6f, center.y - radius * 0.2f)
        close()
    }
    paintedPath(vestPath, VEST_COLOR, Offset(center.x, center.y + radius * 0.35f), radius)

    val panelColor = Color(0xFF4A5540)
    drawLine(panelColor, Offset(center.x, center.y - radius * 0.15f), Offset(center.x, center.y + radius * 0.85f), strokeWidth = 1.5f)
    drawRectOutline(panelColor, Offset(center.x - radius * 0.42f, center.y + radius * 0.15f), Size(radius * 0.32f, radius * 0.32f))
    drawRectOutline(panelColor, Offset(center.x + radius * 0.1f, center.y + radius * 0.15f), Size(radius * 0.32f, radius * 0.32f))

    val headCenter = Offset(center.x, center.y - radius * 0.55f)
    val helmetPath = Path().apply {
        addArc(androidx.compose.ui.geometry.Rect(headCenter.x - radius * 0.4f, headCenter.y - radius * 0.4f, headCenter.x + radius * 0.4f, headCenter.y + radius * 0.4f), 180f, 180f)
        lineTo(headCenter.x + radius * 0.4f, headCenter.y + radius * 0.25f)
        lineTo(headCenter.x - radius * 0.4f, headCenter.y + radius * 0.25f)
        close()
    }
    paintedPath(helmetPath, GUNNER_HELMET_COLOR, headCenter, radius * 0.4f, outlineWidth = 2f)

    drawRect(
        color = Color(0xFF263238),
        topLeft = Offset(center.x - radius * 0.36f, headCenter.y + radius * 0.02f),
        size = Size(radius * 0.72f, radius * 0.16f)
    )
    drawCircle(color = Color(0xFF80DEEA), radius = radius * 0.06f, center = Offset(center.x - radius * 0.16f, headCenter.y + radius * 0.1f))
    drawCircle(color = Color(0xFF80DEEA), radius = radius * 0.06f, center = Offset(center.x + radius * 0.16f, headCenter.y + radius * 0.1f))

    // machine gun: receiver/barrel + stock + curved magazine, held level to the side
    val gunOrigin = Offset(center.x + radius * 0.55f, center.y + radius * 0.35f)
    paintedRect(Offset(gunOrigin.x, gunOrigin.y - radius * 0.1f), Size(radius * 0.95f, radius * 0.22f), GUNMETAL, outlineWidth = 1.5f)
    paintedRect(Offset(gunOrigin.x - radius * 0.3f, gunOrigin.y - radius * 0.05f), Size(radius * 0.3f, radius * 0.12f), GUNMETAL, outlineWidth = 1.5f)

    val magazinePath = Path().apply {
        moveTo(gunOrigin.x + radius * 0.28f, gunOrigin.y + radius * 0.12f)
        quadraticBezierTo(gunOrigin.x + radius * 0.22f, gunOrigin.y + radius * 0.5f, gunOrigin.x + radius * 0.4f, gunOrigin.y + radius * 0.6f)
        lineTo(gunOrigin.x + radius * 0.5f, gunOrigin.y + radius * 0.5f)
        quadraticBezierTo(gunOrigin.x + radius * 0.42f, gunOrigin.y + radius * 0.2f, gunOrigin.x + radius * 0.44f, gunOrigin.y + radius * 0.12f)
        close()
    }
    paintedPath(magazinePath, Color(0xFF263238), gunOrigin, radius * 0.4f, outlineWidth = 1.5f)
}

private fun DrawScope.drawRectOutline(color: Color, topLeft: Offset, size: Size) {
    drawRect(color = color, topLeft = topLeft, size = size, style = Stroke(width = 1.5f))
}
