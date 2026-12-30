package com.noviahome.multiesp.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun N2Theme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) darkColorScheme(primary = Color(0xFF62D9E8), secondary = Color(0xFFB7E36A), background = Color(0xFF101820), surface = Color(0xFF19232D))
    else lightColorScheme(primary = Color(0xFF008FA3), secondary = Color(0xFF709B26), background = Color(0xFFF5F8FA), surface = Color.White)
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
