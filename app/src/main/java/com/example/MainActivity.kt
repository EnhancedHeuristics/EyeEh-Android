package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.EyeEhApp
import com.example.ui.theme.EyeEhTheme
import com.example.ui.viewmodel.EyeEhViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as EyeEhApplication).container
        val deepLinkUrl = extractWatchlistLink(intent)

        setContent {
            val viewModel: EyeEhViewModel = viewModel(
                factory = EyeEhViewModel.Factory(appContainer)
            )
            LaunchedEffect(deepLinkUrl) {
                if (!deepLinkUrl.isNullOrBlank()) {
                    viewModel.importWatchlistFromInput(deepLinkUrl)
                }
            }
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            EyeEhTheme(themeMode = preferences.themeMode) {
                EyeEhApp(viewModel = viewModel)
            }
        }
    }

    private fun extractWatchlistLink(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return if (data.host.equals("eyeeh.ca", ignoreCase = true) && !data.getQueryParameter("watch").isNullOrBlank()) {
            data.toString()
        } else {
            null
        }
    }
}
