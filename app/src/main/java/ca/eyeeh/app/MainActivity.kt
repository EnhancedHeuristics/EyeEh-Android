package ca.eyeeh.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ca.eyeeh.app.ui.navigation.EyeEhApp
import ca.eyeeh.app.ui.theme.EyeEhTheme
import ca.eyeeh.app.ui.viewmodel.EyeEhViewModel

class MainActivity : ComponentActivity() {
    private val pendingDeepLink = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as EyeEhApplication).container
        pendingDeepLink.value = extractWatchlistLink(intent)

        setContent {
            val viewModel: EyeEhViewModel = viewModel(
                factory = EyeEhViewModel.Factory(appContainer)
            )
            val deepLinkUrl = pendingDeepLink.value
            LaunchedEffect(deepLinkUrl) {
                if (!deepLinkUrl.isNullOrBlank()) {
                    viewModel.importWatchlistFromInput(deepLinkUrl)
                    pendingDeepLink.value = null
                }
            }
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            EyeEhTheme(themeMode = preferences.themeMode) {
                EyeEhApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractWatchlistLink(intent)?.let { url ->
            pendingDeepLink.value = url
        }
    }

    private fun extractWatchlistLink(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        val data = intent.data ?: return null
        val isHttpsRoot = data.scheme.equals("https", ignoreCase = true) &&
            data.host.equals("eyeeh.ca", ignoreCase = true) &&
            (data.path.isNullOrEmpty() || data.path == "/")
        return if (isHttpsRoot && !data.getQueryParameter("watch").isNullOrBlank()) {
            data.toString()
        } else {
            null
        }
    }
}
