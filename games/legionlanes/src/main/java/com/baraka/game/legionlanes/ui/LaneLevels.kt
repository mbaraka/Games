package com.baraka.game.legionlanes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baraka.game.legionlanes.data.LaneRepository
import com.baraka.game.legionlanes.model.Campaign
import com.baraka.game.legionlanes.model.LaneColors
import com.baraka.game.legionlanes.model.Level

internal fun starString(n: Int): String = when (n) { 0 -> "\u2606\u2606\u2606"; 1 -> "\u2605\u2606\u2606"; 2 -> "\u2605\u2605\u2606"; else -> "\u2605\u2605\u2605" }

/** Campaign level select: one block per world, a card per level with its stars, locked until the previous level is cleared. */
@Composable
internal fun LaneLevels(repo: LaneRepository, onPlay: (Level) -> Unit, onBack: () -> Unit) {
    var selected by remember { mutableStateOf<Level?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) { LevelSimReport.runOnce() }
    Box(Modifier.fillMaxSize().background(LaneColors.background)) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                LaneButton("BACK", onBack)
                Spacer(Modifier.weight(1f))
                Text("CAMPAIGN", color = LaneColors.accent, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                Spacer(Modifier.weight(1f))
                Text("${repo.totalStars()}/${Campaign.all.size * 3} \u2605", color = LaneColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (world in Campaign.worlds) {
                    Text("WORLD ${world.id}: ${world.name.uppercase()}", color = LaneColors.accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(world.blurb, color = LaneColors.muted, fontSize = 12.sp)
                    for (row in world.levels.chunked(2)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            for (lv in row) LevelCard(lv, repo, { selected = lv }, Modifier.weight(1f))
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
        val sel = selected
        if (sel != null) LevelIntro(sel, repo.levelStars(sel), onStart = { selected = null; onPlay(sel) }, onClose = { selected = null })
    }
}

@Composable
private fun LevelCard(level: Level, repo: LaneRepository, onClick: () -> Unit, modifier: Modifier) {
    val unlocked = repo.isUnlocked(level)
    val stars = repo.levelStars(level)
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .background(if (unlocked) LaneColors.card else Color(0xFF0F1322), shape)
            .border(1.dp, if (unlocked && stars > 0) LaneColors.accent else Color(0xFF3A4570), shape)
            .clickable(enabled = unlocked, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("${level.world}-${level.index}", color = if (unlocked) LaneColors.accent else LaneColors.muted, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        Text(level.name, color = if (unlocked) LaneColors.text else LaneColors.muted, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(
            if (unlocked) starString(stars) else "LOCKED",
            color = if (unlocked) LaneColors.accent else LaneColors.muted, fontSize = 16.sp, fontWeight = FontWeight.Bold
        )
    }
}

/** What a level asks of you, before you start it. */
@Composable
internal fun LevelIntro(level: Level, bestStars: Int, onStart: () -> Unit, onClose: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xCC060812)).clickable(onClick = onClose).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().background(LaneColors.card, RoundedCornerShape(20.dp)).clickable(enabled = false) {}.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(level.label, color = LaneColors.accent, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
            Text(level.name, color = LaneColors.text, fontSize = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Text(starString(bestStars), color = LaneColors.accent, fontSize = 22.sp)
            Text(level.hint, color = LaneColors.text, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 19.sp)
            Column(
                Modifier.fillMaxWidth().background(Color(0xFF0C1020), RoundedCornerShape(12.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("GOAL", color = LaneColors.accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text(level.goalText(), color = LaneColors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Start: ${level.startWarriors} warriors, ${level.startWeapon.label}", color = LaneColors.muted, fontSize = 12.sp)
                Text("2 stars: ${level.star2}+ warriors left   3 stars: ${level.star3}+", color = LaneColors.muted, fontSize = 12.sp)
            }
            LaneButton("START", onStart, Modifier.fillMaxWidth(), primary = true)
            LaneButton("Back", onClose, Modifier.fillMaxWidth())
        }
    }
}

/** Debug builds: plays every level with the bots once per process and writes the table to the log (tag LegionLanes, lines "SIM ..."). */
internal object LevelSimReport {
    private var done = false
    var lines: List<String> = emptyList(); private set

    suspend fun runOnce(force: Boolean = false) {
        if (!com.baraka.game.legionlanes.systems.RunLog.on || (done && !force)) return
        done = true
        lines = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            com.baraka.game.legionlanes.systems.LevelSim.runAll().map { com.baraka.game.legionlanes.systems.LevelSim.format(it) }
        }
        for (l in lines) com.baraka.game.legionlanes.systems.RunLog.i("SIM $l")
    }
}
