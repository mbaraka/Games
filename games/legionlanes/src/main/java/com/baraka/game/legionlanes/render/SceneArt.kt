package com.baraka.game.legionlanes.render

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb

/*
 * Gates and walls are drawn in "gate units": 100 units = one lane-wide gate, origin at the bottom centre,
 * y up is negative. Dynamic parts (scanlines, numbers, icons) are added at runtime by LaneRenderer.
 */

internal val GATE_BOUNDS = floatArrayOf(-62f, -104f, 62f, 14f)
internal val WALL_BOUNDS = floatArrayOf(-58f, -64f, 58f, 16f)

/** The static frame of a gate: ground glow, translucent field, stone posts with crystals, banner. */
/** [style]: 0 recruit (blue), 1 weapon (gold), 2 multiply (purple), 3 trap (red). */
internal fun Pen.gateFrame(style: Int) {
    val rgb = when (style) { 0 -> "#3caaff"; 1 -> "#ffbe32"; 2 -> "#a35cff"; else -> "#ff3c3c" }
    val light = when (style) { 0 -> "#bfe6ff"; 1 -> "#fff0b0"; 2 -> "#e2ccff"; else -> "#ffc4c4" }
    val dark = when (style) { 0 -> "#0e3a78"; 1 -> "#6b4300"; 2 -> "#3a1478"; else -> "#780e0e" }
    val label = when (style) { 0 -> "RECRUIT"; 1 -> "UPGRADE"; 2 -> "MULTIPLY"; else -> "TRAP" }
    val accent = when (style) { 0 -> "#58b8ff"; 1 -> "#ffc23d"; 2 -> "#c79bff"; else -> "#ff6b6b" }
    glow(0.0, -4.0, 62.0, rgb, 0.5)
    rect(-43.0, -64.0, 86.0, 62.0, 0.0, lg(0.0, -66.0, 0.0, 0.0, 0.0 to colA(rgb, 0.1), 1.0 to colA(rgb, 0.55)))
    rect(-43.0, -64.0, 86.0, 62.0, 0.0, null, colA(rgb, 0.9), 1.5)
    for (s in intArrayOf(-1, 1)) {
        val k = s.toDouble()
        rect(k * 46 - 6, -72.0, 12.0, 74.0, 3.0, lg(k * 38, 0.0, k * 54, 0.0, 0.0 to "#5b6584", 0.5 to "#9aa5c4", 1.0 to "#454e6a"), OUT, 2.5)
        rect(k * 46 - 4, -70.0, 3.0, 70.0, 0.0, colA("#ffffff", 0.18))
        glow(k * 46, -80.0, 16.0, rgb, 0.7)
        poly(k * 46, -92.0, k * 46 + 6, -82.0, k * 46, -72.0, k * 46 - 6, -82.0, fill = light, stroke = dark, lw = 2.0)
    }
    rect(-52.0, -76.0, 104.0, 12.0, 4.0, lg(0.0, -76.0, 0.0, -64.0, 0.0 to "#7a86a8", 1.0 to "#454e6a"), OUT, 2.5)
    val paint = Paint().apply {
        isAntiAlias = true; color = col(accent).toArgb()
        textSize = 8f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
    }
    s.drawContext.canvas.nativeCanvas.drawText(label, 0f, -67f, paint)
}

/** A stone wall block. [crack] 0..3 adds cracks cumulatively. The hit counter is drawn at runtime. */
internal fun Pen.wallFrame(crack: Int) {
    shadow(0.0, 0.0, 54.0, 9.0, 0.5)
    poly(-44.0, -42.0, 44.0, -42.0, 38.0, -52.0, -38.0, -52.0, fill = lg(0.0, -52.0, 0.0, -42.0, 0.0 to "#b7b0c8", 1.0 to "#8f89a6"), stroke = OUT, lw = 2.5)
    rect(-44.0, -42.0, 88.0, 42.0, 2.0, lg(0.0, -42.0, 0.0, 0.0, 0.0 to "#8c86a3", 1.0 to "#4e4a63"), OUT, 3.0)
    for (r in 0 until 4) {
        val y = -42.0 + r * 10.5
        val off = if (r % 2 == 1) 0.0 else 11.0
        line(colA("#140e22", 0.7), 1.6) { m(-44.0, y); l(44.0, y) }
        var x = -44.0 + off
        while (x < 44.0) { line(colA("#140e22", 0.7), 1.6) { m(x, y); l(x, y + 10.5) }; x += 22.0 }
        rect(-44.0, y + 1, 88.0, 2.0, 0.0, colA("#ffffff", 0.1))
    }
    val c = colA("#0f0a1c", 0.9)
    if (crack >= 1) line(c, 2.0) { m(-30.0, -42.0); l(-24.0, -30.0); l(-31.0, -20.0); l(-26.0, -8.0) }
    if (crack >= 2) {
        line(c, 2.0) { m(26.0, -42.0); l(20.0, -32.0); l(28.0, -22.0); l(22.0, -12.0); l(27.0, 0.0) }
        line(c, 2.0) { m(-8.0, -42.0); l(-2.0, -30.0); l(-10.0, -20.0) }
    }
    if (crack >= 3) line(c, 2.0) { m(8.0, -30.0); l(14.0, -18.0); l(5.0, -8.0) }
}

internal val TREE_BOUNDS = floatArrayOf(-0.45f, -1.2f, 0.45f, 0.12f)
internal fun Pen.treeArt(variant: Int) {
    val a = if (variant == 0) "#2e7a6a" else "#3b6a8a"
    val b = if (variant == 0) "#123c3a" else "#14304a"
    shadow(0.0, 0.0, 0.3, 0.06, 0.4)
    for (q in 0 until 3) {
        val d = q.toDouble()
        poly(-0.3 + d * 0.05, -0.3 * d - 0.1, 0.0, -0.3 * d - 0.6, 0.3 - d * 0.05, -0.3 * d - 0.1, fill = lg(0.0, -0.3 * d - 0.6, 0.0, -0.3 * d, 0.0 to a, 1.0 to b), stroke = "#06201f", lw = 0.02)
    }
    rect(-0.03, -0.1, 0.06, 0.12, 0.0, "#3a2210")
}

internal val TORCH_BOUNDS = floatArrayOf(-0.2f, -0.95f, 0.2f, 0.1f)
internal fun Pen.torchArt() {
    shadow(0.0, 0.0, 0.14, 0.04, 0.5)
    rect(-0.05, -0.5, 0.1, 0.5, 0.0, lg(-0.05, 0.0, 0.05, 0.0, 0.0 to "#7a7290", 1.0 to "#3a3450"), OUT, 0.015)
    rect(-0.08, -0.56, 0.16, 0.08, 0.02, "#4a4560", OUT, 0.015)
}

internal val GLOW_BOUNDS = floatArrayOf(-1f, -1f, 1f, 1f)
