package com.baraka.game.lighthousekeeper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baraka.game.lighthousekeeper.data.LightRepository
import com.baraka.game.lighthousekeeper.model.GAME_LEVELS
import com.baraka.game.lighthousekeeper.model.ISLANDS
import com.baraka.game.lighthousekeeper.model.LightLevel
import com.baraka.game.lighthousekeeper.model.RescueLevel

/** Level select grouped by island/chapter; locked levels open as earlier ones are beaten. */
@Composable
fun LightMenuScreen(
    repo: LightRepository,
    progressRev: Int,
    listState: LazyListState,
    onPlay: (Int) -> Unit,
    onSettings: () -> Unit,
    onLogbook: () -> Unit,
    onExit: () -> Unit
) {
    progressRev
    val unlocked = repo.unlockedCount()
    val pages = repo.unlockedPages()
    Column(
        Modifier.fillMaxSize().background(LightColors.Bg).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightButton("< Hub", onClick = onExit)
            Text("LIGHTHOUSE KEEPER", color = LightColors.Text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            LightButton("Logbook (${pages.size}/${GAME_LEVELS.count { it.logTitle != null }})", onClick = onLogbook)
            LightButton("Settings", onClick = onSettings)
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            for (islandIdx in ISLANDS.indices) {
                val levels = GAME_LEVELS.withIndex().filter { it.value.islandIndex == islandIdx }
                if (levels.none { it.index < unlocked }) continue
                val island = ISLANDS[islandIdx]
                item {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(island.name.uppercase(), color = LightColors.Accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text(island.blurb, color = LightColors.Muted, fontSize = 12.sp)
                    }
                }
                for (row in levels.chunked(2)) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for ((i, level) in row) {
                                val open = i < unlocked
                                val best = repo.bestMoves(i)
                                val kindLabel = when (level) {
                                    is LightLevel -> if (best > 0) "Solved in $best taps" else "${level.mirrors.count { it.rotatable }} mirrors to turn"
                                    is RescueLevel -> if (best > 0) "Rescued in $best pulls" else "${level.pins.size} pins to pull"
                                    else -> ""
                                }
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .background(LightColors.Card, RoundedCornerShape(16.dp))
                                        .clickable(enabled = open) { onPlay(i) }
                                        .padding(12.dp)
                                        .alpha(if (open) 1f else 0.4f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        if (open) "LEVEL ${i + 1}" else "LEVEL ${i + 1}  -  LOCKED",
                                        color = if (open) LightColors.Accent else LightColors.Muted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(level.name, color = LightColors.Text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        kindLabel,
                                        color = if (best > 0) LightColors.Good else LightColors.Muted,
                                        fontSize = 12.sp
                                    )
                                    if (level.logTitle != null) {
                                        Text(
                                            if (i in pages) "★ Logbook page found" else "☆ Logbook page here",
                                            color = if (i in pages) LightColors.Good else LightColors.Muted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                            if (row.size == 1) Column(Modifier.weight(1f)) {}
                        }
                    }
                }
            }
        }
    }
}
