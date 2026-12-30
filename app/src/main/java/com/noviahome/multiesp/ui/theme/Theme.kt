package com.noviahome.multiesp.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun N2Theme(dark: Boolean, accent: String = "Cyan", content: @Composable () -> Unit) {
    val primary = when (accent) {
        "Lime" -> Color(0xFF709B26)
        "Magenta" -> Color(0xFFC026D3)
        "Orange" -> Color(0xFFEA580C)
        "Purple" -> Color(0xFF7C3AED)
        "Blue" -> Color(0xFF2563EB)
        "Red" -> Color(0xFFDC2626)
        else -> if (dark) Color(0xFF62D9E8) else Color(0xFF008FA3)
    }
    val secondary = if (dark) Color(0xFFB7E36A) else Color(0xFF709B26)
    val scheme = if (dark) darkColorScheme(primary = primary, secondary = secondary, background = Color(0xFF101820), surface = Color(0xFF19232D))
    else lightColorScheme(primary = primary, secondary = secondary, background = Color(0xFFF5F8FA), surface = Color.White)
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
