package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
        setContent {
            val viewModel: EyeEhViewModel = viewModel(
                factory = EyeEhViewModel.Factory(appContainer)
            )
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            EyeEhTheme(themeMode = preferences.themeMode) {
                EyeEhApp(viewModel = viewModel)
            }
        }
    }
}
