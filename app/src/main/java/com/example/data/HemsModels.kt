package com.example.data

data class SimulationCase(
    val id: Int,
    val title: String,
    val description: String,
    val weather: String, // "Sunny" or "Rainy"
    val dayType: String, // "Weekday" or "Weekend"
    val initialEvSoe: Float,
    val totalBill: Double,
    val savingsVsMilp: Double
)

data class HourlySchedule(
    val hour: Int, // 0 to 23 or 18 to 17 sequence
    val touPrice: Double, // $/kWh
    val tariffTier: String, // "OFF-PEAK", "MID-PEAK", "ON-PEAK"
    val outdoorTemp: Double, // °C
    val pvGeneration: Double, // W
    val wmConsumption: Double, // W (Ch 4)
    val acConsumption: Double, // W (Ch 2)
    val lightingConsumption: Double, // W (Ch 1)
    val waterHeaterConsumption: Double, // W (Ch 3)
    val indoorTemp: Double, // °C
    val essSoe: Double, // Wh
    val essAction: Double, // W (+charge, -discharge)
    val evSoe: Double, // Wh
    val evAction: Double, // W
    val netEnergy: Double, // W
    val ch1On: Boolean,
    val ch2On: Boolean,
    val ch3On: Boolean,
    val ch4On: Boolean,
    val activeController: String // "RULE", "PPO", "MANUAL"
)

data class ApplianceStatus(
    val id: String,
    val channelNumber: Int, // 1..4 for 4-ch optocoupled relay, 0 for DER/Fixed
    val gpioPin: String,
    val name: String,
    val type: String, // "Relay Channel", "DER", "Sensor-Driven"
    val ratedPowerW: Double,
    val maxCurrentA: Double,
    val currentPowerWh: Double,
    val statusText: String,
    val isEnabled: Boolean,
    val manualLock: Boolean = false,
    val lastTriggeredBy: String = "Rule Engine"
)

/**
 * Hardware telemetry matching the VIT SENSE MDP Review-II architecture:
 * - ESP32-WROOM-32 Controller (Wi-Fi / MQTT, GPIO, I2C, UART)
 * - BME280 (I2C): Temperature (°C), Humidity (%), Pressure (hPa)
 * - PIR Sensor (Digital Input): Motion detected + Vacancy timer countdown
 * - MC-38 Contact Sensor (Digital Input): Door / Window open state
 * - PZEM-004T v3.0 (UART): AC Voltage (V), Current (A), Active Power (W), Cumulative Energy (kWh)
 */
data class Esp32Telemetry(
    val deviceId: String = "ESP32-WROOM-32-HUB01",
    val firmwareVersion: String = "v2.4.1-MQTT-TLS",
    val transportProtocol: String = "MQTT (Home Assistant Middleware)",
    val wifiRssiDbm: Int = -54,
    val isLiveStreamActive: Boolean = true,
    val manualOverrideMode: Boolean = false,
    // BME280 (I2C 0x76)
    val bmeTempC: Float = 24.6f,
    val bmeHumidityPct: Float = 56.0f,
    val bmePressureHpa: Float = 1012.4f,
    // PIR Motion Sensor + Vacancy Timer
    val pirMotionDetected: Boolean = true,
    val vacancyTimerSecRemaining: Int = 120,
    val vacancyTimerDurationSec: Int = 120,
    // MC-38 Magnetic Contact Sensor
    val mc38DoorWindowOpen: Boolean = false,
    // PZEM-004T v3.0 UART AC Meter
    val pzemVoltageV: Float = 230.4f,
    val pzemCurrentA: Float = 5.42f,
    val pzemActivePowerW: Float = 1248.8f,
    val pzemEnergyKwh: Float = 8.64f,
    val pzemPowerFactor: Float = 0.96f,
    // Timestamp
    val lastUpdated: String = "Just now"
)

data class MqttPacketLog(
    val id: Long,
    val timestamp: String,
    val direction: String, // "PUB (Sensor)" or "SUB (Command)"
    val topic: String,
    val payload: String,
    val qos: Int = 1,
    val sourceMode: String // "LIVE-SIM" or "USER-INJECTED"
)

data class SafetyGateLog(
    val id: Long,
    val timestamp: String,
    val sourceLayer: String, // "Layer 1: Rule Engine", "Layer 2: PPO Agent", "Layer 3: LLM Interface", "User Manual"
    val proposedAction: String,
    val targetChannel: String,
    val approved: Boolean,
    val reason: String
)

data class EnergyChannelSlice(
    val label: String,
    val channelTag: String,
    val powerWatts: Float,
    val percentage: Float,
    val colorHex: Long
)

data class AiMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: String,
    val structuredActionProposal: String? = null,
    val safetyValidationStatus: String? = null
)
