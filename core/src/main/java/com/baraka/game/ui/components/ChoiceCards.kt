package com.baraka.game.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One shared "pick one of several" row: equal-height clickable cards with the same shape,
 * padding and spacing in every game, so a refit/level-up/upgrade choice screen looks and
 * behaves the same everywhere instead of each game laying it out differently (see
 * docs/feedback-backlog.md F2). Each game supplies its own icon (Material `Icon`, a custom
 * vector drawn on `Canvas`, whatever it already uses) and copy as [content] - use
 * [ChoiceCardTitle] / [ChoiceCardBlurb] / [ChoiceCardDelta] inside it to also match F3's
 * "icon + short label + delta, not a sentence" shape.
 */
@Composable
fun <T> ChoiceCardRow(
    items: List<T>,
    onSelect: (T) -> Unit,
    cardColor: Color,
    modifier: Modifier = Modifier,
    spacing: Dp = 10.dp,
    content: @Composable ColumnScope.(T) -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        items.forEach { item ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(cardColor, RoundedCornerShape(14.dp))
                    .clickable { onSelect(item) }
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) { content(item) }
        }
    }
}

/** Short bold title, 1-2 words. Wraps rather than truncating - a card that grows vertically beats cut text. */
@Composable
fun ChoiceCardTitle(text: String, color: Color) {
    Text(text, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
}

/** One short plain-words line, not a full sentence. Grows the card vertically rather than being ellipsized. */
@Composable
fun ColumnScope.ChoiceCardBlurb(text: String, color: Color) {
    Text(text, color = color, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
}

/** "now -> next" delta: small muted current value, bold accent next value, with a caller-supplied arrow. */
@Composable
fun ChoiceCardDelta(now: String, next: String, mutedColor: Color, accentColor: Color, arrow: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(now, color = mutedColor, fontSize = 11.sp, textAlign = TextAlign.Center)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            arrow()
            Text(next, color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}
