package com.nexus.controller.networking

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
fun ConnectionScreen(
    telemetry: ConnectionTelemetry,
    palette: NexusPalette,
    onConnect: (PairingTarget) -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit
) {
    var ip by remember { mutableStateOf("192.168.1.100") }
    var port by remember { mutableStateOf("47890") }
    var pin by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(palette.background).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back", color = palette.accent) }
            Text("Connect to NEXUS Receiver (Local Wi-Fi)", color = palette.textPrimary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Text("Status: ${telemetry.status} — ${telemetry.message}", color = palette.accent)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("Receiver LAN IP") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = port, onValueChange = { port = it }, label = { Text("Port") }, modifier = Modifier.width(110.dp))
            OutlinedTextField(value = pin, onValueChange = { if (it.length <= 6) pin = it }, label = { Text("6-Digit PIN") }, modifier = Modifier.width(140.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { onConnect(PairingTarget(ip.trim(), port.toIntOrNull() ?: 47890, pin.trim())) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) { Text("Pair & Connect", color = palette.background, fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = onDisconnect) { Text("Disconnect", color = palette.textPrimary) }
        }
    }
}
