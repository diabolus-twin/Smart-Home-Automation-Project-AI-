package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.viewmodel.HemsViewModel
import java.util.Locale

@Composable
fun SettingsScreen(viewModel: HemsViewModel) {
    val tMin by viewModel.targetTempMin.collectAsState()
    val tMax by viewModel.targetTempMax.collectAsState()
    val powerCap by viewModel.maxPowerCapKw.collectAsState()
    val doorInterlock by viewModel.doorOpenAcInterlock.collectAsState()
    val vacancyRule by viewModel.autoVacancyLightingRule.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Safety Gate & System Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Configure deterministic safety limits, BME280 thermal comfort bounds, PIR vacancy automation, and ESP32 communication middleware.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "BME280 Preferred HVAC Comfort Band",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Minimum: ${String.format(Locale.US, "%.1f", tMin)}°C | Maximum: ${String.format(Locale.US, "%.1f", tMax)}°C",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "20°C")
                        Slider(
                            value = tMin,
                            onValueChange = { viewModel.targetTempMin.value = it },
                            valueRange = 20.0f..24.5f,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        Text(text = "24.5°C")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "24.5°C")
                        Slider(
                            value = tMax,
                            onValueChange = { viewModel.targetTempMax.value = it },
                            valueRange = 24.5f..29.0f,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        Text(text = "29°C")
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "4-Ch Relay & PZEM-004T Safety Load Cap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Maximum Simultaneous Power Limit: ${String.format(Locale.US, "%.1f", powerCap)} kW (${(powerCap * 1000).toInt()} W)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = powerCap,
                        onValueChange = { viewModel.maxPowerCapKw.value = it },
                        valueRange = 1.5f..5.0f
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Deterministic Rule Engine Interlocks (Layer 1)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PIR Motion-Triggered Lighting (Slide 15)", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Auto-enable Ch1 on PIR motion and switch OFF when vacancy timer expires.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = vacancyRule,
                            onCheckedChange = { viewModel.autoVacancyLightingRule.value = it }
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MC-38 Door/Window Open HVAC Cutoff", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Block or turn OFF Ch2 HVAC whenever MC-38 contact sensor indicates an open door/window.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = doorInterlock,
                            onCheckedChange = { viewModel.doorOpenAcInterlock.value = it }
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ESP32 Transport & Middleware Selection (Slide 11 & 14)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Active Path: ${telemetry.transportProtocol}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.setTransportProtocol("MQTT (Home Assistant Middleware)") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("MQTT + HA")
                        }
                        OutlinedButton(
                            onClick = { viewModel.setTransportProtocol("Direct MQTT Broker (QoS 1)") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Direct MQTT")
                        }
                        OutlinedButton(
                            onClick = { viewModel.setTransportProtocol("HTTP REST Backend") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("HTTP REST")
                        }
                    }
                }
            }
        }
    }
}
