package com.baraka.game.legionlanes.render

import com.baraka.game.legionlanes.model.Hero
import com.baraka.game.legionlanes.model.HeroLook
import kotlin.math.sin

/** Colours and accessories that make each hero look different. Keyed by [Hero]. */
internal class HeroLookData(
    val armor: Array<String>,
    val cape: Array<String>,
    val pants: Array<String>,
    val trim: String,
    val plume: Array<String>,
    val offhand: Offhand,
    val robe: Boolean = false,
    val fur: Boolean = false
)

internal enum class Offhand { ROUND, WOOD, ANKH, TOME, QUIVER }

internal fun heroData(h: Hero): HeroLookData = when (h) {
    Hero.LEGIONNAIRE -> HeroLookData(arrayOf("#8fd0ff", "#3d86e0", "#1f4a9a"), arrayOf("#f0405a", "#7a1228"), arrayOf("#56627d", "#2a3247"), "#ffc23d", arrayOf("#ff6a80", "#c4223e"), Offhand.ROUND)
    Hero.RANGER -> HeroLookData(arrayOf("#9ad37a", "#4c8f3a", "#265a22"), arrayOf("#3f7a3a", "#173f1c"), arrayOf("#6b5434", "#3a2a18"), "#e7c97a", arrayOf("#ffe27a", "#d19a1c"), Offhand.QUIVER)
    Hero.PYROMANCER -> HeroLookData(arrayOf("#c9a0ff", "#7a4ad6", "#3f2490"), arrayOf("#ff9a3a", "#a8300e"), arrayOf("#5a3aa8", "#2a1660"), "#ffd75e", arrayOf("#ffd75e", "#c88a1c"), Offhand.TOME, robe = true)
    Hero.BERSERKER -> HeroLookData(arrayOf("#d9a679", "#a8683a", "#6b3a1c"), arrayOf("#8a3a2a", "#3e1810"), arrayOf("#b8322a", "#5e1410"), "#d8dde6", arrayOf("#ffffff", "#c0c8d4"), Offhand.WOOD, fur = true)
    Hero.PHARAOH -> HeroLookData(arrayOf("#ffeaa6", "#e0a92a", "#8a5a10"), arrayOf("#3b86f0", "#10306e"), arrayOf("#fff6e0", "#cfc2a0"), "#ffc23d", arrayOf("#3b86f0", "#10306e"), Offhand.ANKH)
}

/** Where the weapon hand sits relative to the hero's feet (units), used to place the weapon sprite. */
internal const val HAND_X = 0.30f
internal const val HAND_Y = -0.42f

private fun Pen.face(y: Double, beard: String? = null) {
    ell(0.0, y, 0.17, 0.17, rg(-0.05, y - 0.06, 0.24, 0.0 to "#ffe0c0", 1.0 to "#d9a077"), OUT, 0.028)
    ell(-0.065, y - 0.01, 0.026, 0.032, "#1a1226"); ell(0.065, y - 0.01, 0.026, 0.032, "#1a1226")
    ell(-0.058, y - 0.022, 0.009, 0.009, "#ffffff"); ell(0.072, y - 0.022, 0.009, 0.009, "#ffffff")
    line(colA("#783c1e", 0.5), 0.014) { m(0.0, y + 0.01); l(-0.015, y + 0.05); l(0.015, y + 0.05) }
    if (beard != null) {
        shape(beard, OUT, 0.025) {
            m(-0.16, y + 0.01); q(-0.17, y + 0.2, 0.0, y + 0.24); q(0.17, y + 0.2, 0.16, y + 0.01); q(0.0, y + 0.1, -0.16, y + 0.01); close()
        }
    }
}

private fun Pen.head(h: Hero, d: HeroLookData, flap: Double) {
    val y = -0.76
    when (h.look) {
        HeroLook.HELM -> {
            ell(0.0, y, 0.2, 0.2, rg(-0.07, -0.84, 0.26, 0.0 to "#f4f9ff", 0.5 to "#a9bad4", 1.0 to "#5c6f90"), OUT, 0.03)
            shape(lg(0.0, -0.72, 0.0, -0.58, 0.0 to "#8a9bb8", 1.0 to "#566887"), OUT, 0.025) {
                m(-0.2, -0.72); l(0.2, -0.72); l(0.17, -0.62); q(0.0, -0.55, -0.17, -0.62); close()
            }
            rect(-0.15, -0.8, 0.3, 0.075, 0.035, "#10131f")
            ell(-0.07, -0.762, 0.032, 0.022, "#7cf3ff"); ell(0.07, -0.762, 0.032, 0.022, "#7cf3ff")
            shape(lg(0.0, -1.05, 0.0, -0.9, 0.0 to d.plume[0], 1.0 to d.plume[1]), OUT, 0.02) {
                m(0.0, -0.96); q(0.2 + flap * 3, -1.08, 0.28 + flap * 3, -0.86); q(0.12, -0.96, 0.0, -0.92); close()
            }
        }
        HeroLook.HOOD -> {
            shape(lg(0.0, -1.05, 0.0, -0.6, 0.0 to d.armor[0], 1.0 to d.armor[2]), OUT, 0.03) {
                m(-0.24, -0.6); q(-0.3, -0.98, 0.0, -1.05); q(0.3, -0.98, 0.24, -0.6); q(0.0, -0.66, -0.24, -0.6); close()
            }
            face(-0.76)
            shape(d.armor[1], OUT, 0.025) { m(-0.2, -0.9); q(0.0, -1.02, 0.2, -0.9); q(0.0, -0.93, -0.2, -0.9); close() }
            shape(lg(0.0, -1.2, 0.0, -1.0, 0.0 to d.plume[0], 1.0 to d.plume[1]), OUT, 0.02) {
                m(0.1, -1.0); q(0.28, -1.2 + flap * 2, 0.34, -1.0); q(0.22, -1.06, 0.1, -0.97); close()
            }
        }
        HeroLook.HAT -> {
            face(y + 0.02, "#f4f1ea")
            shape(lg(0.0, -0.9, 0.0, -0.8, 0.0 to d.armor[1], 1.0 to d.armor[2]), OUT, 0.03) {
                m(-0.34, -0.86); q(0.0, -0.76, 0.34, -0.86); q(0.0, -0.94, -0.34, -0.86); close()
            }
            shape(lg(0.0, -1.45, 0.0, -0.88, 0.0 to d.armor[0], 0.5 to d.armor[1], 1.0 to d.armor[2]), OUT, 0.03) {
                m(-0.2, -0.88); q(-0.12, -1.25, 0.12 + flap * 4, -1.46); q(0.22, -1.36, 0.3 + flap * 6, -1.34); q(0.12, -1.2, 0.2, -0.88); close()
            }
            line(d.trim, 0.035) { m(-0.2, -0.94); q(0.0, -0.86, 0.2, -0.94) }
            glow(0.0, -1.0, 0.14, "#ffd75a", 0.6)
            poly(0.0, -1.08, 0.025, -1.01, 0.09, -1.0, 0.03, -0.97, 0.05, -0.91, 0.0, -0.95, -0.05, -0.91, -0.03, -0.97, -0.09, -1.0, -0.025, -1.01, fill = d.trim, stroke = "#7a4d00", lw = 0.01)
        }
        HeroLook.HORNED -> {
            face(y + 0.02, "#c7432a")
            shape(lg(0.0, -1.0, 0.0, -0.8, 0.0 to "#b9c2d0", 1.0 to "#566074"), OUT, 0.03) {
                m(-0.2, -0.8); q(0.0, -1.08, 0.2, -0.8); q(0.0, -0.88, -0.2, -0.8); close()
            }
            line("#7a8396", 0.03) { m(-0.18, -0.9); l(0.18, -0.9) }
            for (s in intArrayOf(-1, 1)) {
                val k = s.toDouble()
                shape(lg(0.0, -1.3, 0.0, -0.9, 0.0 to "#fffaf0", 1.0 to "#c9b890"), OUT, 0.03) {
                    m(k * 0.17, -0.88); b(k * 0.38, -0.9, k * 0.46, -1.05, k * 0.4, -1.28); b(k * 0.34, -1.08, k * 0.26, -1.0, k * 0.14, -0.98); close()
                }
            }
        }
        HeroLook.NEMES -> {
            for (s in intArrayOf(-1, 1)) {
                val k = s.toDouble()
                shape(lg(0.0, -0.9, 0.0, -0.46, 0.0 to "#ffd75e", 1.0 to "#c88a1c"), OUT, 0.03) {
                    m(k * 0.2, -0.9); l(k * 0.34, -0.46); l(k * 0.14, -0.5); l(k * 0.12, -0.72); close()
                }
                for (j in 0 until 3) { val yy = -0.8 + j * 0.1; line("#2a6fd6", 0.032) { m(k * (0.15 + j * 0.02), yy); l(k * (0.27 + j * 0.025), yy + 0.03) } }
            }
            shape(lg(0.0, -1.07, 0.0, -0.66, 0.0 to "#ffe98a", 1.0 to "#d99a22"), OUT, 0.03) {
                m(-0.22, -0.66); q(-0.3, -1.04, 0.0, -1.07); q(0.3, -1.04, 0.22, -0.66); q(0.0, -0.7, -0.22, -0.66); close()
            }
            for (j in 0 until 4) line("#2a6fd6", 0.025) { m(-0.2 + j * 0.03, -1.0 + j * 0.06); q(0.0, -1.1 + j * 0.06, 0.2 - j * 0.03, -1.0 + j * 0.06) }
            face(y + 0.02)
            line(OUT, 0.022) { m(-0.12, -0.785); l(-0.17, -0.77); m(0.12, -0.785); l(0.17, -0.77) }
            line("#ffc23d", 0.04) { m(-0.2, -0.9); q(0.0, -0.96, 0.2, -0.9) }
            poly(0.0, -1.0, 0.035, -0.92, 0.02, -0.88, -0.02, -0.88, -0.035, -0.92, fill = "#ffd75e", stroke = "#7a4d00", lw = 0.015)
            ell(0.0, -0.935, 0.012, 0.012, "#d01830")
            poly(-0.04, -0.6, 0.04, -0.6, 0.03, -0.42, 0.0, -0.38, -0.03, -0.42, fill = lg(0.0, -0.6, 0.0, -0.38, 0.0 to "#3b86f0", 1.0 to "#10306e"), stroke = OUT, lw = 0.02)
            glow(0.0, -1.0, 0.28, "#ffe18c", 0.3)
        }
    }
}

private fun Pen.offhand(d: HeroLookData, sw: Double) {
    xf(-0.3, -0.4 + sw) {
        when (d.offhand) {
            Offhand.ROUND -> {
                ell(0.0, 0.0, 0.19, 0.2, rg(-0.05, -0.06, 0.22, 0.0 to "#ffe27a", 1.0 to "#c88a1c"), OUT, 0.03)
                ell(0.0, 0.0, 0.14, 0.15, rg(-0.04, -0.05, 0.16, 0.0 to "#7cc4ff", 1.0 to "#2a62c4"), "#14346a", 0.02)
                poly(0.0, -0.1, 0.03, -0.02, 0.1, 0.0, 0.03, 0.03, 0.0, 0.11, -0.03, 0.03, -0.1, 0.0, -0.03, -0.02, fill = "#ffe27a", stroke = "#7a4d00", lw = 0.012)
            }
            Offhand.WOOD -> {
                ell(0.0, 0.0, 0.2, 0.2, rg(-0.05, -0.06, 0.24, 0.0 to "#c68a4a", 1.0 to "#6e4220"), OUT, 0.03)
                for (k in 0 until 6) {
                    val a = k * 1.047
                    line("#3e2410", 0.02) { m(kotlin.math.cos(a) * 0.08, sin(a) * 0.08); l(kotlin.math.cos(a) * 0.19, sin(a) * 0.19) }
                }
                ell(0.0, 0.0, 0.14, 0.14, null, "#b8322a", 0.03)
                ell(0.0, 0.0, 0.07, 0.07, rg(-0.02, -0.02, 0.08, 0.0 to "#e6edf8", 1.0 to "#7a8396"), OUT, 0.02)
            }
            Offhand.ANKH -> xf(0.0, 0.0, 1.0, -0.15) {
                glow(0.0, 0.0, 0.3, "#ffd75a", 0.4)
                ell(0.0, -0.1, 0.075, 0.1, null, OUT, 0.09)
                ell(0.0, -0.1, 0.075, 0.1, null, "#ffc23d", 0.055)
                line(OUT, 0.09) { m(0.0, 0.0); l(0.0, 0.24); m(-0.12, 0.07); l(0.12, 0.07) }
                line("#ffc23d", 0.055) { m(0.0, 0.0); l(0.0, 0.24); m(-0.12, 0.07); l(0.12, 0.07) }
            }
            Offhand.TOME -> xf(0.0, 0.0, 1.0, -0.2) {
                rect(-0.12, -0.15, 0.24, 0.3, 0.025, lg(-0.12, 0.0, 0.12, 0.0, 0.0 to "#7a4ad6", 1.0 to "#3f2490"), OUT, 0.03)
                rect(0.1, -0.13, 0.03, 0.26, 0.0, "#f4efe2")
                poly(0.0, -0.08, 0.03, -0.01, 0.08, 0.0, 0.03, 0.03, 0.0, 0.09, -0.03, 0.03, -0.08, 0.0, -0.03, -0.01, fill = d.trim, stroke = "#7a4d00", lw = 0.01)
                glow(0.0, 0.0, 0.2, "#ffc85a", 0.35)
            }
            Offhand.QUIVER -> xf(0.0, 0.0, 1.0, -0.5) {
                rect(-0.07, -0.2, 0.14, 0.36, 0.04, "#6b4a2a", OUT, 0.03)
                for (x in doubleArrayOf(-0.03, 0.0, 0.03)) {
                    line("#caa06a", 0.02) { m(x, -0.2); l(x, -0.3) }
                    poly(x - 0.02, -0.3, x, -0.37, x + 0.02, -0.3, fill = "#ff5a4a")
                }
            }
        }
    }
}

/** Hero body at animation phase [ph] (0..1 loops), feet at the origin, ~1 unit tall. No weapon: that is a separate sprite. */
internal fun Pen.heroArt(h: Hero, ph: Double) {
    val d = heroData(h)
    val sw = sin(ph * TAU) * 0.012
    val flap = sin(ph * TAU) * 0.02
    shadow(0.0, 0.012, 0.32, 0.075, 0.45)
    shape(lg(0.0, -0.64, 0.0, 0.0, 0.0 to d.cape[0], 1.0 to d.cape[1]), OUT, 0.025) {
        m(-0.2, -0.64); q(-0.36, -0.3, -0.27 + flap, -0.03); l(0.27 + flap, -0.03); q(0.36, -0.3, 0.2, -0.64); close()
    }
    if (d.robe) {
        shape(lg(0.0, -0.36, 0.0, 0.0, 0.0 to d.pants[0], 1.0 to d.pants[1]), OUT, 0.028) {
            m(-0.22, -0.36); q(-0.3, -0.15, -0.26, 0.0); l(0.26, 0.0); q(0.3, -0.15, 0.22, -0.36); close()
        }
        line(d.trim, 0.025) { m(0.0, -0.34); l(0.0, -0.02) }
        ell(-0.09, 0.0, 0.07, 0.035, "#3b2a1d", OUT, 0.02); ell(0.09, 0.0, 0.07, 0.035, "#3b2a1d", OUT, 0.02)
    } else {
        for (s in intArrayOf(-1, 1)) {
            val k = s.toDouble()
            rect(k * 0.11 - 0.065, -0.28, 0.13, 0.27, 0.04, lg(0.0, -0.28, 0.0, 0.0, 0.0 to d.pants[0], 1.0 to d.pants[1]), OUT, 0.025)
            rect(k * 0.11 - 0.08, -0.07, 0.16, 0.08, 0.035, "#3b2a1d", OUT, 0.025)
        }
    }
    shape(lg(-0.24, -0.6, 0.24, -0.25, 0.0 to d.armor[0], 0.45 to d.armor[1], 1.0 to d.armor[2]), OUT, 0.03) {
        m(-0.24, -0.62); q(-0.27, -0.4, -0.2, -0.24); l(0.2, -0.24); q(0.27, -0.4, 0.24, -0.62); q(0.0, -0.7, -0.24, -0.62); close()
    }
    line(colA("#ffffff", 0.55), 0.025) { m(-0.19, -0.58); q(-0.21, -0.45, -0.16, -0.33) }
    if (d.fur) for (k in 0 until 6) { val x = -0.2 + k * 0.08; poly(x, -0.62, x + 0.04, -0.5, x + 0.08, -0.62, fill = "#f1e6d0", stroke = OUT, lw = 0.012) }
    rect(-0.22, -0.33, 0.44, 0.06, 0.02, d.trim, OUT, 0.02)
    poly(0.0, -0.58, 0.07, -0.5, 0.05, -0.4, 0.0, -0.36, -0.05, -0.4, -0.07, -0.5, fill = d.trim, stroke = "#7a4d00", lw = 0.015)
    for (s in intArrayOf(-1, 1)) {
        val k = s.toDouble()
        ell(k * 0.25, -0.6, 0.1, 0.075, lg(k * 0.2, -0.65, k * 0.3, -0.55, 0.0 to (if (d.fur) "#f1e6d0" else "#e6efff"), 1.0 to (if (d.fur) "#a89a80" else "#7f95bd")), OUT, 0.025)
    }
    offhand(d, sw)
    head(h, d, flap)
    ell(0.30, -0.42 + sw, 0.065, 0.06, "#e9c9a0", OUT, 0.02)
    line(d.armor[2], 0.07) { m(0.2, -0.58); q(0.3, -0.52, 0.3, -0.44) }
}
