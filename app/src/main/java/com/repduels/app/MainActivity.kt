package com.repduels.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.ui.navigation.RepDuelsNavHost
import com.repduels.app.ui.theme.RepDuelsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PreferencesRepository.initialize(this)
        FirebaseRepository.initialize(this)
        val prefs = getSharedPreferences("repduels_prefs", MODE_PRIVATE)
        val initialDark = prefs.getBoolean("dark_theme", false)

        enableEdgeToEdge()
        setContent {
            var isDarkTheme by remember { mutableStateOf(initialDark) }
            RepDuelsTheme(darkTheme = isDarkTheme) {
                RepDuelsNavHost(
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = { dark ->
                        isDarkTheme = dark
                        PreferencesRepository.setDarkTheme(dark)
                    }
                )
            }
        }
    }
}
