package com.baraka.game.basedefender.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baraka.game.basedefender.model.EnemyType
import com.baraka.game.basedefender.model.Tuning
import com.baraka.game.basedefender.model.UpgradeType
import com.baraka.game.basedefender.systems.BaseDefenderEngine
import com.baraka.game.basedefender.systems.BdHud

/** Full-screen dimmed layer that swallows touches, so nothing underneath (the canvas) reacts. */
@Composable
fun BdOverlay(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(BdColors.Overlay).clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        // The dim layer covers the whole screen, but the content stays clear of the status bar, cutout and nav bar.
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun BdPanel(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .padding(20.dp)
            .background(BdColors.Card, RoundedCornerShape(18.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
fun BdStartOverlay(bestScore: Int, bestWave: Int, onStart: () -> Unit, onSettings: () -> Unit, onExit: () -> Unit) {
    BdOverlay {
        BdPanel {
            Text("BASE DEFENDER", color = BdColors.Accent, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Hold the line for ${Tuning.TOTAL_WAVES} waves. Turrets fire on their own but hit harder when you drag to aim.\n" +
                    "They overheat: tap a hot or jammed turret to vent it. Jammers and medics ignore auto-aim, so drag onto them.\n" +
                    "Enemies are weak to some weapons and resist others: watch the dots on them and switch to the starred weapon.",
                color = BdColors.Muted, fontSize = 14.sp, textAlign = TextAlign.Center
            )
            if (bestScore > 0) Text("Best: $bestScore  -  wave $bestWave", color = BdColors.Money, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            BdButton("Start", onStart, Modifier.fillMaxWidth(), fontSize = 18.sp)
            BdGhostButton("Settings", onSettings, Modifier.fillMaxWidth())
            BdGhostButton("Exit to hub", onExit, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun BdPauseOverlay(onResume: () -> Unit, onShop: () -> Unit, onSettings: () -> Unit, onRestart: () -> Unit, onExit: () -> Unit) {
    BdOverlay {
        Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().verticalScroll(rememberScrollState())) {
            BdPanel {
                Text("PAUSED", color = BdColors.Accent, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                BdButton("Resume", onResume, Modifier.fillMaxWidth(), fontSize = 18.sp)
                BdGhostButton("Upgrade shop", onShop, Modifier.fillMaxWidth())
                BdGhostButton("Settings", onSettings, Modifier.fillMaxWidth())
                BdGhostButton("Restart run", onRestart, Modifier.fillMaxWidth())
                BdGhostButton("Exit to hub", onExit, Modifier.fillMaxWidth())
                MatchupGuide()
            }
        }
    }
}

/** Which weapon each enemy is weak to and resists. Derived from [EnemyType.entries], so new enemies appear here by themselves. */
@Composable
private fun MatchupGuide() {
    Column(Modifier.fillMaxWidth().background(BdColors.Bar, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("WEAPON MATCHUPS", color = BdColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            "On the field, a coloured dot on an enemy is the weapon it is weak to (x${Tuning.WEAK_MULT}); a crossed dot is the one it resists (x${Tuning.RESIST_MULT}). A star on a weapon button means it is the best pick for what is on screen.",
            color = BdColors.Muted, fontSize = 11.sp
        )
        for (t in EnemyType.entries) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(t.label, color = t.color, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                val weak = t.weakTo
                val resist = t.resists
                if (weak != null) Text("weak: " + weak.label, color = weak.color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (resist != null) Text("resists: " + resist.label, color = BdColors.Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun BdEndOverlay(victory: Boolean, engine: BaseDefenderEngine, newBest: Boolean, onAgain: () -> Unit, onContinue: () -> Unit, onSettings: () -> Unit, onExit: () -> Unit) {
    BdOverlay {
        Column(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().verticalScroll(rememberScrollState())
        ) {
            BdPanel {
                Text(
                    if (victory) "VICTORY!" else "GAME OVER",
                    color = if (victory) BdColors.Good else BdColors.Danger,
                    fontSize = 30.sp, fontWeight = FontWeight.ExtraBold
                )
                if (victory) Text("You held the line through all ${Tuning.TOTAL_WAVES} waves. Endless mode never stops scaling: how far can you get?", color = BdColors.Text, fontSize = 15.sp, textAlign = TextAlign.Center)
                StatRow("Score", "${engine.score}", BdColors.Money)
                StatRow("Wave reached", "${engine.wave}", BdColors.Info)
                StatRow("Enemies destroyed", "${engine.kills}", BdColors.Good)
                StatRow("Money earned", "$${engine.moneyEarned}", BdColors.Money)
                StatRow("Shots fired", "${engine.shotsFired}", BdColors.Text)
                if (newBest) Text("NEW BEST SCORE!", color = BdColors.Accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                if (victory) BdButton("Keep going (endless)", onContinue, Modifier.fillMaxWidth(), fontSize = 18.sp, container = BdColors.Good)
                BdButton("Play again", onAgain, Modifier.fillMaxWidth(), fontSize = 18.sp, container = if (victory) BdColors.Chip else BdColors.Accent, content = if (victory) BdColors.Text else BdColors.OnAccent)
                BdGhostButton("Settings", onSettings, Modifier.fillMaxWidth())
                BdGhostButton("Exit to hub", onExit, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color) {
    Row(
        Modifier.fillMaxWidth().background(BdColors.Bar, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = BdColors.Muted, fontSize = 14.sp)
        Text(value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * The upgrade shop. It lists [UpgradeType.entries], so a new upgrade appears here with no UI change.
 * [tick] changes after every purchase to make this recompose (the engine is plain mutable state).
 */
@Composable
fun BdShopOverlay(engine: BaseDefenderEngine, hud: BdHud, tick: Int, onBuy: (UpgradeType) -> Unit, onClose: () -> Unit) {
    BdOverlay {
        Column(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("UPGRADE SHOP", color = BdColors.Accent, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Text("$${hud.money}", color = BdColors.Money, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (type in UpgradeType.entries) {
                    UpgradeRow(engine, type, tick, onBuy)
                }
            }
            BdButton("Close", onClose, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun UpgradeRow(engine: BaseDefenderEngine, type: UpgradeType, tick: Int, onBuy: (UpgradeType) -> Unit) {
    // [tick] is a parameter so this row recomposes after every purchase (the engine is plain mutable state).
    val level = engine.level(type) + 0 * tick
    val maxed = level >= type.maxLevel
    val can = engine.canBuy(type)
    val note = if (type == UpgradeType.REPAIR && engine.lives >= Tuning.MAX_LIVES) "Lives are full" else type.description
    Row(
        modifier = Modifier.fillMaxWidth().background(BdColors.Card, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(type.title, color = BdColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(note, color = BdColors.Muted, fontSize = 12.sp)
            Text(if (maxed) "MAX" else "Level $level / ${type.maxLevel}", color = BdColors.Info, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        if (!maxed) BdButton("$${engine.cost(type)}", { onBuy(type) }, enabled = can, container = BdColors.Good, content = BdColors.OnAccent)
    }
}
