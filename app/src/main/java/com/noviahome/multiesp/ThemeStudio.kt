package com.noviahome.multiesp

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext

@androidx.compose.runtime.Immutable
data class NoviaThemeConfig(
    val preset: String = "CYAN",
    val accentHex: String = "#00D9EE",
    val backgroundHex: String = "#0B111D",
    val cardHex: String = "#172334",
    val textHex: String = "#F4F7FB",
    val mutedTextHex: String = "#A7B4C5",
    val secondaryHex: String = "#28CDB8",
    val brandStartHex: String = "#0C7770",
    val brandEndHex: String = "#123C46",
    val fontScale: Float = 1f,
    val cardRadius: Int = 22,
    val spacing: Int = 16,
    val boldText: Boolean = false,
    val borderEnabled: Boolean = true,
    val borderWidthDp: Float = 0.75f,
    val borderAlpha: Float = 0.55f,
    val backgroundAlpha: Float = 1f,
    val cardAlpha: Float = 1f
)

val LocalNoviaThemeConfig = compositionLocalOf { NoviaThemeConfig() }

data class SavedNoviaTheme(val name: String, val config: NoviaThemeConfig)

fun loadSavedNoviaThemes(prefs: android.content.SharedPreferences): List<SavedNoviaTheme> = try {
    val array = org.json.JSONArray(prefs.getString("saved_themes_json", "[]") ?: "[]")
    (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val c = item.optJSONObject("config") ?: return@mapNotNull null
        SavedNoviaTheme(item.optString("name", "Tema"), NoviaThemeConfig(
            preset = c.optString("preset", "CUSTOM"),
            accentHex = c.optString("accentHex", "#00D9EE"),
            backgroundHex = c.optString("backgroundHex", "#0B111D"),
            cardHex = c.optString("cardHex", "#172334"),
            textHex = c.optString("textHex", "#F4F7FB"),
            mutedTextHex = c.optString("mutedTextHex", "#A7B4C5"),
            secondaryHex = c.optString("secondaryHex", "#28CDB8"),
            brandStartHex = c.optString("brandStartHex", "#0C7770"),
            brandEndHex = c.optString("brandEndHex", "#123C46"),
            fontScale = c.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.25f),
            cardRadius = c.optInt("cardRadius", 22).coerceIn(8, 32),
            spacing = c.optInt("spacing", 16).coerceIn(8, 28),
            boldText = c.optBoolean("boldText", false),
            borderEnabled = c.optBoolean("borderEnabled", true),
            borderWidthDp = c.optDouble("borderWidthDp", 0.75).toFloat().coerceIn(0f, 2.5f),
            borderAlpha = c.optDouble("borderAlpha", 0.55).toFloat().coerceIn(0f, 1f),
            backgroundAlpha = c.optDouble("backgroundAlpha", 1.0).toFloat().coerceIn(0.35f, 1f),
            cardAlpha = c.optDouble("cardAlpha", 1.0).toFloat().coerceIn(0.35f, 1f)
        ))
    }
} catch (_: Exception) { emptyList() }

fun saveNamedNoviaTheme(prefs: android.content.SharedPreferences, name: String, config: NoviaThemeConfig) {
    val themes = loadSavedNoviaThemes(prefs).filterNot { it.name.equals(name.trim(), ignoreCase = true) }.toMutableList()
    themes.add(SavedNoviaTheme(name.trim(), config))
    val array = org.json.JSONArray()
    themes.forEach { saved ->
        val c = saved.config
        val configJson = org.json.JSONObject().put("preset", c.preset).put("accentHex", c.accentHex)
            .put("backgroundHex", c.backgroundHex).put("cardHex", c.cardHex).put("textHex", c.textHex)
            .put("mutedTextHex", c.mutedTextHex).put("secondaryHex", c.secondaryHex)
            .put("brandStartHex", c.brandStartHex).put("brandEndHex", c.brandEndHex).put("fontScale", c.fontScale)
            .put("cardRadius", c.cardRadius).put("spacing", c.spacing).put("boldText", c.boldText)
            .put("borderEnabled", c.borderEnabled).put("borderWidthDp", c.borderWidthDp).put("borderAlpha", c.borderAlpha)
            .put("backgroundAlpha", c.backgroundAlpha).put("cardAlpha", c.cardAlpha)
        array.put(org.json.JSONObject().put("name", saved.name).put("config", configJson))
    }
    prefs.edit().putString("saved_themes_json", array.toString()).apply()
}

fun deleteNamedNoviaTheme(prefs: android.content.SharedPreferences, name: String) {
    val array = org.json.JSONArray()
    loadSavedNoviaThemes(prefs).filterNot { it.name == name }.forEach { saved ->
        val c = saved.config
        val configJson = org.json.JSONObject().put("preset", c.preset).put("accentHex", c.accentHex)
            .put("backgroundHex", c.backgroundHex).put("cardHex", c.cardHex).put("textHex", c.textHex)
            .put("mutedTextHex", c.mutedTextHex).put("secondaryHex", c.secondaryHex)
            .put("brandStartHex", c.brandStartHex).put("brandEndHex", c.brandEndHex).put("fontScale", c.fontScale)
            .put("cardRadius", c.cardRadius).put("spacing", c.spacing).put("boldText", c.boldText)
            .put("borderEnabled", c.borderEnabled).put("borderWidthDp", c.borderWidthDp).put("borderAlpha", c.borderAlpha)
            .put("backgroundAlpha", c.backgroundAlpha).put("cardAlpha", c.cardAlpha)
        array.put(org.json.JSONObject().put("name", saved.name).put("config", configJson))
    }
    prefs.edit().putString("saved_themes_json", array.toString()).apply()
}

data class ThemePreset(val id: String, val label: String, val accent: String, val background: String, val card: String)

val NoviaThemePresets = listOf(
    ThemePreset("LIME", "Lime", "#D7F900", "#10140D", "#222B16"),
    ThemePreset("CYAN", "Cyan", "#00D9EE", "#0B111D", "#172334"),
    ThemePreset("PINK", "Pink", "#FF329B", "#180D18", "#2B1728"),
    ThemePreset("ORANGE", "Orange", "#FF8500", "#191109", "#302013"),
    ThemePreset("PURPLE", "Ungu", "#963BFF", "#130D20", "#25183A")
)

fun loadNoviaTheme(prefs: android.content.SharedPreferences): NoviaThemeConfig {
    val defaults = NoviaThemeConfig()
    return NoviaThemeConfig(
        preset = prefs.getString("theme_preset", defaults.preset) ?: defaults.preset,
        accentHex = prefs.getString("theme_accent", defaults.accentHex) ?: defaults.accentHex,
        backgroundHex = prefs.getString("theme_background", defaults.backgroundHex) ?: defaults.backgroundHex,
        cardHex = prefs.getString("theme_card", defaults.cardHex) ?: defaults.cardHex,
        textHex = prefs.getString("theme_text", defaults.textHex) ?: defaults.textHex,
        mutedTextHex = prefs.getString("theme_muted_text", defaults.mutedTextHex) ?: defaults.mutedTextHex,
        secondaryHex = prefs.getString("theme_secondary", defaults.secondaryHex) ?: defaults.secondaryHex,
        brandStartHex = prefs.getString("theme_brand_start", defaults.brandStartHex) ?: defaults.brandStartHex,
        brandEndHex = prefs.getString("theme_brand_end", defaults.brandEndHex) ?: defaults.brandEndHex,
        fontScale = prefs.getFloat("theme_font_scale", defaults.fontScale).coerceIn(0.85f, 1.25f),
        cardRadius = prefs.getInt("theme_card_radius", defaults.cardRadius).coerceIn(8, 32),
        spacing = prefs.getInt("theme_spacing", defaults.spacing).coerceIn(8, 28),
        boldText = prefs.getBoolean("theme_bold_text", defaults.boldText),
        borderEnabled = prefs.getBoolean("theme_border_enabled", defaults.borderEnabled),
        borderWidthDp = prefs.getFloat("theme_border_width", defaults.borderWidthDp).coerceIn(0f, 2.5f),
        borderAlpha = prefs.getFloat("theme_border_alpha", defaults.borderAlpha).coerceIn(0f, 1f),
        backgroundAlpha = prefs.getFloat("theme_background_alpha", defaults.backgroundAlpha).coerceIn(0.35f, 1f),
        cardAlpha = prefs.getFloat("theme_card_alpha", defaults.cardAlpha).coerceIn(0.35f, 1f)
    )
}

fun saveNoviaTheme(prefs: android.content.SharedPreferences, config: NoviaThemeConfig) {
    prefs.edit()
        .putString("theme_preset", config.preset)
        .putString("theme_accent", config.accentHex)
        .putString("theme_background", config.backgroundHex)
        .putString("theme_card", config.cardHex)
        .putString("theme_text", config.textHex)
        .putString("theme_muted_text", config.mutedTextHex)
        .putString("theme_secondary", config.secondaryHex)
        .putString("theme_brand_start", config.brandStartHex)
        .putString("theme_brand_end", config.brandEndHex)
        .putFloat("theme_font_scale", config.fontScale)
        .putInt("theme_card_radius", config.cardRadius)
        .putInt("theme_spacing", config.spacing)
        .putBoolean("theme_bold_text", config.boldText)
        .putBoolean("theme_border_enabled", config.borderEnabled)
        .putFloat("theme_border_width", config.borderWidthDp)
        .putFloat("theme_border_alpha", config.borderAlpha)
        .putFloat("theme_background_alpha", config.backgroundAlpha)
        .putFloat("theme_card_alpha", config.cardAlpha)
        .apply()
}

fun parseThemeColor(value: String, fallback: Color): Color = try {
    Color(android.graphics.Color.parseColor(value))
} catch (_: Exception) { fallback }

fun noviaColorScheme(config: NoviaThemeConfig, dark: Boolean): ColorScheme {
    val accent = parseThemeColor(config.accentHex, Color(0xFF00D9EE))
    val secondary = parseThemeColor(config.secondaryHex, Color(0xFF28CDB8))
    val rawBackground = parseThemeColor(config.backgroundHex, Color(0xFF0B111D))
    val rawSurface = parseThemeColor(config.cardHex, Color(0xFF172334))
    val rawForeground = parseThemeColor(config.textHex, Color(0xFFF4F7FB))
    val rawMuted = parseThemeColor(config.mutedTextHex, Color(0xFFA7B4C5))

    // Adaptive dual palette: retain accent hues, but generate readable mode-specific
    // neutrals when a saved/custom color belongs to the opposite luminance family.
    val background = when {
        dark && rawBackground.luminance() > 0.42f -> Color(0xFF10151E)
        !dark && rawBackground.luminance() < 0.42f -> Color(0xFFF3F6FA)
        else -> rawBackground
    }
    val surface = when {
        dark && rawSurface.luminance() > 0.50f -> Color(0xFF1B2635)
        !dark && rawSurface.luminance() < 0.48f -> Color.White
        else -> rawSurface
    }
    val foreground = when {
        dark && rawForeground.luminance() < 0.48f -> Color(0xFFF4F7FB)
        !dark && rawForeground.luminance() > 0.55f -> Color(0xFF17202D)
        else -> rawForeground
    }
    val muted = when {
        dark && rawMuted.luminance() < 0.42f -> Color(0xFFA7B4C5)
        !dark && rawMuted.luminance() > 0.58f -> Color(0xFF64748B)
        else -> rawMuted
    }
    val backgroundWithAlpha = background.copy(alpha = config.backgroundAlpha)
    val surfaceWithAlpha = surface.copy(alpha = config.cardAlpha)
    val borderOpacity = config.borderAlpha
    val onAccent = if (accent.luminance() > 0.48f) Color(0xFF111827) else Color.White
    return if (dark) darkColorScheme(
        primary = accent, onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.22f), onPrimaryContainer = foreground,
        secondary = secondary, onSecondary = if (secondary.luminance() > 0.48f) Color(0xFF102018) else Color.White,
        secondaryContainer = secondary.copy(alpha = 0.20f), onSecondaryContainer = foreground,
        tertiary = Color(0xFFFFC45C), background = backgroundWithAlpha, onBackground = foreground,
        surface = surfaceWithAlpha, onSurface = foreground,
        surfaceVariant = surface.copy(red = (surface.red + 0.08f).coerceAtMost(1f), green = (surface.green + 0.08f).coerceAtMost(1f), blue = (surface.blue + 0.08f).coerceAtMost(1f)),
        onSurfaceVariant = muted, outline = muted.copy(alpha = 0.55f * borderOpacity), outlineVariant = muted.copy(alpha = 0.18f * borderOpacity),
        error = Color(0xFFFF7777), onError = Color(0xFF350808)
    ) else lightColorScheme(
        primary = accent, onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.20f), onPrimaryContainer = foreground,
        secondary = secondary, onSecondary = if (secondary.luminance() > 0.48f) Color(0xFF102018) else Color.White,
        secondaryContainer = secondary.copy(alpha = 0.18f), onSecondaryContainer = foreground,
        tertiary = Color(0xFFB76A00), background = backgroundWithAlpha, onBackground = foreground,
        surface = surfaceWithAlpha, onSurface = foreground,
        surfaceVariant = surface.copy(red = (surface.red - 0.035f).coerceAtLeast(0f), green = (surface.green - 0.035f).coerceAtLeast(0f), blue = (surface.blue - 0.035f).coerceAtLeast(0f)),
        onSurfaceVariant = muted, outline = muted.copy(alpha = 0.55f * borderOpacity), outlineVariant = muted.copy(alpha = 0.25f * borderOpacity),
        error = Color(0xFFB3261E), onError = Color.White
    )
}

fun noviaTypography(base: Typography, config: NoviaThemeConfig): Typography {
    val scale = config.fontScale
    val weight = if (config.boldText) FontWeight.Bold else null
    fun androidx.compose.ui.text.TextStyle.scaled() = copy(fontSize = fontSize * scale, fontWeight = weight ?: fontWeight)
    return base.copy(
        displayLarge = base.displayLarge.scaled(), displayMedium = base.displayMedium.scaled(), displaySmall = base.displaySmall.scaled(),
        headlineLarge = base.headlineLarge.scaled(), headlineMedium = base.headlineMedium.scaled(), headlineSmall = base.headlineSmall.scaled(),
        titleLarge = base.titleLarge.scaled(), titleMedium = base.titleMedium.scaled(), titleSmall = base.titleSmall.scaled(),
        bodyLarge = base.bodyLarge.scaled(), bodyMedium = base.bodyMedium.scaled(), bodySmall = base.bodySmall.scaled(),
        labelLarge = base.labelLarge.scaled(), labelMedium = base.labelMedium.scaled(), labelSmall = base.labelSmall.scaled()
    )
}

@Composable
fun ThemeStudioControls(config: NoviaThemeConfig, onChange: (NoviaThemeConfig) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("novia_appearance", android.content.Context.MODE_PRIVATE) }
    var savedThemeName by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var savedThemes by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(loadSavedNoviaThemes(prefs)) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(config.cardRadius.dp), tonalElevation = 2.dp) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Preview tema aktif", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("N2", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text("Kontrol Rumah · Terhubung", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape((config.cardRadius / 2).dp)) {
                        Text("Tombol utama", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape((config.cardRadius / 2).dp)) {
                        Text("Kartu", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Text("Preset warna", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            NoviaThemePresets.forEach { preset ->
                val selected = config.preset == preset.id
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable {
                        onChange(config.copy(preset = preset.id, accentHex = preset.accent, backgroundHex = preset.background, cardHex = preset.card))
                    }.padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.fillMaxWidth().height(34.dp).background(Color(android.graphics.Color.parseColor(preset.accent)), RoundedCornerShape(9.dp)))
                    Text(preset.label, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        Text("Warna kustom (HEX)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        ThemeHexField("Warna aksen · tombol, ikon, navigasi", config.accentHex) { onChange(config.copy(preset = "CUSTOM", accentHex = it)) }
        ThemeHexField("Background aplikasi", config.backgroundHex) { onChange(config.copy(preset = "CUSTOM", backgroundHex = it)) }
        ThemeHexField("Background kartu / panel", config.cardHex) { onChange(config.copy(preset = "CUSTOM", cardHex = it)) }
        ThemeHexField("Warna teks utama", config.textHex) { onChange(config.copy(preset = "CUSTOM", textHex = it)) }
        ThemeHexField("Warna teks sekunder", config.mutedTextHex) { onChange(config.copy(preset = "CUSTOM", mutedTextHex = it)) }
        ThemeHexField("Warna aksen sekunder", config.secondaryHex) { onChange(config.copy(preset = "CUSTOM", secondaryHex = it)) }
        HorizontalDivider()
        Text("Branding N2", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text("Atur gradasi latar kartu nama pada menu samping.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ThemeHexField("Warna gradasi awal", config.brandStartHex) { onChange(config.copy(brandStartHex = it)) }
        ThemeHexField("Warna gradasi akhir", config.brandEndHex) { onChange(config.copy(brandEndHex = it)) }
        Surface(shape = RoundedCornerShape(18.dp)) {
            Column(
                Modifier.fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(parseThemeColor(config.brandStartHex, Color(0xFF0C7770)), parseThemeColor(config.brandEndHex, Color(0xFF123C46)))))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("N2", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text("SMART HOME CONTROLLER", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelSmall)
            }
        }
        HorizontalDivider()
        Text("My Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = savedThemeName,
            onValueChange = { savedThemeName = it.take(24) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nama tema kustom") },
            singleLine = true
        )
        Button(
            onClick = {
                if (savedThemeName.isNotBlank()) {
                    saveNamedNoviaTheme(prefs, savedThemeName, config)
                    savedThemes = loadSavedNoviaThemes(prefs)
                    savedThemeName = ""
                }
            }, enabled = savedThemeName.isNotBlank(), modifier = Modifier.fillMaxWidth()
        ) { Text("Simpan tema saat ini") }
        if (savedThemes.isEmpty()) {
            Text("Belum ada tema tersimpan.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            savedThemes.forEach { saved ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onChange(saved.config) }, modifier = Modifier.weight(1f)) { Text("Pakai: ${saved.name}", maxLines = 1) }
                    TextButton(onClick = {
                        deleteNamedNoviaTheme(prefs, saved.name)
                        savedThemes = loadSavedNoviaThemes(prefs)
                    }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        HorizontalDivider()
        Text("Typography", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text("Ukuran teks: ${(config.fontScale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(value = config.fontScale, onValueChange = { onChange(config.copy(fontScale = it)) }, valueRange = 0.85f..1.25f)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Teks lebih tegas", fontWeight = FontWeight.SemiBold)
                Text("Gunakan bobot font semi-bold secara global", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = config.boldText, onCheckedChange = { onChange(config.copy(boldText = it)) })
        }
        HorizontalDivider()
        Text("Bentuk dan jarak", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text("Radius kartu: ${config.cardRadius} dp", style = MaterialTheme.typography.bodySmall)
        Slider(value = config.cardRadius.toFloat(), onValueChange = { onChange(config.copy(cardRadius = it.toInt())) }, valueRange = 8f..32f, steps = 11)
        Text("Spacing halaman: ${config.spacing} dp", style = MaterialTheme.typography.bodySmall)
        Slider(value = config.spacing.toFloat(), onValueChange = { onChange(config.copy(spacing = it.toInt())) }, valueRange = 8f..28f, steps = 9)
        HorizontalDivider()
        Text("Border & transparansi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tampilkan border", fontWeight = FontWeight.SemiBold)
                Text("Garis tepi pada kartu dan panel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = config.borderEnabled, onCheckedChange = { onChange(config.copy(borderEnabled = it)) })
        }
        Text("Ketebalan border: ${String.format(java.util.Locale.US, "%.1f", config.borderWidthDp)} dp", style = MaterialTheme.typography.bodySmall)
        Slider(value = config.borderWidthDp, onValueChange = { onChange(config.copy(borderWidthDp = it)) }, valueRange = 0.25f..2.5f)
        Text("Transparansi border: ${(config.borderAlpha * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(value = config.borderAlpha, onValueChange = { onChange(config.copy(borderAlpha = it)) }, valueRange = 0f..1f)
        Text("Transparansi background: ${(config.backgroundAlpha * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(value = config.backgroundAlpha, onValueChange = { onChange(config.copy(backgroundAlpha = it)) }, valueRange = 0.35f..1f)
        Text("Transparansi kartu / panel: ${(config.cardAlpha * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(value = config.cardAlpha, onValueChange = { onChange(config.copy(cardAlpha = it)) }, valueRange = 0.35f..1f)
        Text("Catatan: transparansi minimum 35% agar teks dan kontrol tetap mudah dibaca.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ThemeHexField(label: String, value: String, onValidChange: (String) -> Unit) {
    var text by androidx.compose.runtime.remember(value) { androidx.compose.runtime.mutableStateOf(value) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val previewColor = try {
            Color(android.graphics.Color.parseColor(text))
        } catch (_: Exception) {
            MaterialTheme.colorScheme.surfaceVariant
        }
        Box(
            Modifier.size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(previewColor)
        )
        OutlinedTextField(
            value = text,
            onValueChange = { input ->
                val normalized = input.trim().uppercase()
                text = normalized
                if (normalized.matches(Regex("^#[0-9A-F]{6}$"))) onValidChange(normalized)
            },
            modifier = Modifier.weight(1f),
            label = { Text(label) },
            singleLine = true,
            supportingText = { Text("Pratinjau warna · #RRGGBB", style = MaterialTheme.typography.labelSmall) }
        )
    }
}
