package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.SmartHomeHEMSTheme
import com.example.viewmodel.HemsViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Home", Icons.Default.Home)
    object IotHub : Screen("iot_hub", "Room Setup", Icons.Default.Tune)
    object Schedule : Screen("schedule", "Schedule", Icons.Default.Schedule)
    object Analytics : Screen("analytics", "Energy", Icons.Default.PieChart)
    object AiAndRules : Screen("ai_rules", "Assistant", Icons.Default.SmartToy)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartHomeHEMSTheme {
                val viewModel: HemsViewModel = viewModel()
                var currentScreen by remember { mutableStateOf<Screen>(Screen.Dashboard) }
                var analyticsSubTab by remember { mutableStateOf(0) }
                var aiSubTab by remember { mutableStateOf(0) }

                BackHandler(enabled = currentScreen != Screen.Dashboard) {
                    currentScreen = Screen.Dashboard
                }

                val items = listOf(
                    Screen.Dashboard,
                    Screen.IotHub,
                    Screen.Schedule,
                    Screen.Analytics,
                    Screen.AiAndRules
                )

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            items.forEach { screen ->
                                NavigationBarItem(
                                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                                    label = { Text(screen.title, maxLines = 1) },
                                    selected = currentScreen == screen,
                                    onClick = { currentScreen = screen }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (currentScreen) {
                            Screen.Dashboard -> DashboardScreen(
                                viewModel = viewModel,
                                onNavigateToIot = { currentScreen = Screen.IotHub }
                            )
                            Screen.IotHub -> IotTelemetryScreen(viewModel)
                            Screen.Schedule -> ApplianceControlScreen(viewModel)
                            Screen.Analytics -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    TabRow(selectedTabIndex = analyticsSubTab) {
                                        Tab(
                                            selected = analyticsSubTab == 0,
                                            onClick = { analyticsSubTab = 0 },
                                            text = { Text("Energy & Savings") }
                                        )
                                        Tab(
                                            selected = analyticsSubTab == 1,
                                            onClick = { analyticsSubTab = 1 },
                                            text = { Text("Weather Scenarios") }
                                        )
                                    }
                                    if (analyticsSubTab == 0) {
                                        EfficiencyAnalyticsScreen(viewModel)
                                    } else {
                                        SimulationScreen(viewModel)
                                    }
                                }
                            }
                            Screen.AiAndRules -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    TabRow(selectedTabIndex = aiSubTab) {
                                        Tab(
                                            selected = aiSubTab == 0,
                                            onClick = { aiSubTab = 0 },
                                            text = { Text("Smart Assistant") }
                                        )
                                        Tab(
                                            selected = aiSubTab == 1,
                                            onClick = { aiSubTab = 1 },
                                            text = { Text("Preferences & Safety") }
                                        )
                                    }
                                    if (aiSubTab == 0) {
                                        AiAssistantScreen(viewModel)
                                    } else {
                                        SettingsScreen(viewModel)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
