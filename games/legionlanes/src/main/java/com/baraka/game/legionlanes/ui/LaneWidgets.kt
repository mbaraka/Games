package com.baraka.game.legionlanes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baraka.game.legionlanes.model.Hero
import com.baraka.game.legionlanes.model.LaneColors
import com.baraka.game.legionlanes.render.LaneAtlas
import kotlin.math.roundToInt

/** The game's one button: explicit colours everywhere, so no Material default can put dark text on a dark card. */
@Composable
fun LaneButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (primary) LaneColors.accent else LaneColors.card, shape)
            .border(1.dp, if (primary) LaneColors.accent else Color(0xFF3A4570), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (primary) LaneColors.onAccent else LaneColors.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
    }
}

/** A selectable hero card showing the baked hero sprite, its name and its perk in words. */
@Composable
internal fun HeroCard(hero: Hero, selected: Boolean, atlas: LaneAtlas, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .width(138.dp)
            .clip(shape)
            .background(if (selected) Color(0xFF26304F) else LaneColors.card, shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) LaneColors.accent else Color(0xFF2C3556), shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val sp = atlas.heroes[hero.ordinal][0]
        Canvas(Modifier.fillMaxWidth().height(116.dp)) {
            val ratio = sp.img.width.toFloat() / sp.img.height
            val h = size.height
            val w = h * ratio
            drawImage(
                sp.img, IntOffset.Zero, IntSize(sp.img.width, sp.img.height),
                IntOffset(((size.width - w) / 2f).roundToInt(), 0), IntSize(w.roundToInt(), h.roundToInt()),
                filterQuality = FilterQuality.Medium
            )
        }
        Text(hero.label, color = if (selected) LaneColors.accent else LaneColors.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text(hero.perk, color = LaneColors.muted, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 15.sp)
    }
}
