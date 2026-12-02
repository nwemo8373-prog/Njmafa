package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.example.service.NajmPlaybackService
import com.example.ui.NajmApp
import com.example.ui.theme.NajmMusicTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private var openNowPlaying by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openNowPlaying = intent?.getBooleanExtra(NajmPlaybackService.EXTRA_OPEN_NOW_PLAYING, false) == true

        setContent {
            NajmMusicTheme {
                NajmApp(openNowPlayingOnLaunch = openNowPlaying)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(NajmPlaybackService.EXTRA_OPEN_NOW_PLAYING, false)) {
            openNowPlaying = true
        }
    }
}
