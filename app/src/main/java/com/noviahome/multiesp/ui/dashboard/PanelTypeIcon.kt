package com.noviahome.multiesp.ui.dashboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.noviahome.multiesp.MqttDashboardPanelEntity

/** Consistent functional iconography for every dynamic MQTT panel type. */
fun panelTypeIcon(type: String): ImageVector = when (type.uppercase()) {
    "BUTTON" -> Icons.Filled.TouchApp
    "SWITCH" -> Icons.Filled.ToggleOn
    "SLIDER" -> Icons.Filled.Tune
    "TEXT_INPUT" -> Icons.Filled.TextFields
    "TEXT_OUTPUT" -> Icons.Filled.Subject
    "NODE_STATUS" -> Icons.Filled.Wifi
    "COMBO_BOX" -> Icons.Filled.ArrowDropDownCircle
    "RADIO_BUTTONS" -> Icons.Filled.RadioButtonChecked
    "LED_INDICATOR" -> Icons.Filled.Lightbulb
    "MULTI_STATE_INDICATOR" -> Icons.Filled.ViewCarousel
    "PROGRESS" -> Icons.Filled.LinearScale
    "GAUGE" -> Icons.Filled.Speed
    "COLOR_PICKER" -> Icons.Filled.Palette
    "DATETIME_PICKER" -> Icons.Filled.Event
    "LINE_GRAPH" -> Icons.Filled.ShowChart
    else -> Icons.Filled.DashboardCustomize
}

@Composable
fun PanelTypeIcon(type: String, contentDescription: String? = type, modifier: Modifier = Modifier) {
    Icon(imageVector = panelTypeIcon(type), contentDescription = contentDescription, modifier = modifier)
}

@Composable
fun PanelTypeIcon(panel: MqttDashboardPanelEntity, modifier: Modifier = Modifier) {
    PanelTypeIcon(panel.panelType, "Ikon ${panel.panelType}", modifier)
}
