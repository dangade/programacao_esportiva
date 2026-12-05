package br.com.esportesnatv

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.esportesnatv.notifications.NotificationHelper
import br.com.esportesnatv.ui.navigation.MainScreen
import br.com.esportesnatv.ui.theme.EsportesNaTvTheme
import br.com.esportesnatv.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNotificationIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            EsportesNaTvTheme(themeMode = state.preferences.themeMode) {
                MainScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val eventId = intent?.getStringExtra(NotificationHelper.EXTRA_EVENT_ID)
        if (!eventId.isNullOrBlank()) {
            viewModel.openEventById(eventId)
        }
    }
}
