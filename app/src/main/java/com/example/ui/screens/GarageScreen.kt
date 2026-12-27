package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.core.*
import com.example.ui.GameUiState
import com.example.ui.GameViewModel
import com.example.ui.theme.*

@Composable
fun GarageScreen(
    uiState: GameUiState,
    viewModel: GameViewModel,
    contentPadding: PaddingValues
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Vehicles, 1 = Aquatic
    val selectedVehicleId = uiState.settings.selectedVehicleId
    val selectedAquaticId = uiState.settings.selectedAquaticId
    val paintHex = uiState.settings.selectedPaintHex

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("GARAGE & HANGAR", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("6 Vehicle Classes • 3 Aquatic Characters", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AmberGold.copy(alpha = 0.16f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        "${uiState.settings.credits} CR",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("VEHICLES (6)") },
                    leadingIcon = { Icon(Icons.Default.DirectionsCar, null, Modifier.size(18.dp)) }
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("AQUATIC (3)") },
                    leadingIcon = { Icon(Icons.Default.Water, null, Modifier.size(18.dp)) }
                )
            }
        }

        if (tab == 0) {
            // Paint Swatches
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PAINT FINISH", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(Catalog.paintSwatches) { hex ->
                            val selected = hex == paintHex
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else SteelBorder, CircleShape)
                                    .clickable { viewModel.setVehiclePaint(hex) }
                            )
                        }
                    }
                }
            }

            items(Catalog.vehicles) { spec ->
                val ownership = uiState.vehicles.find { it.vehicleId == spec.id }
                val unlocked = ownership?.unlocked == true || spec.costCredits == 0
                val isEquipped = selectedVehicleId == spec.id
                val previewColor = if (isEquipped) paintHex else (ownership?.paintColorHex ?: spec.defaultColorHex)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SteelSurface,
                    border = androidx.compose.foundation.BorderStroke(
                        if (isEquipped) 2.dp else 1.dp,
                        if (isEquipped) AmberGold else SteelBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("garage_veh_${spec.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Vehicle silhouette preview Canvas
                            Canvas(
                                modifier = Modifier
                                    .size(width = 96.dp, height = 56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianNight)
                            ) {
                                val w = (spec.length / 80f) * size.width * 0.85f
                                val h = (spec.width / 32f) * size.height * 0.62f
                                val ox = (size.width - w) * 0.5f
                                val oy = (size.height - h) * 0.5f
                                drawRoundRect(Color(previewColor), Offset(ox, oy), Size(w, h), CornerRadius(10f, 10f))
                                drawRoundRect(Color(0xFF0F172A), Offset(ox + w * 0.28f, oy + h * 0.18f), Size(w * 0.45f, h * 0.64f), CornerRadius(6f, 6f))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text("${spec.category} • ${spec.massKg} kg • ${spec.fuelCapacity.toInt()}L Tank", style = MaterialTheme.typography.labelSmall, color = TealHorizon)
                                Text(spec.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
                            }
                        }

                        // Physics Spec Bars
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatBar("TOP SPEED", spec.maxSpeed / 430f, AmberGold)
                            StatBar("ACCEL", spec.acceleration / 350f, TealHorizon)
                            StatBar("GRIP", spec.grip, EmeraldVerified)
                            StatBar("SUSPENSION", spec.suspensionStiffness, SkyInfo)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.selectOrPurchaseVehicle(spec) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isEquipped) EmeraldVerified else if (unlocked) AmberGold else SteelSurfaceHigh,
                                    contentColor = if (unlocked || isEquipped) ObsidianNight else TextPrimary
                                ),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(
                                    when {
                                        isEquipped -> "EQUIPPED"
                                        unlocked -> "EQUIP"
                                        else -> "BUY ${spec.costCredits} CR"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (unlocked) {
                                OutlinedButton(
                                    onClick = { viewModel.maintainVehicle(spec.id) },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Build, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("SERVICE", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(Catalog.aquaticCharacters) { aq ->
                val equipped = selectedAquaticId == aq.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SteelSurface,
                    border = androidx.compose.foundation.BorderStroke(
                        if (equipped) 2.dp else 1.dp,
                        if (equipped) TealHorizon else SteelBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Canvas(
                                modifier = Modifier
                                    .size(width = 88.dp, height = 54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF072D3C))
                            ) {
                                drawOval(Color(aq.primaryColorHex), Offset(22f, 16f), Size(44f, 22f))
                                drawCircle(Color(aq.accentColorHex), 5f, Offset(56f, 25f))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(aq.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text("${aq.category} • O₂ ${aq.maxOxygen.toInt()}s", style = MaterialTheme.typography.labelSmall, color = TealHorizon)
                                Text(aq.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        StatBar("SWIM SPEED", aq.swimSpeed / 200f, TealHorizon)
                        StatBar("BOOST", aq.boostSpeed / 320f, AmberGold)
                        StatBar("BUOYANCY", aq.buoyancy.coerceIn(0.1f, 1f), SkyInfo)
                        Button(
                            onClick = { viewModel.selectAquatic(aq) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (equipped) EmeraldVerified else TealHorizon,
                                contentColor = ObsidianNight
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(if (equipped) "ACTIVE SWIMMER" else "SELECT SWIMMER", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.width(78.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            color = color,
            trackColor = ObsidianNight,
            modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
        )
    }
}
