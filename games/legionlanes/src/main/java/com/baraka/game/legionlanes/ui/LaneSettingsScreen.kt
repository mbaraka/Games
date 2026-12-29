package com.baraka.game.legionlanes.ui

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baraka.game.legionlanes.data.LaneSettings
import com.baraka.game.legionlanes.model.Hero
import com.baraka.game.legionlanes.model.LaneColors
import com.baraka.game.legionlanes.model.statLines
import com.baraka.game.ui.components.SettingsSection
import com.baraka.game.ui.components.SettingsSliderRow
import com.baraka.game.ui.components.SettingsToggleRow
import com.baraka.game.ui.debug.DebugKit

/** Settings: audio, feedback, display, a written comparison of every hero, version (7 taps unlocks dev tools). */
@Composable
fun LaneSettingsScreen(
    settings: LaneSettings,
    onChange: (LaneSettings) -> Unit,
    onClose: () -> Unit,
    onOpenDebug: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val versionName = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?" }
    var taps by remember { mutableIntStateOf(0) }
    var devUnlocked by remember { mutableStateOf(DebugKit.isUnlocked(context)) }

    Column(
        Modifier.fillMaxSize().background(LaneColors.background).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LaneButton("< Back", onClose)
            Text("SETTINGS", color = LaneColors.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        LazyColumn(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SettingsSection("Audio", background = LaneColors.card, titleColor = LaneColors.accent) {
                    SettingsSliderRow("Sound effects", settings.sfxVolume, { onChange(settings.copy(sfxVolume = it)) }, LaneColors.text)
                }
            }
            item {
                SettingsSection("Feedback", background = LaneColors.card, titleColor = LaneColors.accent) {
                    SettingsToggleRow("Screen shake", settings.screenShake, { onChange(settings.copy(screenShake = it)) }, "Camera kick when monsters bite", LaneColors.text, LaneColors.muted)
                    SettingsToggleRow("Damage numbers", settings.damageNumbers, { onChange(settings.copy(damageNumbers = it)) }, "Floating numbers on every hit", LaneColors.text, LaneColors.muted)
                }
            }
            item {
                SettingsSection("Performance", background = LaneColors.card, titleColor = LaneColors.accent) {
                    SettingsToggleRow("Show FPS counter", settings.showFps, { onChange(settings.copy(showFps = it)) }, "Frame rate overlay while playing", LaneColors.text, LaneColors.muted)
                }
            }
            item {
                SettingsSection("Heroes compared", background = LaneColors.card, titleColor = LaneColors.accent) {
                    for (h in Hero.entries) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(h.label, color = LaneColors.text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text(h.perk, color = LaneColors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(h.statLines().joinToString("  -  "), color = LaneColors.muted, fontSize = 12.sp)
                        }
                    }
                }
            }
            item {
                SettingsSection("About", background = LaneColors.card, titleColor = LaneColors.accent) {
                    Text(
                        "Legion Lanes  -  version $versionName",
                        color = LaneColors.muted, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (!devUnlocked) {
                                taps++
                                if (taps >= 7) { DebugKit.unlock(context); devUnlocked = true }
                            }
                        }
                    )
                    if (devUnlocked) Text("Developer mode is on.", color = LaneColors.accent, fontSize = 12.sp)
                }
            }
            if (devUnlocked && onOpenDebug != null) {
                item { LaneButton("Open debug tools", onOpenDebug, Modifier.fillMaxWidth()) }
            }
        }
    }
}
