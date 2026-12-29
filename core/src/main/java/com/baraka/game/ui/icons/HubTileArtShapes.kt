package com.baraka.game.ui.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Every scene below is authored in a fixed 64x64 virtual grid (matching the original
 * mockup) and scaled uniformly to whatever square area the caller passes - see [vp]/[vl].
 * Pure line/shape drawing, no text, no bitmaps: cheap to draw on every tile every frame the
 * hub recomposes.
 */
fun DrawScope.drawHubTileArt(art: HubTileArt) {
    val scale = size.minDimension / 64f
    fun p(x: Float, y: Float) = Offset(x * scale, y * scale)
    fun l(v: Float) = v * scale

    when (art) {
        HubTileArt.RoadRush -> {
            drawRoundRect(Color(0xFFB71C1C), p(8f, 8f), androidx.compose.ui.geometry.Size(l(48f), l(48f)), androidx.compose.ui.geometry.CornerRadius(l(6f)))
            drawRect(Color.White.copy(alpha = 0.6f), p(26f, 8f), androidx.compose.ui.geometry.Size(l(4f), l(48f)))
            drawRoundRect(Color.White, p(18f, 18f), androidx.compose.ui.geometry.Size(l(12f), l(20f)), androidx.compose.ui.geometry.CornerRadius(l(3f)))
            drawCircle(Color(0xFF333333), l(3f), p(21f, 40f))
            drawCircle(Color(0xFF333333), l(3f), p(27f, 40f))
        }
        HubTileArt.Breakout -> {
            val brickW = l(10f)
            val brickH = l(6f)
            listOf(10f to 12f, 22f to 12f, 34f to 12f, 46f to 12f, 16f to 20f, 28f to 20f, 40f to 20f).forEach { (x, y) ->
                drawRect(Color(0xFF01579B), p(x, y), androidx.compose.ui.geometry.Size(brickW, brickH))
            }
            drawCircle(Color.White, l(4f), p(32f, 40f))
            drawRoundRect(Color(0xFF01579B), p(20f, 52f), androidx.compose.ui.geometry.Size(l(24f), l(5f)), androidx.compose.ui.geometry.CornerRadius(l(2f)))
        }
        HubTileArt.SpaceInvaders -> {
            drawRect(Color(0xFF1B5E20), p(24f, 10f), androidx.compose.ui.geometry.Size(l(16f), l(6f)))
            drawRect(Color(0xFF1B5E20), p(18f, 16f), androidx.compose.ui.geometry.Size(l(28f), l(6f)))
            drawRect(Color(0xFF1B5E20), p(12f, 22f), androidx.compose.ui.geometry.Size(l(40f), l(10f)))
            drawRect(Color(0xFF1B5E20), p(18f, 32f), androidx.compose.ui.geometry.Size(l(6f), l(6f)))
            drawRect(Color(0xFF1B5E20), p(40f, 32f), androidx.compose.ui.geometry.Size(l(6f), l(6f)))
            listOf(10f, 22f, 34f, 46f).forEach { x ->
                drawRect(Color(0xFF2E7D32), p(x, 46f), androidx.compose.ui.geometry.Size(l(8f), l(8f)))
            }
        }
        HubTileArt.MissileCommand -> {
            drawRect(Color(0xFFBF360C), p(6f, 44f), androidx.compose.ui.geometry.Size(l(10f), l(14f)))
            drawRect(Color(0xFFBF360C), p(18f, 38f), androidx.compose.ui.geometry.Size(l(10f), l(20f)))
            drawRect(Color(0xFFBF360C), p(30f, 46f), androidx.compose.ui.geometry.Size(l(10f), l(12f)))
            drawRect(Color(0xFFBF360C), p(42f, 36f), androidx.compose.ui.geometry.Size(l(10f), l(22f)))
            drawLine(Color(0xFFFFF59D), p(54f, 8f), p(32f, 40f), l(3f), cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFF59D), l(5f), p(32f, 40f))
        }
        HubTileArt.Snake -> {
            val path = Path().apply {
                moveTo(10f * scale, 30f * scale)
                cubicTo(14f * scale, 14f * scale, 26f * scale, 12f * scale, 32f * scale, 20f * scale)
                cubicTo(40f * scale, 26f * scale, 36f * scale, 36f * scale, 40f * scale, 38f * scale)
                cubicTo(44f * scale, 40f * scale, 44f * scale, 44f * scale, 48f * scale, 44f * scale)
            }
            drawPath(path, Color(0xFF1B5E20), style = Stroke(width = l(9f), cap = StrokeCap.Round))
            drawCircle(Color(0xFF1B5E20), l(6f), p(10f, 30f))
            drawCircle(Color(0xFFC62828), l(5f), p(50f, 16f))
        }
        HubTileArt.Asteroids -> {
            val rock = Path().apply {
                moveTo(20f * scale, 10f * scale)
                lineTo(36f * scale, 16f * scale)
                lineTo(32f * scale, 32f * scale)
                lineTo(44f * scale, 40f * scale)
                lineTo(34f * scale, 54f * scale)
                lineTo(18f * scale, 46f * scale)
                lineTo(10f * scale, 30f * scale)
                close()
            }
            drawPath(rock, Color(0xFF424242))
            val chunk = Path().apply {
                moveTo(40f * scale, 46f * scale)
                lineTo(54f * scale, 50f * scale)
                lineTo(50f * scale, 60f * scale)
                lineTo(38f * scale, 56f * scale)
                close()
            }
            drawPath(chunk, Color(0xFF616161))
        }
        HubTileArt.KnightSurvivor -> {
            drawRect(Color(0xFFE1BEE7), p(24f, 28f), androidx.compose.ui.geometry.Size(l(16f), l(26f)))
            val roof = Path().apply {
                moveTo(24f * scale, 28f * scale)
                lineTo(32f * scale, 16f * scale)
                lineTo(40f * scale, 28f * scale)
                close()
            }
            drawPath(roof, Color(0xFFE1BEE7))
            drawLine(Color(0xFFFFD54F), p(46f, 14f), p(30f, 30f), l(4f), cap = StrokeCap.Round)
            drawCircle(Color(0xFF2E0036), l(4f), p(14f, 50f))
            drawCircle(Color(0xFF2E0036), l(4f), p(50f, 52f))
            drawCircle(Color(0xFF2E0036), l(4f), p(34f, 56f))
        }
        HubTileArt.NumberCorridor -> {
            drawRect(Color(0xFF004D5B), p(4f, 26f), androidx.compose.ui.geometry.Size(l(56f), l(12f)))
            drawCircle(Color.White, l(4f), p(32f, 14f))
        }
        HubTileArt.ClashDecks -> {
            drawRoundRect(Color(0xFFC5CAE9), p(12f, 10f), androidx.compose.ui.geometry.Size(l(20f), l(28f)), androidx.compose.ui.geometry.CornerRadius(l(3f)))
            drawRoundRect(Color(0xFF7986CB), p(30f, 16f), androidx.compose.ui.geometry.Size(l(20f), l(28f)), androidx.compose.ui.geometry.CornerRadius(l(3f)))
            drawCircle(Color.White, l(5f), p(40f, 30f))
        }
        HubTileArt.MemoryMatch -> {
            drawRoundRect(Color.White, p(8f, 16f), androidx.compose.ui.geometry.Size(l(20f), l(28f)), androidx.compose.ui.geometry.CornerRadius(l(3f)))
            drawRoundRect(Color.White, p(36f, 16f), androidx.compose.ui.geometry.Size(l(20f), l(28f)), androidx.compose.ui.geometry.CornerRadius(l(3f)))
            val star1 = Path().apply { moveTo(14f * scale, 24f * scale); lineTo(18f * scale, 30f * scale); lineTo(22f * scale, 22f * scale) }
            drawPath(star1, Color(0xFFF44336), style = Stroke(width = l(2.5f), cap = StrokeCap.Round))
            val star2 = Path().apply { moveTo(42f * scale, 24f * scale); lineTo(46f * scale, 30f * scale); lineTo(50f * scale, 22f * scale) }
            drawPath(star2, Color(0xFFF44336), style = Stroke(width = l(2.5f), cap = StrokeCap.Round))
        }
        HubTileArt.NumberCruncher -> {
            drawCircle(Color.White, l(12f), p(20f, 40f))
            drawCircle(Color.White, l(10f), p(44f, 24f))
            drawLine(Color.White, p(28f, 36f), p(36f, 30f), l(3f), cap = StrokeCap.Round)
        }
        HubTileArt.SnakesLadders -> {
            drawRect(Color.Transparent, p(8f, 8f), androidx.compose.ui.geometry.Size(l(48f), l(48f)), style = Stroke(l(2f)))
            drawLine(Color(0xFF004D40), p(8f, 24f), p(56f, 24f), l(1.5f))
            drawLine(Color(0xFF004D40), p(8f, 40f), p(56f, 40f), l(1.5f))
            drawLine(Color(0xFF004D40), p(24f, 8f), p(24f, 56f), l(1.5f))
            drawLine(Color(0xFF004D40), p(40f, 8f), p(40f, 56f), l(1.5f))
            val snakePath = Path().apply {
                moveTo(48f * scale, 48f * scale)
                cubicTo(40f * scale, 42f * scale, 56f * scale, 30f * scale, 48f * scale, 16f * scale)
            }
            drawPath(snakePath, Color(0xFF80CBC4), style = Stroke(width = l(3f), cap = StrokeCap.Round))
            drawLine(Color(0xFFFFD54F), p(16f, 48f), p(16f, 16f), l(3f), cap = StrokeCap.Round)
            drawLine(Color(0xFFFFD54F), p(12f, 20f), p(20f, 20f), l(3f), cap = StrokeCap.Round)
        }
        HubTileArt.BaseDefender -> {
            drawRect(Color(0xFFBF360C), p(24f, 40f), androidx.compose.ui.geometry.Size(l(16f), l(16f)))
            drawRect(Color(0xFFD84315), p(28f, 20f), androidx.compose.ui.geometry.Size(l(8f), l(22f)))
            val left = Path().apply { moveTo(8f * scale, 50f * scale); lineTo(20f * scale, 38f * scale); lineTo(24f * scale, 48f * scale); lineTo(12f * scale, 56f * scale); close() }
            drawPath(left, Color(0xFF6D4C41))
            val right = Path().apply { moveTo(48f * scale, 38f * scale); lineTo(56f * scale, 48f * scale); lineTo(52f * scale, 56f * scale); lineTo(44f * scale, 46f * scale); close() }
            drawPath(right, Color(0xFF6D4C41))
        }
        HubTileArt.Battleship -> {
            drawRect(Color(0xFF01579B), p(6f, 38f), androidx.compose.ui.geometry.Size(l(52f), l(14f)))
            drawRect(Color(0xFF01579B), p(16f, 26f), androidx.compose.ui.geometry.Size(l(10f), l(14f)))
            drawRect(Color(0xFF01579B), p(32f, 20f), androidx.compose.ui.geometry.Size(l(8f), l(20f)))
            drawCircle(Color.White.copy(alpha = 0.9f), l(5f), p(46f, 18f))
            drawCircle(Color(0xFFB3E5FC), l(3f), p(12f, 14f))
        }
        HubTileArt.TrainSurvivor -> {
            drawRoundRect(Color(0xFF4A0000), p(8f, 30f), androidx.compose.ui.geometry.Size(l(44f), l(14f)), androidx.compose.ui.geometry.CornerRadius(l(3f)))
            drawCircle(Color(0xFF2B0000), l(5f), p(18f, 48f))
            drawCircle(Color(0xFF2B0000), l(5f), p(42f, 48f))
            drawRect(Color(0xFF4A0000), p(16f, 20f), androidx.compose.ui.geometry.Size(l(10f), l(10f)))
            drawLine(Color(0xFFFFCDD2), p(52f, 34f), p(60f, 30f), l(3f), cap = StrokeCap.Round)
        }
        HubTileArt.Dreadnought -> {
            val wave = Path().apply {
                moveTo(4f * scale, 44f * scale)
                quadraticBezierTo(32f * scale, 56f * scale, 60f * scale, 44f * scale)
                lineTo(60f * scale, 50f * scale)
                quadraticBezierTo(32f * scale, 62f * scale, 4f * scale, 50f * scale)
                close()
            }
            drawPath(wave, Color(0xFF163A4F))
            drawRoundRect(Color(0xFF163A4F), p(18f, 26f), androidx.compose.ui.geometry.Size(l(28f), l(16f)), androidx.compose.ui.geometry.CornerRadius(l(2f)))
            drawRect(Color(0xFF163A4F), p(26f, 14f), androidx.compose.ui.geometry.Size(l(6f), l(14f)))
            drawLine(Color(0xFFB3D4E6), p(46f, 20f), p(56f, 16f), l(3f), cap = StrokeCap.Round)
        }
        HubTileArt.TunnelCrew -> {
            drawRect(Color(0xFF4E342E), p(4f, 44f), androidx.compose.ui.geometry.Size(l(56f), l(10f)))
            drawRect(Color(0xFF3E2723), p(18f, 30f), androidx.compose.ui.geometry.Size(l(28f), l(14f)))
            drawCircle(Color(0xFFFFCCBC), l(4f), p(28f, 36f))
            drawCircle(Color(0xFFFFCCBC), l(4f), p(38f, 36f))
            drawRect(Color(0xFF4E342E), p(50f, 44f), androidx.compose.ui.geometry.Size(l(4f), l(10f)))
        }
        HubTileArt.Minesweeper -> {
            drawRect(Color.Transparent, p(8f, 8f), androidx.compose.ui.geometry.Size(l(48f), l(48f)), style = Stroke(l(2f)))
            drawLine(Color(0xFF006064), p(8f, 24f), p(56f, 24f), l(1.5f))
            drawLine(Color(0xFF006064), p(8f, 40f), p(56f, 40f), l(1.5f))
            drawLine(Color(0xFF006064), p(24f, 8f), p(24f, 56f), l(1.5f))
            drawLine(Color(0xFF006064), p(40f, 8f), p(40f, 56f), l(1.5f))
            drawCircle(Color(0xFF263238), l(6f), p(32f, 48f))
            drawLine(Color(0xFFC62828), p(16f, 18f), p(16f, 30f), l(3f), cap = StrokeCap.Round)
            val flag = Path().apply { moveTo(16f * scale, 16f * scale); lineTo(24f * scale, 20f * scale); lineTo(16f * scale, 24f * scale); close() }
            drawPath(flag, Color(0xFFC62828))
        }
        HubTileArt.CrateCrew -> {
            drawRect(Color.Transparent, p(10f, 10f), androidx.compose.ui.geometry.Size(l(44f), l(44f)), style = Stroke(l(2f)))
            drawRect(Color(0xFFA1662B), p(18f, 20f), androidx.compose.ui.geometry.Size(l(20f), l(20f)), style = androidx.compose.ui.graphics.drawscope.Fill)
            drawRect(Color(0xFF6D4C1F), p(18f, 20f), androidx.compose.ui.geometry.Size(l(20f), l(20f)), style = Stroke(l(2f)))
            drawRect(Color.Transparent, p(42f, 24f), androidx.compose.ui.geometry.Size(l(12f), l(12f)), style = Stroke(l(2f)))
        }
        HubTileArt.ArcShot -> {
            drawLine(Color(0xFF7A1F1F), p(14f, 54f), p(14f, 18f), l(4f), cap = StrokeCap.Round)
            drawLine(Color(0xFF7A1F1F), p(14f, 18f), p(24f, 28f), l(4f), cap = StrokeCap.Round)
            drawLine(Color(0xFF7A1F1F), p(14f, 18f), p(4f, 28f), l(4f), cap = StrokeCap.Round)
            val arc = Path().apply {
                moveTo(14f * scale, 36f * scale)
                quadraticBezierTo(34f * scale, 20f * scale, 54f * scale, 12f * scale)
            }
            drawPath(arc, Color(0xFFFFE0B2), style = Stroke(width = l(2f), cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(l(3f), l(3f)))))
            drawCircle(Color.White, l(5f), p(54f, 12f))
        }
        HubTileArt.LegionLanes -> {
            val road = Path().apply {
                moveTo(24f * scale, 6f * scale); lineTo(40f * scale, 6f * scale)
                lineTo(60f * scale, 58f * scale); lineTo(4f * scale, 58f * scale); close()
            }
            drawPath(road, Color(0xFF3D3358))
            val left = Path().apply {
                moveTo(24f * scale, 6f * scale); lineTo(29f * scale, 6f * scale)
                lineTo(23f * scale, 58f * scale); lineTo(4f * scale, 58f * scale); close()
            }
            drawPath(left, Color(0xFF58B8FF).copy(alpha = 0.45f))
            val right = Path().apply {
                moveTo(35f * scale, 6f * scale); lineTo(40f * scale, 6f * scale)
                lineTo(60f * scale, 58f * scale); lineTo(41f * scale, 58f * scale); close()
            }
            drawPath(right, Color(0xFFFFC23D).copy(alpha = 0.45f))
            drawRect(Color(0xFF58B8FF), p(8f, 30f), androidx.compose.ui.geometry.Size(l(12f), l(14f)))
            drawRect(Color(0xFFFFC23D), p(45f, 24f), androidx.compose.ui.geometry.Size(l(12f), l(14f)))
            drawCircle(Color(0xFF3FD96A), l(5f), p(31f, 22f))
            drawCircle(Color(0xFF8A5CC8), l(4f), p(35f, 33f))
            drawCircle(Color(0xFFE8F0FF), l(4.5f), p(32f, 50f))
            drawRect(Color(0xFFD6283A), p(30f, 44f), androidx.compose.ui.geometry.Size(l(4f), l(3f)))
            drawLine(Color(0xFFFFE9A8), p(32f, 44f), p(32f, 34f), l(2f), cap = StrokeCap.Round)
        }
        HubTileArt.LighthouseKeeper -> {
            drawRect(Color(0xFF1C3A54), p(8f, 46f), androidx.compose.ui.geometry.Size(l(48f), l(10f)))
            val tower = Path().apply {
                moveTo(26f * scale, 46f * scale)
                lineTo(29f * scale, 14f * scale)
                lineTo(35f * scale, 14f * scale)
                lineTo(38f * scale, 46f * scale)
                close()
            }
            drawPath(tower, Color(0xFFE0E6EA))
            drawRect(Color(0xFFB3261E), p(27f, 34f), androidx.compose.ui.geometry.Size(l(10f), l(6f)))
            drawRect(Color(0xFFFFD75E), p(26f, 10f), androidx.compose.ui.geometry.Size(l(12f), l(6f)))
            val beam = Path().apply {
                moveTo(32f * scale, 13f * scale)
                lineTo(58f * scale, 4f * scale)
                lineTo(58f * scale, 22f * scale)
                close()
            }
            drawPath(beam, Color(0xFFFFD75E).copy(alpha = 0.55f))
        }
    }
}
