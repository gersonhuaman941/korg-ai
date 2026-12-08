package com.musicstyleai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.musicstyleai.app.ui.MusicStyleAIApp
import com.musicstyleai.app.ui.theme.MusicStyleAITheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MusicStyleAITheme {
                MusicStyleAIApp()
            }
        }
    }
}
