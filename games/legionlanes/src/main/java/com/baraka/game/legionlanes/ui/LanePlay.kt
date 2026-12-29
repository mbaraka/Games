package com.baraka.game.legionlanes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baraka.game.legionlanes.data.LaneRepository
import com.baraka.game.legionlanes.data.LaneSettings
import com.baraka.game.legionlanes.data.LaneSound
import com.baraka.game.legionlanes.model.Campaign
import com.baraka.game.legionlanes.model.LaneColors
import com.baraka.game.legionlanes.model.Level
import com.baraka.game.legionlanes.render.LaneAtlas
import com.baraka.game.legionlanes.render.LaneRenderer
import com.baraka.game.legionlanes.systems.Ev
import com.baraka.game.legionlanes.systems.LaneGame
import com.baraka.game.ui.debug.DebugKit
import com.baraka.game.ui.debug.DebugPanel
import com.baraka.game.ui.debug.FpsOverlay
import com.baraka.game.ui.debug.FrameStats

/** One run: owns the simulation, the frame loop, touch input, sound, and the pause / game-over / settings / debug overlays. */
@Composable
internal fun LanePlay(
    atlas: LaneAtlas,
    settings: LaneSettings,
    repo: LaneRepository,
    onChange: (LaneSettings) -> Unit,
    onQuit: () -> Unit,
    level: Level? = null,
    onSwitchLevel: (Level) -> Unit = {}
) {
    val context = LocalContext.current
    var game by remember { mutableStateOf(LaneGame(hero = settings.hero, level = level)) }
    var paused by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showDebug by remember { mutableStateOf(false) }
    var god by remember { mutableStateOf(false) }
    var timeScale by remember { mutableFloatStateOf(1f) }
    var tick by remember { mutableLongStateOf(0L) }
    var recorded by remember { mutableStateOf(false) }
    var newBest by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(true) }
    val clock = remember { FloatArray(1) }
    val stats = remember { FrameStats() }

    val renderer = remember(atlas) { LaneRenderer(atlas) }
    renderer.screenShake = settings.screenShake
    game.showDamageNumbers = settings.damageNumbers
    game.godMode = god

    val sound = remember { LaneSound(context) }
    sound.volume = settings.sfxVolume
    DisposableEffect(Unit) { onDispose { sound.release() } }

    val frozen = paused || showSettings || showDebug
    val frozenNow by rememberUpdatedState(frozen)
    val scaleNow by rememberUpdatedState(timeScale)

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.033f)
                last = now
                stats.record(dt * 1000f)
                if (!frozenNow) {
                    clock[0] += dt
                    val g = game
                    g.update(dt * scaleNow)
                    sound.handle(g.events)
                    g.events = 0
                    if (g.phase == LaneGame.Phase.OVER && !recorded) {
                        recorded = true
                        if (level != null) { if (g.levelResult == 1) newBest = repo.recordLevel(level, g.stars) }
                        else newBest = repo.recordRun(g.score, g.wave)
                    }
                }
                tick = now
            }
        }
    }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(if (level != null) 8000 else 5000); hint = false }

    val density = LocalDensity.current
    val topInset = WindowInsets.safeDrawing.getTop(density).toFloat()

    fun restart() {
        game = LaneGame(hero = settings.hero, level = level)
        recorded = false; newBest = false; paused = false; hint = true; god = false
        clock[0] = 0f
    }

    BackHandler {
        when {
            showDebug -> showDebug = false
            showSettings -> showSettings = false
            recorded -> onQuit()
            else -> paused = !paused
        }
    }

    Box(Modifier.fillMaxSize().background(LaneColors.background)) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val w = size.width.toFloat()
                    game.targetX = LaneRenderer.worldX(down.position.x, w)
                    do {
                        val ev = awaitPointerEvent()
                        val p = ev.changes.firstOrNull()
                        if (p != null && p.pressed) { game.targetX = LaneRenderer.worldX(p.position.x, w); p.consume() }
                    } while (ev.changes.any { it.pressed })
                }
            }
        ) {
            tick
            renderer.draw(this, game, settings.hero, clock[0], topInset)
        }

        if (hint && !frozen && game.phase == LaneGame.Phase.PLAYING) {
            Text(
                if (level != null) level.hint else "Drag to move your squad between lanes",
                color = LaneColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 16.dp, end = 16.dp, bottom = 36.dp)
                    .background(LaneColors.bar, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        if (!recorded) {
            LaneButton(
                "II", { paused = true },
                Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(top = 6.dp, end = 6.dp)
            )
        }
        if (settings.showFps) FpsOverlay(stats, Modifier.align(Alignment.BottomStart).windowInsetsPadding(WindowInsets.safeDrawing).padding(6.dp))

        if (recorded) {
            if (level != null) LevelResult(game, level, newBest, onRetry = ::restart, onNext = Campaign.next(level)?.takeIf { game.levelResult == 1 }?.let { n -> { onSwitchLevel(n) } }, onMenu = onQuit)
            else GameOver(game, repo, newBest, onRetry = ::restart, onMenu = onQuit)
        } else if (paused && !showSettings && !showDebug) {
            PauseMenu(
                settings = settings,
                level = level,
                devUnlocked = DebugKit.isUnlocked(context),
                onResume = { paused = false },
                onSettings = { showSettings = true },
                onDebug = { showDebug = true },
                onRestart = ::restart,
                onQuit = onQuit
            )
        }
        if (showSettings) {
            LaneSettingsScreen(settings, onChange, onClose = { showSettings = false }, onOpenDebug = { showSettings = false; showDebug = true })
        }
        if (showDebug) {
            DebugPanel("Legion Lanes", laneDebugSections(game, repo, god, { god = it }, timeScale, { timeScale = it }), onClose = { showDebug = false })
        }
    }
}

@Composable
private fun Scrim(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xCC060812)).clickable(enabled = false) {}.windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun PauseMenu(
    settings: LaneSettings, level: Level?, devUnlocked: Boolean,
    onResume: () -> Unit, onSettings: () -> Unit, onDebug: () -> Unit, onRestart: () -> Unit, onQuit: () -> Unit
) {
    Scrim {
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().background(LaneColors.card, RoundedCornerShape(20.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("PAUSED", color = LaneColors.accent, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
            if (level != null) {
                Text("${level.label}: ${level.name}", color = LaneColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(level.goalText(), color = LaneColors.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            HeroDetail(settings.hero)
            LaneButton("RESUME", onResume, Modifier.fillMaxWidth(), primary = true)
            LaneButton("Settings", onSettings, Modifier.fillMaxWidth())
            if (devUnlocked) LaneButton("Developer tools", onDebug, Modifier.fillMaxWidth())
            LaneButton("Restart run", onRestart, Modifier.fillMaxWidth())
            LaneButton("Quit to menu", onQuit, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun GameOver(game: LaneGame, repo: LaneRepository, newBest: Boolean, onRetry: () -> Unit, onMenu: () -> Unit) {
    Scrim {
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().background(LaneColors.card, RoundedCornerShape(20.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("THE LINE HAS FALLEN", color = LaneColors.bad, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text("${game.score}", color = LaneColors.text, fontSize = 46.sp, fontWeight = FontWeight.Black)
            if (newBest) Text("NEW BEST!", color = LaneColors.accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            else Text("Best ${repo.bestScore()}", color = LaneColors.muted, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("Wave ${game.wave}", color = LaneColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("${game.kills} monsters", color = LaneColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            LaneButton("PLAY AGAIN", onRetry, Modifier.fillMaxWidth(), primary = true)
            LaneButton("Menu", onMenu, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun LevelResult(game: LaneGame, level: Level, newBest: Boolean, onRetry: () -> Unit, onNext: (() -> Unit)?, onMenu: () -> Unit) {
    val won = game.levelResult == 1
    Scrim {
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().background(LaneColors.card, RoundedCornerShape(20.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(level.label, color = LaneColors.muted, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
            Text(
                if (won) "LEVEL CLEARED" else if (game.warriors <= 0) "THE LINE HAS FALLEN" else "GOAL MISSED",
                color = if (won) LaneColors.accent else LaneColors.bad, fontSize = 24.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center
            )
            if (won) {
                Text(starString(game.stars), color = LaneColors.accent, fontSize = 40.sp)
                if (newBest) Text("NEW BEST!", color = LaneColors.accent, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text("Warriors left: ${game.warriors}", color = LaneColors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(level.goalText(), color = LaneColors.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
            if (won && game.stars < 3) Text(
                if (game.stars < 2) "2 stars: finish with ${level.star2}+ warriors" else "3 stars: finish with ${level.star3}+ warriors",
                color = LaneColors.muted, fontSize = 13.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            if (onNext != null) LaneButton("NEXT LEVEL", onNext, Modifier.fillMaxWidth(), primary = true)
            LaneButton(if (won) "Replay for more stars" else "TRY AGAIN", onRetry, Modifier.fillMaxWidth(), primary = onNext == null)
            LaneButton("Levels", onMenu, Modifier.fillMaxWidth())
        }
    }
}
