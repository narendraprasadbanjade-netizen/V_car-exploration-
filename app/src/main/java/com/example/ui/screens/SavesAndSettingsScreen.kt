package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.core.QualityPreset
import com.example.ui.GameUiState
import com.example.ui.GameViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SavesAndSettingsScreen(
    uiState: GameUiState,
    viewModel: GameViewModel,
    contentPadding: PaddingValues
) {
    val s = uiState.settings
    val dateFmt = SimpleDateFormat("MMM d, HH:mm", Locale.US)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("SAVES & SETTINGS", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text("Local SQLite Offline Saves • ${uiState.backupCount} backups • No Sign-In Required", style = MaterialTheme.typography.labelSmall, color = TealHorizon)
        }

        // Manual Save Slots
        item {
            Text("SAVE SLOTS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        }

        items((0..3).toList()) { slotId ->
            val slot = uiState.saveSlots.find { it.slotId == slotId }
            val slotLabel = if (slotId == 0) "Autosave Slot" else "Manual Slot $slotId"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SteelSurface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (slot?.isCorrupted == true) SignalCoral else SteelBorder
                ),
                modifier = Modifier.fillMaxWidth().testTag("save_slot_$slotId")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(slotLabel, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            if (slot != null) {
                                Text(
                                    "${dateFmt.format(Date(slot.timestampMs))} • ${slot.credits} CR • ${"%.1f".format(slot.odometerKm)} km",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    "SHA-256: ${slot.sha256Checksum} " + if (slot.isCorrupted) "(CORRUPT)" else "(VERIFIED)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (slot.isCorrupted) SignalCoral else EmeraldVerified
                                )
                            } else {
                                Text("Empty Slot", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                        if (slotId > 0) {
                            OutlinedButton(
                                onClick = { viewModel.performSave(slotId, slotLabel) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("SAVE", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    if (slot != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (slot.isCorrupted) {
                                Button(
                                    onClick = { viewModel.recoverSlot(slotId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified, contentColor = ObsidianNight),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("RECOVER BACKUP", style = MaterialTheme.typography.labelLarge)
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.loadSlot(slot) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianNight),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("LOAD", style = MaterialTheme.typography.labelLarge) }
                                OutlinedButton(
                                    onClick = { viewModel.verifySlot(slot) },
                                    modifier = Modifier.height(48.dp)
                                ) { Text("VERIFY", style = MaterialTheme.typography.labelSmall) }
                                OutlinedButton(
                                    onClick = { viewModel.testCorruption(slotId) },
                                    modifier = Modifier.height(48.dp)
                                ) { Text("TEST", style = MaterialTheme.typography.labelSmall, color = SignalCoral) }
                            }
                            IconButton(onClick = { viewModel.deleteSlot(slotId) }) {
                                Icon(Icons.Default.DeleteOutline, "Delete slot", tint = TextMuted)
                            }
                        }
                    }
                }
            }
        }

        // Graphics Quality Presets
        item {
            Spacer(Modifier.height(4.dp))
            Text("GRAPHICS QUALITY PRESET", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                QualityPreset.entries.forEach { preset ->
                    val selected = s.qualityPresetName == preset.name
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateSettings { it.copy(qualityPresetName = preset.name) } },
                        label = { Text(preset.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Audio Settings
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SteelSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, SteelBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AUDIO MIXER (REAL-TIME PCM SOUNDTRACK + SFX)", style = MaterialTheme.typography.labelLarge, color = TealHorizon)
                    SliderRow("Master", s.masterVolume) { v -> viewModel.updateSettings { it.copy(masterVolume = v) } }
                    SliderRow("Music Track", s.musicVolume) { v -> viewModel.updateSettings { it.copy(musicVolume = v) } }
                    SliderRow("Engine RPM", s.engineVolume) { v -> viewModel.updateSettings { it.copy(engineVolume = v) } }
                    SliderRow("Ocean & Rain", s.ambientVolume) { v -> viewModel.updateSettings { it.copy(ambientVolume = v) } }
                    SliderRow("SFX & Siren", s.sfxVolume) { v -> viewModel.updateSettings { it.copy(sfxVolume = v) } }
                }
            }
        }

        // Simulation Toggles
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SteelSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, SteelBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SIMULATION & HUD", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                    SwitchRow("Performance Monitor (FPS / LOD)", s.showPerfMonitor) { on ->
                        viewModel.updateSettings { it.copy(showPerfMonitor = on) }
                    }
                    SwitchRow("Autosave Every 25s", s.autosaveEnabled) { on ->
                        viewModel.updateSettings { it.copy(autosaveEnabled = on) }
                    }
                    SwitchRow("Dynamic Day / Night Cycle", s.autoTimeCycle) { on ->
                        viewModel.updateSettings { it.copy(autoTimeCycle = on) }
                    }
                    SliderRow("Traffic Density", s.trafficDensity, 0.4f..1.6f) { v ->
                        viewModel.updateSettings { it.copy(trafficDensity = v) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float> = 0f..1f, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.width(108.dp))
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f))
        Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(40.dp))
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
