package com.baraka.game.lighthousekeeper.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baraka.game.lighthousekeeper.data.LightRepository
import com.baraka.game.lighthousekeeper.model.GAME_LEVELS

/**
 * The keeper's logbook: every torn page found so far, in order. A page unlocks the moment its
 * level is first solved (see [LightRepository.recordResult]) - this screen just reads that save
 * data, it never gates story content on its own.
 */
@Composable
fun LogbookScreen(repo: LightRepository, onClose: () -> Unit) {
    val pages = repo.unlockedPages()
    val entries = GAME_LEVELS.withIndex().filter { it.value.logTitle != null }
    BackHandler(onBack = onClose)

    Column(
        Modifier.fillMaxSize().background(LightColors.Bg).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightButton("< Back", onClick = onClose)
            Text("THE KEEPER'S LOGBOOK", color = LightColors.Text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
        LazyColumn(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (entries.isEmpty()) {
                item { Text("No pages yet. Solve a lighthouse to find the first one.", color = LightColors.Muted, fontSize = 14.sp) }
            }
            for ((i, level) in entries) {
                item {
                    val found = i in pages
                    Column(
                        Modifier.fillMaxWidth().background(LightColors.Card, RoundedCornerShape(14.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (found) {
                            Text(level.logTitle.orEmpty(), color = LightColors.Accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text(level.logBody.orEmpty(), color = LightColors.Text, fontSize = 13.sp, fontStyle = FontStyle.Italic)
                        } else {
                            Text("??? (found after \"${level.name}\")", color = LightColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
