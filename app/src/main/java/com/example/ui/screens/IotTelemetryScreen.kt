package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.HemsViewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun IotTelemetryScreen(viewModel: HemsViewModel) {
    val telemetry by viewModel.telemetry.collectAsState()
    val mqttLogs by viewModel.mqttLogs.collectAsState()
    val safetyLogs by viewModel.safetyLogs.collectAsState()
    val statusBanner by viewModel.friendlyStatusBanner.collectAsState()
    val isAdvanced by viewModel.isAdvancedViewEnabled.collectAsState()

    // Simple visual slider states for everyday users to set room data themselves
    var sliderTemp by remember(telemetry.bmeTempC) { mutableStateOf(telemetry.bmeTempC) }
    var sliderHumidity by remember(telemetry.bmeHumidityPct) { mutableStateOf(telemetry.bmeHumidityPct) }
    var sliderVacancySec by remember { mutableStateOf(telemetry.vacancyTimerDurationSec.toFloat()) }

    // Technical hardware fields inside optional Developer Drawer
    var inputPressure by remember { mutableStateOf(telemetry.bmePressureHpa.toString()) }
    var inputVoltage by remember { mutableStateOf(telemetry.pzemVoltageV.toString()) }
    var customTopic by remember { mutableStateOf("home/living_room/sensor/bme280") }
    var customPayload by remember { mutableStateOf("""{"temp_c":28.5,"humidity_pct":64.0}""") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Friendly Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0F172A),
                                Color(0xFF0D9488)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Room & Sensor Simulator",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "Change room conditions below to see how your Smart Home responds automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.toggleLiveStream() },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = if (telemetry.isLiveStreamActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Toggle Live Updates",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (telemetry.isLiveStreamActive) "Live ON" else "Paused", fontSize = 12.sp)
                        }
                    }

                    // Live Feedback Pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF5EEAD4),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = statusBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // 2. One-Tap Everyday Scenarios ("Try a Situation")
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1-Tap Everyday Situations",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap any situation below to test automatic lighting, cooling, and energy protection:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ElevatedSuggestionChip(
                        onClick = {
                            sliderTemp = 31.5f
                            sliderHumidity = 70f
                            viewModel.injectManualSensorData(
                                tempC = 31.5f,
                                humidityPct = 70.0f,
                                pressureHpa = 1009.0f,
                                pirMotion = true,
                                vacancyDurationSec = 120,
                                doorWindowOpen = false,
                                voltageV = 230.0f,
                                freezeAutoJitter = true
                            )
                        },
                        label = { Text("Hot Afternoon (31.5°C → Turns AC On)") },
                        icon = { Icon(Icons.Default.WbSunny, contentDescription = null, tint = Color(0xFFF59E0B)) }
                    )
                    ElevatedSuggestionChip(
                        onClick = {
                            viewModel.injectManualSensorData(
                                tempC = 28.5f,
                                humidityPct = 62.0f,
                                pressureHpa = 1011.0f,
                                pirMotion = true,
                                vacancyDurationSec = 120,
                                doorWindowOpen = true,
                                voltageV = 230.0f,
                                freezeAutoJitter = true
                            )
                        },
                        label = { Text("Window Opened (Pauses AC)") },
                        icon = { Icon(Icons.Default.SensorWindow, contentDescription = null, tint = Color(0xFFF43F5E)) }
                    )
                    ElevatedSuggestionChip(
                        onClick = {
                            viewModel.injectManualSensorData(
                                tempC = 24.5f,
                                humidityPct = 52.0f,
                                pressureHpa = 1013.0f,
                                pirMotion = false,
                                vacancyDurationSec = 0,
                                doorWindowOpen = false,
                                voltageV = 230.5f,
                                freezeAutoJitter = true
                            )
                        },
                        label = { Text("Everyone Left Room (Turns Lights Off)") },
                        icon = { Icon(Icons.Default.DirectionsWalk, contentDescription = null, tint = Color(0xFF10B981)) }
                    )
                    ElevatedSuggestionChip(
                        onClick = {
                            sliderTemp = 20.5f
                            viewModel.injectManualSensorData(
                                tempC = 20.5f,
                                humidityPct = 48.0f,
                                pressureHpa = 1014.0f,
                                pirMotion = true,
                                vacancyDurationSec = 120,
                                doorWindowOpen = false,
                                voltageV = 231.0f,
                                freezeAutoJitter = true
                            )
                        },
                        label = { Text("Cool Night (20.5°C → AC Rests)") },
                        icon = { Icon(Icons.Default.Bedtime, contentDescription = null, tint = Color(0xFF06B6D4)) }
                    )
                }
            }
        }

        // 3. Visual Room Controls ("Set the Data Yourself" with Simple Sliders & Cards)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(20.dp)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Adjust Room Conditions Yourself",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Room Temperature Slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Thermostat, contentDescription = null, tint = Color(0xFF06B6D4))
                                Text("Room Temperature", fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "${String.format(Locale.US, "%.1f", sliderTemp)}°C",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = sliderTemp,
                            onValueChange = { sliderTemp = it },
                            onValueChangeFinished = {
                                val rounded = (sliderTemp * 10f).roundToInt() / 10f
                                viewModel.injectManualSensorData(
                                    tempC = rounded,
                                    humidityPct = sliderHumidity,
                                    pressureHpa = telemetry.bmePressureHpa,
                                    pirMotion = telemetry.pirMotionDetected,
                                    vacancyDurationSec = sliderVacancySec.roundToInt(),
                                    doorWindowOpen = telemetry.mc38DoorWindowOpen,
                                    voltageV = telemetry.pzemVoltageV,
                                    freezeAutoJitter = true
                                )
                            },
                            valueRange = 18.0f..35.0f,
                            modifier = Modifier.testTag("room_temp_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("18°C (Chilly)", style = MaterialTheme.typography.labelSmall)
                            Text("24°C (Ideal)", style = MaterialTheme.typography.labelSmall)
                            Text("35°C (Very Hot)", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                    // Humidity Slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WaterDrop, contentDescription = null, tint = Color(0xFF3B82F6))
                                Text("Indoor Humidity", fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "${sliderHumidity.roundToInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = sliderHumidity,
                            onValueChange = { sliderHumidity = it },
                            onValueChangeFinished = {
                                viewModel.injectManualSensorData(
                                    tempC = (sliderTemp * 10f).roundToInt() / 10f,
                                    humidityPct = sliderHumidity.roundToInt().toFloat(),
                                    pressureHpa = telemetry.bmePressureHpa,
                                    pirMotion = telemetry.pirMotionDetected,
                                    vacancyDurationSec = sliderVacancySec.roundToInt(),
                                    doorWindowOpen = telemetry.mc38DoorWindowOpen,
                                    voltageV = telemetry.pzemVoltageV,
                                    freezeAutoJitter = true
                                )
                            },
                            valueRange = 25f..90f
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                    // 2 Big Friendly Toggle Cards: Room Presence & Window/Door Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Room Occupancy Card
                        Surface(
                            onClick = { viewModel.triggerPirMotionEvent(!telemetry.pirMotionDetected) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_pir_toggle_btn"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (telemetry.pirMotionDetected) Color(0xFF10B981).copy(alpha = 0.16f) else MaterialTheme.colorScheme.background
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (telemetry.pirMotionDetected) Icons.Default.Person else Icons.Default.PersonOff,
                                    contentDescription = "Room Presence",
                                    tint = if (telemetry.pirMotionDetected) Color(0xFF10B981) else Color.Gray
                                )
                                Text(
                                    text = if (telemetry.pirMotionDetected) "Room Occupied" else "Room Empty",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (telemetry.pirMotionDetected) {
                                        "Auto-off in ${telemetry.vacancyTimerSecRemaining}s"
                                    } else {
                                        "Lights auto-turned off"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = "Tap to switch",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Window / Door Open Card
                        Surface(
                            onClick = { viewModel.toggleMc38DoorState() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_mc38_toggle_btn"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (telemetry.mc38DoorWindowOpen) Color(0xFFF43F5E).copy(alpha = 0.16f) else MaterialTheme.colorScheme.background
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (telemetry.mc38DoorWindowOpen) Icons.Default.SensorDoor else Icons.Default.Lock,
                                    contentDescription = "Window or Door",
                                    tint = if (telemetry.mc38DoorWindowOpen) Color(0xFFF43F5E) else Color(0xFF3B82F6)
                                )
                                Text(
                                    text = if (telemetry.mc38DoorWindowOpen) "Window Open" else "Windows Closed",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (telemetry.mc38DoorWindowOpen) {
                                        "AC paused to save power"
                                    } else {
                                        "AC allowed to cool"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = "Tap to switch",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Plain-English "Recent Smart Home Actions" Timeline
        item {
            Text(
                text = "Recent Smart Home Decisions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(safetyLogs.take(5)) { log ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (log.approved) Color(0xFF10B981).copy(alpha = 0.16f) else Color(0xFFF43F5E).copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (log.approved) Icons.Default.Check else Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (log.approved) Color(0xFF10B981) else Color(0xFFF43F5E),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = log.proposedAction,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = log.timestamp,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                            )
                        }
                        Text(
                            text = log.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }

        // 5. Optional Expandable "Under-the-Hood Hardware & MQTT Details" (Abstraction Drawer)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    text = "Hardware & IoT Developer View",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "ESP32-WROOM-32 · BME280 · PZEM-004T · MQTT Stream",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Switch(
                            checked = isAdvanced,
                            onCheckedChange = { viewModel.toggleAdvancedView() }
                        )
                    }

                    AnimatedVisibility(visible = isAdvanced) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider()
                            Text(
                                text = "Hardware Telemetry: ${telemetry.deviceId} (${telemetry.transportProtocol}) | BME280: ${telemetry.bmePressureHpa} hPa | PZEM-004T: ${telemetry.pzemVoltageV}V, ${telemetry.pzemCurrentA}A, PF ${telemetry.pzemPowerFactor}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = inputPressure,
                                    onValueChange = { inputPressure = it },
                                    label = { Text("BME280 hPa", fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = inputVoltage,
                                    onValueChange = { inputVoltage = it },
                                    label = { Text("PZEM Voltage (V)", fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                            OutlinedTextField(
                                value = customTopic,
                                onValueChange = { customTopic = it },
                                label = { Text("Custom MQTT Topic") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = customPayload,
                                onValueChange = { customPayload = it },
                                label = { Text("JSON Payload") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            FilledTonalButton(
                                onClick = {
                                    val pVal = inputPressure.toFloatOrNull() ?: telemetry.bmePressureHpa
                                    val vVal = inputVoltage.toFloatOrNull() ?: telemetry.pzemVoltageV
                                    viewModel.injectManualSensorData(
                                        tempC = sliderTemp,
                                        humidityPct = sliderHumidity,
                                        pressureHpa = pVal,
                                        pirMotion = telemetry.pirMotionDetected,
                                        vacancyDurationSec = sliderVacancySec.roundToInt(),
                                        doorWindowOpen = telemetry.mc38DoorWindowOpen,
                                        voltageV = vVal,
                                        freezeAutoJitter = true
                                    )
                                    viewModel.publishCustomMqttPayload(customTopic, customPayload)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Publish Hardware Telemetry & MQTT Packet")
                            }

                            Text(
                                text = "Recent MQTT Packets:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            mqttLogs.take(4).forEach { pkt ->
                                Text(
                                    text = "[${pkt.timestamp}] ${pkt.topic} -> ${pkt.payload}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
