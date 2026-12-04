package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.StudyDatabase
import com.example.data.network.GeminiRestService
import com.example.data.preferences.AppPreferences
import com.example.data.repository.StudyRepository
import com.example.data.security.SecureApiKeyManager
import com.example.ui.navigation.StudyHubNavHost
import com.example.ui.theme.StudyHubTheme
import com.example.ui.viewmodel.StudyHubViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = StudyDatabase.getInstance(applicationContext)
        val repository = StudyRepository(
            dao = db.studyDao(),
            preferences = AppPreferences(applicationContext),
            secureApiKeyManager = SecureApiKeyManager(applicationContext),
            geminiService = GeminiRestService(applicationContext)
        )

        setContent {
            val viewModel: StudyHubViewModel = viewModel(
                factory = StudyHubViewModel.Factory(repository)
            )
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val colorPreset by viewModel.themeColorPreset.collectAsStateWithLifecycle()

            StudyHubTheme(themeMode = themeMode, colorPreset = colorPreset) {
                StudyHubNavHost(viewModel = viewModel)
            }
        }
    }
}
