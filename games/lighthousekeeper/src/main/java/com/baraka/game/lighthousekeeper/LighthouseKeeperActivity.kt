package com.baraka.game.lighthousekeeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.baraka.game.lighthousekeeper.ui.LighthouseKeeperScreen
import com.baraka.game.ui.theme.GameTheme

class LighthouseKeeperActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GameTheme {
                LighthouseKeeperScreen()
            }
        }
    }
}
