package com.baraka.game.legionlanes.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.baraka.game.legionlanes.model.Hero
import com.baraka.game.legionlanes.model.MonsterType
import com.baraka.game.legionlanes.model.Weapon
import kotlin.math.ceil

/** A baked image plus the rectangle (in art units) it covers relative to the art's origin. */
internal class Sprite(
    val img: ImageBitmap,
    /** White silhouette of [img], drawn over it with alpha for the hit flash. Null if not needed. */
    val flash: ImageBitmap?,
    val l: Float, val t: Float, val r: Float, val b: Float
)

internal const val HERO_FRAMES = 4

/**
 * Every piece of vector art, rendered ONCE into bitmaps. During play the renderer only blits these, so
 * the layered gradients and outlines cost nothing per frame. Build it off the main thread with [build].
 */
internal class LaneAtlas private constructor(
    val weapons: Array<Sprite>,
    val shots: Array<Sprite>,
    val heroes: Array<Array<Sprite>>,
    val monsters: Array<Array<Sprite>>,
    val gates: Array<Sprite>,
    val walls: Array<Sprite>,
    val trees: Array<Sprite>,
    val torch: Sprite,
    val glows: Array<Sprite>
) {
    companion object {
        const val GLOW_WHITE = 0
        const val GLOW_BLUE = 1
        const val GLOW_ORANGE = 2
        const val GLOW_GOLD = 3
        const val GLOW_CYAN = 4
        const val GLOW_RED = 5
        const val GLOW_PURPLE = 6

        fun build(): LaneAtlas {
            val weapons = Array(Weapon.entries.size) { i -> bake(WEAPON_BOUNDS, 150f) { weaponArt(i) } }
            val shots = Array(Weapon.entries.size) { i -> bake(SHOT_BOUNDS, 130f) { shotArt(i) } }
            val heroes = Array(Hero.entries.size) { hi ->
                Array(HERO_FRAMES) { f -> bake(floatArrayOf(-0.62f, -1.5f, 0.62f, 0.12f), 190f) { heroArt(Hero.entries[hi], f.toDouble() / HERO_FRAMES) } }
            }
            val monsters = Array(MonsterType.entries.size) { ti ->
                val t = MonsterType.entries[ti]
                val mb = monsterBake(t)
                val ppu = if (t == MonsterType.DEMON_LORD) 130f else 170f
                Array(mb.frames) { f -> bake(mb.bounds, ppu, flash = true) { monsterArt(t, f.toDouble() / mb.frames) } }
            }
            val gates = arrayOf(
                bake(GATE_BOUNDS, 3.4f) { gateFrame(0) },
                bake(GATE_BOUNDS, 3.4f) { gateFrame(1) },
                bake(GATE_BOUNDS, 3.4f) { gateFrame(2) },
                bake(GATE_BOUNDS, 3.4f) { gateFrame(3) }
            )
            val walls = Array(4) { c -> bake(WALL_BOUNDS, 3.4f) { wallFrame(c) } }
            val trees = Array(2) { v -> bake(TREE_BOUNDS, 160f) { treeArt(v) } }
            val torch = bake(TORCH_BOUNDS, 160f) { torchArt() }
            val glowColors = arrayOf("#ffffff", "#58b8ff", "#ff9628", "#ffd25a", "#46ffe6", "#ff3c3c", "#a35cff")
            val glows = Array(glowColors.size) { i -> bake(GLOW_BOUNDS, 64f) { glow(0.0, 0.0, 1.0, glowColors[i], 1.0) } }
            return LaneAtlas(weapons, shots, heroes, monsters, gates, walls, trees, torch, glows)
        }

        private fun bake(b: FloatArray, ppu: Float, flash: Boolean = false, draw: Pen.() -> Unit): Sprite {
            val w = ceil((b[2] - b[0]) * ppu).toInt().coerceAtLeast(1)
            val h = ceil((b[3] - b[1]) * ppu).toInt().coerceAtLeast(1)
            val img = ImageBitmap(w, h)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(img), Size(w.toFloat(), h.toFloat())) {
                withTransform({ translate(-b[0] * ppu, -b[1] * ppu); scale(ppu, ppu, Offset.Zero) }) { Pen(this).draw() }
            }
            var white: ImageBitmap? = null
            if (flash) {
                val wi = ImageBitmap(w, h)
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(wi), Size(w.toFloat(), h.toFloat())) {
                    drawImage(img, colorFilter = ColorFilter.tint(androidx.compose.ui.graphics.Color.White, BlendMode.SrcIn))
                }
                white = wi
            }
            return Sprite(img, white, b[0], b[1], b[2], b[3])
        }
    }
}
