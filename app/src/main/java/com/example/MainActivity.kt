package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ClipRepository
import com.example.notifications.UploadReminderReceiver
import com.example.ui.ClipTrackerScreen
import com.example.ui.ClipTrackerViewModel
import com.example.ui.theme.WindahClipTrackerTheme
import com.example.util.ClipUtils

class MainActivity : ComponentActivity() {
    private val pendingSharedYouTube = mutableStateOf<ClipUtils.SharedYouTubePayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        UploadReminderReceiver.ensureChannel(this)
        handleShareIntent(intent)

        val repository = ClipRepository.create(applicationContext)

        setContent {
            WindahClipTrackerTheme {
                val trackerViewModel: ClipTrackerViewModel = viewModel(
                    factory = ClipTrackerViewModel.Factory(repository)
                )
                ClipTrackerScreen(
                    viewModel = trackerViewModel,
                    sharedYouTubePayload = pendingSharedYouTube.value,
                    onConsumeSharedYouTube = { pendingSharedYouTube.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        if (intent.type != "text/plain") return
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
        val payload = ClipUtils.extractSharedYouTube(sharedText) ?: return
        val enriched = if (payload.suggestedTitle.isBlank() && !subject.isNullOrBlank()) {
            payload.copy(suggestedTitle = subject.trim().take(100))
        } else {
            payload
        }
        pendingSharedYouTube.value = enriched
    }
}
