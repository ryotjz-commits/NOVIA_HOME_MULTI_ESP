package com.noviahome.multiesp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.noviahome.multiesp.data.local.AppDatabase
import com.noviahome.multiesp.data.repository.AppRepository
import com.noviahome.multiesp.mqtt.MqttManager
import com.noviahome.multiesp.ui.AppViewModel
import com.noviahome.multiesp.ui.N2App
import com.noviahome.multiesp.ui.theme.N2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val dao = AppDatabase.get(this).dao()
        val repository = AppRepository(dao, MqttManager(dao))
        val themePrefs = getSharedPreferences("n2_theme_preferences", MODE_PRIVATE)
        val initialTheme = themePrefs.getString("mode", "System")?.takeIf { it in setOf("System", "Light", "Dark") } ?: "System"
        val initialDark = themePrefs.getBoolean("dark", false)
        val initialAccent = themePrefs.getString("accent", "Cyan") ?: "Cyan"
        val initialTextScale = themePrefs.getFloat("text_scale", 1f).coerceIn(0.85f, 1.30f)
        val initialCardTextScale = themePrefs.getFloat("card_text_scale", 1f).coerceIn(0.80f, 1.30f)
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.factory(repository, applicationContext, initialTheme, initialDark, initialAccent, initialTextScale, initialCardTextScale))
            val darkMode = vm.darkMode.collectAsState().value
            val themeMode = vm.themeMode.collectAsState().value
            val accent = vm.accent.collectAsState().value
            val textScale = vm.textScale.collectAsState().value
            val cardTextScale = vm.cardTextScale.collectAsState().value
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) { "Light" -> false; "Dark" -> true; else -> systemDark }

            LaunchedEffect(themeMode, darkMode, accent, textScale, cardTextScale) {
                themePrefs.edit()
                    .putString("mode", themeMode)
                    .putBoolean("dark", darkMode)
                    .putString("accent", accent)
                    .putFloat("text_scale", textScale)
                    .putFloat("card_text_scale", cardTextScale)
                    .apply()
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            N2Theme(dark = isDark, accent = accent, textScale = textScale) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        N2App(vm)
                    }
                }
            }
        }
    }
}
