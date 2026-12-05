package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HourlySchedule
import com.example.viewmodel.HemsViewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ApplianceControlScreen(viewModel: HemsViewModel) {
    val selectedCase by viewModel.selectedCase.collectAsState()
    val schedulesMap by viewModel.hourlySchedules.collectAsState()
    val schedules = schedulesMap[selectedCase.id] ?: emptyList()
    val selectedIdx by viewModel.selectedScheduleIndex.collectAsState()
    val maxCapKw by viewModel.maxPowerCapKw.collectAsState()

    var activePolicy by remember { mutableStateOf("PPO") }
    val selectedSlot = schedules.getOrNull(selectedIdx) ?: schedules.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Friendly Header & 1-Tap Schedule Mode Switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Daily Smart Schedule",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Automatically runs heavy appliances during cheap electricity hours so you save money without lifting a finger.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = activePolicy == "PPO",
                        onClick = {
                            activePolicy = "PPO"
                            viewModel.applyScheduleOptimizationPolicy("PPO")
                        },
                        label = { Text("Smart Money-Saver (AI)") },
                        leadingIcon = {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("policy_ppo_chip")
                    )
                    FilterChip(
                        selected = activePolicy == "RULE",
                        onClick = {
                            activePolicy = "RULE"
                            viewModel.applyScheduleOptimizationPolicy("RULE")
                        },
                        label = { Text("Regular Evening Routine") },
                        leadingIcon = {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("policy_rule_chip")
                    )
                }
            }
        }

        // 2. Simple Visual Day Timeline Matrix
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "24-Hour Visual Planner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TariffLegendPill("Cheap (5¢)", Color(0xFF10B981))
                            TariffLegendPill("Normal (16¢)", Color(0xFFF59E0B))
                            TariffLegendPill("Expensive (18¢)", Color(0xFFF43F5E))
                        }
                    }

                    val scrollState = rememberScrollState()
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .width(105.dp)
                                .padding(end = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ScheduleRowLabel("Time of Day", Color.Gray)
                            ScheduleRowLabel("Power Rate", Color(0xFF3B82F6))
                            ScheduleRowLabel("Room Lights", Color(0xFFF59E0B))
                            ScheduleRowLabel("Air Cond.", Color(0xFF06B6D4))
                            ScheduleRowLabel("Water Heater", Color(0xFFF43F5E))
                            ScheduleRowLabel("Washer", Color(0xFF8B5CF6))
                            ScheduleRowLabel("Free Solar", Color(0xFF10B981))
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(scrollState),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            schedules.forEachIndexed { idx, slot ->
                                val isSelected = idx == selectedIdx
                                Column(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                            else Color.Transparent
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.selectScheduleHourIndex(idx) }
                                        .padding(vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.height(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = formatHourFriendlyShort(slot.hour),
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    val tariffColor = when (slot.tariffTier) {
                                        "ON-PEAK" -> Color(0xFFF43F5E)
                                        "MID-PEAK" -> Color(0xFFF59E0B)
                                        else -> Color(0xFF10B981)
                                    }
                                    GanttCellBlock(active = true, color = tariffColor, label = "${(slot.touPrice * 100).roundToInt()}¢")
                                    GanttCellBlock(active = slot.ch1On, color = Color(0xFFF59E0B), label = if (slot.ch1On) "ON" else "·")
                                    GanttCellBlock(active = slot.ch2On, color = Color(0xFF06B6D4), label = if (slot.ch2On) "ON" else "·")
                                    GanttCellBlock(active = slot.ch3On, color = Color(0xFFF43F5E), label = if (slot.ch3On) "ON" else "·")
                                    GanttCellBlock(active = slot.ch4On, color = Color(0xFF8B5CF6), label = if (slot.ch4On) "ON" else "·")

                                    val hasPv = slot.pvGeneration > 0.0
                                    GanttCellBlock(
                                        active = hasPv,
                                        color = Color(0xFF10B981),
                                        label = if (hasPv) "SUN" else "·"
                                    )
                                }
                            }
                        }
                    }

                    // Hour Scrubber Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Slide to check or edit any hour:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            if (selectedSlot != null) {
                                Text(
                                    text = formatHourFriendlyLong(selectedSlot.hour),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Slider(
                            value = selectedIdx.toFloat(),
                            onValueChange = { viewModel.selectScheduleHourIndex(it.roundToInt()) },
                            valueRange = 0f..23f,
                            steps = 22,
                            modifier = Modifier.testTag("schedule_hour_slider")
                        )
                    }
                }
            }
        }

        // 3. Friendly Hour Editor Card ("What's Running at [Time]")
        if (selectedSlot != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(20.dp)
                        ),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val friendlyPriceLabel = when (selectedSlot.tariffTier) {
                            "ON-PEAK" -> "Expensive Peak Hour (18¢/kWh)"
                            "MID-PEAK" -> "Evening Rate (16¢/kWh)"
                            else -> "Cheap Off-Peak Hour (5¢/kWh)"
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "At ${formatHourFriendlyLong(selectedSlot.hour)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Indoor Temp: ${selectedSlot.indoorTemp}°C · Outside: ${selectedSlot.outdoorTemp.roundToInt()}°C",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when (selectedSlot.tariffTier) {
                                    "ON-PEAK" -> Color(0xFFF43F5E).copy(alpha = 0.18f)
                                    "MID-PEAK" -> Color(0xFFF59E0B).copy(alpha = 0.18f)
                                    else -> Color(0xFF10B981).copy(alpha = 0.18f)
                                }
                            ) {
                                Text(
                                    text = friendlyPriceLabel,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (selectedSlot.tariffTier) {
                                        "ON-PEAK" -> Color(0xFFF43F5E)
                                        "MID-PEAK" -> Color(0xFFF59E0B)
                                        else -> Color(0xFF10B981)
                                    }
                                )
                            }
                        }

                        val slotRelayLoadW = selectedSlot.lightingConsumption +
                            selectedSlot.acConsumption +
                            selectedSlot.waterHeaterConsumption +
                            selectedSlot.wmConsumption
                        val maxCapW = maxCapKw * 1000.0
                        val loadRatio = (slotRelayLoadW / maxCapW).toFloat().coerceIn(0f, 1f)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Power Scheduled: ${slotRelayLoadW.toInt()}W (Safety Limit: ${maxCapW.toInt()}W)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (selectedSlot.pvGeneration > 0) {
                                    Text(
                                        text = "+${selectedSlot.pvGeneration.toInt()}W Free Solar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { loadRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (loadRatio > 0.85f) Color(0xFFF43F5E) else MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = "Tap any appliance below to schedule it ON or OFF at ${formatHourFriendlyLong(selectedSlot.hour)}:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HourlyChannelToggleCard(
                                    modifier = Modifier.weight(1f),
                                    channelName = "Room Lights",
                                    sub = "120W · Low Power",
                                    isOn = selectedSlot.ch1On,
                                    accentColor = Color(0xFFF59E0B),
                                    onClick = { viewModel.toggleScheduledChannelAtHour(selectedIdx, 1) }
                                )
                                HourlyChannelToggleCard(
                                    modifier = Modifier.weight(1f),
                                    channelName = "Air Conditioner",
                                    sub = "1150W · Cooling",
                                    isOn = selectedSlot.ch2On,
                                    accentColor = Color(0xFF06B6D4),
                                    onClick = { viewModel.toggleScheduledChannelAtHour(selectedIdx, 2) }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HourlyChannelToggleCard(
                                    modifier = Modifier.weight(1f),
                                    channelName = "Water Heater",
                                    sub = "1500W · Heavy Load",
                                    isOn = selectedSlot.ch3On,
                                    accentColor = Color(0xFFF43F5E),
                                    onClick = { viewModel.toggleScheduledChannelAtHour(selectedIdx, 3) }
                                )
                                HourlyChannelToggleCard(
                                    modifier = Modifier.weight(1f),
                                    channelName = "Washing Machine",
                                    sub = "550W · Laundry",
                                    isOn = selectedSlot.ch4On,
                                    accentColor = Color(0xFF8B5CF6),
                                    onClick = { viewModel.toggleScheduledChannelAtHour(selectedIdx, 4) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Plain-English Daily Routine Breakdown
        item {
            Text(
                text = "How Today's Plan Saves You Money",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            val offPeakSlots = schedules.filter { it.tariffTier == "OFF-PEAK" }
            val midPeakSlots = schedules.filter { it.tariffTier == "MID-PEAK" }
            val onPeakSlots = schedules.filter { it.tariffTier == "ON-PEAK" }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TouWindowSummaryCard(
                    tierTitle = "Night & Early Morning (10 PM – 9 AM · Cheap 5¢ Rate)",
                    description = "Best time for heavy chores! Your Water Heater runs at 5–6 AM so hot water is ready when you wake up at a fraction of the cost.",
                    slots = offPeakSlots,
                    accentColor = Color(0xFF10B981)
                )
                TouWindowSummaryCard(
                    tierTitle = "Daytime Peak (10 AM – 4 PM · Expensive 18¢ Rate)",
                    description = "Heavy appliances stay off during expensive afternoon hours. Free solar power helps run the Air Conditioner.",
                    slots = onPeakSlots,
                    accentColor = Color(0xFFF43F5E)
                )
                TouWindowSummaryCard(
                    tierTitle = "Evening Family Time (6 PM – 9 PM · 16¢ Rate)",
                    description = "Lights and Air Conditioning keep your living room comfortable while your Home Battery helps reduce grid draw.",
                    slots = midPeakSlots,
                    accentColor = Color(0xFFF59E0B)
                )
            }
        }
    }
}

private fun formatHourFriendlyShort(hour: Int): String {
    return when (hour) {
        0 -> "12A"
        in 1..11 -> "${hour}A"
        12 -> "12P"
        else -> "${hour - 12}P"
    }
}

private fun formatHourFriendlyLong(hour: Int): String {
    return when (hour) {
        0 -> "12:00 AM (Midnight)"
        in 1..11 -> "$hour:00 AM"
        12 -> "12:00 PM (Noon)"
        else -> "${hour - 12}:00 PM"
    }
}

@Composable
private fun ScheduleRowLabel(text: String, dotColor: Color) {
    Row(
        modifier = Modifier.height(24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun GanttCellBlock(active: Boolean, color: Color, label: String) {
    Box(
        modifier = Modifier
            .size(width = 32.dp, height = 24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) color.copy(alpha = 0.85f) else Color.Gray.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HourlyChannelToggleCard(
    modifier: Modifier = Modifier,
    channelName: String,
    sub: String,
    isOn: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (isOn) accentColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.background
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = channelName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isOn) accentColor else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = sub,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isOn) accentColor else Color.Gray.copy(alpha = 0.25f)
            ) {
                Text(
                    text = if (isOn) "ON" else "OFF",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isOn) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun TouWindowSummaryCard(
    tierTitle: String,
    description: String,
    slots: List<HourlySchedule>,
    accentColor: Color
) {
    val totalKwh = slots.sumOf {
        (it.lightingConsumption + it.acConsumption + it.waterHeaterConsumption + it.wmConsumption) / 1000.0
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tierTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", totalKwh)} kWh",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun TariffLegendPill(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}
