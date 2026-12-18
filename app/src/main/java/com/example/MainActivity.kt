package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.PreferencesManager
import com.example.core.UserPrefs
import com.example.core.configureAppCheck
import com.example.ui.navigation.ChantierApp
import com.example.ui.theme.ChantierRadarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val prefsManager = remember { PreferencesManager(applicationContext) }
            val prefs by prefsManager.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefs())
            ChantierRadarTheme(darkTheme = prefs.darkTheme) {
                ChantierApp(prefs = prefs, prefsManager = prefsManager)
            }
        }
    }
}
