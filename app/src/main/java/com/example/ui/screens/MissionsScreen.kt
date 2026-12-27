package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.core.MissionCatalog
import com.example.ui.GameUiState
import com.example.ui.GameViewModel
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun MissionsScreen(
    uiState: GameUiState,
    viewModel: GameViewModel,
    contentPadding: PaddingValues
) {
    var filterAquatic by remember { mutableStateOf<Boolean?>(null) }
    val filtered = MissionCatalog.all.filter { filterAquatic == null || it.isAquatic == filterAquatic }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("MISSIONS", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text("${uiState.missions.count { it.completed }}/${MissionCatalog.all.size} Completed • Earn Credits to unlock vehicles", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filterAquatic == null, onClick = { filterAquatic = null }, label = { Text("ALL") })
                FilterChip(selected = filterAquatic == false, onClick = { filterAquatic = false }, label = { Text("LAND") })
                FilterChip(selected = filterAquatic == true, onClick = { filterAquatic = true }, label = { Text("AQUATIC") })
            }
        }
        items(filtered) { mission ->
            val progress = uiState.missions.find { it.missionId == mission.id }
            val completed = progress?.completed == true
            val accent = when (mission.difficulty) {
                "Easy" -> EmeraldVerified
                "Medium" -> AmberGold
                "Hard" -> SignalCoral
                else -> TealHorizon
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SteelSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, if (completed) EmeraldVerified.copy(alpha = 0.6f) else SteelBorder),
                modifier = Modifier.fillMaxWidth().testTag("mission_${mission.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (mission.isAquatic) Icons.Default.Water else Icons.Default.Flag,
                                null,
                                tint = if (mission.isAquatic) TealHorizon else AmberGold
                            )
                            Text(mission.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                if (completed) "CLEARED" else mission.difficulty.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (completed) EmeraldVerified else accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(mission.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${mission.biomeLabel} • ${mission.timeLimitSec}s • +${mission.rewardCredits} CR" +
                                (progress?.bestTimeSec?.let { " • Best ${it.roundToInt()}s" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Button(
                            onClick = { viewModel.launchMode(mission.mode, mission) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianNight),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("PLAY", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
