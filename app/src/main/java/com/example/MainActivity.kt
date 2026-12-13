package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.ui.Cast5App
import com.example.ui.theme.Cast5StudioTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {
    private val sharedVideoUriFlow = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)
        handleIncomingShareIntent(intent)

        enableEdgeToEdge()
        setContent {
            val prefs = remember(applicationContext) { applicationContext.appContainer().preferencesManager }
            val darkMode by prefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = true)
            Cast5StudioTheme(darkTheme = darkMode) {
                Cast5App(
                    sharedVideoUriFlow = sharedVideoUriFlow.asStateFlow(),
                    onConsumeSharedVideoUri = { sharedVideoUriFlow.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(incoming: Intent?) {
        if (incoming?.action != Intent.ACTION_SEND) return
        val mime = incoming.type.orEmpty()
        if (!mime.startsWith("video/") && mime != "*/*") return
        val uri = IntentCompat.getParcelableExtra(incoming, Intent.EXTRA_STREAM, Uri::class.java)
            ?: return
        sharedVideoUriFlow.value = uri
    }
}
