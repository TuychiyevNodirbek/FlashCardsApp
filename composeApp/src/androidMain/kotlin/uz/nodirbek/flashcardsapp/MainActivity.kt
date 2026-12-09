package uz.nodirbek.flashcardsapp

import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.FirebaseAnalyticsBackend

import android.content.Intent
import android.os.Bundle
import uz.nodirbek.flashcardsapp.ui.components.SharedTextInbox
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import uz.nodirbek.flashcardsapp.notification.NotificationScheduler
import uz.nodirbek.flashcardsapp.ui.navigation.Screen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Analytics.backend = FirebaseAnalyticsBackend(this)
        val container = AppContainer(this)
        NotificationScheduler(this).scheduleStreakWarning() // daily 20:00 streak protection reminder

        handleShareIntent(intent)
        val navigateToStudy = intent?.getBooleanExtra("navigateToStudy", false) ?: false

        setContent {
            // iOS-подобный «резиновый» overscroll во всех списках вместо стандартного stretch
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.foundation.LocalOverscrollFactory provides uz.nodirbek.flashcardsapp.ui.BounceOverscrollFactory
            ) {
                App(
                    container = container,
                    startDestination = if (navigateToStudy) Screen.SrsReview.createRoute("all") else null
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    /** «Поделиться» текстом или файлом CSV/TXT из другого приложения → экран импорта. */
    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: runCatching {
                @Suppress("DEPRECATION")
                val uri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM) ?: return@runCatching null
                contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
        if (!text.isNullOrBlank()) SharedTextInbox.offer(text)
    }
}
