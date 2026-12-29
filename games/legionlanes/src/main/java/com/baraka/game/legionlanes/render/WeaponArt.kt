package com.baraka.game.legionlanes.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val GOLD_A = "#fff0a0"
private const val GOLD_B = "#ffc23d"
private const val GOLD_C = "#b9791a"

/** Bounds (units) the weapon icons are baked into: grip at (0,0), blade pointing up. */
internal val WEAPON_BOUNDS = floatArrayOf(-0.6f, -1.85f, 0.6f, 0.2f)

/** Draws weapon [i] (Weapon ordinal) with its grip at the origin, pointing up, ~1 unit long. */
internal fun Pen.weaponArt(i: Int) {
    val steel = lg(-0.08, 0.0, 0.08, 0.0, 0.0 to "#f7fbff", 0.45 to "#b8c6da", 1.0 to "#74849e")
    val gold = lg(-0.15, 0.0, 0.15, 0.0, 0.0 to GOLD_A, 0.5 to GOLD_B, 1.0 to GOLD_C)
    when (i) {
        0 -> { // sling
            for ((w, c) in listOf(0.12 to OUT, 0.08 to "#a8733c", 0.025 to "#d9a566")) {
                line(c, w) { m(0.0, 0.0); l(0.0, -0.45); l(-0.22, -0.8); m(0.0, -0.45); l(0.22, -0.8) }
            }
            line("#f1e3c0", 0.03) { m(-0.22, -0.8); q(0.0, -0.55, 0.22, -0.8) }
            ell(0.0, -0.66, 0.09, 0.09, rg(-0.03, -0.69, 0.1, 0.0 to "#eef1f5", 1.0 to "#6f7a8a"), OUT, 0.02)
        }
        1 -> { // dagger
            poly(-0.09, -0.2, 0.09, -0.2, 0.06, -0.92, 0.0, -1.05, -0.06, -0.92, fill = steel, stroke = OUT, lw = 0.03)
            line(colA("#465a78", 0.55), 0.025) { m(0.0, -0.24); l(0.0, -0.95) }
            line(colA("#ffffff", 0.8), 0.015) { m(-0.045, -0.3); l(-0.03, -0.85) }
            rect(-0.17, -0.24, 0.34, 0.07, 0.03, gold, OUT, 0.03)
            rect(-0.045, -0.17, 0.09, 0.2, 0.03, "#5a3418", OUT, 0.03)
            ell(0.0, 0.05, 0.06, 0.05, gold, OUT, 0.025)
        }
        2 -> { // bow + arrow
            line(OUT, 0.12) { m(-0.46, -0.5); q(0.0, 0.12, 0.46, -0.5) }
            line("#a8672e", 0.08) { m(-0.46, -0.5); q(0.0, 0.12, 0.46, -0.5) }
            line("#e0a35f", 0.025) { m(-0.46, -0.5); q(0.0, 0.1, 0.46, -0.5) }
            line("#f4efe2", 0.02) { m(-0.46, -0.5); l(0.0, -0.12); l(0.46, -0.5) }
            line("#caa06a", 0.04) { m(0.0, -0.12); l(0.0, -0.92) }
            poly(0.0, -1.06, -0.07, -0.9, 0.07, -0.9, fill = "#dfe6f2", stroke = OUT, lw = 0.02)
            poly(0.0, -0.18, -0.07, -0.05, 0.0, -0.1, 0.07, -0.05, fill = "#ff5a4a", stroke = OUT, lw = 0.015)
        }
        3 -> { // sword
            poly(-0.1, -0.3, 0.1, -0.3, 0.09, -1.0, 0.0, -1.14, -0.09, -1.0, fill = steel, stroke = OUT, lw = 0.03)
            line(colA("#506482", 0.5), 0.04) { m(0.0, -0.34); l(0.0, -1.02) }
            line(colA("#ffffff", 0.85), 0.016) { m(-0.055, -0.36); l(-0.05, -0.98) }
            rect(-0.26, -0.35, 0.52, 0.09, 0.04, gold, OUT, 0.035)
            rect(-0.05, -0.26, 0.1, 0.26, 0.03, "#5a3418", OUT, 0.03)
            ell(0.0, 0.06, 0.075, 0.065, gold, OUT, 0.03)
            ell(0.0, -0.305, 0.03, 0.03, "#ff4a5e")
        }
        4 -> { // crossbow
            rect(-0.07, -0.9, 0.14, 0.95, 0.04, "#7a4a24", OUT, 0.035)
            line(OUT, 0.13) { m(-0.48, -0.45); q(0.0, -0.78, 0.48, -0.45) }
            line(steel, 0.085) { m(-0.48, -0.45); q(0.0, -0.78, 0.48, -0.45) }
            line("#f1ead8", 0.02) { m(-0.48, -0.45); l(0.0, -0.3); l(0.48, -0.45) }
            line("#c9d2e0", 0.045) { m(0.0, -0.3); l(0.0, -0.92) }
            poly(0.0, -1.08, -0.075, -0.9, 0.075, -0.9, fill = "#e8eef8", stroke = OUT, lw = 0.02)
            ell(0.0, -0.18, 0.06, 0.06, gold, OUT, 0.02)
        }
        5 -> { // axe
            rect(-0.045, -1.0, 0.09, 1.06, 0.04, "#8a5a2e", OUT, 0.035)
            for (s in intArrayOf(-1, 1)) {
                val d = s.toDouble()
                shape(lg(d * 0.04, 0.0, d * 0.5, 0.0, 0.0 to "#8d9bb3", 0.6 to "#d6e0f0", 1.0 to "#ffffff"), OUT, 0.035) {
                    m(d * 0.04, -0.95); b(d * 0.2, -1.12, d * 0.5, -1.05, d * 0.48, -0.68)
                    b(d * 0.5, -0.5, d * 0.2, -0.42, d * 0.04, -0.55); close()
                }
                line(colA("#ffffff", 0.7), 0.02) { m(d * 0.18, -0.88); q(d * 0.38, -0.82, d * 0.4, -0.68) }
            }
            ell(0.0, -0.75, 0.06, 0.06, gold, OUT, 0.02)
            rect(-0.06, -0.3, 0.12, 0.05, 0.02, gold, OUT, 0.03)
        }
        6 -> { // fire staff
            rect(-0.04, -0.85, 0.08, 0.92, 0.04, "#4a2c18", OUT, 0.035)
            rect(-0.075, -0.72, 0.15, 0.05, 0.02, gold, OUT, 0.03)
            rect(-0.075, -0.3, 0.15, 0.05, 0.02, gold, OUT, 0.03)
            glow(0.0, -1.0, 0.5, "#ff9628", 0.55)
            shape(lg(0.0, -1.3, 0.0, -0.85, 0.0 to "#fff3a0", 0.5 to "#ff9a2e", 1.0 to "#e2381a"), "#7a1a0c", 0.03) {
                m(0.0, -1.34); b(0.22, -1.12, 0.2, -0.88, 0.0, -0.82); b(-0.2, -0.88, -0.22, -1.12, 0.0, -1.34); close()
            }
            shape("#fffbd0") { m(0.0, -1.12); b(0.07, -1.02, 0.06, -0.92, 0.0, -0.9); b(-0.06, -0.92, -0.07, -1.02, 0.0, -1.12); close() }
        }
        7 -> { // thunder spear
            rect(-0.035, -1.0, 0.07, 1.06, 0.03, "#3a4a6b", OUT, 0.035)
            glow(0.0, -1.12, 0.55, "#5ac8ff", 0.55)
            poly(0.0, -1.55, 0.12, -1.1, 0.0, -0.98, -0.12, -1.1, fill = lg(-0.12, 0.0, 0.12, 0.0, 0.0 to "#bfe9ff", 0.5 to "#ffffff", 1.0 to "#58b8ff"), stroke = "#173a66", lw = 0.03)
            line(colA("#3c8ce6", 0.6), 0.02) { m(0.0, -1.5); l(0.0, -1.02) }
            line("#d8f4ff", 0.025) { m(-0.2, -0.9); l(-0.08, -1.05); l(-0.22, -1.18); l(-0.1, -1.34) }
            line("#d8f4ff", 0.025) { m(0.2, -0.88); l(0.08, -1.02); l(0.23, -1.15); l(0.1, -1.3) }
            rect(-0.09, -0.96, 0.18, 0.06, 0.02, gold, OUT, 0.03)
        }
        else -> { // star blade
            glow(0.0, -0.75, 0.9, "#ffd25a", 0.55)
            poly(-0.14, -0.34, 0.14, -0.34, 0.11, -1.25, 0.0, -1.5, -0.11, -1.25,
                fill = lg(-0.14, 0.0, 0.14, 0.0, 0.0 to "#fff7c8", 0.45 to "#ffffff", 1.0 to "#ffd35a"), stroke = "#6b4300", lw = 0.035)
            line(colA("#ffaa28", 0.7), 0.04) { m(0.0, -0.4); l(0.0, -1.3) }
            for (s in intArrayOf(-1, 1)) {
                val d = s.toDouble()
                shape(gold, "#6b4300", 0.03) {
                    m(d * 0.06, -0.32); b(d * 0.4, -0.3, d * 0.55, -0.46, d * 0.5, -0.64)
                    b(d * 0.4, -0.5, d * 0.22, -0.44, d * 0.06, -0.42); close()
                }
            }
            rect(-0.05, -0.28, 0.1, 0.3, 0.03, "#3c2410", OUT, 0.03)
            ell(0.0, -0.37, 0.06, 0.06, rg(-0.01, -0.39, 0.07, 0.0 to "#ffb0b8", 1.0 to "#d01830"), "#5a0a18", 0.02)
            ell(0.0, 0.07, 0.075, 0.065, gold, OUT, 0.03)
            for (k in 0 until 3) {
                val a = k * 2.1 + 0.4
                val x = cos(a) * 0.38; val y = -0.8 + sin(a * 1.3) * 0.4
                poly(x, y - 0.07, x + 0.02, y - 0.02, x + 0.07, y, x + 0.02, y + 0.02, x, y + 0.07, x - 0.02, y + 0.02, x - 0.07, y, x - 0.02, y - 0.02, fill = colA("#fff0aa", 0.9))
            }
        }
    }
}

/** Bounds the shot sprites are baked into (centred on the shot, travelling up). */
internal val SHOT_BOUNDS = floatArrayOf(-0.7f, -0.8f, 0.7f, 0.9f)

/** Draws shot [i] (Weapon ordinal) centred at the origin. */
internal fun Pen.shotArt(i: Int) {
    when (i) {
        0 -> { glow(0.0, 0.1, 0.22, "#d2d7e1", 0.35); ell(0.0, 0.0, 0.07, 0.07, rg(-0.02, -0.02, 0.08, 0.0 to "#f2f4f8", 1.0 to "#7b8696"), OUT, 0.015) }
        1 -> { poly(0.0, -0.2, 0.05, 0.0, 0.0, 0.06, -0.05, 0.0, fill = "#e6edf8", stroke = OUT, lw = 0.02); rect(-0.02, 0.04, 0.04, 0.1, 0.0, "#7a4a24") }
        2 -> {
            line("#caa06a", 0.04) { m(0.0, 0.2); l(0.0, -0.12) }
            poly(0.0, -0.26, -0.06, -0.1, 0.06, -0.1, fill = "#eef3fb", stroke = OUT, lw = 0.015)
            poly(0.0, 0.22, -0.06, 0.3, 0.0, 0.14, 0.06, 0.3, fill = "#ff5a4a", stroke = OUT, lw = 0.012)
        }
        3 -> {
            glow(0.0, 0.0, 0.5, "#a0e1ff", 0.35)
            shape(lg(0.0, -0.25, 0.0, 0.12, 0.0 to "#ffffff", 1.0 to "#69c8ff"), "#1b5a93", 0.02) {
                m(-0.4, 0.12); q(0.0, -0.38, 0.4, 0.12); q(0.0, -0.16, -0.4, 0.12); close()
            }
        }
        4 -> {
            line(OUT, 0.1) { m(0.0, 0.3); l(0.0, -0.12) }
            line("#cdd6e4", 0.06) { m(0.0, 0.3); l(0.0, -0.12) }
            poly(0.0, -0.36, -0.1, -0.1, 0.1, -0.1, fill = "#f5f8ff", stroke = OUT, lw = 0.02)
        }
        5 -> {
            glow(0.0, 0.0, 0.4, "#ffffff", 0.18)
            for (s in intArrayOf(-1, 1)) {
                val d = s.toDouble()
                shape(lg(0.0, 0.0, d * 0.3, 0.0, 0.0 to "#8a97ad", 1.0 to "#ffffff"), OUT, 0.02) {
                    m(d * 0.03, -0.2); b(d * 0.28, -0.3, d * 0.35, -0.05, d * 0.2, 0.12); l(d * 0.03, 0.08); close()
                }
            }
            rect(-0.025, -0.22, 0.05, 0.4, 0.0, "#8a5a2e")
        }
        6 -> {
            glow(0.0, 0.1, 0.6, "#ff781e", 0.45)
            for (k in 3 downTo 1) ell(0.0, 0.12 * k, 0.11 - k * 0.02, 0.14 - k * 0.02, colA("#ff${(120 + k * 30).toString(16)}28", 0.35 - k * 0.07))
            ell(0.0, 0.0, 0.16, 0.2, rg(0.0, 0.0, 0.2, 0.0 to "#fffbd0", 0.5 to "#ffae3a", 1.0 to "#e2381a"), "#7a1a0c", 0.02)
        }
        7 -> {
            glow(0.0, 0.0, 0.6, "#5ac8ff", 0.5)
            poly(0.0, -0.4, 0.07, -0.05, 0.0, 0.05, -0.07, -0.05, fill = "#ffffff", stroke = "#3a9bff", lw = 0.02)
            line(colA("#78d2ff", 0.8), 0.05) { m(0.0, 0.04); l(0.0, 0.5) }
            line("#e8f9ff", 0.02) { m(-0.1, 0.3); l(0.04, 0.2); l(-0.06, 0.1); l(0.08, 0.0) }
        }
        else -> {
            glow(0.0, 0.0, 0.8, "#ffd25a", 0.55)
            poly(0.0, -0.5, 0.09, -0.05, 0.0, 0.1, -0.09, -0.05, fill = lg(0.0, -0.5, 0.0, 0.1, 0.0 to "#ffffff", 1.0 to "#ffc83a"), stroke = "#8a5200", lw = 0.02)
            line(colA("#ffd764", 0.5), 0.1) { m(0.0, 0.1); l(0.0, 0.7) }
        }
    }
}
