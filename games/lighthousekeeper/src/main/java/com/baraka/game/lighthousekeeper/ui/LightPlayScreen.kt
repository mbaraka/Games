package com.baraka.game.lighthousekeeper.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baraka.game.lighthousekeeper.data.LightAudio
import com.baraka.game.lighthousekeeper.data.LightCue
import com.baraka.game.lighthousekeeper.data.LightHaptics
import com.baraka.game.lighthousekeeper.data.LightRepository
import com.baraka.game.lighthousekeeper.data.LightSettings
import com.baraka.game.lighthousekeeper.model.GAME_LEVELS
import com.baraka.game.lighthousekeeper.model.LightLevel
import com.baraka.game.lighthousekeeper.render.drawBeamScene
import com.baraka.game.lighthousekeeper.systems.BeamGame
import com.baraka.game.ui.debug.FpsOverlay
import com.baraka.game.ui.debug.FrameStats
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REVEAL_MS = 1100
private const val WIN_PAUSE_MS = 350

/**
 * One level in play: owns the [BeamGame], turns taps into mirror flips and shows the intro,
 * HUD and result overlays. All puzzle rules live in [BeamGame]; this screen only draws, reads
 * input and plays feedback. The story beat for this level is [BeamGame.level]'s own text -
 * it ships with the level data, not bolted on by the screen.
 */
@Composable
fun LightPlayScreen(
    levelIndex: Int,
    repo: LightRepository,
    settings: LightSettings,
    onSettingsChange: (LightSettings) -> Unit,
    audio: LightAudio,
    haptics: LightHaptics,
    versionName: String,
    onOpenLevel: (Int) -> Unit,
    onExit: () -> Unit
) {
    val level = GAME_LEVELS[levelIndex] as LightLevel
    var runId by remember(levelIndex) { mutableIntStateOf(0) }
    val game = remember(levelIndex, runId) { BeamGame(level) }
    val stats = remember { FrameStats() }
    var animPhase by remember { mutableFloatStateOf(0f) }
    var started by remember(game) { mutableStateOf(false) }
    var showMenu by remember(game) { mutableStateOf(false) }
    var showSettings by remember(game) { mutableStateOf(false) }
    var debugRev by remember(game) { mutableIntStateOf(0) }
    var recorded by remember(game) { mutableStateOf(false) }
    var revealedPage by remember(game) { mutableStateOf(false) }
    var showWin by remember(game) { mutableStateOf(false) }
    // How far each beam has travelled from its lamp, 0..1. A tap resets this to 0 and animates
    // it back up, so the beam visibly re-traces instead of snapping fully lit instantly - that
    // instant snap was what made a tap's effect hard to see (and the level feel like it solved
    // itself before you could tell why).
    val reveal = remember(game) { Animatable(1f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(settings) {
        audio.volume = settings.sfxVolume
        haptics.enabled = settings.vibration
    }
    LaunchedEffect(started) {
        var last = 0L
        while (started) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                    if (settings.showFps) stats.record(dt * 1000f)
                    animPhase += dt
                }
                last = now
            }
        }
    }

    fun markSolvedIfNeeded() {
        if (game.solved && !recorded) {
            recorded = true
            revealedPage = level.logTitle != null
            repo.recordResult(levelIndex, game.taps)
            audio.play(LightCue.SOLVED)
            haptics.cue(LightCue.SOLVED)
            if (revealedPage) {
                audio.play(LightCue.PAGE_FOUND)
                haptics.cue(LightCue.PAGE_FOUND)
            }
            showWin = true
        }
    }

    fun tap(gx: Int, gy: Int) {
        if (!started || showWin || showMenu || showSettings) return
        if (game.rotate(gx, gy)) {
            debugRev++
            audio.play(LightCue.ROTATE)
            haptics.cue(LightCue.ROTATE)
            scope.launch {
                reveal.snapTo(0f)
                reveal.animateTo(1f, tween(REVEAL_MS))
                if (game.solved) delay(WIN_PAUSE_MS.toLong())
                markSolvedIfNeeded()
            }
        } else {
            audio.play(LightCue.BLOCKED)
        }
    }

    // Debug tools (e.g. "Solve instantly") mutate the mirror state directly, outside tap()'s
    // animation - still route the result through the same win check so it can't skip it.
    LaunchedEffect(debugRev) {
        if (game.solved && !recorded) {
            reveal.snapTo(1f)
            markSolvedIfNeeded()
        }
    }

    BackHandler(enabled = !showSettings) { showMenu = !showMenu }

    Box(Modifier.fillMaxSize().background(LightColors.Bg)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LightButton("Menu", onClick = { showMenu = true })
                Text("LEVEL ${levelIndex + 1}  -  ${level.name}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Taps ${game.taps}", color = LightColors.Muted, fontSize = 13.sp)
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                debugRev
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .aspectRatio(level.width.toFloat() / level.height)
                        .pointerInput(game) {
                            detectTapGestures { offset ->
                                val cell = this.size.width / level.width
                                val gx = (offset.x / cell).toInt().coerceIn(0, level.width - 1)
                                val gy = (offset.y / cell).toInt().coerceIn(0, level.height - 1)
                                tap(gx, gy)
                            }
                        }
                ) {
                    val cell = size.width / level.width
                    drawBeamScene(game, level, cell, 0f, 0f, size, animPhase, reveal.value)
                }
                if (settings.showFps) FpsOverlay(stats, Modifier.align(Alignment.TopStart))
            }
        }

        if (!started) {
            Overlay {
                Text("ISLAND ${level.islandIndex + 1}, LEVEL ${levelIndex + 1}", color = LightColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(level.name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(level.introText, color = LightColors.Muted, fontSize = 14.sp, textAlign = TextAlign.Center, fontStyle = FontStyle.Italic)
                LightButton("Begin", primary = true) { started = true }
                LightButton("Levels", onClick = onExit)
            }
        }

        if (showWin) {
            Overlay {
                Text("BEACON LIT", color = LightColors.Good, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("${game.taps} taps", color = Color.White, fontSize = 15.sp)
                if (revealedPage) {
                    Column(
                        Modifier.fillMaxWidth().background(Color(0x332A2117), RoundedCornerShape(10.dp)).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("★ Logbook page found: ${level.logTitle}", color = LightColors.Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(level.logBody.orEmpty(), color = LightColors.Text, fontSize = 12.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (levelIndex + 1 < GAME_LEVELS.size) LightButton("Next level", primary = true) { onOpenLevel(levelIndex + 1) }
                    LightButton("Retry") { runId++ }
                    LightButton("Levels", onClick = onExit)
                }
            }
        }

        if (showMenu && !showSettings && !showWin) {
            Overlay {
                Text("PAUSED", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                LightButton("Resume", primary = true) { showMenu = false }
                LightButton("Restart level") { runId++ }
                LightButton("Settings") { showSettings = true }
                LightButton("Level select", onClick = onExit)
            }
        }

        if (showSettings) {
            debugRev
            LightSettingsScreen(
                settings = settings,
                onChange = onSettingsChange,
                onClose = { showSettings = false },
                versionName = versionName,
                debugSections = beamDebugSections(
                    game, repo, levelIndex,
                    onChanged = { debugRev++ },
                    onJump = { showSettings = false; onOpenLevel(it) }
                )
            )
        }
    }
}

@Composable
private fun Overlay(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xB3000000)).clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 460.dp).background(LightColors.Card, RoundedCornerShape(20.dp)).padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}
