package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.ai.configureAppCheck
import com.example.data.local.AppLanguage
import com.example.ui.Cast5App
import com.example.ui.model.StudioText
import com.example.ui.theme.Cast5StudioTheme
import com.example.util.FacebookShareHelper
import com.example.worker.FacebookReminderWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private val sharedVideoUriFlow = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)
        handleIncomingIntent(intent)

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
        if (intent.hasExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")) {
            configureAppCheck(this, intent)
        }
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        if (incoming == null) return
        if (incoming.action == FacebookReminderWorker.ACTION_FB_SHARE_REMINDER) {
            val path = incoming.getStringExtra(FacebookReminderWorker.EXTRA_FB_FILE_PATH).orEmpty()
            val caption = incoming.getStringExtra(FacebookReminderWorker.EXTRA_FB_CAPTION).orEmpty()
            val mimeType = incoming.getStringExtra(FacebookReminderWorker.EXTRA_FB_MIME_TYPE).orEmpty()
            if (path.isNotBlank()) {
                lifecycleScope.launch {
                    val (file, lang) = withContext(Dispatchers.IO) {
                        val candidate = File(path)
                        val loadedLang = runCatching {
                            applicationContext.appContainer().preferencesManager.languageFlow.first()
                        }.getOrDefault(AppLanguage.HINDI)
                        candidate to loadedLang
                    }
                    if (file.exists()) {
                        val text = StudioText(lang)
                        val launched = FacebookShareHelper.shareVideoToFacebook(
                            context = this@MainActivity,
                            videoUri = Uri.fromFile(file),
                            mimeType = mimeType,
                            caption = caption,
                            chooserTitle = text.shareToFacebookTitle
                        )
                        if (launched) {
                            Toast.makeText(
                                this@MainActivity,
                                text.fbOpenedCaptionCopiedMsg,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
            return
        }
        if (incoming.action != Intent.ACTION_SEND) return
        val mime = incoming.type.orEmpty()
        if (!mime.startsWith("video/") && mime != "*/*") return
        val uri = IntentCompat.getParcelableExtra(incoming, Intent.EXTRA_STREAM, Uri::class.java)
            ?: return
        sharedVideoUriFlow.value = uri
    }
}
