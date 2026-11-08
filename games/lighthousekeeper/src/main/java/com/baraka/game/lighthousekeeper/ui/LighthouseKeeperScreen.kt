package com.baraka.game.lighthousekeeper.ui

import android.app.Activity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.baraka.game.lighthousekeeper.data.LightAudio
import com.baraka.game.lighthousekeeper.data.LightHaptics
import com.baraka.game.lighthousekeeper.data.LightRepository
import com.baraka.game.lighthousekeeper.model.GAME_LEVELS
import com.baraka.game.lighthousekeeper.model.RescueLevel

private const val NO_LEVEL = -1

/** Root of Lighthouse Keeper: switches between level select, a level in play, the logbook and settings. */
@Composable
fun LighthouseKeeperScreen() {
    val context = LocalContext.current
    val repo = remember { LightRepository(context) }
    val audio = remember { LightAudio() }
    val haptics = remember { LightHaptics(context) }
    var settings by remember { mutableStateOf(repo.loadSettings()) }
    var level by remember { mutableIntStateOf(NO_LEVEL) }
    var showSettings by remember { mutableStateOf(false) }
    var showLogbook by remember { mutableStateOf(false) }
    var progressRev by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }

    DisposableEffect(Unit) { onDispose { audio.release() } }

    fun changeSettings(s: com.baraka.game.lighthousekeeper.data.LightSettings) {
        settings = s
        repo.saveSettings(s)
    }

    when {
        level != NO_LEVEL && GAME_LEVELS[level] is RescueLevel -> RescuePlayScreen(
            levelIndex = level,
            repo = repo,
            settings = settings,
            onSettingsChange = ::changeSettings,
            audio = audio,
            haptics = haptics,
            versionName = versionName,
            onOpenLevel = { level = it },
            onExit = { level = NO_LEVEL; progressRev++ }
        )
        level != NO_LEVEL -> LightPlayScreen(
            levelIndex = level,
            repo = repo,
            settings = settings,
            onSettingsChange = ::changeSettings,
            audio = audio,
            haptics = haptics,
            versionName = versionName,
            onOpenLevel = { level = it },
            onExit = { level = NO_LEVEL; progressRev++ }
        )
        showLogbook -> LogbookScreen(repo = repo, onClose = { showLogbook = false })
        showSettings -> LightSettingsScreen(
            settings = settings,
            onChange = ::changeSettings,
            onClose = { showSettings = false },
            versionName = versionName,
            debugSections = menuDebugSections(repo, onChanged = { progressRev++ }, onJump = { showSettings = false; level = it })
        )
        else -> LightMenuScreen(
            repo = repo,
            progressRev = progressRev,
            listState = listState,
            onPlay = { level = it },
            onSettings = { showSettings = true },
            onLogbook = { showLogbook = true },
            onExit = { (context as? Activity)?.finish() }
        )
    }
}
