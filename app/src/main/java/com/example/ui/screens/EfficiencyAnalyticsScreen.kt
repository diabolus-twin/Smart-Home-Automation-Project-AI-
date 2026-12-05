package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HourlySchedule
import com.example.viewmodel.HemsViewModel

@Composable
fun EfficiencyAnalyticsScreen(viewModel: HemsViewModel) {
    val selectedCase by viewModel.selectedCase.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    val schedulesMap by viewModel.hourlySchedules.collectAsState()
    val schedules = schedulesMap[selectedCase.id] ?: emptyList()
    val isAdvanced by viewModel.isAdvancedViewEnabled.collectAsState()
    val slices = viewModel.getEnergyDistributionSlices()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Energy & Bill Savings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "See how power flows through your home and how much you save by running appliances during cheap & sunny hours.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }

        // 1. Live Power Flow Topology Canvas Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Live Home Power Flow",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Power Meter → Safety Guard → Your 4 Home Appliances",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${telemetry.pzemActivePowerW.toInt()} W Active",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                        }
                    }

                    PowerFlowTopologyCanvas(
                        slices = slices,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TopologyLabel("Home Meter", "${telemetry.pzemVoltageV.toInt()}V Supply", Color(0xFF3B82F6))
                        TopologyLabel("Safety Hub", "Overload Guard", Color(0xFF10B981))
                        TopologyLabel("Appliances", "${telemetry.pzemActivePowerW.toInt()} W Total", Color(0xFFF59E0B))
                    }
                }
            }
        }

        // 2. 24-Hour Stacked Energy Distribution Bar & Solar Curve Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "24-Hour Appliance Usage vs Free Solar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Colored bars show each appliance's hourly use; the green line shows free solar energy (${selectedCase.title}).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )

                    HourlyStackedDistributionChart(
                        schedules = schedules,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ChartLegendDot("Lights", Color(0xFFF59E0B))
                        ChartLegendDot("AC", Color(0xFF06B6D4))
                        ChartLegendDot("Heater", Color(0xFFF43F5E))
                        ChartLegendDot("Washer", Color(0xFF8B5CF6))
                        ChartLegendDot("Free Solar", Color(0xFF10B981))
                    }
                }
            }
        }

        // 3. Simple Bill & Savings Summary Card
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Savings, contentDescription = "Savings", tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Your Estimated Daily Savings (${selectedCase.title})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    HorizontalDivider()
                    MetricRow("Estimated Daily Electricity Bill", "$${selectedCase.totalBill}")
                    MetricRow("Money Saved by Smart Scheduling", "~${selectedCase.savingsVsMilp}% Lower Bill")
                    MetricRow("Energy Used So Far Today", "${telemetry.pzemEnergyKwh} kWh")
                    MetricRow("Preferred Comfort Range", "${viewModel.targetTempMin.collectAsState().value}°C – ${viewModel.targetTempMax.collectAsState().value}°C")
                }
            }
        }

        // 4. Optional Hardware Diagnostic Benchmarks (Shown when Tech Details is ON)
        item {
            AnimatedVisibility(visible = isAdvanced) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.FactCheck, contentDescription = "Verification", tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Hardware Verification Suite (Review-II Slide 21)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider()
                        MetricRow("Sensor Accuracy (BME280 Error)", "±0.25°C / ±1.8% RH")
                        MetricRow("Energy Metering (PZEM-004T v3.0)", "±0.8% Active Power Error")
                        MetricRow("Command-to-Relay Latency", "42 ms avg")
                        MetricRow("Rule & Safety Gate Logic", "100% Pass on Motion/MC-38 Tests")
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerFlowTopologyCanvas(
    slices: List<com.example.data.EnergyChannelSlice>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val leftX = size.width * 0.14f
        val centerX = size.width * 0.50f
        val rightX = size.width * 0.86f
        val centerY = size.height * 0.50f

        drawLine(
            color = Color(0xFF3B82F6),
            start = Offset(leftX, centerY),
            end = Offset(centerX, centerY),
            strokeWidth = 10.dp.toPx(),
            cap = StrokeCap.Round
        )

        val channelCount = 4
        for (i in 0 until channelCount) {
            val slice = slices.getOrNull(i)
            val targetY = size.height * (0.16f + i * 0.225f)
            val isChannelActive = (slice?.powerWatts ?: 0f) > 0f
            val lineColor = if (isChannelActive) Color(slice?.colorHex ?: 0xFF10B981) else Color.Gray.copy(alpha = 0.25f)
            val strokeW = if (isChannelActive) 6.dp.toPx() else 2.5.dp.toPx()

            val path = Path().apply {
                moveTo(centerX, centerY)
                cubicTo(
                    centerX + (rightX - centerX) * 0.45f, centerY,
                    centerX + (rightX - centerX) * 0.55f, targetY,
                    rightX, targetY
                )
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            drawCircle(
                color = lineColor,
                radius = 12.dp.toPx(),
                center = Offset(rightX, targetY)
            )
        }

        drawCircle(
            color = Color(0xFF3B82F6),
            radius = 24.dp.toPx(),
            center = Offset(leftX, centerY)
        )
        drawCircle(
            color = Color.White,
            radius = 10.dp.toPx(),
            center = Offset(leftX, centerY)
        )

        drawRoundRect(
            color = Color(0xFF0D9488),
            topLeft = Offset(centerX - 28.dp.toPx(), centerY - 28.dp.toPx()),
            size = Size(56.dp.toPx(), 56.dp.toPx()),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = 9.dp.toPx(),
            center = Offset(centerX, centerY)
        )
    }
}

@Composable
private fun HourlyStackedDistributionChart(
    schedules: List<HourlySchedule>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(vertical = 8.dp)) {
        if (schedules.isEmpty()) return@Canvas
        val barCount = schedules.size
        val slotWidth = size.width / barCount
        val barWidth = slotWidth * 0.68f
        val maxScaleW = 3500f

        for (g in 1..3) {
            val y = size.height * (1f - g * 0.25f)
            drawLine(
                color = Color.Gray.copy(alpha = 0.15f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val pvPath = Path()

        schedules.forEachIndexed { idx, slot ->
            val x = idx * slotWidth + (slotWidth - barWidth) / 2f
            var currentBottomY = size.height

            val segments = listOf(
                Pair(slot.lightingConsumption.toFloat(), Color(0xFFF59E0B)),
                Pair(slot.acConsumption.toFloat(), Color(0xFF06B6D4)),
                Pair(slot.waterHeaterConsumption.toFloat(), Color(0xFFF43F5E)),
                Pair(slot.wmConsumption.toFloat(), Color(0xFF8B5CF6))
            )

            segments.forEach { (watts, color) ->
                if (watts > 0f) {
                    val segH = ((watts / maxScaleW) * size.height).coerceAtMost(currentBottomY)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, currentBottomY - segH),
                        size = Size(barWidth, segH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    currentBottomY -= segH
                }
            }

            val pvY = size.height - ((slot.pvGeneration.toFloat() / maxScaleW) * size.height * 2.2f).coerceIn(0f, size.height)
            val centerX = idx * slotWidth + slotWidth / 2f
            if (idx == 0) {
                pvPath.moveTo(centerX, pvY)
            } else {
                pvPath.lineTo(centerX, pvY)
            }
        }

        drawPath(
            path = pvPath,
            color = Color(0xFF10B981),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun TopologyLabel(title: String, sub: String, color: Color) {
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(text = title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            text = sub,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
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

@Composable
fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
