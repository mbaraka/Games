package com.baraka.game.legionlanes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baraka.game.legionlanes.data.LaneRepository
import com.baraka.game.legionlanes.data.LaneSettings
import com.baraka.game.legionlanes.model.Hero
import com.baraka.game.legionlanes.model.LaneColors
import com.baraka.game.legionlanes.model.statLines
import com.baraka.game.legionlanes.render.LaneAtlas
import com.baraka.game.legionlanes.render.LaneRenderer
import com.baraka.game.legionlanes.systems.LaneGame
import kotlin.math.sin

/** Start screen: a live battle plays behind it; below the title you pick a hero and read exactly what it does. */
@Composable
internal fun LaneMenu(
    atlas: LaneAtlas,
    settings: LaneSettings,
    repo: LaneRepository,
    onChange: (LaneSettings) -> Unit,
    onPlay: () -> Unit,
    onCampaign: () -> Unit,
    onSettings: () -> Unit
) {
    val demo = remember { LaneGame(demo = true) }
    val renderer = remember(atlas) { LaneRenderer(atlas).also { it.screenShake = false } }
    val clock = remember { FloatArray(1) }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.033f)
                last = now
                clock[0] += dt
                demo.targetX = sin(clock[0] * 0.5f) * 0.9f
                demo.update(dt)
                demo.events = 0
                tick = now
            }
        }
    }

    Box(Modifier.fillMaxSize().background(LaneColors.background)) {
        Canvas(Modifier.fillMaxSize()) { tick; renderer.draw(this, demo, settings.hero, clock[0], 0f) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x99060812), Color(0x66060812), Color(0xE6060812)))))
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))
            Text("LEGION", color = LaneColors.accent, fontSize = 52.sp, fontWeight = FontWeight.Black, letterSpacing = 6.sp)
            Text("LANES", color = LaneColors.text, fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = 14.sp)
            Text("Recruit. Arm. Hold the line.", color = LaneColors.muted, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))

            Text("CHOOSE YOUR HERO", color = LaneColors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                items(Hero.entries) { h -> HeroCard(h, h == settings.hero, atlas, onClick = { onChange(settings.copy(hero = h)) }) }
            }
            Spacer(Modifier.height(10.dp))
            HeroDetail(settings.hero)
            Spacer(Modifier.height(10.dp))
            Text(
                "Drag to move your squad.  LEFT lane: more warriors.  RIGHT lane: better weapons.  Shoot walls to break them.  Monsters walk down the middle.",
                color = LaneColors.muted, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 16.sp
            )
            Spacer(Modifier.height(10.dp))
            Text("BEST  ${repo.bestScore()}   -   WAVE ${repo.bestWave()}", color = LaneColors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                LaneButton("CAMPAIGN  ${repo.totalStars()}/${com.baraka.game.legionlanes.model.Campaign.all.size * 3} \u2605", onCampaign, Modifier.weight(1.6f), primary = true)
                LaneButton("ENDLESS", onPlay, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            LaneButton("SETTINGS", onSettings, Modifier.fillMaxWidth())
        }
    }
}

/** The selected hero's perk and every number that differs, written out. */
@Composable
internal fun HeroDetail(hero: Hero, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().background(LaneColors.bar, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(hero.label.uppercase(), color = LaneColors.text, fontSize = 17.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            Text(hero.perk, color = LaneColors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Text(hero.statLines().joinToString("   -   "), color = LaneColors.muted, fontSize = 12.sp, lineHeight = 16.sp)
    }
}
