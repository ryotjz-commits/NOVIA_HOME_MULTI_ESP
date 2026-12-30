package com.noviahome.multiesp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.noviahome.multiesp.data.local.AppDatabase
import com.noviahome.multiesp.data.repository.AppRepository
import com.noviahome.multiesp.mqtt.MqttManager
import com.noviahome.multiesp.ui.AppViewModel
import com.noviahome.multiesp.ui.N2App
import com.noviahome.multiesp.ui.theme.N2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDatabase.get(this).dao()
        val repository = AppRepository(dao, MqttManager(dao))
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.factory(repository))
            val darkMode = vm.darkMode.collectAsState().value
            val themeMode = vm.themeMode.collectAsState().value
            val accent = vm.accent.collectAsState().value
            val systemDark = isSystemInDarkTheme()
            N2Theme(dark = if (themeMode == "System") systemDark else darkMode, accent = accent) { N2App(vm) }
        }
    }
}
