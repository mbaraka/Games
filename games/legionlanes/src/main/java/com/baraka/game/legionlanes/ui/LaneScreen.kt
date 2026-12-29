package com.baraka.game.legionlanes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.baraka.game.legionlanes.data.LaneRepository
import com.baraka.game.legionlanes.data.LaneSettings
import com.baraka.game.legionlanes.model.LaneColors
import com.baraka.game.legionlanes.model.Level
import com.baraka.game.legionlanes.render.LaneAtlas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Page { MENU, LEVELS, PLAY }

/** Root of Legion Lanes: bakes the art off the main thread, then routes between the menu and a run. */
@Composable
fun LegionLanesScreen(onExit: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { LaneRepository.get(context) }
    com.baraka.game.legionlanes.systems.RunLog.on = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    var settings by remember { mutableStateOf(repo.load()) }
    fun update(s: LaneSettings) { settings = s; repo.save(s) }

    var atlas by remember { mutableStateOf<LaneAtlas?>(null) }
    LaunchedEffect(Unit) { atlas = withContext(Dispatchers.Default) { LaneAtlas.build() } }

    var page by remember { mutableStateOf(Page.MENU) }
    var current by remember { mutableStateOf<Level?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    // A run bumps this so the menu's best-score line refreshes when we come back.
    var runs by remember { mutableStateOf(0) }

    val a = atlas
    if (a == null) {
        Box(Modifier.fillMaxSize().background(LaneColors.background), contentAlignment = Alignment.Center) {
            Text("Forging the legion...", color = LaneColors.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        return
    }

    BackHandler(enabled = page != Page.PLAY) {
        if (showSettings) showSettings = false else if (page == Page.LEVELS) page = Page.MENU else onExit()
    }

    when (page) {
        Page.MENU -> {
            @Suppress("UNUSED_EXPRESSION") runs
            if (showSettings) LaneSettingsScreen(settings, ::update, onClose = { showSettings = false })
            else LaneMenu(a, settings, repo, ::update, onPlay = { current = null; page = Page.PLAY }, onCampaign = { page = Page.LEVELS }, onSettings = { showSettings = true })
        }
        Page.LEVELS -> { @Suppress("UNUSED_EXPRESSION") runs
            LaneLevels(repo, onPlay = { current = it; page = Page.PLAY }, onBack = { page = Page.MENU }) }
        Page.PLAY -> androidx.compose.runtime.key(current?.id ?: 0) {
            LanePlay(a, settings, repo, ::update, level = current, onSwitchLevel = { current = it },
                onQuit = { runs++; page = if (current != null) Page.LEVELS else Page.MENU })
        }
    }
}
