package dev.endeile.feelthedamage.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.endeile.feelthedamage.R
import dev.endeile.feelthedamage.data.ServerState
import dev.endeile.feelthedamage.data.ServerUiState
import dev.endeile.feelthedamage.service.DamageListenerService
import dev.endeile.feelthedamage.util.NetworkUtils
import dev.endeile.feelthedamage.wearable.WatchDamageRelay

@Composable
fun MainScreen(
    uiState: ServerUiState,
    watchDamageRelay: WatchDamageRelay,
    onPortChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var portText by remember(uiState.port, uiState.isRunning) {
        mutableStateOf(uiState.port.toString())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.app_logo),
            contentDescription = "Feel The Damage",
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            contentScale = ContentScale.Fit,
        )
        Text(
            text = "Keep the phone app running while you play. Damage goes to your watch over Bluetooth — no notification mirroring.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
        )

        StatusCard(uiState)

        OutlinedTextField(
            value = portText,
            onValueChange = { value ->
                portText = value.filter { it.isDigit() }.take(5)
                portText.toIntOrNull()?.let(onPortChange)
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Port") },
            enabled = !uiState.isRunning,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    val port = portText.toIntOrNull() ?: ServerState.DEFAULT_PORT
                    DamageListenerService.start(context, port)
                },
                enabled = !uiState.isRunning,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Text("Start")
            }

            OutlinedButton(
                onClick = { DamageListenerService.stop(context) },
                enabled = uiState.isRunning,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.Stop, contentDescription = null)
                Text("Stop")
            }
        }

        OutlinedButton(
            onClick = {
                watchDamageRelay.sendTest { delivered ->
                    if (!delivered) {
                        ServerState.setError("Watch app not reachable — reinstall wear module on watch, open it once")
                    } else {
                        ServerState.clearError()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.Vibration, contentDescription = null)
            Text("Test watch vibration")
        }

        if (!isBatteryOptimizationDisabled(context)) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Default.BatteryAlert,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Battery optimization",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    Text(
                        text = "Disable battery optimization so Android does not kill the listener while you play.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(
                        onClick = { openBatterySettings(context) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open battery settings")
                    }
                }
            }
        }

        SetupCard(uiState)

        uiState.lastError?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun StatusCard(uiState: ServerUiState) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Server status", style = MaterialTheme.typography.titleSmall)
            InfoRow("Status", if (uiState.isRunning) "Running" else "Stopped")
            InfoRow("Watch", if (uiState.watchConnected) "Connected" else "Not connected")
            InfoRow("LAN IP", uiState.lanIp ?: "Not available")
            InfoRow("Port", uiState.port.toString())
            if (uiState.isRunning) {
                Text(
                    text = "Ready for Minecraft Search (F7 → Найти телефон)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            InfoRow("Requests", uiState.requestCount.toString())
            uiState.lastDamage?.let { damage ->
                InfoRow(
                    "Last damage",
                    "${damage.damage / 2f} hearts from ${NetworkUtils.formatSource(damage.sourceId)}",
                )
            }
        }
    }
}

@Composable
private fun SetupCard(uiState: ServerUiState) {
    val ip = uiState.lanIp ?: "YOUR_PHONE_IP"
    val port = uiState.port

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Minecraft setup", style = MaterialTheme.typography.titleSmall)
            Text(
                text = "1. Press Start here on the phone.\n2. In Minecraft open Feel The Damage settings (Mod Menu or F7).\n3. Press Search for phone — no IP typing needed.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Port: $port · Phone IP on LAN: $ip",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Install FTD Watch on the watch (Android Studio: Run wear module). It shows a small black screen with ⌚ — not this phone UI.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun isBatteryOptimizationDisabled(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
        return true
    }
    val powerManager = context.getSystemService(PowerManager::class.java)
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openBatterySettings(context: android.content.Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
        return
    }
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    context.startActivity(intent)
}
