package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

class HemsViewModel(application: Application) : AndroidViewModel(application) {

    // Abstraction toggle: False = Simple Everyday User View, True = Under-the-Hood Hardware/Engineering View
    private val _isAdvancedViewEnabled = MutableStateFlow(false)
    val isAdvancedViewEnabled: StateFlow<Boolean> = _isAdvancedViewEnabled.asStateFlow()

    // High-level 1-tap Smart Home Mode for average users ("Smart Auto", "Eco Saver", "Comfort", "Away")
    private val _activeHomeMode = MutableStateFlow("Smart Auto")
    val activeHomeMode: StateFlow<String> = _activeHomeMode.asStateFlow()

    // Friendly human-readable notice when safety protection or smart automation acts
    private val _friendlyStatusBanner = MutableStateFlow(
        "Everything is running smoothly. Smart Auto is balancing your comfort and electricity bill."
    )
    val friendlyStatusBanner: StateFlow<String> = _friendlyStatusBanner.asStateFlow()

    private val _cases = listOf(
        SimulationCase(
            1,
            "Sunny Workday",
            "Solar panels help power your home during the day; heavy chores run at cheap hours.",
            "Sunny",
            "Weekday",
            0.55f,
            2.45,
            14.2
        ),
        SimulationCase(
            2,
            "Rainy & Cloudy Day",
            "No solar power available; the system automatically avoids expensive peak hours.",
            "Rainy",
            "Weekday",
            0.55f,
            2.72,
            15.6
        ),
        SimulationCase(
            3,
            "Sunny Weekend at Home",
            "Family is home all day; uses free mid-day solar energy for laundry and cooling.",
            "Sunny",
            "Weekend",
            0.55f,
            2.10,
            18.4
        ),
        SimulationCase(
            4,
            "High Demand Day",
            "Multiple heavy appliances needed; safety protection prevents circuit overload.",
            "Sunny",
            "Weekday",
            0.15f,
            2.62,
            13.9
        )
    )
    val cases: List<SimulationCase> get() = _cases

    private val _selectedCase = MutableStateFlow(_cases[0])
    val selectedCase: StateFlow<SimulationCase> = _selectedCase.asStateFlow()

    private val _hourlySchedules = MutableStateFlow<Map<Int, List<HourlySchedule>>>(emptyMap())
    val hourlySchedules: StateFlow<Map<Int, List<HourlySchedule>>> = _hourlySchedules.asStateFlow()

    private val _appliances = MutableStateFlow(
        listOf(
            ApplianceStatus(
                id = "ch1_light",
                channelNumber = 1,
                gpioPin = "GPIO 16 · Relay Ch1",
                name = "Living Room Lights",
                type = "Smart Lighting",
                ratedPowerW = 120.0,
                maxCurrentA = 1.5,
                currentPowerWh = 120.0,
                statusText = "On · Room is occupied",
                isEnabled = true,
                manualLock = false,
                lastTriggeredBy = "Motion Sensor"
            ),
            ApplianceStatus(
                id = "ch2_ac",
                channelNumber = 2,
                gpioPin = "GPIO 17 · Relay Ch2",
                name = "Air Conditioner",
                type = "Climate Control",
                ratedPowerW = 1150.0,
                maxCurrentA = 6.5,
                currentPowerWh = 1150.0,
                statusText = "Cooling room to 24°C",
                isEnabled = true,
                manualLock = false,
                lastTriggeredBy = "Smart Climate"
            ),
            ApplianceStatus(
                id = "ch3_heater",
                channelNumber = 3,
                gpioPin = "GPIO 18 · Relay Ch3",
                name = "Water Heater",
                type = "Heavy Appliance",
                ratedPowerW = 1500.0,
                maxCurrentA = 8.0,
                currentPowerWh = 0.0,
                statusText = "Scheduled for 5:00 AM (Cheap Rate)",
                isEnabled = false,
                manualLock = false,
                lastTriggeredBy = "Eco Schedule"
            ),
            ApplianceStatus(
                id = "ch4_wm",
                channelNumber = 4,
                gpioPin = "GPIO 19 · Relay Ch4",
                name = "Washing Machine",
                type = "Laundry",
                ratedPowerW = 550.0,
                maxCurrentA = 3.5,
                currentPowerWh = 0.0,
                statusText = "Scheduled for 10:00 PM (Cheap Rate)",
                isEnabled = false,
                manualLock = false,
                lastTriggeredBy = "Eco Schedule"
            ),
            ApplianceStatus(
                id = "ess",
                channelNumber = 0,
                gpioPin = "Battery Hub",
                name = "Home Battery",
                type = "Backup & Savings",
                ratedPowerW = 600.0,
                maxCurrentA = 4.0,
                currentPowerWh = -350.0,
                statusText = "Powering home (68% charged)",
                isEnabled = true,
                manualLock = false,
                lastTriggeredBy = "Smart Auto"
            ),
            ApplianceStatus(
                id = "pv",
                channelNumber = 0,
                gpioPin = "Solar Inverter",
                name = "Solar Panels",
                type = "Clean Energy",
                ratedPowerW = 1000.0,
                maxCurrentA = 5.0,
                currentPowerWh = 480.0,
                statusText = "Generating 480W free energy",
                isEnabled = true,
                manualLock = false,
                lastTriggeredBy = "Sunlight"
            )
        )
    )
    val appliances: StateFlow<List<ApplianceStatus>> = _appliances.asStateFlow()

    private val _telemetry = MutableStateFlow(Esp32Telemetry())
    val telemetry: StateFlow<Esp32Telemetry> = _telemetry.asStateFlow()

    private val _mqttLogs = MutableStateFlow<List<MqttPacketLog>>(
        listOf(
            MqttPacketLog(
                101L,
                getCurrentTimeSec(),
                "PUB (Sensor)",
                "home/living_room/sensor/bme280",
                """{"temp_c":24.6,"humidity_pct":56.0,"pressure_hpa":1012.4}""",
                1,
                "LIVE-SIM"
            ),
            MqttPacketLog(
                102L,
                getCurrentTimeSec(),
                "PUB (Sensor)",
                "home/living_room/sensor/pzem004t",
                """{"voltage_v":230.4,"current_a":5.42,"power_w":1248.8,"energy_kwh":8.64}""",
                1,
                "LIVE-SIM"
            )
        )
    )
    val mqttLogs: StateFlow<List<MqttPacketLog>> = _mqttLogs.asStateFlow()

    private val _safetyLogs = MutableStateFlow<List<SafetyGateLog>>(
        listOf(
            SafetyGateLog(
                201L,
                getCurrentTimeSec(),
                "Smart Motion Rule",
                "Someone entered the room -> Turn ON Living Room Lights",
                "Ch 1 (Lights)",
                true,
                "Safe: Power usage is well within normal limits."
            ),
            SafetyGateLog(
                202L,
                getCurrentTimeSec(),
                "Eco Optimizer",
                "Wait until off-peak hours to heat water",
                "Ch 3 (Water Heater)",
                true,
                "Saves money by avoiding peak electricity pricing."
            )
        )
    )
    val safetyLogs: StateFlow<List<SafetyGateLog>> = _safetyLogs.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiMessage>>(
        listOf(
            AiMessage(
                text = "Hi! I'm your Smart Home Assistant. You can ask me things in plain English like \"Make the room cooler\", \"Turn on the water heater\", or \"How can I lower my bill today?\". I automatically check safety limits before switching any appliance.",
                isUser = false,
                timestamp = getCurrentTime(),
                structuredActionProposal = null,
                safetyValidationStatus = "Safety Protection Active"
            )
        )
    )
    val aiMessages: StateFlow<List<AiMessage>> = _aiMessages.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private val _selectedScheduleIndex = MutableStateFlow(1)
    val selectedScheduleIndex: StateFlow<Int> = _selectedScheduleIndex.asStateFlow()

    private val _activeControlArchitecture = MutableStateFlow("HYBRID_3_LAYER")
    val activeControlArchitecture: StateFlow<String> = _activeControlArchitecture.asStateFlow()

    // Comfort & Safety Threshold Settings
    var targetTempMin = MutableStateFlow(22.5f)
    var targetTempMax = MutableStateFlow(25.5f)
    var comfortPenaltyEps = MutableStateFlow(10.0f)
    var maxPowerCapKw = MutableStateFlow(3.0f)
    var doorOpenAcInterlock = MutableStateFlow(true)
    var autoVacancyLightingRule = MutableStateFlow(true)

    private var packetCounter = 104L
    private var safetyCounter = 204L

    init {
        generateSimulationData()
        recalculatePzemAndDistribution()
        startLiveIotTicker()
    }

    fun toggleAdvancedView() {
        _isAdvancedViewEnabled.value = !_isAdvancedViewEnabled.value
    }

    /**
     * One-tap everyday consumer modes that abstract the underlying rules + PPO optimization.
     */
    fun applySmartHomeMode(modeName: String) {
        _activeHomeMode.value = modeName
        when (modeName) {
            "Smart Auto" -> {
                targetTempMin.value = 22.5f
                targetTempMax.value = 25.5f
                _activeControlArchitecture.value = "HYBRID_3_LAYER"
                applyScheduleOptimizationPolicy("PPO")
                _friendlyStatusBanner.value =
                    "Smart Auto is active: Keeping your room around 24°C and shifting heavy chores to cheap hours."
            }
            "Eco Saver" -> {
                targetTempMin.value = 24.0f
                targetTempMax.value = 27.0f
                _activeControlArchitecture.value = "PPO_SIM"
                // Turn off non-essential heavy loads right now
                _appliances.value = _appliances.value.map { app ->
                    when (app.id) {
                        "ch3_heater", "ch4_wm" -> app.copy(
                            isEnabled = false,
                            currentPowerWh = 0.0,
                            statusText = "Deferred to cheapest night hours",
                            lastTriggeredBy = "Eco Saver Mode"
                        )
                        else -> app
                    }
                }
                applyScheduleOptimizationPolicy("PPO")
                _friendlyStatusBanner.value =
                    "Eco Saver Mode active: Heavy appliances paused until off-peak rates ($0.05/kWh)."
            }
            "Comfort" -> {
                targetTempMin.value = 21.0f
                targetTempMax.value = 23.5f
                _activeControlArchitecture.value = "RULE_BASELINE"
                if (!_telemetry.value.mc38DoorWindowOpen) {
                    _appliances.value = _appliances.value.map { app ->
                        if (app.id == "ch2_ac" || app.id == "ch1_light") {
                            app.copy(
                                isEnabled = true,
                                currentPowerWh = app.ratedPowerW,
                                statusText = "On · Comfort Mode active",
                                lastTriggeredBy = "Comfort Mode"
                            )
                        } else app
                    }
                }
                _friendlyStatusBanner.value =
                    "Comfort First active: Prioritizing cozy 22–23°C indoor temperature."
            }
            "Away" -> {
                _appliances.value = _appliances.value.map { app ->
                    if (app.channelNumber in 1..4) {
                        app.copy(
                            isEnabled = false,
                            currentPowerWh = 0.0,
                            statusText = "Off · Away Mode",
                            lastTriggeredBy = "Away Mode"
                        )
                    } else app
                }
                _telemetry.value = _telemetry.value.copy(
                    pirMotionDetected = false,
                    vacancyTimerSecRemaining = 0
                )
                _friendlyStatusBanner.value =
                    "Away Mode active: All room appliances turned off to save energy."
            }
        }
        recalculatePzemAndDistribution()
    }

    private fun startLiveIotTicker() {
        viewModelScope.launch {
            while (true) {
                delay(3000L)
                val current = _telemetry.value
                if (!current.isLiveStreamActive) continue

                var newVacancy = current.vacancyTimerSecRemaining
                var newMotion = current.pirMotionDetected

                if (current.vacancyTimerSecRemaining > 0) {
                    newVacancy = max(0, current.vacancyTimerSecRemaining - 3)
                    if (newVacancy == 0) {
                        newMotion = false
                    }
                }

                val tempJitter = if (current.manualOverrideMode) 0f else (Random.nextFloat() - 0.5f) * 0.14f
                val humJitter = if (current.manualOverrideMode) 0f else (Random.nextFloat() - 0.5f) * 0.3f
                val pressJitter = if (current.manualOverrideMode) 0f else (Random.nextFloat() - 0.5f) * 0.2f
                val voltJitter = if (current.manualOverrideMode) 0f else (Random.nextFloat() - 0.5f) * 0.6f

                val updatedTemp = ((current.bmeTempC + tempJitter) * 10f).roundToInt() / 10f
                val updatedHum = ((current.bmeHumidityPct + humJitter).coerceIn(20f, 95f) * 10f).roundToInt() / 10f
                val updatedPress = ((current.bmePressureHpa + pressJitter) * 10f).roundToInt() / 10f
                val updatedVolt = ((current.pzemVoltageV + voltJitter).coerceIn(215f, 242f) * 10f).roundToInt() / 10f
                val cumulativeKwh = ((current.pzemEnergyKwh + (current.pzemActivePowerW / 1000f) * (3f / 3600f)) * 1000f).roundToInt() / 1000f

                _telemetry.value = current.copy(
                    bmeTempC = updatedTemp,
                    bmeHumidityPct = updatedHum,
                    bmePressureHpa = updatedPress,
                    pirMotionDetected = newMotion,
                    vacancyTimerSecRemaining = newVacancy,
                    pzemVoltageV = updatedVolt,
                    pzemEnergyKwh = cumulativeKwh,
                    lastUpdated = getCurrentTimeSec()
                )

                evaluateDeterministicRules(sourceTag = "LIVE-TICK")
                recalculatePzemAndDistribution()

                appendMqttLog(
                    direction = "PUB (Sensor)",
                    topic = "home/living_room/sensor/telemetry",
                    payload = """{"T":$updatedTemp,"H":$updatedHum,"PIR":$newMotion,"timer_s":$newVacancy,"door":${_telemetry.value.mc38DoorWindowOpen},"W":${_telemetry.value.pzemActivePowerW}}""",
                    sourceMode = if (current.manualOverrideMode) "USER-SET" else "LIVE-SIM"
                )
            }
        }
    }

    fun injectManualSensorData(
        tempC: Float,
        humidityPct: Float,
        pressureHpa: Float,
        pirMotion: Boolean,
        vacancyDurationSec: Int,
        doorWindowOpen: Boolean,
        voltageV: Float,
        freezeAutoJitter: Boolean
    ) {
        val current = _telemetry.value
        val newTimer = if (pirMotion) vacancyDurationSec else 0

        _telemetry.value = current.copy(
            manualOverrideMode = freezeAutoJitter,
            bmeTempC = tempC,
            bmeHumidityPct = humidityPct,
            bmePressureHpa = pressureHpa,
            pirMotionDetected = pirMotion,
            vacancyTimerSecRemaining = newTimer,
            vacancyTimerDurationSec = vacancyDurationSec,
            mc38DoorWindowOpen = doorWindowOpen,
            pzemVoltageV = voltageV,
            lastUpdated = "${getCurrentTimeSec()} (Custom)"
        )

        appendMqttLog(
            direction = "PUB (Sensor)",
            topic = "home/living_room/sensor/user_update",
            payload = """{"temp":$tempC,"humidity":$humidityPct,"motion":$pirMotion,"window_open":$doorWindowOpen}""",
            sourceMode = "USER-SET"
        )

        evaluateDeterministicRules(sourceTag = "USER-SENSOR-INJECT")
        recalculatePzemAndDistribution()
    }

    fun triggerPirMotionEvent(motionDetected: Boolean) {
        val current = _telemetry.value
        val resetTimer = if (motionDetected) current.vacancyTimerDurationSec else 0
        _telemetry.value = current.copy(
            pirMotionDetected = motionDetected,
            vacancyTimerSecRemaining = resetTimer,
            lastUpdated = getCurrentTimeSec()
        )
        evaluateDeterministicRules(sourceTag = "PIR-EVENT")
        recalculatePzemAndDistribution()
    }

    fun toggleMc38DoorState() {
        val current = _telemetry.value
        val newDoor = !current.mc38DoorWindowOpen
        _telemetry.value = current.copy(
            mc38DoorWindowOpen = newDoor,
            lastUpdated = getCurrentTimeSec()
        )
        evaluateDeterministicRules(sourceTag = "MC38-EVENT")
        recalculatePzemAndDistribution()
    }

    fun publishCustomMqttPayload(topic: String, payload: String) {
        if (topic.isBlank() || payload.isBlank()) return
        appendMqttLog(
            direction = "PUB (Custom)",
            topic = topic.trim(),
            payload = payload.trim(),
            sourceMode = "USER-SET"
        )
    }

    fun toggleLiveStream() {
        _telemetry.value = _telemetry.value.copy(
            isLiveStreamActive = !_telemetry.value.isLiveStreamActive
        )
    }

    fun setTransportProtocol(protocol: String) {
        _telemetry.value = _telemetry.value.copy(transportProtocol = protocol)
    }

    fun setControlArchitecture(arch: String) {
        _activeControlArchitecture.value = arch
    }

    private fun evaluateDeterministicRules(sourceTag: String) {
        val t = _telemetry.value
        val currentApps = _appliances.value.toMutableList()
        var changed = false

        // 1. Motion-triggered lighting rule
        if (autoVacancyLightingRule.value) {
            val ch1Index = currentApps.indexOfFirst { it.id == "ch1_light" }
            if (ch1Index != -1) {
                val ch1 = currentApps[ch1Index]
                if (!ch1.manualLock) {
                    if (t.pirMotionDetected && !ch1.isEnabled) {
                        currentApps[ch1Index] = ch1.copy(
                            isEnabled = true,
                            currentPowerWh = ch1.ratedPowerW,
                            statusText = "On · Motion detected in room",
                            lastTriggeredBy = "Motion Sensor"
                        )
                        changed = true
                        _friendlyStatusBanner.value =
                            "Welcome back! Living Room Lights turned on automatically."
                        if (sourceTag != "LIVE-TICK") {
                            appendSafetyLog(
                                sourceLayer = "Motion Rule",
                                proposedAction = "Turn ON Living Room Lights",
                                targetChannel = "Living Room Lights",
                                approved = true,
                                reason = "Someone entered the room."
                            )
                        }
                    } else if (!t.pirMotionDetected && t.vacancyTimerSecRemaining == 0 && ch1.isEnabled) {
                        currentApps[ch1Index] = ch1.copy(
                            isEnabled = false,
                            currentPowerWh = 0.0,
                            statusText = "Off · Room is empty",
                            lastTriggeredBy = "Auto-Off Timer"
                        )
                        changed = true
                        _friendlyStatusBanner.value =
                            "Room is empty — Living Room Lights turned off automatically to save energy."
                        appendSafetyLog(
                            sourceLayer = "Auto-Off Timer",
                            proposedAction = "Turn OFF Living Room Lights (Room empty)",
                            targetChannel = "Living Room Lights",
                            approved = true,
                            reason = "No movement detected before timer finished."
                        )
                    } else if (ch1.isEnabled && t.pirMotionDetected) {
                        currentApps[ch1Index] = ch1.copy(
                            statusText = "On · Auto-off in ${t.vacancyTimerSecRemaining}s if empty"
                        )
                    }
                }
            }
        }

        // 2. Window/Door Open & Temperature rule for Air Conditioner
        val ch2Index = currentApps.indexOfFirst { it.id == "ch2_ac" }
        if (ch2Index != -1) {
            val ch2 = currentApps[ch2Index]
            if (!ch2.manualLock) {
                if (t.mc38DoorWindowOpen && doorOpenAcInterlock.value && ch2.isEnabled) {
                    currentApps[ch2Index] = ch2.copy(
                        isEnabled = false,
                        currentPowerWh = 0.0,
                        statusText = "Paused · Window or door is open",
                        lastTriggeredBy = "Energy Guard"
                    )
                    changed = true
                    _friendlyStatusBanner.value =
                        "Air Conditioner paused automatically because a door or window is open."
                    appendSafetyLog(
                        sourceLayer = "Energy Guard",
                        proposedAction = "Pause Air Conditioner while window/door is open",
                        targetChannel = "Air Conditioner",
                        approved = true,
                        reason = "Prevents wasting cooling when a door or window is open."
                    )
                } else if (!t.mc38DoorWindowOpen && t.bmeTempC > targetTempMax.value && !ch2.isEnabled) {
                    val otherLoadW = currentApps.filter { it.channelNumber in 1..4 && it.isEnabled }.sumOf { it.currentPowerWh }
                    if ((otherLoadW + ch2.ratedPowerW) <= maxPowerCapKw.value * 1000.0) {
                        currentApps[ch2Index] = ch2.copy(
                            isEnabled = true,
                            currentPowerWh = ch2.ratedPowerW,
                            statusText = "Cooling · Room is warm (${t.bmeTempC}°C)",
                            lastTriggeredBy = "Smart Climate"
                        )
                        changed = true
                        _friendlyStatusBanner.value =
                            "Room reached ${t.bmeTempC}°C — Air Conditioner turned on to cool things down."
                        if (sourceTag != "LIVE-TICK") {
                            appendSafetyLog(
                                sourceLayer = "Smart Climate",
                                proposedAction = "Turn ON Air Conditioner (Room is ${t.bmeTempC}°C)",
                                targetChannel = "Air Conditioner",
                                approved = true,
                                reason = "Safe to run within household power limit."
                            )
                        }
                    } else if (sourceTag != "LIVE-TICK") {
                        _friendlyStatusBanner.value =
                            "Air Conditioner waited to start because other heavy appliances are running."
                        appendSafetyLog(
                            sourceLayer = "Safety Protection",
                            proposedAction = "Prevented AC from overloading circuit",
                            targetChannel = "Air Conditioner",
                            approved = false,
                            reason = "Total power would exceed your ${maxPowerCapKw.value} kW safety limit."
                        )
                    }
                } else if (t.bmeTempC < targetTempMin.value && ch2.isEnabled) {
                    currentApps[ch2Index] = ch2.copy(
                        isEnabled = false,
                        currentPowerWh = 0.0,
                        statusText = "Resting · Room is cool (${t.bmeTempC}°C)",
                        lastTriggeredBy = "Smart Climate"
                    )
                    changed = true
                    _friendlyStatusBanner.value =
                        "Room is now a cool ${t.bmeTempC}°C — Air Conditioner is resting to save energy."
                }
            }
        }

        if (changed) {
            _appliances.value = currentApps
        }
    }

    private fun recalculatePzemAndDistribution() {
        val currentApps = _appliances.value
        val activeRelayWatts = currentApps
            .filter { it.channelNumber in 1..4 && it.isEnabled }
            .sumOf { it.ratedPowerW }
        val esp32BaseW = 18.5
        val totalWatts = (activeRelayWatts + esp32BaseW).toFloat()

        val t = _telemetry.value
        val voltage = if (t.pzemVoltageV > 100f) t.pzemVoltageV else 230.0f
        val pf = t.pzemPowerFactor.coerceIn(0.8f, 1.0f)
        val currentAmps = ((totalWatts / (voltage * pf)) * 100f).roundToInt() / 100f

        _telemetry.value = t.copy(
            pzemActivePowerW = (totalWatts * 10f).roundToInt() / 10f,
            pzemCurrentA = currentAmps
        )
    }

    fun getEnergyDistributionSlices(): List<EnergyChannelSlice> {
        val currentApps = _appliances.value
        val ch1W = currentApps.find { it.id == "ch1_light" }?.let { if (it.isEnabled) it.ratedPowerW.toFloat() else 0f } ?: 0f
        val ch2W = currentApps.find { it.id == "ch2_ac" }?.let { if (it.isEnabled) it.ratedPowerW.toFloat() else 0f } ?: 0f
        val ch3W = currentApps.find { it.id == "ch3_heater" }?.let { if (it.isEnabled) it.ratedPowerW.toFloat() else 0f } ?: 0f
        val ch4W = currentApps.find { it.id == "ch4_wm" }?.let { if (it.isEnabled) it.ratedPowerW.toFloat() else 0f } ?: 0f
        val hubW = 18.5f

        val total = max(1f, ch1W + ch2W + ch3W + ch4W + hubW)

        return listOf(
            EnergyChannelSlice(
                label = "Living Room Lights",
                channelTag = "Channel 1 · 120W",
                powerWatts = ch1W,
                percentage = (ch1W / total) * 100f,
                colorHex = 0xFFF59E0B
            ),
            EnergyChannelSlice(
                label = "Air Conditioner",
                channelTag = "Channel 2 · 1150W",
                powerWatts = ch2W,
                percentage = (ch2W / total) * 100f,
                colorHex = 0xFF06B6D4
            ),
            EnergyChannelSlice(
                label = "Water Heater",
                channelTag = "Channel 3 · 1500W",
                powerWatts = ch3W,
                percentage = (ch3W / total) * 100f,
                colorHex = 0xFFF43F5E
            ),
            EnergyChannelSlice(
                label = "Washing Machine",
                channelTag = "Channel 4 · 550W",
                powerWatts = ch4W,
                percentage = (ch4W / total) * 100f,
                colorHex = 0xFF8B5CF6
            ),
            EnergyChannelSlice(
                label = "Smart Hub & Wi-Fi",
                channelTag = "Always-On Base",
                powerWatts = hubW,
                percentage = (hubW / total) * 100f,
                colorHex = 0xFF10B981
            )
        )
    }

    fun toggleAppliance(appId: String, sourceLayer: String = "Manual Tap") {
        val currentApps = _appliances.value
        val target = currentApps.find { it.id == appId } ?: return
        val turningOn = !target.isEnabled

        if (turningOn && target.channelNumber in 1..4) {
            if (target.manualLock) {
                _friendlyStatusBanner.value =
                    "${target.name} is child-locked. Unlock it first to turn it on."
                appendSafetyLog(
                    sourceLayer = sourceLayer,
                    proposedAction = "Turn ON ${target.name}",
                    targetChannel = target.name,
                    approved = false,
                    reason = "Blocked: Appliance lock is turned on."
                )
                return
            }

            if (target.id == "ch2_ac" && _telemetry.value.mc38DoorWindowOpen && doorOpenAcInterlock.value) {
                _friendlyStatusBanner.value =
                    "Safety tip: Please close the open window/door before turning on the Air Conditioner."
                appendSafetyLog(
                    sourceLayer = sourceLayer,
                    proposedAction = "Turn ON Air Conditioner while window/door is open",
                    targetChannel = target.name,
                    approved = false,
                    reason = "Blocked by Energy Guard: Door or window is currently open."
                )
                return
            }

            val currentRelayW = currentApps
                .filter { it.channelNumber in 1..4 && it.isEnabled }
                .sumOf { it.ratedPowerW }
            val projectedW = currentRelayW + target.ratedPowerW
            val maxCapW = maxPowerCapKw.value * 1000.0

            if (projectedW > maxCapW) {
                _friendlyStatusBanner.value =
                    "Overload prevented! Turning on ${target.name} would exceed your ${maxPowerCapKw.value} kW home safety limit. Turn off another heavy appliance first."
                appendSafetyLog(
                    sourceLayer = sourceLayer,
                    proposedAction = "Turn ON ${target.name} (+${target.ratedPowerW.toInt()}W)",
                    targetChannel = target.name,
                    approved = false,
                    reason = "Blocked by Safety Protection: Total load (${projectedW.toInt()}W) would exceed ${maxCapW.toInt()}W limit."
                )
                return
            }
        }

        _appliances.value = currentApps.map { app ->
            if (app.id == appId) {
                val newState = !app.isEnabled
                val newPower = if (newState) app.ratedPowerW else 0.0
                app.copy(
                    isEnabled = newState,
                    currentPowerWh = newPower,
                    statusText = if (newState) "On · Using ${app.ratedPowerW.toInt()}W" else "Off · Standby",
                    lastTriggeredBy = sourceLayer
                )
            } else app
        }

        _friendlyStatusBanner.value =
            "${target.name} turned ${if (turningOn) "ON" else "OFF"} safely."

        if (target.channelNumber in 1..4) {
            val cmdState = if (turningOn) "ON" else "OFF"
            appendSafetyLog(
                sourceLayer = sourceLayer,
                proposedAction = "Switched ${target.name} $cmdState",
                targetChannel = target.name,
                approved = true,
                reason = "Verified safe within power limits."
            )
            appendMqttLog(
                direction = "SUB (Command)",
                topic = "home/living_room/relay/ch${target.channelNumber}/set",
                payload = """{"device":"${target.name}","state":"$cmdState","safe":true}""",
                sourceMode = "SAFETY-GATE"
            )
        }

        recalculatePzemAndDistribution()
    }

    fun toggleChannelManualLock(appId: String) {
        _appliances.value = _appliances.value.map { app ->
            if (app.id == appId) {
                app.copy(manualLock = !app.manualLock)
            } else app
        }
    }

    fun selectCase(c: SimulationCase) {
        _selectedCase.value = c
    }

    fun selectScheduleHourIndex(index: Int) {
        _selectedScheduleIndex.value = index.coerceIn(0, 23)
    }

    fun toggleScheduledChannelAtHour(hourIndex: Int, channelNumber: Int) {
        val caseId = _selectedCase.value.id
        val currentMap = _hourlySchedules.value.toMutableMap()
        val list = currentMap[caseId]?.toMutableList() ?: return
        if (hourIndex !in list.indices) return

        val slot = list[hourIndex]
        val newCh1 = if (channelNumber == 1) !slot.ch1On else slot.ch1On
        val newCh2 = if (channelNumber == 2) !slot.ch2On else slot.ch2On
        val newCh3 = if (channelNumber == 3) !slot.ch3On else slot.ch3On
        val newCh4 = if (channelNumber == 4) !slot.ch4On else slot.ch4On

        val w1 = if (newCh1) 120.0 else 0.0
        val w2 = if (newCh2) 1150.0 else 0.0
        val w3 = if (newCh3) 1500.0 else 0.0
        val w4 = if (newCh4) 550.0 else 0.0
        val projectedTotal = w1 + w2 + w3 + w4

        if (projectedTotal > maxPowerCapKw.value * 1000.0) {
            _friendlyStatusBanner.value =
                "Can't schedule all heavy appliances at ${slot.hour}:00 — total power (${projectedTotal.toInt()}W) would exceed your ${maxPowerCapKw.value} kW limit."
            appendSafetyLog(
                sourceLayer = "Schedule Guard",
                proposedAction = "Schedule Channel $channelNumber at ${slot.hour}:00",
                targetChannel = "Channel $channelNumber",
                approved = false,
                reason = "Blocked: ${projectedTotal.toInt()}W exceeds ${(maxPowerCapKw.value * 1000).toInt()}W safety cap."
            )
            return
        }

        val net = (w1 + w2 + w3 + w4 + 18.5 + slot.essAction + slot.evAction) - slot.pvGeneration

        list[hourIndex] = slot.copy(
            ch1On = newCh1,
            ch2On = newCh2,
            ch3On = newCh3,
            ch4On = newCh4,
            lightingConsumption = w1,
            acConsumption = w2,
            waterHeaterConsumption = w3,
            wmConsumption = w4,
            netEnergy = net,
            activeController = "CUSTOM"
        )
        currentMap[caseId] = list
        _hourlySchedules.value = currentMap
    }

    fun applyScheduleOptimizationPolicy(policy: String) {
        generateSimulationData(policyMode = policy)
        _friendlyStatusBanner.value = if (policy == "PPO") {
            "Smart Eco Schedule applied: Water Heater and Laundry automatically moved to the cheapest hours!"
        } else {
            "Standard Schedule applied: Appliances run at their regular evening hours."
        }
    }

    private fun generateSimulationData(policyMode: String = "PPO") {
        val scheduleMap = mutableMapOf<Int, List<HourlySchedule>>()
        val hoursOrder = listOf(18, 19, 20, 21, 22, 23, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17)

        for (case in _cases) {
            val list = mutableListOf<HourlySchedule>()
            var essSoeVal = 2000.0
            var evSoeVal = case.initialEvSoe * 17000.0

            for (h in hoursOrder) {
                val price = when {
                    h in 18..21 -> 0.16
                    h in 10..16 -> 0.18
                    else -> 0.05
                }
                val tier = when {
                    h in 10..16 -> "ON-PEAK"
                    h in 18..21 -> "MID-PEAK"
                    else -> "OFF-PEAK"
                }
                val outdoor = if (h in 10..16) 31.0 + (h - 10) * 0.5 else 24.0 - (h % 6) * 0.3
                val pv = if (case.weather == "Sunny" && h in 7..17) {
                    when (h) {
                        7 -> 120.0; 8 -> 320.0; 9 -> 620.0; 10 -> 820.0; 11 -> 960.0; 12 -> 1000.0
                        13 -> 920.0; 14 -> 760.0; 15 -> 510.0; 16 -> 260.0; 17 -> 90.0; else -> 0.0
                    }
                } else 0.0

                val ch1On = h in 18..23 || h in 6..7
                val ch2On = if (policyMode == "PPO") {
                    h in listOf(19, 21, 22, 23, 9, 11, 13, 15)
                } else {
                    outdoor > 26.0 || h in 18..22
                }
                val ch3On = if (policyMode == "PPO") {
                    h in listOf(5, 6)
                } else {
                    h in listOf(7, 19)
                }
                val ch4On = if (policyMode == "PPO") {
                    if (case.weather == "Sunny") h in listOf(12, 22) else h in listOf(22, 23)
                } else {
                    h in listOf(19, 20)
                }

                val lightW = if (ch1On) 120.0 else 0.0
                val acW = if (ch2On) 1150.0 else 0.0
                val heaterW = if (ch3On) 1500.0 else 0.0
                val wmW = if (ch4On) 550.0 else 0.0

                val indoor = 24.0 + (outdoor - 24.0) * 0.22 - (if (ch2On) 1.2 else 0.0)

                val essAction = if (price >= 0.16) -400.0 else if (pv > 500.0 || price == 0.05) 500.0 else 0.0
                essSoeVal = (essSoeVal + essAction).coerceIn(400.0, 4000.0)

                val evAction = if (h in listOf(23, 0, 1, 2, 3, 4)) 1800.0 else 0.0
                evSoeVal = (evSoeVal + evAction).coerceIn(1700.0, 17000.0)

                val net = (lightW + acW + heaterW + wmW + 18.5 + essAction + evAction) - pv

                list.add(
                    HourlySchedule(
                        hour = h,
                        touPrice = price,
                        tariffTier = tier,
                        outdoorTemp = outdoor,
                        pvGeneration = pv,
                        wmConsumption = wmW,
                        acConsumption = acW,
                        lightingConsumption = lightW,
                        waterHeaterConsumption = heaterW,
                        indoorTemp = ((indoor * 10.0).roundToInt() / 10.0),
                        essSoe = essSoeVal,
                        essAction = essAction,
                        evSoe = evSoeVal,
                        evAction = evAction,
                        netEnergy = net,
                        ch1On = ch1On,
                        ch2On = ch2On,
                        ch3On = ch3On,
                        ch4On = ch4On,
                        activeController = policyMode
                    )
                )
            }
            scheduleMap[case.id] = list
        }
        _hourlySchedules.value = scheduleMap
    }

    private fun appendMqttLog(direction: String, topic: String, payload: String, sourceMode: String) {
        val log = MqttPacketLog(
            id = packetCounter++,
            timestamp = getCurrentTimeSec(),
            direction = direction,
            topic = topic,
            payload = payload,
            qos = 1,
            sourceMode = sourceMode
        )
        _mqttLogs.value = (listOf(log) + _mqttLogs.value).take(35)
    }

    private fun appendSafetyLog(
        sourceLayer: String,
        proposedAction: String,
        targetChannel: String,
        approved: Boolean,
        reason: String
    ) {
        val log = SafetyGateLog(
            id = safetyCounter++,
            timestamp = getCurrentTimeSec(),
            sourceLayer = sourceLayer,
            proposedAction = proposedAction,
            targetChannel = targetChannel,
            approved = approved,
            reason = reason
        )
        _safetyLogs.value = (listOf(log) + _safetyLogs.value).take(35)
    }

    fun sendAiQuery(prompt: String) {
        if (prompt.isBlank()) return
        val userMsg = AiMessage(prompt, true, getCurrentTime())
        _aiMessages.value = _aiMessages.value + userMsg
        _isAiLoading.value = true

        viewModelScope.launch {
            val t = _telemetry.value
            val lower = prompt.lowercase(Locale.getDefault())
            var structuredAction: String? = null
            var safetyStatus: String? = null

            if (lower.contains("turn on") || lower.contains("switch on") || lower.contains("enable") || lower.contains("cool")) {
                when {
                    lower.contains("ac") || lower.contains("air") || lower.contains("cool") -> {
                        structuredAction = """{"device":"Air Conditioner","command":"ON"}"""
                        toggleAppliance("ch2_ac", "AI Assistant")
                        val afterState = _appliances.value.find { it.id == "ch2_ac" }?.isEnabled ?: false
                        safetyStatus = if (afterState) "Verified Safe · Air Conditioner is ON" else "Paused by Safety Protection (Check window or power limit)"
                    }
                    lower.contains("light") -> {
                        structuredAction = """{"device":"Living Room Lights","command":"ON"}"""
                        if (!(_appliances.value.find { it.id == "ch1_light" }?.isEnabled ?: false)) {
                            toggleAppliance("ch1_light", "AI Assistant")
                        }
                        safetyStatus = "Verified Safe · Lights are ON"
                    }
                    lower.contains("heater") || lower.contains("geyser") || lower.contains("water") -> {
                        structuredAction = """{"device":"Water Heater","command":"ON"}"""
                        toggleAppliance("ch3_heater", "AI Assistant")
                        val afterState = _appliances.value.find { it.id == "ch3_heater" }?.isEnabled ?: false
                        safetyStatus = if (afterState) "Verified Safe · Water Heater is ON" else "Paused by Safety Protection (Would overload ${maxPowerCapKw.value} kW limit)"
                    }
                }
            }

            try {
                val generativeModel = Firebase.ai.generativeModel("gemini-2.5-flash")
                val systemPrompt = """
                    You are a friendly, helpful Smart Home Assistant for an everyday homeowner.
                    Explain things simply without overwhelming technical jargon.
                    Current home status:
                    - Room temperature: ${t.bmeTempC}°C, Humidity: ${t.bmeHumidityPct}%
                    - Room occupied: ${t.pirMotionDetected}
                    - Window/Door open: ${t.mc38DoorWindowOpen}
                    - Current power usage: ${t.pzemActivePowerW}W (Total energy today: ${t.pzemEnergyKwh} kWh)
                    - Appliances: Living Room Lights (120W), Air Conditioner (1150W), Water Heater (1500W), Washing Machine (550W).
                    - Every command automatically passes through Safety Protection so circuits never overload and the AC never runs with an open window.
                    Keep answers short, warm, and practical (2-3 sentences).
                """.trimIndent()
                val response = generativeModel.generateContent("$systemPrompt\n\nUser Question: $prompt")
                val replyText = response.text
                    ?: "I've updated your home settings and made sure everything stays within safe power limits."

                _aiMessages.value = _aiMessages.value + AiMessage(
                    text = replyText,
                    isUser = false,
                    timestamp = getCurrentTime(),
                    structuredActionProposal = structuredAction,
                    safetyValidationStatus = safetyStatus ?: "Safety Protection Checked"
                )
            } catch (e: Exception) {
                Log.e("HemsViewModel", "AI Error", e)
                val fallback = "Your room is currently ${t.bmeTempC}°C and using ${t.pzemActivePowerW.toInt()}W of power. To save the most on your electricity bill, let Smart Auto run the Water Heater and Washing Machine after 10 PM when rates drop to 5¢/kWh!"
                _aiMessages.value = _aiMessages.value + AiMessage(
                    text = fallback,
                    isUser = false,
                    timestamp = getCurrentTime(),
                    structuredActionProposal = structuredAction,
                    safetyValidationStatus = safetyStatus ?: "Safety Protection Checked"
                )
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    private fun getCurrentTime(): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date())
    }

    private fun getCurrentTimeSec(): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(Date())
    }
}
