package com.baraka.game.legionlanes.render

import android.graphics.Color as AColor
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform

internal const val OUT = "#120d1f"
internal const val TAU = 6.283185307179586

internal fun col(s: String): Color {
    if (s.length == 4) { // #rgb
        val r = s.substring(1, 2); val g = s.substring(2, 3); val b = s.substring(3, 4)
        return Color(AColor.parseColor("#$r$r$g$g$b$b"))
    }
    return Color(AColor.parseColor(s))
}

internal fun colA(s: String, a: Double): Color = col(s).copy(alpha = a.toFloat().coerceIn(0f, 1f))

private fun toColor(v: Any): Color = when (v) {
    is Color -> v
    is String -> col(v)
    else -> error("bad colour $v")
}

private fun brushOf(v: Any?): Brush? = when (v) {
    null -> null
    is Brush -> v
    is Color -> SolidColor(v)
    is String -> SolidColor(col(v))
    else -> null
}

/**
 * A tiny 2D drawing kit that works in the art's own units (a hero is ~1 unit tall). All art in render/
 * is written against this and baked once into bitmaps by [LaneAtlas], so allocation here is fine: none
 * of it runs per frame. Colours may be hex strings, [Color]s or [Brush]es.
 */
internal class Pen(val s: DrawScope) {
    private val path = Path()
    private fun f(d: Double) = d.toFloat()

    fun lg(x0: Double, y0: Double, x1: Double, y1: Double, vararg st: Pair<Double, Any>): Brush {
        val arr = Array(st.size) { f(st[it].first) to toColor(st[it].second) }
        return Brush.linearGradient(*arr, start = Offset(f(x0), f(y0)), end = Offset(f(x1), f(y1)))
    }

    fun rg(x: Double, y: Double, r: Double, vararg st: Pair<Double, Any>): Brush {
        val arr = Array(st.size) { f(st[it].first) to toColor(st[it].second) }
        return Brush.radialGradient(*arr, center = Offset(f(x), f(y)), radius = f(r))
    }

    fun ell(x: Double, y: Double, rx: Double, ry: Double, fill: Any? = null, stroke: Any? = null, lw: Double = 0.02, rot: Double = 0.0) {
        val tl = Offset(f(x - rx), f(y - ry))
        val sz = Size(f(2 * rx), f(2 * ry))
        val go: DrawScope.() -> Unit = {
            brushOf(fill)?.let { drawOval(it, tl, sz) }
            if (stroke != null) drawOval(brushOf(stroke)!!, tl, sz, style = Stroke(f(lw)))
        }
        if (rot != 0.0) s.rotate(Math.toDegrees(rot).toFloat(), Offset(f(x), f(y)), go) else s.go()
    }

    fun rect(x: Double, y: Double, w: Double, h: Double, r: Double = 0.0, fill: Any? = null, stroke: Any? = null, lw: Double = 0.02) {
        val tl = Offset(f(x), f(y)); val sz = Size(f(w), f(h)); val cr = CornerRadius(f(r))
        brushOf(fill)?.let { s.drawRoundRect(it, tl, sz, cr) }
        if (stroke != null) s.drawRoundRect(brushOf(stroke)!!, tl, sz, cr, style = Stroke(f(lw)))
    }

    inner class PB {
        fun m(x: Double, y: Double) = path.moveTo(f(x), f(y))
        fun l(x: Double, y: Double) = path.lineTo(f(x), f(y))
        fun q(cx: Double, cy: Double, x: Double, y: Double) = path.quadraticBezierTo(f(cx), f(cy), f(x), f(y))
        fun b(x1: Double, y1: Double, x2: Double, y2: Double, x: Double, y: Double) = path.cubicTo(f(x1), f(y1), f(x2), f(y2), f(x), f(y))
        fun close() = path.close()
    }

    private val pb = PB()

    /** Fill and/or outline an arbitrary path. Open paths are filled as if closed, like canvas. */
    fun shape(fill: Any? = null, stroke: Any? = null, lw: Double = 0.02, build: PB.() -> Unit) {
        path.reset()
        pb.build()
        brushOf(fill)?.let { s.drawPath(path, it) }
        if (stroke != null) s.drawPath(path, brushOf(stroke)!!, style = Stroke(f(lw), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    /** Stroke-only path. */
    fun line(color: Any, lw: Double, build: PB.() -> Unit) = shape(null, color, lw, build)

    fun poly(vararg p: Double, fill: Any? = null, stroke: Any? = null, lw: Double = 0.02) {
        shape(fill, stroke, lw) {
            m(p[0], p[1])
            var i = 2
            while (i < p.size) { l(p[i], p[i + 1]); i += 2 }
            close()
        }
    }

    fun glow(x: Double, y: Double, r: Double, c: Color, a: Double) {
        val center = Offset(f(x), f(y))
        val brush = Brush.radialGradient(0f to c.copy(alpha = f(a).coerceIn(0f, 1f)), 1f to c.copy(alpha = 0f), center = center, radius = f(r))
        s.drawCircle(brush, f(r), center)
    }

    fun glow(x: Double, y: Double, r: Double, hex: String, a: Double) = glow(x, y, r, col(hex), a)

    fun shadow(x: Double, y: Double, rx: Double, ry: Double, a: Double) {
        s.withTransform({ translate(f(x), f(y)); scale(1f, f(ry / rx), Offset.Zero) }) {
            drawCircle(Brush.radialGradient(0f to Color.Black.copy(alpha = f(a)), 1f to Color.Transparent, center = Offset.Zero, radius = f(rx)), f(rx), Offset.Zero)
        }
    }

    fun eye(x: Double, y: Double, r: Double, look: Double, pupil: String = "#1a1226") {
        ell(x, y, r, r * 1.1, "#ffffff", OUT, r * 0.22)
        ell(x + look * r * 0.3, y + r * 0.1, r * 0.55, r * 0.62, pupil)
        ell(x + look * r * 0.3 - r * 0.18, y - r * 0.15, r * 0.2, r * 0.2, "#ffffff")
    }

    fun xf(tx: Double, ty: Double, sc: Double = 1.0, rot: Double = 0.0, block: Pen.() -> Unit) {
        s.withTransform({
            translate(f(tx), f(ty))
            if (rot != 0.0) rotate(Math.toDegrees(rot).toFloat(), Offset.Zero)
            scale(f(sc), f(sc), Offset.Zero)
        }) { this@Pen.block() }
    }
}
