package com.perio.app

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    private val viewModel: PerioViewModel by viewModels {
        val app = application as PerioApplication
        PerioViewModel.Factory(
            repository = app.repository,
            updateManager = app.updateManager,
        )
    }

    private var introGeneration by mutableIntStateOf(1)
    private var lastStoppedElapsedMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        setContent {
            PerioApp(
                viewModel = viewModel,
                introGeneration = introGeneration,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.refreshToday()
        if (lastStoppedElapsedMs > 0L) {
            val awayMs = SystemClock.elapsedRealtime() - lastStoppedElapsedMs
            if (awayMs >= REPLAY_INTRO_BACKGROUND_THRESHOLD_MS) {
                introGeneration += 1
            }
            lastStoppedElapsedMs = 0L
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            lastStoppedElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    companion object {
        private const val REPLAY_INTRO_BACKGROUND_THRESHOLD_MS = 5_000L
    }
}
