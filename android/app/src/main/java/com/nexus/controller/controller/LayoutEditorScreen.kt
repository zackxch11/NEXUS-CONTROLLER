package com.nexus.controller.controller

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexus.controller.themes.NexusPalette

@Composable
fun LayoutEditorScreen(
    layout: ControllerLayoutConfig,
    palette: NexusPalette,
    onUpdate: (ControllerLayoutConfig) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(palette.background).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back", color = palette.accent) }
            Text("Controller Layout Editor", color = palette.textPrimary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { onUpdate(ControllerLayoutConfig()) }) { Text("Reset Layout", color = palette.accent) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Left-Handed Mirror Mode", color = palette.textPrimary, modifier = Modifier.weight(1f))
            Switch(checked = layout.leftHanded, onCheckedChange = { onUpdate(layout.copy(leftHanded = it)) })
        }
        Text("Control Opacity: ${(layout.globalAlpha * 100).toInt()}%", color = palette.textPrimary)
        Slider(value = layout.globalAlpha, onValueChange = { onUpdate(layout.copy(globalAlpha = it)) }, valueRange = 0.25f..1.0f)

        Text("Joystick Size Scale: ${(layout.joystickScale * 100).toInt()}%", color = palette.textPrimary)
        Slider(value = layout.joystickScale, onValueChange = { onUpdate(layout.copy(joystickScale = it)) }, valueRange = 0.7f..1.4f)

        Text("Button Size Scale: ${(layout.buttonScale * 100).toInt()}%", color = palette.textPrimary)
        Slider(value = layout.buttonScale, onValueChange = { onUpdate(layout.copy(buttonScale = it)) }, valueRange = 0.7f..1.4f)
    }
}
