package com.baraka.game.legionlanes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.baraka.game.legionlanes.ui.LegionLanesScreen
import com.baraka.game.ui.theme.GameTheme

class LegionLanesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GameTheme {
                LegionLanesScreen(onExit = { finish() })
            }
        }
    }
}
