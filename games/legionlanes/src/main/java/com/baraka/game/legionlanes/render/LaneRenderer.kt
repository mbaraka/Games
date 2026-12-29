package com.baraka.game.legionlanes.render

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.baraka.game.legionlanes.model.Fx
import com.baraka.game.legionlanes.model.GateKind
import com.baraka.game.legionlanes.model.Hero
import com.baraka.game.legionlanes.model.ShotKind
import com.baraka.game.legionlanes.model.Weapon
import com.baraka.game.legionlanes.systems.LaneGame
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Draws a [LaneGame]. All art comes pre-baked from [LaneAtlas]; per frame this only blits sprites and
 * draws a few simple shapes and strings, with no allocation (strings are cached until their value
 * changes, paths and paints are reused).
 */
internal class LaneRenderer(private val atlas: LaneAtlas) {

    /** Screen shake on bites/boss kills. Wired to the Settings toggle. */
    var screenShake = true

    private var cam: Cam? = null
    private var backdrop: ImageBitmap? = null
    private var overlay: ImageBitmap? = null
    private var lastTime = 0f
    private val order = IntArray(LaneGame.MAX_MONSTERS)
    private val laneGlow = FloatArray(3)
    private val lanePath = Path()
    private val ringStroke = Stroke(4f)

    private val starX = FloatArray(40) { rnd(it.toDouble()).toFloat() }
    private val starY = FloatArray(40) { rnd(it + 99.0).toFloat() }
    private val starP = FloatArray(40) { rnd(it + 5.0).toFloat() }

    private val fillPaint = Paint().apply { isAntiAlias = true; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER }
    private val outlinePaint = Paint().apply {
        isAntiAlias = true; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = 0xFF120D1F.toInt()
    }

    private var waveN = -1; private var waveStr = ""; private var levelIdN = -1
    private var scoreN = -1; private var scoreStr = ""
    private var squadN = -1; private var squadStr = ""

    // ------------------------------------------------------------------ entry point

    fun draw(sc: DrawScope, g: LaneGame, hero: Hero, time: Float, topInset: Float) = with(sc) {
        val w = size.width; val h = size.height
        var c = cam
        if (c == null || c.w != w || c.h != h) {
            c = Cam(w, h); cam = c
            backdrop = buildBackdrop(c); overlay = buildOverlay(c)
        }
        val dt = (time - lastTime).coerceIn(0f, 0.05f)
        lastTime = time
        val lane = g.squadLane()
        for (i in 0 until 3) {
            val target = if (lane == i - 1) 1f else 0f
            laneGlow[i] += (target - laneGlow[i]) * min(1f, 10f * dt)
        }
        var shx = 0f; var shy = 0f
        if (screenShake && g.shake > 0f) { shx = sin(time * 91f) * g.shake * 10f; shy = cos(time * 77f) * g.shake * 10f }

        translate(shx, shy) { drawWorld(c, g, hero, time) }

        drawImage(overlay!!, filterQuality = FilterQuality.Low)
        if (g.hurt > 0f) drawRect(Color(0xFFE53935).copy(alpha = g.hurt * 0.22f), Offset.Zero, size)
        drawHud(c, g, hero, topInset)
        drawBanner(c, g)
    }

    // ------------------------------------------------------------------ world

    private fun DrawScope.drawWorld(c: Cam, g: LaneGame, hero: Hero, time: Float) {
        drawImage(backdrop!!, filterQuality = FilterQuality.Low)
        for (i in starX.indices) {
            val a = 0.25f + 0.5f * (0.5f + 0.5f * sin(time * 2f + i)) * starP[i]
            drawCircle(Color.White.copy(alpha = a), 1.4f, Offset(starX[i] * c.w, starY[i] * c.horizon * 0.8f))
        }
        drawLaneGlow(c)
        drawGround(c, time)
        drawCaptions(c)

        for (i in g.gates.indices) if (g.gates[i].active) drawGate(c, g, g.gates[i], hero, time)
        for (i in g.walls.indices) if (g.walls[i].active) drawWall(c, g.walls[i])
        drawMonsters(c, g)
        drawShots(c, g)
        drawSquad(c, g, hero, time)
        drawParticles(c, g)
        drawTexts(c, g)
    }

    private fun DrawScope.drawLaneGlow(c: Cam) {
        for (i in 0 until 3) {
            val a = laneGlow[i]
            if (a < 0.01f) continue
            val x0 = (i - 1) - 0.5f; val x1 = (i - 1) + 0.5f
            lanePath.reset()
            lanePath.moveTo(c.sx(x0, 1f), c.sy(1f)); lanePath.lineTo(c.sx(x1, 1f), c.sy(1f))
            lanePath.lineTo(c.sx(x1, -0.5f), c.sy(-0.5f)); lanePath.lineTo(c.sx(x0, -0.5f), c.sy(-0.5f)); lanePath.close()
            val base = when (i) { 0 -> Color(0xFF58B8FF); 1 -> Color.White; else -> Color(0xFFFFC23D) }
            drawPath(lanePath, base.copy(alpha = 0.16f * a))
        }
    }

    private fun DrawScope.drawGround(c: Cam, time: Float) {
        val phase = time * LaneGame.GROUND_SPEED
        // faint slabs across the road
        for (k in 0 until 14) {
            val y = (((k / 14f + phase) % 1f) * 1.1f) - 0.1f
            val x0 = c.sx(-1.5f, y); val x1 = c.sx(1.5f, y)
            drawRect(Color.White.copy(alpha = 0.05f), Offset(x0, c.sy(y)), Size(x1 - x0, max(1f, 2f * c.s(y))))
        }
        // lane dashes
        for (side in 0 until 2) {
            val lx = if (side == 0) -0.5f else 0.5f
            for (k in 0 until 18) {
                val y0 = (((k / 18f + phase) % 1.05f)) - 0.05f
                if (y0 > 1f) continue
                val y1 = y0 + 0.026f
                drawLine(Color.White.copy(alpha = 0.35f), Offset(c.sx(lx, y0), c.sy(y0)), Offset(c.sx(lx, y1), c.sy(y1)), strokeWidth = max(1.5f, 0.024f * c.laneW * c.s(y0)))
            }
        }
        // pines, far to near
        val n = 16
        val q = phase * n
        val fq = q - floor(q)
        val base = floor(q).toInt()
        for (m in n downTo 0) {
            val y = (m - fq) / n * 1.05f
            if (y < -0.25f || y > 1.05f) continue
            val k = ((m + base) % n + n) % n
            for (side in 0 until 2) {
                val sgn = if (side == 0) -1f else 1f
                if (rnd(k + sgn * 7.0) <= 0.35) continue
                val x = sgn * (1.95f + rnd(k * 3.0 + sgn).toFloat() * 1.1f)
                blit(atlas.trees[k and 1], c.sx(x, y), c.sy(y), c.laneW * c.s(y))
            }
        }
        // torch posts with flickering flames
        val tn = 5
        val tq = phase * tn
        val tf = tq - floor(tq)
        val tb = floor(tq).toInt()
        for (m in tn downTo 0) {
            val y = (m - tf) / tn * 1.05f
            if (y < -0.25f || y > 1.05f) continue
            val k = ((m + tb) % tn + tn) % tn
            for (side in 0 until 2) {
                val x = if (side == 0) -1.7f else 1.7f
                val sx = c.sx(x, y); val sy = c.sy(y); val u = c.laneW * c.s(y)
                blit(atlas.torch, sx, sy, u)
                val flick = 0.55f + 0.15f * sin(time * 9f + k)
                blit(atlas.glows[LaneAtlas.GLOW_ORANGE], sx, sy - 0.62f * u, u * 0.5f, flick)
                val fl = sin(time * 10f + k) * 0.02f
                drawOval(Color(0xFFFFD070), Offset(sx - 0.05f * u, sy - (0.8f + fl) * u), Size(0.1f * u, 0.22f * u))
            }
        }
    }

    private fun DrawScope.drawCaptions(c: Cam) {
        val cv = drawContext.canvas.nativeCanvas
        val y = c.sy(-0.34f)
        fillPaint.textSize = c.w * 0.03f
        fillPaint.color = 0xCC96D7FF.toInt(); cv.drawText("RECRUITS", c.sx(-1f, -0.34f), y, fillPaint)
        fillPaint.color = 0x88FFFFFF.toInt(); cv.drawText("BATTLE", c.sx(0f, -0.34f), y, fillPaint)
        fillPaint.color = 0xCCFFE182.toInt(); cv.drawText("ARMORY", c.sx(1f, -0.34f), y, fillPaint)
    }

    // ------------------------------------------------------------------ gates and walls

    private fun DrawScope.drawGate(c: Cam, g: LaneGame, gate: com.baraka.game.legionlanes.model.Gate, hero: Hero, time: Float) {
        val y = gate.y
        if (y > 1.1f) return
        val s = c.s(y)
        val sx = c.sx(gate.lane.toFloat(), y); val sy = c.sy(y)
        var alpha = 1f; var scale = 1f
        when (gate.state) {
            1 -> { val t = gate.stateTime / 0.4f; if (t >= 1f) return; alpha = 1f - t; scale = 1f + t * 0.35f }
            2 -> alpha = 0.4f
            3 -> alpha = 0.55f
        }
        val u = c.laneW * s * 0.96f / 100f * scale
        val recruit = gate.kind == GateKind.RECRUIT
        val style = when (gate.kind) { GateKind.RECRUIT -> 0; GateKind.WEAPON -> 1; GateKind.MULTIPLY -> 2; GateKind.PENALTY -> 3 }
        blit(atlas.gates[style], sx, sy, u, alpha)
        val pulse = 0.5f + 0.5f * sin(time * 3f + gate.lane)
        val glowIdx = when (style) { 0 -> LaneAtlas.GLOW_BLUE; 1 -> LaneAtlas.GLOW_GOLD; 2 -> LaneAtlas.GLOW_PURPLE; else -> LaneAtlas.GLOW_RED }
        blit(atlas.glows[glowIdx], sx - 46f * u, sy - 80f * u, 16f * u, (0.5f + 0.3f * pulse) * alpha)
        blit(atlas.glows[glowIdx], sx + 46f * u, sy - 80f * u, 16f * u, (0.5f + 0.3f * pulse) * alpha)

        // moving scanlines in the field
        withTransform({ translate(sx, sy); scale(u, u, Offset.Zero) }) {
            clipRect(-43f, -64f, 43f, -2f) {
                for (k in 0 until 6) {
                    val yy = ((k * 12f + time * 18f) % 72f) - 66f
                    drawRect(Color.White.copy(alpha = (0.1f + 0.05f * pulse) * alpha), Offset(-43f, yy), Size(86f, 2f))
                }
            }
        }
        if (gate.state == 3) {
            withTransform({ translate(sx, sy); scale(u, u, Offset.Zero) }) {
                drawRect(Color(0xFF0A0A14).copy(alpha = 0.5f), Offset(-43f, -64f), Size(86f, 62f))
                gateText("SEALED", 0f, -30f, 12f, 0xFFFF8A80.toInt(), 1f)
            }
            return
        }
        if (gate.state == 2) return
        if (gate.kind == GateKind.MULTIPLY) {
            withTransform({ translate(sx, sy); scale(u, u, Offset.Zero) }) { gateText("x${gate.amount}", 0f, -22f, 40f, 0xFFE9D6FF.toInt(), alpha) }
        } else if (gate.kind == GateKind.PENALTY) {
            withTransform({ translate(sx, sy); scale(u, u, Offset.Zero) }) { gateText("-${gate.amount}", 0f, -22f, 40f, 0xFFFFB3B3.toInt(), alpha) }
        } else if (recruit) {
            blit(atlas.heroes[hero.ordinal][0], sx - 18f * u, sy - 8f * u, 30f * u, alpha)
            withTransform({ translate(sx, sy); scale(u, u, Offset.Zero) }) { gateText(AMT[gate.amount.coerceIn(0, 4)], 16f, -24f, 34f, 0xFFFFFFFF.toInt(), alpha) }
        } else {
            val cur = g.weapon
            val next = cur.next
            if (next != null) {
                blit(atlas.weapons[cur.ordinal], sx - 22f * u, sy - 10f * u, 22f * u, alpha)
                blit(atlas.weapons[next.ordinal], sx + 24f * u, sy - 10f * u, 22f * u, alpha)
                withTransform({ translate(sx, sy); scale(u, u, Offset.Zero) }) {
                    drawLine(Color.White.copy(alpha = alpha), Offset(-6f, -32f), Offset(6f, -32f), 3f)
                    drawLine(Color.White.copy(alpha = alpha), Offset(1f, -37f), Offset(7f, -32f), 3f)
                    drawLine(Color.White.copy(alpha = alpha), Offset(1f, -27f), Offset(7f, -32f), 3f)
                    gateText(cur.shortName, -22f, -3f, 9f, 0xFFFFFFFF.toInt(), alpha, false)
                    gateText(next.shortName, 24f, -3f, 9f, 0xFFFFFFFF.toInt(), alpha, false)
                }
            } else {
                blit(atlas.weapons[cur.ordinal], sx - 20f * u, sy - 10f * u, 24f * u, alpha)
                withTransform({ translate(sx, sy); scale(u, u, Offset.Zero) }) { gateText("+15%", 18f, -26f, 22f, 0xFFFFE27A.toInt(), alpha) }
            }
        }
    }

    private fun DrawScope.gateText(text: String, x: Float, y: Float, size: Float, argb: Int, alpha: Float, outline: Boolean = true) {
        val cv = drawContext.canvas.nativeCanvas
        val a = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        fillPaint.textSize = size
        if (outline) {
            outlinePaint.textSize = size; outlinePaint.strokeWidth = size * 0.18f
            outlinePaint.alpha = a
            cv.drawText(text, x, y, outlinePaint)
        }
        fillPaint.color = (argb and 0x00FFFFFF) or (a shl 24)
        cv.drawText(text, x, y, fillPaint)
    }

    private fun DrawScope.drawWall(c: Cam, w: com.baraka.game.legionlanes.model.Wall) {
        val y = w.y
        if (y > 1.1f) return
        val s = c.s(y)
        var sx = c.sx(w.lane.toFloat(), y); var sy = c.sy(y)
        val u = c.laneW * s * 0.96f / 100f
        var alpha = 1f
        if (w.crumble > 0f) { alpha = 1f - w.crumble * 2f; sy += w.crumble * 24f * u; if (alpha <= 0f) return }
        if (w.flash > 0f) sx += sin(w.flash * 40f) * 1.5f * u
        val f = w.hits.toFloat() / w.maxHits
        val variant = if (f >= 0.7f) 0 else if (f >= 0.4f) 1 else if (f >= 0.2f) 2 else 3
        blit(atlas.walls[variant], sx, sy, u, alpha)
        withTransform({ translate(sx, sy); scale(u, u, Offset.Zero) }) {
            if (w.flash > 0f) drawRect(Color.White.copy(alpha = 0.35f * w.flash * alpha), Offset(-44f, -42f), Size(88f, 42f))
            if (w.crumble <= 0f) {
                drawRoundRect(Color(0xFF161225), Offset(-20f, -36f), Size(40f, 28f), CornerRadius(9f))
                drawRoundRect(Color(0xFFFFC23D), Offset(-20f, -36f), Size(40f, 28f), CornerRadius(9f), style = Stroke(2.5f))
                gateText(num(w.hits), 0f, -16f, 20f, 0xFFFFFFFF.toInt(), 1f, false)
                gateText("HITS", 0f, -9.5f, 7f, 0xFFFFC23D.toInt(), 1f, false)
            }
        }
    }

    // ------------------------------------------------------------------ monsters

    private fun DrawScope.drawMonsters(c: Cam, g: LaneGame) {
        var n = 0
        for (i in g.monsters.indices) if (g.monsters[i].active) order[n++] = i
        // far (large y) first
        for (i in 1 until n) {
            val v = order[i]; val vy = g.monsters[v].y
            var j = i - 1
            while (j >= 0 && g.monsters[order[j]].y < vy) { order[j + 1] = order[j]; j-- }
            order[j + 1] = v
        }
        for (k in 0 until n) {
            val m = g.monsters[order[k]]
            val t = m.type
            val frames = atlas.monsters[t.ordinal]
            val rate = when (t) { com.baraka.game.legionlanes.model.MonsterType.BAT -> 3.2f; com.baraka.game.legionlanes.model.MonsterType.SLIME -> 1.1f; else -> 1.6f }
            val fi = (((m.phase * rate) % 1f) * frames.size).toInt().coerceIn(0, frames.size - 1)
            val sp = frames[fi]
            val s = c.s(m.y)
            val sx = c.sx(m.x, m.y)
            var u = c.laneW * s * t.size
            var sy = c.sy(m.y)
            var alpha = 1f
            if (m.dying > 0f) { alpha = m.dying / 0.35f; u *= 0.7f + 0.3f * alpha }
            else {
                if (t.flying) sy += sin(m.phase * 3f) * 0.05f * u
                else sy -= abs(sin(m.phase * 6f)) * 0.03f * u
                if (m.lunge > 0f) { u *= 1f + m.lunge * 0.1f; sy += m.lunge * 0.12f * u }
            }
            blit(sp, sx, sy, u, alpha)
            if (m.flash > 0.02f) blit(sp, sx, sy, u, m.flash * 0.85f * alpha, true)
            if (m.dying <= 0f && (m.hp < m.maxHp || t.boss)) {
                val bw = max(24f, t.radius * 2f * c.laneW * s * 1.5f)
                val bh = max(3f, 5f * s * (if (t.boss) 1.6f else 1f))
                val bx = sx - bw / 2f; val by = sy + sp.t * u - bh - 4f
                drawRect(Color(0xA6000000), Offset(bx - 1f, by - 1f), Size(bw + 2f, bh + 2f))
                val f = (m.hp / m.maxHp).coerceIn(0f, 1f)
                drawRect(if (f > 0.5f) Color(0xFF47E07A) else if (f > 0.25f) Color(0xFFFFB33A) else Color(0xFFFF5A5F), Offset(bx, by), Size(bw * f, bh))
            }
        }
    }

    // ------------------------------------------------------------------ shots and squad

    private fun DrawScope.drawShots(c: Cam, g: LaneGame) {
        val cv = drawContext.canvas
        for (i in g.shots.indices) {
            val sh = g.shots[i]
            if (!sh.active) continue
            val spin = sh.weapon.shot == ShotKind.DAGGER || sh.weapon.shot == ShotKind.AXE
            val sp = atlas.shots[sh.weapon.ordinal]
            for (k in 2 downTo 0) {
                val y = sh.y - sh.vy * 0.035f * k
                if (y < -0.2f || y > 1.1f) continue
                val s = c.s(y)
                val px = c.sx(sh.x, y); val py = c.sy(y) - 0.32f * c.laneW * s
                val u = c.laneW * s * 0.3f
                val a = if (k == 0) 1f else if (k == 1) 0.35f else 0.18f
                if (spin) {
                    cv.save(); cv.translate(px, py); cv.rotate((sh.age * 14f + sh.spin) * 57.2958f)
                    blit(sp, 0f, 0f, u, a); cv.restore()
                } else blit(sp, px, py, u, a)
            }
        }
    }

    private fun DrawScope.drawSquad(c: Cam, g: LaneGame, hero: Hero, time: Float) {
        val n = g.warriors
        if (n <= 0) return
        val cv = drawContext.canvas
        val frames = atlas.heroes[hero.ordinal]
        val weapon = atlas.weapons[g.weapon.ordinal]
        val shooters = g.shooters()
        for (i in 0 until n) {
            val wx = g.squadX + LaneGame.slotX(i, n)
            val wy = LaneGame.slotY(i)
            val s = c.s(wy)
            val sx = c.sx(wx, wy)
            val u = c.laneW * s * 0.5f
            var sy = c.sy(wy)
            val fi = (((time * 1.2f + i * 0.23f) % 1f) * HERO_FRAMES).toInt().coerceIn(0, HERO_FRAMES - 1)
            if (g.phase == LaneGame.Phase.DYING) sy += 0.05f * u
            blit(frames[fi], sx, sy, u, if (g.phase == LaneGame.Phase.DYING) 0.6f else 1f)
            cv.save()
            cv.translate(sx + HAND_X * u, sy + (HAND_Y + 0.01f) * u)
            cv.rotate(7f - g.squadRecoil * 12f)
            blit(weapon, 0f, 0f, u * 0.62f)
            cv.restore()
            if (g.squadRecoil > 0.55f && i < shooters) {
                blit(atlas.glows[LaneAtlas.GLOW_GOLD], sx + HAND_X * u, sy + (HAND_Y - 0.55f) * u, u * 0.28f, (g.squadRecoil - 0.4f) * 1.1f)
            }
        }
    }

    // ------------------------------------------------------------------ particles and texts

    private fun DrawScope.drawParticles(c: Cam, g: LaneGame) {
        val f = g.fx
        for (i in 0 until f.highWater) {
            val life = f.life[i]
            if (life <= 0f) continue
            val lf = life / f.maxLife[i]
            val y = f.y[i]
            if (y > 1.1f || y < -0.4f) continue
            val s = c.s(y)
            val u = c.laneW * s
            val px = c.sx(f.x[i], y); val py = c.sy(y) - f.z[i] * u
            val r = f.size[i] * u
            val color = Color(f.color[i])
            when (f.kind[i]) {
                Fx.SPARK -> drawCircle(color.copy(alpha = lf), max(1.5f, r * 1.2f), Offset(px, py))
                Fx.PUFF -> drawCircle(color.copy(alpha = lf * 0.6f), r * (1f + (1f - lf) * 1.5f), Offset(px, py))
                Fx.RING -> {
                    val rr = (f.size[i] + (1f - lf) * 0.55f) * u
                    drawOval(color.copy(alpha = lf), Offset(px - rr, py - rr * 0.35f), Size(rr * 2f, rr * 0.7f), style = ringStroke)
                }
                Fx.CHUNK -> drawRect(color.copy(alpha = min(1f, lf * 2f)), Offset(px - r * 0.7f, py - r * 0.7f), Size(r * 1.4f, r * 1.4f))
                Fx.SOUL -> blit(atlas.glows[LaneAtlas.GLOW_WHITE], px, py, r * 3f, lf * 0.7f)
            }
        }
    }

    private fun DrawScope.drawTexts(c: Cam, g: LaneGame) {
        val tx = g.texts
        val cv = drawContext.canvas.nativeCanvas
        for (i in 0 until tx.capacity) {
            val life = tx.life[i]
            if (life <= 0f) continue
            val lf = life / tx.maxLife[i]
            val y = tx.y[i]
            val s = c.s(y)
            val size = c.laneW * 0.2f * tx.scale[i] * (0.6f + 0.4f * s)
            val px = c.sx(tx.x[i], y); val py = c.sy(y) - tx.z[i] * c.laneW * s
            val a = (min(1f, lf * 2.5f) * 255f).toInt()
            outlinePaint.textSize = size; outlinePaint.strokeWidth = size * 0.2f; outlinePaint.alpha = a
            cv.drawText(tx.text[i], px, py, outlinePaint)
            fillPaint.textSize = size
            fillPaint.color = (tx.color[i] and 0x00FFFFFF) or (a shl 24)
            cv.drawText(tx.text[i], px, py, fillPaint)
        }
    }

    // ------------------------------------------------------------------ HUD

    private fun DrawScope.drawHud(c: Cam, g: LaneGame, hero: Hero, topInset: Float) {
        val k = c.w / 1080f
        val cv = drawContext.canvas.nativeCanvas
        val pill = Color(0xB30A0C1E)
        val top = topInset + 12f * k
        val lv = g.level
        if (lv != null) {
            if (levelIdN != lv.id) {
                levelIdN = lv.id; waveStr = lv.label
                scoreStr = if (lv.goalWeapon != null) "GOAL ${lv.goalWarriors}+  ${lv.goalWeapon.shortName}" else "GOAL ${lv.goalWarriors}+ WARRIORS"
            }
        } else {
            if (g.wave != waveN) { waveN = g.wave; waveStr = "WAVE ${g.wave}" }
            if (g.score != scoreN) { scoreN = g.score; scoreStr = fmt(g.score) }
        }
        if (g.warriors != squadN) { squadN = g.warriors; squadStr = "x ${g.warriors}" }

        // wave pill
        drawRoundRect(pill, Offset(16f * k, top), Size(250f * k, 66f * k), CornerRadius(33f * k))
        fillPaint.textAlign = Paint.Align.LEFT
        fillPaint.textSize = 34f * k; fillPaint.color = 0xFFFFC23D.toInt()
        cv.drawText(waveStr, 42f * k, top + 46f * k, fillPaint)
        // score pill
        drawRoundRect(pill, Offset(c.w / 2f - 160f * k, top), Size(320f * k, 66f * k), CornerRadius(33f * k))
        fillPaint.textAlign = Paint.Align.CENTER
        fillPaint.textSize = (if (lv != null) 30f else 38f) * k; fillPaint.color = 0xFFFFFFFF.toInt()
        cv.drawText(scoreStr, c.w / 2f, top + 48f * k, fillPaint)
        if (lv != null && g.levelLength > 0f) {
            val f = (g.time / g.levelLength).coerceIn(0f, 1f)
            drawRoundRect(Color(0x55FFFFFF), Offset(c.w / 2f - 130f * k, top + 56f * k), Size(260f * k, 5f * k), CornerRadius(3f * k))
            drawRoundRect(Color(0xFFFFC23D), Offset(c.w / 2f - 130f * k, top + 56f * k), Size(260f * k * f, 5f * k), CornerRadius(3f * k))
        }
        // squad chip
        val r2 = top + 78f * k
        drawRoundRect(pill, Offset(16f * k, r2), Size(250f * k, 76f * k), CornerRadius(38f * k))
        blit(atlas.heroes[hero.ordinal][0], 62f * k, r2 + 68f * k, 66f * k)
        fillPaint.textAlign = Paint.Align.LEFT
        fillPaint.textSize = 42f * k; fillPaint.color = 0xFFFFFFFF.toInt()
        cv.drawText(squadStr, 108f * k, r2 + 52f * k, fillPaint)
        // weapon chip
        val r3 = r2 + 88f * k
        drawRoundRect(pill, Offset(16f * k, r3), Size(340f * k, 76f * k), CornerRadius(38f * k))
        val cv2 = drawContext.canvas
        cv2.save(); cv2.translate(52f * k, r3 + 58f * k); cv2.rotate(28f)
        blit(atlas.weapons[g.weapon.ordinal], 0f, 0f, 50f * k); cv2.restore()
        fillPaint.textSize = 28f * k; fillPaint.color = 0xFFFFC23D.toInt()
        cv.drawText(g.weapon.label.uppercase(), 92f * k, r3 + 48f * k, fillPaint)
        fillPaint.textAlign = Paint.Align.CENTER

        // boss bar
        val boss = g.boss
        if (boss != null && boss.dying <= 0f) {
            val bw = 460f * k
            val by = top + 76f * k
            val bx = c.w / 2f - bw / 2f
            drawRoundRect(pill, Offset(bx, by), Size(bw, 44f * k), CornerRadius(22f * k))
            drawRoundRect(Color(0xFFFF5A5F), Offset(bx + 8f * k, by + 8f * k), Size((bw - 16f * k) * (boss.hp / boss.maxHp).coerceIn(0f, 1f), 28f * k), CornerRadius(14f * k))
            fillPaint.textSize = 22f * k; fillPaint.color = 0xFFFFFFFF.toInt()
            cv.drawText(boss.type.label.uppercase(), c.w / 2f, by + 31f * k, fillPaint)
        }
    }

    private fun DrawScope.drawBanner(c: Cam, g: LaneGame) {
        val t = g.bannerTimer
        if (t <= 0f || g.phase != LaneGame.Phase.PLAYING) return
        val k = c.w / 1080f
        val elapsed = 2f - t
        val sc = 0.6f + 0.4f * min(1f, elapsed / 0.22f)
        val a = (min(1f, t / 0.4f) * 255f).toInt()
        val size = 96f * k * sc
        val cv = drawContext.canvas.nativeCanvas
        outlinePaint.textSize = size; outlinePaint.strokeWidth = size * 0.16f; outlinePaint.alpha = a
        cv.drawText(g.bannerText, c.w / 2f, c.h * 0.33f, outlinePaint)
        fillPaint.textSize = size
        fillPaint.color = (if (g.bannerBoss) 0xFFFF5A5F.toInt() else 0xFFFFC23D.toInt()) and 0x00FFFFFF or (a shl 24)
        cv.drawText(g.bannerText, c.w / 2f, c.h * 0.33f, fillPaint)
    }

    // ------------------------------------------------------------------ helpers

    private fun DrawScope.blit(sp: Sprite, x: Float, y: Float, u: Float, alpha: Float = 1f, useFlash: Boolean = false) {
        val img = if (useFlash) (sp.flash ?: return) else sp.img
        val dw = ((sp.r - sp.l) * u).roundToInt()
        val dh = ((sp.b - sp.t) * u).roundToInt()
        if (dw < 1 || dh < 1) return
        drawImage(
            img, IntOffset.Zero, IntSize(img.width, img.height),
            IntOffset((x + sp.l * u).roundToInt(), (y + sp.t * u).roundToInt()), IntSize(dw, dh),
            alpha, Fill, null, BlendMode.SrcOver, FilterQuality.Medium
        )
    }

    private fun fmt(v: Int): String {
        if (v < 1000) return v.toString()
        val sb = StringBuilder()
        val s = v.toString()
        for (i in s.indices) { if (i > 0 && (s.length - i) % 3 == 0) sb.append(','); sb.append(s[i]) }
        return sb.toString()
    }

    companion object {
        private val AMT = arrayOf("+0", "+1", "+2", "+3", "+4")
        private val NUMS = Array(200) { it.toString() }
        private fun num(v: Int): String = if (v in 0..199) NUMS[v] else v.toString()

        /** Screen x -> world x at the squad line, for touch input. */
        fun worldX(px: Float, width: Float): Float = (px - width / 2f) / (width * 0.33f)
    }
}
