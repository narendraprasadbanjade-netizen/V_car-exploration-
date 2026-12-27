package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.audio.ProceduralAudioEngine
import com.example.engine.core.*
import com.example.engine.data.*
import com.example.engine.physics.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class GameUiState(
    val destination: AppDestination = AppDestination.MENU,
    val isPaused: Boolean = false,
    val snapshot: SimulationSnapshot,
    val perf: PerformanceStats = PerformanceStats(),
    val settings: PlayerSettingsEntity = PlayerSettingsEntity(),
    val saveSlots: List<SaveSlotEntity> = emptyList(),
    val vehicles: List<VehicleOwnershipEntity> = emptyList(),
    val missions: List<MissionProgressEntity> = emptyList(),
    val assets: List<AssetCatalogEntity> = emptyList(),
    val backupCount: Int = 0,
    val statusToast: String? = null
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    val repository = WildWorldRepository(application)
    val engine = SimulationEngine()
    private val audio = ProceduralAudioEngine()

    private val _uiState = MutableStateFlow(
        GameUiState(snapshot = engine.step(0.016f, ControlInput()))
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile private var inputState = ControlInput()
    private var lastCollisionTick = 0
    private var lastPickupTick = 0
    private var lastHeistRewardTick = 0
    private var recordedMissionId: String? = null
    private var gameLoopJob: kotlinx.coroutines.Job? = null
    private var autosaveCounter = 0f

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }

        // Observe Room local persistence
        viewModelScope.launch {
            combine(
                repository.settings,
                repository.saveSlots,
                repository.vehicles,
                repository.missions,
                repository.assets
            ) { settings, slots, vehicles, missions, assets ->
                Tuple5(settings ?: PlayerSettingsEntity(), slots, vehicles, missions, assets)
            }.collect { (settings, slots, vehicles, missions, assets) ->
                engine.activeVehicle = Catalog.vehicleById(settings.selectedVehicleId)
                engine.activeAquatic = Catalog.aquaticById(settings.selectedAquaticId)
                engine.vehicleColorHex = settings.selectedPaintHex
                engine.trafficDensityMultiplier = settings.trafficDensity
                engine.autoTimeCycle = settings.autoTimeCycle
                val q = QualityPreset.entries.find { it.name == settings.qualityPresetName } ?: QualityPreset.HIGH
                if (engine.qualityPreset != q) {
                    engine.setQuality(q)
                }
                audio.masterVolume = settings.masterVolume
                audio.musicVolume = settings.musicVolume
                audio.engineVolume = settings.engineVolume
                audio.ambientVolume = settings.ambientVolume
                audio.sfxVolume = settings.sfxVolume

                _uiState.update {
                    it.copy(
                        settings = settings,
                        saveSlots = slots,
                        vehicles = vehicles,
                        missions = missions,
                        assets = assets
                    )
                }
            }
        }

        viewModelScope.launch {
            repository.backupCount.collect { count ->
                _uiState.update { it.copy(backupCount = count) }
            }
        }

        audio.start(viewModelScope)
        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            var fpsFrames = 0
            var fpsAccum = 0f
            var currentFps = 60
            var lastFrameMs = 16.6f

            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.008f, 0.05f)
                lastNs = now

                val state = _uiState.value
                val playing = state.destination == AppDestination.PLAY && !state.isPaused
                audio.isPlayingGame = playing

                if (playing) {
                    val snap = engine.step(dt, inputState)

                    val maxSpd = if (snap.player.isAquatic) engine.activeAquatic.boostSpeed else engine.activeVehicle.maxSpeed
                    audio.speedNorm = (snap.player.speed / maxSpd).coerceIn(0f, 1f)
                    audio.isAquatic = snap.player.isAquatic
                    audio.isOnFoot = snap.player.isOnFoot
                    audio.wantedStars = snap.player.wantedStars
                    audio.rainIntensity = snap.weather.rainIntensity

                    if (snap.collisionEventTick != lastCollisionTick) {
                        lastCollisionTick = snap.collisionEventTick
                        audio.playCollision()
                    }
                    if (snap.pickupEventTick != lastPickupTick) {
                        lastPickupTick = snap.pickupEventTick
                        audio.playPickup()
                    }
                    if (snap.heistRewardTick != lastHeistRewardTick) {
                        lastHeistRewardTick = snap.heistRewardTick
                        audio.playHeistCashout()
                        val payout = snap.lastHeistReward
                        viewModelScope.launch {
                            val current = _uiState.value.settings
                            repository.saveSettings(current.copy(credits = current.credits + payout))
                            showToast("Bank heist complete! +$payout CR saved!")
                        }
                    }

                    val am = snap.activeMission
                    if (am != null && am.completed && recordedMissionId != am.mission.id) {
                        recordedMissionId = am.mission.id
                        viewModelScope.launch {
                            val first = repository.recordMissionCompletion(
                                am.mission.id, am.elapsedSec, am.mission.rewardCredits
                            )
                            showToast(if (first) "Mission complete! +${am.mission.rewardCredits} CR" else "Mission cleared! Best time saved")
                        }
                    }

                    if (state.settings.autosaveEnabled) {
                        autosaveCounter += dt
                        if (autosaveCounter > 25f) {
                            autosaveCounter = 0f
                            performSave(slotId = 0, name = "Autosave", silent = true)
                        }
                    }

                    fpsFrames++
                    fpsAccum += dt
                    lastFrameMs = dt * 1000f
                    if (fpsAccum >= 0.5f) {
                        currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
                        fpsFrames = 0
                        fpsAccum = 0f
                    }
                    val runtime = Runtime.getRuntime()
                    val usedMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)).toInt().coerceAtLeast(1)

                    _uiState.update {
                        it.copy(
                            snapshot = snap,
                            perf = PerformanceStats(
                                fps = currentFps,
                                frameTimeMs = lastFrameMs,
                                usedMemoryMb = usedMb,
                                activeEntitiesFull = snap.activeFullCount,
                                activeEntitiesSim = snap.activeSimCount,
                                activeEntitiesBg = snap.activeBgCount,
                                loadedChunks = 9
                            )
                        )
                    }
                }
                delay(16L)
            }
        }
    }

    // Navigation
    fun navigate(dest: AppDestination) {
        _uiState.update { it.copy(destination = dest, isPaused = false) }
    }

    fun launchMode(mode: GameMode, mission: MissionDef? = null) {
        recordedMissionId = null
        engine.startMode(mode, mission)
        val snap = engine.step(0.001f, ControlInput())
        _uiState.update {
            it.copy(destination = AppDestination.PLAY, isPaused = false, snapshot = snap)
        }
    }

    fun continueGame() {
        val latest = _uiState.value.saveSlots.maxByOrNull { it.timestampMs }
        if (latest != null && !latest.isCorrupted) {
            loadSlot(latest)
        } else {
            launchMode(GameMode.FREE_ROAM)
        }
    }

    fun togglePause() {
        _uiState.update { it.copy(isPaused = !it.isPaused) }
    }

    // Controls
    fun updateControls(update: (ControlInput) -> ControlInput) {
        inputState = update(inputState)
    }

    fun resetControls() {
        inputState = ControlInput()
    }

    fun toggleCameraMode() {
        val s = _uiState.value.settings
        val next = if (s.cameraModeName == CameraMode.THIRD_PERSON.name) CameraMode.COCKPIT else CameraMode.THIRD_PERSON
        viewModelScope.launch { repository.saveSettings(s.copy(cameraModeName = next.name)) }
    }

    fun toggleAquaticMode() {
        engine.toggleAquaticMode()
        syncSnapshot()
    }

    fun enterOrExitVehicle() {
        engine.enterOrExitVehicle()
        syncSnapshot()
    }

    fun robNearbyBank() {
        engine.robNearbyBank()
        syncSnapshot()
    }

    fun toggleHeadlights() {
        engine.toggleHeadlights()
        syncSnapshot()
    }

    fun toggleLeftIndicator() {
        engine.toggleLeftIndicator()
        syncSnapshot()
    }

    fun toggleRightIndicator() {
        engine.toggleRightIndicator()
        syncSnapshot()
    }

    fun honkHorn() {
        audio.playHorn()
    }

    fun toggleMusic() {
        val current = _uiState.value.settings
        val nextVol = if (current.musicVolume > 0.05f) 0f else 0.6f
        updateSettings { it.copy(musicVolume = nextVol) }
        showToast(if (nextVol > 0f) "Soundtrack ON" else "Soundtrack Muted")
    }

    fun refuelAndRepair() {
        engine.refuelAndRepair()
        syncSnapshot()
        showToast("Vehicle refueled & repaired")
    }

    fun fastTravel(x: Float, y: Float, isAquatic: Boolean? = null) {
        engine.teleportTo(x, y, isAquatic)
        _uiState.update { it.copy(destination = AppDestination.PLAY, isPaused = false) }
        syncSnapshot()
    }

    // Sandbox live controls
    fun setTimeOfDay(hours: Float) {
        engine.setTimeOfDay(hours)
        syncSnapshot()
    }

    fun setWeather(weather: WeatherType) {
        engine.setWeatherOverride(weather)
        syncSnapshot()
    }

    fun setSeason(season: Season) {
        engine.season = season
        syncSnapshot()
    }

    fun setGravity(multiplier: Float) {
        engine.customGravityMultiplier = multiplier.coerceIn(0.4f, 2.0f)
        syncSnapshot()
    }

    // Settings
    fun updateSettings(transform: (PlayerSettingsEntity) -> PlayerSettingsEntity) {
        val updated = transform(_uiState.value.settings)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    // Garage
    fun selectOrPurchaseVehicle(spec: VehicleSpec) {
        viewModelScope.launch {
            val s = _uiState.value.settings
            val owned = _uiState.value.vehicles.find { it.vehicleId == spec.id }
            if (owned?.unlocked == true || spec.costCredits == 0) {
                val updated = s.copy(selectedVehicleId = spec.id, selectedPaintHex = owned?.paintColorHex ?: spec.defaultColorHex)
                repository.saveSettings(updated)
                engine.activeVehicle = spec
                engine.vehicleColorHex = updated.selectedPaintHex
                engine.player = engine.player.copy(fuel = spec.fuelCapacity)
                showToast("Equipped ${spec.name}")
            } else if (s.credits >= spec.costCredits) {
                val updated = s.copy(credits = s.credits - spec.costCredits, selectedVehicleId = spec.id, selectedPaintHex = spec.defaultColorHex)
                repository.saveSettings(updated)
                val vEntity = VehicleOwnershipEntity(
                    vehicleId = spec.id, unlocked = true, paintColorHex = spec.defaultColorHex,
                    fuel = spec.fuelCapacity, health = 100f, odometerKm = 0f, maintenanceScore = 100f
                )
                repository.updateVehicle(vEntity)
                showToast("Purchased ${spec.name}!")
            } else {
                showToast("Need ${spec.costCredits - s.credits} more CR — complete missions or salvage crates")
            }
        }
    }

    fun setVehiclePaint(colorHex: Long) {
        val vId = _uiState.value.settings.selectedVehicleId
        viewModelScope.launch {
            val updated = _uiState.value.settings.copy(selectedPaintHex = colorHex)
            repository.saveSettings(updated)
            val existing = _uiState.value.vehicles.find { it.vehicleId == vId }
            if (existing != null) {
                repository.updateVehicle(existing.copy(paintColorHex = colorHex))
            }
            engine.vehicleColorHex = colorHex
            showToast("Paint finish applied")
        }
    }

    fun selectAquatic(spec: AquaticSpec) {
        viewModelScope.launch {
            val updated = _uiState.value.settings.copy(selectedAquaticId = spec.id)
            repository.saveSettings(updated)
            engine.activeAquatic = spec
            showToast("Switched swimmer to ${spec.name}")
        }
    }

    fun maintainVehicle(vehicleId: String) {
        viewModelScope.launch {
            val existing = _uiState.value.vehicles.find { it.vehicleId == vehicleId } ?: return@launch
            val spec = Catalog.vehicleById(vehicleId)
            val repaired = existing.copy(fuel = spec.fuelCapacity, health = 100f, maintenanceScore = 100f)
            repository.updateVehicle(repaired)
            if (engine.activeVehicle.id == vehicleId) {
                engine.refuelAndRepair()
                syncSnapshot()
            }
            showToast("Full service complete")
        }
    }

    // Save/Load local SQLite slots
    fun performSave(slotId: Int, name: String, silent: Boolean = false) {
        val p = engine.player
        val s = _uiState.value.settings
        val entity = SaveSlotEntity(
            slotId = slotId,
            slotName = name,
            gameModeId = engine.currentMode.id,
            activeVehicleId = engine.activeVehicle.id,
            activeAquaticId = engine.activeAquatic.id,
            playerX = p.x,
            playerY = p.y,
            fuel = p.fuel,
            health = p.health,
            odometerKm = p.odometerKm,
            credits = s.credits,
            timeOfDayHours = engine.timeOfDayHours,
            weatherName = engine.weather.name,
            isAquatic = p.isAquatic,
            worldSeed = engine.world.seed,
            timestampMs = System.currentTimeMillis(),
            sha256Checksum = ""
        )
        viewModelScope.launch {
            repository.saveSlot(entity)
            if (!silent) {
                showToast("Saved locally to $name (SHA-256 verified)")
            }
        }
    }

    fun loadSlot(slot: SaveSlotEntity) {
        viewModelScope.launch {
            val ok = repository.verifySlotIntegrity(slot)
            if (!ok) {
                showToast("Checksum mismatch detected — use Recover Backup")
                return@launch
            }
            val mode = GameMode.entries.find { it.id == slot.gameModeId } ?: GameMode.FREE_ROAM
            engine.currentMode = mode
            engine.activeVehicle = Catalog.vehicleById(slot.activeVehicleId)
            engine.activeAquatic = Catalog.aquaticById(slot.activeAquaticId)
            engine.applySaveState(
                slot.playerX, slot.playerY, slot.fuel, slot.health,
                slot.timeOfDayHours, slot.weatherName, slot.isAquatic, slot.odometerKm
            )
            repository.saveSettings(
                _uiState.value.settings.copy(
                    selectedVehicleId = slot.activeVehicleId,
                    selectedAquaticId = slot.activeAquaticId,
                    credits = slot.credits
                )
            )
            _uiState.update { it.copy(destination = AppDestination.PLAY, isPaused = false) }
            syncSnapshot()
            showToast("Loaded ${slot.slotName}")
        }
    }

    fun verifySlot(slot: SaveSlotEntity) {
        viewModelScope.launch {
            val ok = repository.verifySlotIntegrity(slot)
            showToast(if (ok) "${slot.slotName}: SHA-256 integrity OK" else "${slot.slotName}: Corrupted! Recovery ready")
        }
    }

    fun testCorruption(slotId: Int) {
        viewModelScope.launch {
            repository.simulateCorruptSlot(slotId)
            showToast("Simulated corruption on Slot $slotId — tap Recover")
        }
    }

    fun recoverSlot(slotId: Int) {
        viewModelScope.launch {
            val ok = repository.recoverCorruptedSlot(slotId)
            showToast(if (ok) "Slot $slotId recovered from backup snapshot!" else "No backup found for Slot $slotId")
        }
    }

    fun deleteSlot(slotId: Int) {
        viewModelScope.launch {
            repository.deleteSlot(slotId)
            showToast("Deleted save slot $slotId")
        }
    }

    fun verifyAssets() {
        viewModelScope.launch {
            val count = repository.verifyAllAssets()
            showToast("Verified $count registered asset records (SHA-256 OK)")
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    private fun showToast(msg: String) {
        _uiState.update { it.copy(statusToast = msg) }
        viewModelScope.launch {
            delay(2800L)
            _uiState.update { if (it.statusToast == msg) it.copy(statusToast = null) else it }
        }
    }

    private fun syncSnapshot() {
        val snap = engine.step(0.001f, ControlInput())
        _uiState.update { it.copy(snapshot = snap) }
    }

    override fun onCleared() {
        audio.release()
        super.onCleared()
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
