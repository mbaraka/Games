package com.baraka.game.legionlanes.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.floor
import kotlin.math.sin

/**
 * The pseudo-3D camera. World x is in lane units (lanes at -1, 0, +1), y is depth (0 = squad line,
 * 1 = horizon). Things shrink towards the horizon with a simple perspective divide.
 */
internal class Cam(val w: Float, val h: Float) {
    val horizon = h * 0.2f
    val line = h * 0.8f
    /** Pixels per lane at the squad line. */
    val laneW = w * 0.33f
    private val sFar = 1f / (1f + K)

    fun s(y: Float): Float = 1f / (1f + K * y)
    fun sy(y: Float): Float {
        val s = 1f / (1f + K * y)
        return line - (line - horizon) * (1f - s) / (1f - sFar)
    }
    fun sx(x: Float, y: Float): Float = w / 2f + x * laneW / (1f + K * y)

    /** World x for a screen x at the squad line (touch input). */
    fun worldX(px: Float): Float = (px - w / 2f) / laneW

    companion object { const val K = 1.3f }
}

internal fun rnd(n: Double): Double {
    val x = sin(n * 127.1) * 43758.5453
    return x - floor(x)
}

/** Static sky, mountains, castle, ground and road, drawn once at the screen's size. */
internal fun buildBackdrop(cam: Cam): ImageBitmap {
    val w = cam.w.toInt(); val h = cam.h.toInt()
    val img = ImageBitmap(w, h)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(img), Size(cam.w, cam.h)) {
        val p = Pen(this)
        val hz = cam.horizon.toDouble(); val W = cam.w.toDouble(); val H = cam.h.toDouble()
        p.rect(0.0, 0.0, W, hz + 12, 0.0, p.lg(0.0, 0.0, 0.0, hz + 10, 0.0 to "#0a0c26", 0.45 to "#32185c", 0.8 to "#a63f6a", 1.0 to "#ff9d6b"))
        p.glow(W * 0.74, hz * 0.42, 70.0 * W / 420.0, "#ffdcaa", 0.35)
        p.ell(W * 0.74, hz * 0.42, 24.0 * W / 420.0, 24.0 * W / 420.0, p.rg(W * 0.74 - 6, hz * 0.42 - 6, 28.0 * W / 420.0, 0.0 to "#fffbe8", 1.0 to "#f2d9a8"))
        val layers = arrayOf(Triple(0.0, 0.16, "#3a2260"), Triple(40.0, 0.11, "#241448"))
        val bases = doubleArrayOf(0.0, 0.03)
        for ((li, L) in layers.withIndex()) {
            p.shape(L.third) {
                m(0.0, hz + 4)
                var x = 0.0
                while (x <= W + 14) { l(x, hz - (bases[li] + L.second * (0.3 + 0.7 * rnd(x * 0.07 + L.first))) * H * 0.9); x += W / 30.0 }
                l(W, hz + 4); close()
            }
        }
        // castle silhouette
        p.rect(W * 0.43, hz - 34 * W / 420.0, W * 0.14, 36 * W / 420.0, 0.0, "#1a0e38")
        for (dx in doubleArrayOf(0.43, 0.49, 0.55)) p.rect(W * dx, hz - 48 * W / 420.0, W * 0.02, 16 * W / 420.0, 0.0, "#1a0e38")
        p.poly(W * 0.49, hz - 48 * W / 420.0, W * 0.5, hz - 64 * W / 420.0, W * 0.51, hz - 48 * W / 420.0, fill = "#1a0e38")
        for (dx in doubleArrayOf(0.46, 0.52)) p.ell(W * dx, hz - 18 * W / 420.0, 1.8 * W / 420.0, 2.6 * W / 420.0, "#ffcf70")
        // ground beyond the road
        p.rect(0.0, hz, W, H - hz, 0.0, p.lg(0.0, hz, 0.0, H, 0.0 to "#2b1b46", 1.0 to "#10091f"))
        // road
        fun road(x0: Float, x1: Float, fill: Any) = p.poly(
            cam.sx(x0, 1f).toDouble(), cam.sy(1f).toDouble(), cam.sx(x1, 1f).toDouble(), cam.sy(1f).toDouble(),
            cam.sx(x1, -0.5f).toDouble(), cam.sy(-0.5f).toDouble(), cam.sx(x0, -0.5f).toDouble(), cam.sy(-0.5f).toDouble(), fill = fill
        )
        road(-1.5f, 1.5f, p.lg(0.0, hz, 0.0, H, 0.0 to "#6b5a86", 0.3 to "#3d3358", 1.0 to "#1c1630"))
        road(-1.5f, -0.5f, p.lg(0.0, hz, 0.0, H, 0.0 to colA("#50aaff", 0.30), 1.0 to colA("#286ee6", 0.22)))
        road(0.5f, 1.5f, p.lg(0.0, hz, 0.0, H, 0.0 to colA("#ffc846", 0.30), 1.0 to colA("#ff961e", 0.20)))
        for (s in floatArrayOf(-1f, 1f)) {
            val a = s * 1.5f; val b = s * 1.58f
            p.poly(cam.sx(a, 1f).toDouble(), cam.sy(1f).toDouble(), cam.sx(b, 1f).toDouble(), cam.sy(1f).toDouble(), cam.sx(b, -0.5f).toDouble(), cam.sy(-0.5f).toDouble(), cam.sx(a, -0.5f).toDouble(), cam.sy(-0.5f).toDouble(), fill = "#9a8fb8")
            val c = s * 1.52f
            p.poly(cam.sx(a, 1f).toDouble(), cam.sy(1f).toDouble(), cam.sx(c, 1f).toDouble(), cam.sy(1f).toDouble(), cam.sx(c, -0.5f).toDouble(), cam.sy(-0.5f).toDouble(), cam.sx(a, -0.5f).toDouble(), cam.sy(-0.5f).toDouble(), fill = colA("#ffffff", 0.4))
        }
    }
    return img
}

/** Foreground haze at the horizon and the dark vignette, drawn over everything in the world. */
internal fun buildOverlay(cam: Cam): ImageBitmap {
    val w = cam.w.toInt(); val h = cam.h.toInt()
    val img = ImageBitmap(w, h)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(img), Size(cam.w, cam.h)) {
        val p = Pen(this)
        val hz = cam.horizon.toDouble()
        p.rect(0.0, hz - 20, cam.w.toDouble(), 90.0, 0.0, p.lg(0.0, hz - 20, 0.0, hz + 70, 0.0 to colA("#ffaa82", 0.0), 0.35 to colA("#ffaa82", 0.35), 1.0 to colA("#281446", 0.0)))
        val cx = cam.w / 2.0; val cy = cam.h * 0.55
        p.rect(0.0, 0.0, cam.w.toDouble(), cam.h.toDouble(), 0.0, androidx.compose.ui.graphics.Brush.radialGradient(
            0f to androidx.compose.ui.graphics.Color.Transparent, 0.45f to androidx.compose.ui.graphics.Color.Transparent, 1f to colA("#05030f", 0.6),
            center = Offset(cx.toFloat(), cy.toFloat()), radius = cam.h * 0.78f))
    }
    return img
}
