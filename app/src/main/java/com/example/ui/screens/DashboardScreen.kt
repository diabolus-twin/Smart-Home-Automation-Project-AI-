package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EnergyChannelSlice
import com.example.viewmodel.HemsViewModel
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    viewModel: HemsViewModel,
    onNavigateToIot: () -> Unit = {}
) {
    val appliances by viewModel.appliances.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    val activeMode by viewModel.activeHomeMode.collectAsState()
    val statusBanner by viewModel.friendlyStatusBanner.collectAsState()
    val isAdvanced by viewModel.isAdvancedViewEnabled.collectAsState()
    val slices = viewModel.getEnergyDistributionSlices()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Clean Everyday Home Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0F766E),
                                Color(0xFF0D9488),
                                Color(0xFF1E40AF)
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "My Smart Home",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Mode: $activeMode · Protected by Safety Guard",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        FilledTonalButton(
                            onClick = onNavigateToIot,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = "Simulate Room",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Room", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // 3 Simple At-a-Glance Home Metrics
                    val kwValue = String.format(Locale.US, "%.2f kW", telemetry.pzemActivePowerW / 1000f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricBadge(
                            label = "Room Temp",
                            value = "${telemetry.bmeTempC}°C",
                            icon = Icons.Default.Thermostat
                        )
                        MetricBadge(
                            label = "Room Status",
                            value = when {
                                telemetry.mc38DoorWindowOpen -> "Window Open"
                                telemetry.pirMotionDetected -> "Occupied"
                                else -> "Empty"
                            },
                            icon = if (telemetry.mc38DoorWindowOpen) Icons.Default.SensorDoor else Icons.Default.Person
                        )
                        MetricBadge(
                            label = "Power Now",
                            value = kwValue,
                            icon = Icons.Default.Bolt
                        )
                    }

                    // Friendly Status / Smart Tip Banner
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.22f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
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

        // 2. One-Tap Smart Modes (High-Level Abstraction for Average Users)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick Home Modes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickModeCard(
                        modifier = Modifier.weight(1f),
                        title = "Smart Auto",
                        subtitle = "AI Balanced",
                        icon = Icons.Default.AutoAwesome,
                        isSelected = activeMode == "Smart Auto",
                        accentColor = Color(0xFF0D9488),
                        onClick = { viewModel.applySmartHomeMode("Smart Auto") }
                    )
                    QuickModeCard(
                        modifier = Modifier.weight(1f),
                        title = "Eco Saver",
                        subtitle = "Max Savings",
                        icon = Icons.Default.Savings,
                        isSelected = activeMode == "Eco Saver",
                        accentColor = Color(0xFF10B981),
                        onClick = { viewModel.applySmartHomeMode("Eco Saver") }
                    )
                    QuickModeCard(
                        modifier = Modifier.weight(1f),
                        title = "Comfort",
                        subtitle = "Cool Fast",
                        icon = Icons.Default.AcUnit,
                        isSelected = activeMode == "Comfort",
                        accentColor = Color(0xFF06B6D4),
                        onClick = { viewModel.applySmartHomeMode("Comfort") }
                    )
                    QuickModeCard(
                        modifier = Modifier.weight(1f),
                        title = "Away",
                        subtitle = "All Off",
                        icon = Icons.Default.DirectionsWalk,
                        isSelected = activeMode == "Away",
                        accentColor = Color(0xFFF59E0B),
                        onClick = { viewModel.applySmartHomeMode("Away") }
                    )
                }
            }
        }

        // 3. Clean Visual Energy Ring ("Where Your Energy Goes Right Now")
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Where Your Energy Is Going",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Live share of your appliances right now",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }
                        val estHourlyCost = (telemetry.pzemActivePowerW / 1000f) * 0.14f
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = String.format(Locale.US, "~$%.2f / hr", estHourlyCost),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EnergyDonutChart(
                                slices = slices,
                                modifier = Modifier.fillMaxSize()
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${telemetry.pzemActivePowerW.toInt()} W",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${telemetry.pzemEnergyKwh} kWh today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            slices.forEach { slice ->
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(slice.colorHex))
                                            )
                                            Text(
                                                text = slice.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = "${slice.percentage.roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (slice.percentage / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = Color(slice.colorHex),
                                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    )
                                }
                            }
                        }
                    }

                    // Simple Safety Meter Bar
                    val maxCapW = viewModel.maxPowerCapKw.collectAsState().value * 1000f
                    val capPct = ((telemetry.pzemActivePowerW / maxCapW) * 100f).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Home Safety Capacity Used",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "$capPct% (Safe)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (capPct > 85) Color(0xFFF43F5E) else Color(0xFF10B981)
                        )
                    }
                    StackedEnergyBar(
                        slices = slices,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }
        }

        // 4. Everyday Appliances Section Header + Optional Technical Details Switch
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Home Appliances",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FilterChip(
                    selected = isAdvanced,
                    onClick = { viewModel.toggleAdvancedView() },
                    label = { Text(if (isAdvanced) "Tech Details: ON" else "Simple View", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isAdvanced) Icons.Default.Memory else Icons.Default.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
            }
        }

        items(appliances) { app ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (app.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Gray.copy(alpha = 0.12f),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (app.id) {
                                        "ch1_light" -> Icons.Default.Lightbulb
                                        "ch2_ac" -> Icons.Default.AcUnit
                                        "ch3_heater" -> Icons.Default.HotTub
                                        "ch4_wm" -> Icons.Default.LocalLaundryService
                                        "ess" -> Icons.Default.BatteryChargingFull
                                        "pv" -> Icons.Default.WbSunny
                                        else -> Icons.Default.Power
                                    },
                                    contentDescription = app.name,
                                    tint = if (app.isEnabled) MaterialTheme.colorScheme.primary else Color.Gray
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = app.statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                            )
                            if (isAdvanced) {
                                Text(
                                    text = "${app.gpioPin} · Rated ${app.ratedPowerW.toInt()}W (${app.maxCurrentA}A) · By ${app.lastTriggeredBy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Switch(
                        checked = app.isEnabled,
                        onCheckedChange = { viewModel.toggleAppliance(app.id, "Home Screen") }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickModeCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) accentColor else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) Color.White else accentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                maxLines = 1
            )
        }
    }
}

@Composable
fun EnergyDonutChart(
    slices: List<EnergyChannelSlice>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(10.dp)) {
        val strokeWidth = 18.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)

        drawArc(
            color = Color.Gray.copy(alpha = 0.15f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth)
        )

        val totalW = max(1f, slices.sumOf { it.powerWatts.toDouble() }.toFloat())
        var currentStartAngle = -90f

        slices.forEach { slice ->
            if (slice.powerWatts > 0f) {
                val sweep = (slice.powerWatts / totalW) * 360f
                drawArc(
                    color = Color(slice.colorHex),
                    startAngle = currentStartAngle + 1.5f,
                    sweepAngle = max(2f, sweep - 3f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                currentStartAngle += sweep
            }
        }
    }
}

@Composable
fun StackedEnergyBar(
    slices: List<EnergyChannelSlice>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val totalW = max(1f, slices.sumOf { it.powerWatts.toDouble() }.toFloat())
        var currentX = 0f
        slices.forEach { slice ->
            if (slice.powerWatts > 0f) {
                val segWidth = (slice.powerWatts / totalW) * size.width
                drawRect(
                    color = Color(slice.colorHex),
                    topLeft = Offset(currentX, 0f),
                    size = Size(segWidth, size.height)
                )
                currentX += segWidth
            }
        }
    }
}

@Composable
fun MetricBadge(label: String, value: String, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.18f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
            Column {
                Text(text = label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.85f))
                Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
