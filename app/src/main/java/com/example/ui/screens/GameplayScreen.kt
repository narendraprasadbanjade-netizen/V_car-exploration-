package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.focusable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.core.*
import com.example.engine.world.ProceduralWorldGenerator
import com.example.ui.GameUiState
import com.example.ui.GameViewModel
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GameplayScreen(
    uiState: GameUiState,
    viewModel: GameViewModel
) {
    val snap = uiState.snapshot
    val p = snap.player
    val mode = viewModel.engine.currentMode
    val vehicle = viewModel.engine.activeVehicle
    val aquatic = viewModel.engine.activeAquatic
    val cameraMode = CameraMode.entries.find { it.name == uiState.settings.cameraModeName } ?: CameraMode.THIRD_PERSON
    val quality = QualityPreset.entries.find { it.name == uiState.settings.qualityPresetName } ?: QualityPreset.HIGH

    var showSandboxPanel by remember { mutableStateOf(mode == GameMode.SANDBOX) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    BackHandler {
        viewModel.resetControls()
        if (uiState.isPaused) viewModel.navigate(AppDestination.MENU) else viewModel.togglePause()
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.resetControls() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.W, Key.DirectionUp -> {
                        viewModel.updateControls { it.copy(throttle = if (isDown) 1f else 0f) }
                        true
                    }
                    Key.S, Key.DirectionDown -> {
                        viewModel.updateControls { it.copy(brake = if (isDown) 1f else 0f) }
                        true
                    }
                    Key.A, Key.DirectionLeft -> {
                        viewModel.updateControls { it.copy(steer = if (isDown) -1f else if (it.steer < 0f) 0f else it.steer) }
                        true
                    }
                    Key.D, Key.DirectionRight -> {
                        viewModel.updateControls { it.copy(steer = if (isDown) 1f else if (it.steer > 0f) 0f else it.steer) }
                        true
                    }
                    Key.Spacebar -> {
                        viewModel.updateControls {
                            if (p.isAquatic) it.copy(jumpOrBreach = isDown) else it.copy(handbrake = isDown)
                        }
                        true
                    }
                    Key.E -> {
                        if (isDown && !p.isAquatic) viewModel.enterOrExitVehicle()
                        true
                    }
                    Key.R -> {
                        if (isDown && p.inBankZone) viewModel.robNearbyBank()
                        true
                    }
                    Key.H -> {
                        if (isDown && !p.isOnFoot && !p.isAquatic) viewModel.honkHorn()
                        true
                    }
                    Key.M -> {
                        if (isDown) viewModel.toggleMusic()
                        true
                    }
                    Key.C -> {
                        if (isDown) viewModel.toggleCameraMode()
                        true
                    }
                    Key.Escape -> {
                        if (isDown) {
                            viewModel.resetControls()
                            viewModel.togglePause()
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isPcWide = maxWidth >= 700.dp
            // Full-bleed live game canvas
            GameplayCanvas(
            snapshot = snap,
            world = viewModel.engine.world,
            mode = mode,
            vehicle = vehicle,
            aquatic = aquatic,
            vehicleColorHex = viewModel.engine.vehicleColorHex,
            cameraMode = cameraMode,
            quality = quality,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD Safe Area Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left: Back/Pause + Telemetry Chip
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        HudIconPill(Icons.Default.Pause, "Pause", "hud_pause_button") {
                            viewModel.resetControls()
                            viewModel.togglePause()
                        }
                        HudIconPill(
                            if (cameraMode == CameraMode.COCKPIT) Icons.Default.DirectionsCar else Icons.Default.Speed,
                            "Camera Mode",
                            "hud_camera_button"
                        ) { viewModel.toggleCameraMode() }
                        HudIconPill(
                            if (p.isAquatic) Icons.Default.DirectionsCar else Icons.Default.Water,
                            "Switch Swim / Drive",
                            "hud_aquatic_toggle"
                        ) { viewModel.toggleAquaticMode() }
                        HudIconPill(
                            Icons.Default.WbSunny,
                            "Headlights",
                            "hud_headlights_button",
                            active = p.headlightsOn
                        ) { viewModel.toggleHeadlights() }
                        HudIconPill(
                            if (uiState.settings.musicVolume > 0.05f) Icons.Default.MusicNote else Icons.Default.MusicOff,
                            "Music Track",
                            "hud_music_toggle",
                            active = uiState.settings.musicVolume > 0.05f
                        ) { viewModel.toggleMusic() }
                        if (mode == GameMode.SANDBOX) {
                            HudIconPill(
                                Icons.Default.Tune,
                                "Sandbox Controls",
                                "hud_sandbox_button",
                                active = showSandboxPanel
                            ) { showSandboxPanel = !showSandboxPanel }
                        }
                    }

                    // Active mode / biome / weather pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianNight.copy(alpha = 0.72f))
                            .border(1.dp, SteelBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = p.biome.label.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (p.isAquatic) TealHorizon else AmberGold
                        )
                        Text(
                            text = "${snap.weather.label} • ${formatTime(snap.timeOfDayHours)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    // Wanted stars & carried heist loot strip
                    if (p.wantedStars > 0 || p.carryingLootCredits > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianNight.copy(alpha = 0.86f))
                                .border(1.dp, if (p.wantedStars > 0) SignalCoral else EmeraldVerified, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (p.wantedStars > 0) {
                                Text(
                                    text = "★".repeat(p.wantedStars) + "☆".repeat((5 - p.wantedStars).coerceAtLeast(0)),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SignalCoral
                                )
                            }
                            if (p.carryingLootCredits > 0) {
                                Text(
                                    text = "LOOT $${p.carryingLootCredits} → SAFEHOUSE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldVerified
                                )
                            }
                        }
                    }

                    // Optional FPS & Performance Monitor
                    if (uiState.settings.showPerfMonitor) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianNight.copy(alpha = 0.72f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(if (isPcWide) "PC WIDE" else "MOBILE", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                            Text("${uiState.perf.fps} FPS", style = MaterialTheme.typography.labelSmall, color = EmeraldVerified)
                            Text("${"%.1f".format(uiState.perf.frameTimeMs)}ms", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("${uiState.perf.usedMemoryMb}MB", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("LOD ${uiState.perf.activeEntitiesFull}/${uiState.perf.activeEntitiesSim}/${uiState.perf.activeEntitiesBg}", style = MaterialTheme.typography.labelSmall, color = TealHorizon)
                        }
                    }
                }

                // Right: Minimap Radar (larger on PC/Tablet wide displays)
                MiniMapRadar(
                    playerX = p.x,
                    playerY = p.y,
                    world = viewModel.engine.world,
                    traffic = snap.traffic,
                    carryingLoot = p.carryingLootCredits > 0,
                    safehouseX = snap.safehouseTargetX,
                    safehouseY = snap.safehouseTargetY,
                    targetX = snap.activeMission?.mission?.targetX,
                    targetY = snap.activeMission?.mission?.targetY,
                    radarSizeDp = if (isPcWide) 146 else 102,
                    radarRange = if (isPcWide) 2800f else 2200f,
                    onClick = { viewModel.navigate(AppDestination.MAP) }
                )
            }

            // Mission / Endless score banner
            snap.activeMission?.let { ms ->
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SteelSurface.copy(alpha = 0.9f))
                        .border(1.dp, AmberGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(ms.mission.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = AmberGold)
                    if (ms.mission.isAquatic) {
                        Text("CRATES ${ms.cratesCollected}/${ms.mission.crateGoal}", style = MaterialTheme.typography.labelMedium, color = TealHorizon)
                    }
                    Text("${ms.remainingSec.roundToInt()}s", style = MaterialTheme.typography.labelMedium, color = if (ms.remainingSec < 15f) SignalCoral else TextPrimary)
                }
            }

            if (mode == GameMode.ENDLESS_ROADS) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianNight.copy(alpha = 0.78f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("DIST ${snap.endlessDistanceM.roundToInt()}m", style = MaterialTheme.typography.labelLarge, color = TealHorizon)
                    Text("SCORE ${snap.endlessScore}", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                }
            }

            // Live Event Banner
            AnimatedVisibility(visible = snap.banner != null) {
                snap.banner?.let { b ->
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(12.dp))
                            .background((if (b.isWarning) SignalCoral else AmberGold).copy(alpha = 0.92f))
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(b.text, style = MaterialTheme.typography.labelLarge, color = ObsidianNight)
                    }
                }
            }

            // Sandbox Live Controls Bar
            AnimatedVisibility(visible = showSandboxPanel) {
                Column(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AbyssalSlate.copy(alpha = 0.92f))
                        .border(1.dp, SteelBorder, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TIME ${formatTime(snap.timeOfDayHours)}", style = MaterialTheme.typography.labelSmall, color = AmberGold, modifier = Modifier.width(68.dp))
                        Slider(
                            value = snap.timeOfDayHours,
                            onValueChange = { viewModel.setTimeOfDay(it) },
                            valueRange = 0f..23.9f,
                            modifier = Modifier.weight(1f).height(24.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WeatherType.entries.forEach { w ->
                            FilterChip(
                                selected = snap.weather == w,
                                onClick = { viewModel.setWeather(w) },
                                label = { Text(w.label.split(" ").last(), style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.height(32.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls & Speedometer Safe Area
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Secondary indicator/horn/gas strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!p.isAquatic && mode != GameMode.ENDLESS_ROADS) {
                        val actionLabel = when {
                            !p.isOnFoot -> "EXIT CAR"
                            p.nearbyIsBankTruck -> "STEAL BANK $"
                            p.nearbyVehicleId != null -> "ENTER"
                            else -> "WALKING"
                        }
                        val actionActive = p.nearbyVehicleId != null || !p.isOnFoot
                        Button(
                            onClick = { viewModel.enterOrExitVehicle() },
                            enabled = actionActive,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (p.nearbyIsBankTruck) AmberGold else if (p.isOnFoot) TealHorizon else SteelSurfaceHigh,
                                contentColor = if (p.isOnFoot) ObsidianNight else TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(48.dp).testTag("hud_enter_exit_button")
                        ) {
                            Icon(
                                if (p.isOnFoot) Icons.Default.DirectionsCar else Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = actionLabel,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (p.inBankZone) {
                        Button(
                            onClick = { viewModel.robNearbyBank() },
                            colors = ButtonDefaults.buttonColors(containerColor = SignalCoral, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(48.dp).testTag("hud_rob_bank_button")
                        ) {
                            Icon(Icons.Default.AttachMoney, contentDescription = "Rob Bank", modifier = Modifier.size(18.dp))
                            Text("ROB BANK", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (!p.isOnFoot && !p.isAquatic) {
                        HudIconPill(Icons.Default.Campaign, "Horn", "hud_horn_button") {
                            viewModel.honkHorn()
                        }
                    }
                }

                // Speed / Depth Telemetry Card
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianNight.copy(alpha = 0.78f))
                        .border(1.dp, SteelBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val displaySpeed = when {
                            p.isAquatic -> (p.speed * 0.25f).roundToInt()
                            p.isOnFoot -> (p.speed * 0.14f).roundToInt()
                            else -> (p.speed * 0.45f).roundToInt()
                        }
                        Text(
                            text = "$displaySpeed",
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (p.isAquatic || p.isOnFoot) TealHorizon else AmberGold
                        )
                        Text(
                            text = if (p.isAquatic) "KTS" else "KM/H",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    when {
                        p.isAquatic -> Text(
                            "DEPTH ${p.depth.roundToInt()}m • O₂ ${p.oxygen.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealSoft
                        )
                        p.isOnFoot -> Text(
                            p.nearbyVehicleName?.let { "NEAR: $it" } ?: "ON FOOT • ${uiState.settings.credits} CR",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (p.nearbyIsBankTruck) AmberGold else TealSoft
                        )
                        else -> Text(
                            "FUEL ${(p.fuel / vehicle.fuelCapacity * 100f).roundToInt()}% • ${uiState.settings.credits} CR",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (p.health < 35f || p.fuel < 10f) SignalCoral else TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Primary Touch Driving / Swimming Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Steering Left / Right
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HoldControlButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        label = "L",
                        color = SteelSurfaceHigh,
                        tag = "ctrl_steer_left"
                    ) { pressed ->
                        viewModel.updateControls { it.copy(steer = if (pressed) -1f else if (it.steer < 0f) 0f else it.steer) }
                    }
                    HoldControlButton(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        label = "R",
                        color = SteelSurfaceHigh,
                        tag = "ctrl_steer_right"
                    ) { pressed ->
                        viewModel.updateControls { it.copy(steer = if (pressed) 1f else if (it.steer > 0f) 0f else it.steer) }
                    }
                }

                // Center PC Keybind Legend (visible automatically on PC / Tablet wide screens)
                if (isPcWide) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianNight.copy(alpha = 0.78f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SteelBorder),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = "WASD Move • Space Drift/Jump • E Enter/Steal • R Bank • H Horn • M Music • C Cam • Esc Pause",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Right Pedals: Handbrake/Boost/Breach, Brake, Throttle
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (p.isAquatic) {
                        HoldControlButton(
                            icon = Icons.Default.ArrowUpward,
                            label = "JUMP",
                            color = TealDeep,
                            tag = "ctrl_breach"
                        ) { pressed ->
                            viewModel.updateControls { it.copy(jumpOrBreach = pressed) }
                        }
                        HoldControlButton(
                            icon = Icons.Default.ArrowDownward,
                            label = "DIVE",
                            color = SteelSurfaceHigh,
                            tag = "ctrl_dive"
                        ) { pressed ->
                            viewModel.updateControls { it.copy(diveDown = pressed) }
                        }
                    } else {
                        HoldControlButton(
                            icon = if (p.isOnFoot) Icons.AutoMirrored.Filled.DirectionsRun else Icons.Default.Waves,
                            label = if (p.isOnFoot) "RUN" else "DRIFT",
                            color = SteelSurfaceHigh,
                            tag = "ctrl_handbrake"
                        ) { pressed ->
                            viewModel.updateControls { it.copy(handbrake = pressed) }
                        }
                        HoldControlButton(
                            icon = Icons.Default.Remove,
                            label = if (p.isOnFoot) "BACK" else "BRK",
                            color = SignalCoral.copy(alpha = 0.85f),
                            tag = "ctrl_brake"
                        ) { pressed ->
                            viewModel.updateControls { it.copy(brake = if (pressed) 1f else 0f) }
                        }
                    }
                    HoldControlButton(
                        icon = Icons.Default.KeyboardDoubleArrowUp,
                        label = when {
                            p.isAquatic -> "SWIM"
                            p.isOnFoot -> "WALK"
                            else -> "GAS"
                        },
                        color = if (p.isAquatic || p.isOnFoot) TealHorizon else AmberGold,
                        contentColor = ObsidianNight,
                        sizeDp = 74,
                        tag = "ctrl_throttle"
                    ) { pressed ->
                        viewModel.updateControls { it.copy(throttle = if (pressed) 1f else 0f) }
                    }
                }
            }
        }

        // Pause Menu Overlay
        if (uiState.isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianNight.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AbyssalSlate,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(0.88f)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.headlineLarge, color = AmberGold)
                        Text(
                            "${mode.title} • ${vehicle.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { viewModel.togglePause() },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, null)
                            Spacer(Modifier.width(8.dp))
                            Text("RESUME", style = MaterialTheme.typography.labelLarge)
                        }
                        FilledTonalButton(
                            onClick = { viewModel.refuelAndRepair(); viewModel.togglePause() },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.LocalGasStation, null)
                            Spacer(Modifier.width(8.dp))
                            Text("REFUEL & REPAIR", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { viewModel.performSave(1, "Quick Save") },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Save, null)
                            Spacer(Modifier.width(8.dp))
                            Text("SAVE TO SLOT 1", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { viewModel.navigate(AppDestination.MAP) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("MAP", style = MaterialTheme.typography.labelLarge) }
                            OutlinedButton(
                                onClick = { viewModel.navigate(AppDestination.MENU) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("HUB", style = MaterialTheme.typography.labelLarge) }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HudIconPill(
    icon: ImageVector,
    description: String,
    tag: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) AmberGold else ObsidianNight.copy(alpha = 0.72f),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) AmberGold else SteelBorder),
        modifier = Modifier.minimumInteractiveComponentSize().testTag(tag)
    ) {
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = description,
                tint = if (active) ObsidianNight else TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun HoldControlButton(
    icon: ImageVector,
    label: String,
    color: Color,
    contentColor: Color = TextPrimary,
    sizeDp: Int = 62,
    tag: String,
    onPressChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (pressed) color.copy(alpha = 1f) else color.copy(alpha = 0.82f))
            .border(
                width = if (pressed) 2.5.dp else 1.5.dp,
                color = if (pressed) Color.White else SteelBorder,
                shape = CircleShape
            )
            .testTag(tag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressChanged(true)
                        try {
                            awaitRelease()
                        } finally {
                            pressed = false
                            onPressChanged(false)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MiniMapRadar(
    playerX: Float,
    playerY: Float,
    world: ProceduralWorldGenerator,
    traffic: List<com.example.engine.physics.TrafficAgent>,
    carryingLoot: Boolean,
    safehouseX: Float,
    safehouseY: Float,
    targetX: Float?,
    targetY: Float?,
    radarSizeDp: Int = 102,
    radarRange: Float = 2200f,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianNight.copy(alpha = 0.84f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, SteelBorder),
        modifier = Modifier.size(radarSizeDp.dp).testTag("hud_minimap")
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val scale = size.width / (radarRange * 2f)
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f

            fun mapX(wx: Float) = cx + (wx - playerX) * scale
            fun mapY(wy: Float) = cy + (wy - playerY) * scale

            // Background chunk biome grid around player
            val chunkSize = ProceduralWorldGenerator.CHUNK_SIZE
            val minCx = kotlin.math.floor((playerX - radarRange) / chunkSize).toInt()
            val maxCx = kotlin.math.floor((playerX + radarRange) / chunkSize).toInt()
            val minCy = kotlin.math.floor((playerY - radarRange) / chunkSize).toInt()
            val maxCy = kotlin.math.floor((playerY + radarRange) / chunkSize).toInt()
            for (gcx in minCx..maxCx) {
                for (gcy in minCy..maxCy) {
                    val tx = gcx * chunkSize
                    val ty = gcy * chunkSize
                    val overlapsCore = tx + chunkSize > -2200f && tx < 2200f && ty + chunkSize > -2200f && ty < 2200f
                    val col = if (overlapsCore) {
                        Color(0xFF23382C)
                    } else when (world.chunkBiomeAt(gcx, gcy)) {
                        BiomeType.DEEP_OCEAN, BiomeType.CORAL_REEF -> Color(0xFF0E5363)
                        BiomeType.DESERT -> Color(0xFF7D5D38)
                        BiomeType.CITY -> Color(0xFF334155)
                        BiomeType.MOUNTAIN -> Color(0xFF475569)
                        else -> Color(0xFF23382C)
                    }
                    drawRect(col, topLeft = Offset(mapX(tx), mapY(ty)), size = androidx.compose.ui.geometry.Size(chunkSize * scale + 0.5f, chunkSize * scale + 0.5f))
                }
            }

            // Core desert + south ocean overlay
            drawRect(
                Color(0xFF7D5D38),
                topLeft = Offset(mapX(ProceduralWorldGenerator.DESERT_MIN_X), mapY(ProceduralWorldGenerator.DESERT_MIN_Y)),
                size = androidx.compose.ui.geometry.Size(
                    (ProceduralWorldGenerator.DESERT_MAX_X - ProceduralWorldGenerator.DESERT_MIN_X) * scale,
                    (ProceduralWorldGenerator.DESERT_MAX_Y - ProceduralWorldGenerator.DESERT_MIN_Y) * scale
                )
            )
            drawRect(
                Color(0xFF0E6070),
                topLeft = Offset(mapX(-2200f), mapY(ProceduralWorldGenerator.SHORELINE_Y)),
                size = androidx.compose.ui.geometry.Size(4400f * scale, (2200f - ProceduralWorldGenerator.SHORELINE_Y) * scale)
            )

            // Roads (infinite streamed)
            for (r in world.getRoadsNear(playerX, playerY, radarRange)) {
                drawLine(
                    color = if (r.isHighway) Color(0xFFB48C4E) else Color(0xFF64748B),
                    start = Offset(mapX(r.x1), mapY(r.y1)),
                    end = Offset(mapX(r.x2), mapY(r.y2)),
                    strokeWidth = if (r.isHighway) 2.0f else 1.2f
                )
            }
            // Gas stations
            for (g in world.getGasStationsNear(playerX, playerY, radarRange)) {
                drawCircle(TealHorizon, 2.2f, Offset(mapX(g.x), mapY(g.y)))
            }
            // Banks (gold markers)
            for (b in world.getBanksNear(playerX, playerY, radarRange)) {
                drawCircle(AmberGold, 3.6f, Offset(mapX(b.x), mapY(b.y)))
            }
            // Safehouses
            for (h in world.getSafehousesNear(playerX, playerY, radarRange)) {
                drawCircle(EmeraldVerified, if (carryingLoot) 4.2f else 2.8f, Offset(mapX(h.x), mapY(h.y)))
            }
            // Live armored bank trucks & chasing police
            for (t in traffic) {
                if (t.isBankTruck && t.lootValue > 0) {
                    drawCircle(Color(0xFFFFD54F), 3.0f, Offset(mapX(t.x), mapY(t.y)))
                } else if (t.isChasing) {
                    drawCircle(SignalCoral, 2.6f, Offset(mapX(t.x), mapY(t.y)))
                }
            }
            if (carryingLoot) {
                drawCircle(EmeraldVerified, 4.5f, Offset(mapX(safehouseX), mapY(safehouseY)))
            }
            if (targetX != null && targetY != null) {
                drawCircle(SignalCoral, 4f, Offset(mapX(targetX), mapY(targetY)))
            }
            // Player pinned at center of infinite radar
            drawCircle(Color.White, 4.0f, Offset(cx, cy))
        }
    }
}

fun formatTime(hours: Float): String {
    val h = ((hours.toInt() % 24) + 24) % 24
    val m = ((abs(hours - hours.toInt()) * 60f).toInt()).coerceIn(0, 59)
    return "%02d:%02d".format(h, m)
}
