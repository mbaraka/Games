package com.baraka.game.legionlanes.render

import com.baraka.game.legionlanes.model.MonsterType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Sprite bounds (left, top, right, bottom in units) and frame count per monster type. */
internal class MonsterBake(val bounds: FloatArray, val frames: Int)

internal fun monsterBake(t: MonsterType): MonsterBake = when (t) {
    MonsterType.SLIME -> MonsterBake(floatArrayOf(-0.65f, -0.85f, 0.65f, 0.15f), 4)
    MonsterType.BAT -> MonsterBake(floatArrayOf(-1.05f, -1.15f, 1.05f, 0.15f), 6)
    MonsterType.GOBLIN -> MonsterBake(floatArrayOf(-0.65f, -1.12f, 0.7f, 0.15f), 4)
    MonsterType.SKELETON -> MonsterBake(floatArrayOf(-0.6f, -1.08f, 0.65f, 0.15f), 4)
    MonsterType.BRUTE, MonsterType.OGRE_CHIEF -> MonsterBake(floatArrayOf(-0.85f, -1.5f, 0.85f, 0.2f), 4)
    MonsterType.DEMON_LORD -> MonsterBake(floatArrayOf(-1.45f, -1.8f, 1.45f, 0.2f), 4)
}

internal fun Pen.monsterArt(t: MonsterType, ph: Double) {
    when (t) {
        MonsterType.SLIME -> slime(ph)
        MonsterType.BAT -> bat(ph)
        MonsterType.GOBLIN -> goblin(ph)
        MonsterType.SKELETON -> skeleton(ph)
        MonsterType.BRUTE -> brute(ph, false)
        MonsterType.OGRE_CHIEF -> brute(ph, true)
        MonsterType.DEMON_LORD -> demon(ph)
    }
}

private fun Pen.slime(ph: Double) {
    val sq = sin(ph * TAU)
    val w = 0.5 + sq * 0.035
    val h = 0.7 - sq * 0.05
    shadow(0.0, 0.01, 0.5, 0.09, 0.45)
    shape(lg(0.0, -h, 0.0, 0.0, 0.0 to "#a8ffb8", 0.5 to "#3fd96a", 1.0 to "#139a47"), "#0b4a26", 0.035) {
        m(-w, 0.0); b(-w - 0.1, -h * 0.55, -w * 0.6, -h, 0.0, -h); b(w * 0.6, -h, w + 0.1, -h * 0.55, w, 0.0); b(w * 0.5, 0.05, -w * 0.5, 0.05, -w, 0.0); close()
    }
    ell(-0.22, -h * 0.72, 0.13, 0.075, colA("#ffffff", 0.6), null, 0.0, -0.4)
    ell(0.28, -h * 0.28, 0.05, 0.05, colA("#ffffff", 0.18)); ell(0.12, -h * 0.15, 0.03, 0.03, colA("#ffffff", 0.18)); ell(-0.3, -h * 0.22, 0.04, 0.04, colA("#ffffff", 0.18))
    eye(-0.17, -h * 0.5, 0.1, 0.5); eye(0.17, -h * 0.5, 0.1, 0.5)
    line("#0b4a26", 0.03) { m(-0.1, -h * 0.3); q(0.0, -h * 0.3 + 0.1, 0.1, -h * 0.3) }
    ell(0.43, -0.08, 0.07, 0.05, "#5be88a", "#0b4a26", 0.02)
}

private fun Pen.bat(ph: Double) {
    val fl = sin(ph * TAU)
    shadow(0.0, 0.01, 0.34, 0.07, 0.3)
    xf(0.0, -0.62) {
        for (s in intArrayOf(-1, 1)) {
            val k = s.toDouble()
            shape(lg(0.1 * k, 0.0, 0.9 * k, 0.0, 0.0 to "#6a3b9c", 1.0 to "#2b1650"), OUT, 0.03) {
                m(k * 0.1, -0.05); b(k * 0.4, -0.36 - fl * 0.18, k * 0.75, -0.34 - fl * 0.26, k * 0.9, -0.18 - fl * 0.32)
                q(k * 0.8, -0.06 - fl * 0.2, k * 0.72, 0.04); q(k * 0.6, -0.04, k * 0.52, 0.1); q(k * 0.4, 0.0, k * 0.3, 0.14); q(k * 0.2, 0.06, k * 0.1, 0.12); close()
            }
            line(colA("#140828", 0.75), 0.02) {
                m(k * 0.1, -0.04); l(k * 0.72, 0.0); m(k * 0.1, -0.04); l(k * 0.52, 0.08); m(k * 0.1, -0.04); l(k * 0.86, -0.2 - fl * 0.3)
            }
        }
        ell(0.0, 0.0, 0.2, 0.24, lg(0.0, -0.25, 0.0, 0.25, 0.0 to "#6c3da6", 1.0 to "#2a1550"), OUT, 0.03)
        ell(0.0, 0.07, 0.12, 0.14, "#9a74c8")
        poly(-0.16, -0.16, -0.1, -0.4, -0.03, -0.2, fill = "#5a2f8c", stroke = OUT, lw = 0.025)
        poly(0.16, -0.16, 0.1, -0.4, 0.03, -0.2, fill = "#5a2f8c", stroke = OUT, lw = 0.025)
        ell(-0.08, -0.06, 0.055, 0.065, "#fff7b0", "#7a1a1a", 0.015); ell(0.08, -0.06, 0.055, 0.065, "#fff7b0", "#7a1a1a", 0.015)
        ell(-0.08, -0.05, 0.022, 0.035, "#d01830"); ell(0.08, -0.05, 0.022, 0.035, "#d01830")
        poly(-0.06, 0.04, -0.035, 0.14, -0.01, 0.04, fill = "#ffffff", stroke = OUT, lw = 0.012)
        poly(0.06, 0.04, 0.035, 0.14, 0.01, 0.04, fill = "#ffffff", stroke = OUT, lw = 0.012)
    }
}

private fun Pen.goblin(ph: Double) {
    val sw = sin(ph * TAU)
    xf(0.0, 0.0) {
        shadow(0.0, 0.01, 0.38, 0.08, 0.4)
        for (s in intArrayOf(-1, 1)) rect(s * 0.1 - 0.06, -0.26, 0.12, 0.26, 0.04, "#3f7a2c", OUT, 0.025)
        poly(-0.2, -0.34, 0.2, -0.34, 0.16, -0.14, 0.0, -0.1, -0.16, -0.14, fill = lg(0.0, -0.34, 0.0, -0.1, 0.0 to "#b4562a", 1.0 to "#6b2a14"), stroke = OUT, lw = 0.025)
        shape(lg(0.0, -0.7, 0.0, -0.3, 0.0 to "#6fd04e", 1.0 to "#3a8a2c"), OUT, 0.03) {
            m(-0.22, -0.7); q(-0.3, -0.5, -0.2, -0.32); l(0.2, -0.32); q(0.3, -0.5, 0.22, -0.7); close()
        }
        poly(-0.2, -0.68, 0.2, -0.68, 0.18, -0.42, 0.0, -0.36, -0.18, -0.42, fill = lg(0.0, -0.68, 0.0, -0.36, 0.0 to "#8a5a30", 1.0 to "#52341c"), stroke = OUT, lw = 0.025)
        for (x in doubleArrayOf(-0.1, 0.1)) ell(x, -0.55, 0.025, 0.025, "#d8d8d8")
        ell(-0.27, -0.5, 0.07, 0.065, "#5cb83e", OUT, 0.02)
        xf(0.3, -0.48, 1.0, 0.5 + sw * 0.12) {
            ell(0.0, 0.0, 0.07, 0.065, "#5cb83e", OUT, 0.02)
            shape(lg(-0.07, 0.0, 0.07, 0.0, 0.0 to "#7a4a24", 1.0 to "#4e2f16"), OUT, 0.03) {
                m(-0.04, 0.0); l(-0.075, -0.5); q(0.0, -0.62, 0.075, -0.5); l(0.04, 0.0); close()
            }
            for (p in arrayOf(doubleArrayOf(-0.06, -0.4), doubleArrayOf(0.06, -0.46), doubleArrayOf(0.0, -0.56)))
                poly(p[0] - 0.025, p[1], p[0], p[1] - 0.07, p[0] + 0.025, p[1], fill = "#d9dde3", stroke = OUT, lw = 0.012)
        }
        poly(-0.2, -0.8, -0.52, -0.86, -0.24, -0.7, fill = "#6fd04e", stroke = OUT, lw = 0.028)
        poly(0.2, -0.8, 0.52, -0.86, 0.24, -0.7, fill = "#6fd04e", stroke = OUT, lw = 0.028)
        poly(-0.24, -0.79, -0.42, -0.83, -0.25, -0.73, fill = "#e59a8a"); poly(0.24, -0.79, 0.42, -0.83, 0.25, -0.73, fill = "#e59a8a")
        ell(0.0, -0.78, 0.25, 0.23, rg(-0.08, -0.88, 0.32, 0.0 to "#9cf07a", 1.0 to "#3f9a2e"), OUT, 0.03)
        line(OUT, 0.04) { m(-0.2, -0.88); l(-0.06, -0.83) }; line(OUT, 0.04) { m(0.2, -0.88); l(0.06, -0.83) }
        ell(-0.09, -0.8, 0.05, 0.045, "#ffef7a", OUT, 0.012); ell(0.09, -0.8, 0.05, 0.045, "#ffef7a", OUT, 0.012)
        ell(-0.09, -0.79, 0.02, 0.03, "#b01020"); ell(0.09, -0.79, 0.02, 0.03, "#b01020")
        ell(0.0, -0.72, 0.03, 0.025, "#2e7a22")
        shape("#3a1218") { m(-0.12, -0.66); q(0.0, -0.6, 0.12, -0.66); l(0.1, -0.62); q(0.0, -0.57, -0.1, -0.62); close() }
        poly(-0.09, -0.63, -0.06, -0.72, -0.03, -0.62, fill = "#fff6d8", stroke = OUT, lw = 0.012)
        poly(0.09, -0.63, 0.06, -0.72, 0.03, -0.62, fill = "#fff6d8", stroke = OUT, lw = 0.012)
    }
}

private fun Pen.skeleton(ph: Double) {
    val sw = sin(ph * TAU)
    val bone = lg(-0.2, 0.0, 0.2, 0.0, 0.0 to "#fffbe8", 0.6 to "#e8dfc0", 1.0 to "#a89c78")
    shadow(0.0, 0.01, 0.36, 0.08, 0.4)
    for (s in intArrayOf(-1, 1)) {
        val k = s.toDouble()
        rect(k * 0.09 - 0.035, -0.34, 0.07, 0.34, 0.03, bone, OUT, 0.025)
        ell(k * 0.09, -0.34, 0.055, 0.045, bone, OUT, 0.02)
        poly(k * 0.09 - 0.07, -0.02, k * 0.09 + 0.07, -0.02, k * 0.09 + 0.09, 0.0, k * 0.09 - 0.09, 0.0, fill = bone, stroke = OUT, lw = 0.02)
    }
    rect(-0.1, -0.62, 0.2, 0.3, 0.05, "#1c1530")
    for (k in 0 until 4) rect(-0.22, -0.58 + k * 0.07, 0.44, 0.045, 0.02, bone, OUT, 0.018)
    line("#d8cfae", 0.04) { m(0.0, -0.64); l(0.0, -0.3) }
    ell(-0.25, -0.64, 0.1, 0.07, lg(-0.3, -0.7, -0.2, -0.6, 0.0 to "#8d7c6a", 1.0 to "#4b3f35"), OUT, 0.025)
    xf(0.28, -0.5, 1.0, 0.35 + sw * 0.1) {
        rect(-0.03, -0.1, 0.06, 0.2, 0.03, bone, OUT, 0.02)
        poly(-0.07, -0.08, 0.07, -0.08, 0.05, -0.7, 0.0, -0.8, -0.05, -0.7, fill = lg(-0.07, 0.0, 0.07, 0.0, 0.0 to "#c9bfa8", 1.0 to "#7a6a52"), stroke = OUT, lw = 0.025)
        rect(-0.1, -0.1, 0.2, 0.04, 0.0, "#8a5a2e")
    }
    xf(0.0, sw * 0.01) {
        rect(-0.04, -0.62, 0.08, 0.05, 0.0, bone)
        ell(0.0, -0.8, 0.22, 0.2, rg(-0.07, -0.88, 0.3, 0.0 to "#ffffff", 0.6 to "#ebe3c8", 1.0 to "#a89c78"), OUT, 0.03)
        rect(-0.13, -0.67, 0.26, 0.1, 0.035, bone, OUT, 0.025)
        for (x in doubleArrayOf(-0.075, -0.025, 0.025, 0.075)) line(OUT, 0.015) { m(x, -0.665); l(x, -0.575) }
        for (s in intArrayOf(-1, 1)) {
            val k = s.toDouble()
            ell(k * 0.085, -0.8, 0.062, 0.07, "#120b1c"); glow(k * 0.085, -0.8, 0.1, "#46ffe6", 0.7); ell(k * 0.085, -0.8, 0.025, 0.03, "#a8fff0")
        }
        poly(0.0, -0.74, -0.02, -0.7, 0.02, -0.7, fill = "#2a2038")
        line(colA("#3c2814", 0.5), 0.015) { m(0.05, -0.97); l(0.09, -0.91) }
    }
}

private fun Pen.brute(ph: Double, chief: Boolean) {
    val sw = sin(ph * TAU)
    val skin = if (chief) arrayOf("#c9a07a", "#9a6a46", "#5e3a22") else arrayOf("#a2b08a", "#76855f", "#4a5638")
    val legs = if (chief) arrayOf("#8a6a4a", "#4a3422") else arrayOf("#7d8a6a", "#454f3a")
    shadow(0.0, 0.01, 0.62, 0.11, 0.5)
    for (s in intArrayOf(-1, 1)) rect(s * 0.17 - 0.12, -0.36, 0.24, 0.36, 0.06, lg(0.0, -0.34, 0.0, 0.0, 0.0 to legs[0], 1.0 to legs[1]), OUT, 0.03)
    shape(lg(-0.5, -0.8, 0.5, -0.3, 0.0 to skin[0], 0.5 to skin[1], 1.0 to skin[2]), OUT, 0.04) {
        m(-0.5, -0.78); q(-0.58, -0.5, -0.34, -0.3); l(0.34, -0.3); q(0.58, -0.5, 0.5, -0.78); q(0.0, -0.92, -0.5, -0.78); close()
    }
    line(colA("#1e2814", 0.5), 0.03) { m(-0.18, -0.7); q(0.0, -0.62, 0.18, -0.7) }
    line(colA("#1e2814", 0.5), 0.03) { m(0.0, -0.62); l(0.0, -0.42) }
    rect(-0.38, -0.4, 0.76, 0.12, 0.04, lg(0.0, -0.4, 0.0, -0.28, 0.0 to "#8a8f9c", 1.0 to "#454a58"), OUT, 0.03)
    ell(0.0, -0.34, 0.07, 0.07, "#ffc23d", OUT, 0.02)
    ell(-0.54, -0.62, 0.15, 0.13, lg(-0.6, -0.7, -0.45, -0.55, 0.0 to skin[0], 1.0 to skin[2]), OUT, 0.03)
    xf(0.52, -0.5, 1.0, 0.55 + sw * 0.1) {
        ell(0.0, 0.0, 0.13, 0.12, skin[1], OUT, 0.03)
        shape(lg(-0.1, 0.0, 0.1, 0.0, 0.0 to "#8a5a2e", 1.0 to "#5a3a1c"), OUT, 0.04) {
            m(-0.06, 0.0); l(-0.14, -0.7); q(0.0, -0.9, 0.14, -0.7); l(0.06, 0.0); close()
        }
        for (p in arrayOf(doubleArrayOf(-0.1, -0.55), doubleArrayOf(0.1, -0.62), doubleArrayOf(-0.02, -0.8), doubleArrayOf(0.04, -0.4)))
            poly(p[0] - 0.035, p[1] + 0.02, p[0], p[1] - 0.09, p[0] + 0.035, p[1] + 0.02, fill = "#d0d6de", stroke = OUT, lw = 0.015)
    }
    ell(0.0, -0.9, 0.26, 0.22, rg(-0.08, -0.98, 0.34, 0.0 to skin[0], 1.0 to skin[2]), OUT, 0.035)
    for (s in intArrayOf(-1, 1)) {
        val k = s.toDouble()
        poly(k * 0.22, -1.0, k * 0.36, -1.32, k * 0.12, -1.06, fill = lg(0.0, -1.3, 0.0, -1.0, 0.0 to "#fff6e0", 1.0 to "#c9b890"), stroke = OUT, lw = 0.03)
    }
    line(OUT, 0.05) { m(-0.2, -0.98); l(-0.04, -0.92) }; line(OUT, 0.05) { m(0.2, -0.98); l(0.04, -0.92) }
    ell(-0.1, -0.91, 0.045, 0.04, "#ffd93a"); ell(0.1, -0.91, 0.045, 0.04, "#ffd93a")
    ell(-0.1, -0.91, 0.018, 0.025, "#a01010"); ell(0.1, -0.91, 0.018, 0.025, "#a01010")
    rect(-0.15, -0.8, 0.3, 0.09, 0.04, "#2a1016")
    poly(-0.14, -0.79, -0.1, -0.93, -0.06, -0.79, fill = "#fff6d8", stroke = OUT, lw = 0.015)
    poly(0.14, -0.79, 0.1, -0.93, 0.06, -0.79, fill = "#fff6d8", stroke = OUT, lw = 0.015)
    if (chief) {
        poly(-0.2, -1.1, -0.2, -1.28, -0.1, -1.18, 0.0, -1.34, 0.1, -1.18, 0.2, -1.28, 0.2, -1.1, fill = lg(0.0, -1.34, 0.0, -1.1, 0.0 to "#fff0a0", 1.0 to "#c88a1c"), stroke = "#6b4300", lw = 0.03)
        ell(0.0, -1.18, 0.03, 0.03, "#d01830")
    }
}

private fun Pen.demon(ph: Double) {
    val fl = sin(ph * TAU)
    glow(0.0, -0.7, 1.1, "#ff3c1e", 0.38)
    shadow(0.0, 0.01, 0.8, 0.13, 0.5)
    for (s in intArrayOf(-1, 1)) {
        val k = s.toDouble()
        shape(lg(0.2 * k, -1.0, 1.2 * k, -0.5, 0.0 to "#8a1a2a", 1.0 to "#3a0a18"), OUT, 0.04) {
            m(k * 0.2, -0.8); b(k * 0.7, -1.3 - fl * 0.1, k * 1.2, -1.2 - fl * 0.1, k * 1.3, -0.7); q(k * 1.15, -0.78, k * 1.05, -0.6)
            q(k * 0.95, -0.7, k * 0.85, -0.45); q(k * 0.7, -0.6, k * 0.55, -0.35); q(k * 0.4, -0.5, k * 0.2, -0.4); close()
        }
        line(colA("#14000a", 0.7), 0.025) { m(k * 0.2, -0.8); l(k * 1.0, -0.75); m(k * 0.2, -0.8); l(k * 0.8, -0.5); m(k * 0.2, -0.8); l(k * 1.25, -0.78) }
    }
    for (s in intArrayOf(-1, 1)) {
        val k = s.toDouble()
        rect(k * 0.2 - 0.14, -0.42, 0.28, 0.42, 0.07, lg(0.0, -0.4, 0.0, 0.0, 0.0 to "#d6283a", 1.0 to "#6a0e1e"), OUT, 0.035)
        poly(k * 0.2 - 0.14, 0.0, k * 0.2 + 0.14, 0.0, k * 0.2 + 0.18, 0.03, k * 0.2 - 0.18, 0.03, fill = "#2a0a12", stroke = OUT, lw = 0.02)
    }
    shape(lg(-0.5, -0.9, 0.5, -0.34, 0.0 to "#ff6a52", 0.5 to "#d6283a", 1.0 to "#7a1226"), OUT, 0.045) {
        m(-0.5, -0.88); q(-0.62, -0.5, -0.34, -0.34); l(0.34, -0.34); q(0.62, -0.5, 0.5, -0.88); q(0.0, -1.02, -0.5, -0.88); close()
    }
    glow(0.0, -0.62, 0.3, "#ffc850", 0.8)
    line("#fff2b0", 0.035) { m(0.0, -0.78); l(0.1, -0.62); l(0.0, -0.46); l(-0.1, -0.62); close() }
    for (s in intArrayOf(-1, 1)) {
        val k = s.toDouble()
        ell(k * 0.58, -0.82, 0.17, 0.14, lg(0.0, -0.95, 0.0, -0.7, 0.0 to "#7a1a28", 1.0 to "#3a0a14"), OUT, 0.035)
        poly(k * 0.5, -0.95, k * 0.58, -1.18, k * 0.66, -0.95, fill = "#2a0a12", stroke = OUT, lw = 0.025)
        ell(k * 0.66, -0.5, 0.13, 0.12, "#c0283a", OUT, 0.03)
        for (j in -1..1) poly(k * 0.66 + j * 0.07 - 0.03, -0.42, k * 0.66 + j * 0.07, -0.26, k * 0.66 + j * 0.07 + 0.03, -0.42, fill = "#fff2d8", stroke = OUT, lw = 0.012)
    }
    ell(0.0, -1.0, 0.3, 0.26, rg(-0.1, -1.1, 0.4, 0.0 to "#ff7a60", 0.6 to "#d6283a", 1.0 to "#7a1226"), OUT, 0.04)
    for (s in intArrayOf(-1, 1)) {
        val k = s.toDouble()
        shape(lg(0.0, -1.6, 0.0, -1.15, 0.0 to "#fff6e0", 1.0 to "#8a6a40"), OUT, 0.035) {
            m(k * 0.2, -1.14); b(k * 0.5, -1.2, k * 0.55, -1.45, k * 0.42, -1.65); b(k * 0.4, -1.45, k * 0.3, -1.3, k * 0.14, -1.22); close()
        }
    }
    for (s in intArrayOf(-1, 1)) {
        val k = s.toDouble()
        line(OUT, 0.06) { m(k * 0.24, -1.08); l(k * 0.07, -1.0) }
        glow(k * 0.1, -1.0, 0.14, "#ffe63c", 0.9); ell(k * 0.1, -1.0, 0.05, 0.04, "#fff6a0"); ell(k * 0.1, -1.0, 0.018, 0.03, "#b01010")
    }
    rect(-0.2, -0.9, 0.4, 0.1, 0.045, "#2a0a12")
    for (x in doubleArrayOf(-0.14, -0.07, 0.0, 0.07, 0.14)) poly(x - 0.03, -0.9, x, -0.82, x + 0.03, -0.9, fill = "#fff6d8")
}
