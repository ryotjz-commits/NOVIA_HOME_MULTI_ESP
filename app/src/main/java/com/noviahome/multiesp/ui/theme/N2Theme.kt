package com.noviahome.multiesp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun N2Theme(dark: Boolean, accent: String = "Cyan", textScale: Float = 1f, content: @Composable () -> Unit) {
    val primary = when (accent) {
        "Lime" -> if (dark) Color(0xFFA3E635) else Color(0xFF5D8718)
        "Magenta" -> if (dark) Color(0xFFE879F9) else Color(0xFFA21CAF)
        "Orange" -> if (dark) Color(0xFFFB923C) else Color(0xFFD9480F)
        "Purple" -> if (dark) Color(0xFFA78BFA) else Color(0xFF6D28D9)
        "Blue" -> if (dark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
        "Red" -> if (dark) Color(0xFFF87171) else Color(0xFFDC2626)
        else -> if (dark) Color(0xFF5CE1E6) else Color(0xFF008C9E)
    }

    val secondary = if (dark) Color(0xFF8BE28B) else Color(0xFF2E7D32)

    val scheme = if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF0A141A),
            primaryContainer = primary.copy(alpha = 0.18f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color(0xFF0B1F0D),
            background = Color(0xFF0B1016),
            onBackground = Color(0xFFE8EEF5),
            surface = Color(0xFF131B24),
            onSurface = Color(0xFFE8EEF5),
            surfaceVariant = Color(0xFF1A2531),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF334155),
            outlineVariant = Color(0xFF1F2B38),
            error = Color(0xFFF87171),
            onError = Color(0xFF2C0B0E)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.12f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color.White,
            background = Color(0xFFF6F8FA),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFEEF2F6),
            onSurfaceVariant = Color(0xFF64748B),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE6ECF2),
            error = Color(0xFFDC2626),
            onError = Color.White
        )
    }

    val scale = textScale.coerceIn(0.85f, 1.30f)
    val typography = Typography(
        headlineSmall = TextStyle(
            fontSize = (20 * scale).sp,
            lineHeight = (25 * scale).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp
        ),
        titleLarge = TextStyle(
            fontSize = (18 * scale).sp,
            lineHeight = (22 * scale).sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp
        ),
        titleMedium = TextStyle(
            fontSize = (16 * scale).sp,
            lineHeight = (19 * scale).sp,
            fontWeight = FontWeight.SemiBold
        ),
        titleSmall = TextStyle(
            fontSize = (14 * scale).sp,
            lineHeight = (17 * scale).sp,
            fontWeight = FontWeight.SemiBold
        ),
        bodyLarge = TextStyle(
            fontSize = (15 * scale).sp,
            lineHeight = (19 * scale).sp,
            fontWeight = FontWeight.Normal
        ),
        bodyMedium = TextStyle(
            fontSize = (14 * scale).sp,
            lineHeight = (17 * scale).sp,
            fontWeight = FontWeight.Medium
        ),
        bodySmall = TextStyle(
            fontSize = (12 * scale).sp,
            lineHeight = (13 * scale).sp,
            fontWeight = FontWeight.Normal
        ),
        labelLarge = TextStyle(
            fontSize = (12 * scale).sp,
            lineHeight = (13 * scale).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        ),
        labelMedium = TextStyle(
            fontSize = (12 * scale).sp,
            lineHeight = (13 * scale).sp,
            fontWeight = FontWeight.Medium
        ),
        labelSmall = TextStyle(
            fontSize = (11 * scale).sp,
            lineHeight = (11 * scale).sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.3.sp
        )
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        content = content
    )
}
