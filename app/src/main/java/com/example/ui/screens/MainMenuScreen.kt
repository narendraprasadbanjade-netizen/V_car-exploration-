package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.core.*
import com.example.ui.GameUiState
import com.example.ui.GameViewModel
import com.example.ui.theme.*

@Composable
fun MainMenuScreen(
    uiState: GameUiState,
    viewModel: GameViewModel,
    contentPadding: PaddingValues
) {
    val ownedCount = uiState.vehicles.count { it.unlocked }
    val clearedCount = uiState.missions.count { it.completed }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .padding(contentPadding),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_world) else null
                AsyncImage(
                    model = R.drawable.img_hero_world,
                    contentDescription = "Wild World golden hour continent panorama",
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Dark horizon scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianNight.copy(alpha = 0.2f),
                                    ObsidianNight.copy(alpha = 0.55f),
                                    ObsidianNight
                                )
                            )
                        )
                )

                // Title & CTAs
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "BEYOND THE ROADS • ANDROID EDITION",
                        style = MaterialTheme.typography.labelMedium,
                        color = TealHorizon
                    )
                    Text(
                        text = "WILD WORLD",
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.launchMode(GameMode.FREE_ROAM) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("menu_play_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, null)
                            Spacer(Modifier.width(6.dp))
                            Text("NEW ROAM", style = MaterialTheme.typography.labelLarge)
                        }
                        FilledTonalButton(
                            onClick = { viewModel.continueGame() },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SteelSurfaceHigh.copy(alpha = 0.9f),
                                contentColor = TextPrimary,
                                disabledContainerColor = SteelSurface,
                                disabledContentColor = TextMuted
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("menu_continue_button")
                        ) {
                            Icon(Icons.Default.FastForward, null)
                            Spacer(Modifier.width(6.dp))
                            Text("CONTINUE", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Player Telemetry Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryChip(
                    label = "CREDITS",
                    value = "${uiState.settings.credits}",
                    accent = AmberGold,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "VEHICLES",
                    value = "$ownedCount/${Catalog.vehicles.size}",
                    accent = TealHorizon,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "MISSIONS",
                    value = "$clearedCount/${MissionCatalog.all.size}",
                    accent = EmeraldVerified,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "SAVES",
                    value = "${uiState.saveSlots.size}",
                    accent = SkyInfo,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section Header: Game Modes
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("GAME MODES", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("6 PLAYABLE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }

        // Featured Visual Mode Cards
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeaturedModeCard(
                    mode = GameMode.FREE_ROAM,
                    drawableRes = R.drawable.img_mode_highlands,
                    accent = AmberGold,
                    tag = "mode_free_roam",
                    onClick = { viewModel.launchMode(GameMode.FREE_ROAM) }
                )
                FeaturedModeCard(
                    mode = GameMode.CITY_LIFE,
                    drawableRes = R.drawable.img_mode_city,
                    accent = SkyInfo,
                    tag = "mode_city_life",
                    onClick = { viewModel.launchMode(GameMode.CITY_LIFE) }
                )
                FeaturedModeCard(
                    mode = GameMode.AQUATIC_ADVENTURE,
                    drawableRes = R.drawable.img_mode_aquatic,
                    accent = TealHorizon,
                    tag = "mode_aquatic",
                    onClick = { viewModel.launchMode(GameMode.AQUATIC_ADVENTURE) }
                )
            }
        }

        // Compact Mode Cards
        items(listOf(GameMode.ENDLESS_ROADS, GameMode.MISSIONS, GameMode.SANDBOX)) { mode ->
            val icon = when (mode) {
                GameMode.ENDLESS_ROADS -> Icons.Default.AddRoad
                GameMode.MISSIONS -> Icons.Default.Flag
                else -> Icons.Default.Tune
            }
            val accent = when (mode) {
                GameMode.ENDLESS_ROADS -> AmberGold
                GameMode.MISSIONS -> EmeraldVerified
                else -> SignalCoral
            }
            CompactModeRow(
                mode = mode,
                icon = icon,
                accent = accent,
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = {
                    if (mode == GameMode.MISSIONS) viewModel.navigate(AppDestination.MISSIONS)
                    else viewModel.launchMode(mode)
                }
            )
        }

        // Quick Studio Navigation Tiles
        item {
            Text(
                "WORLD & STUDIO",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickTile("World Map", Icons.Default.Map, TealHorizon, Modifier.weight(1f)) {
                    viewModel.navigate(AppDestination.MAP)
                }
                QuickTile("Garage", Icons.Default.Garage, AmberGold, Modifier.weight(1f)) {
                    viewModel.navigate(AppDestination.GARAGE)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickTile("Saves & Config", Icons.Default.Save, SkyInfo, Modifier.weight(1f)) {
                    viewModel.navigate(AppDestination.SAVES)
                }
                QuickTile("Studio Pipeline", Icons.Default.Architecture, EmeraldVerified, Modifier.weight(1f)) {
                    viewModel.navigate(AppDestination.STUDIO)
                }
            }
        }
    }
}

@Composable
private fun TelemetryChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SteelSurface)
            .border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun FeaturedModeCard(
    mode: GameMode,
    drawableRes: Int,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    val preview = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = SteelSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, SteelBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .testTag(tag)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = drawableRes,
                contentDescription = mode.title,
                placeholder = preview,
                error = preview,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(ObsidianNight.copy(alpha = 0.9f), ObsidianNight.copy(alpha = 0.55f), Color.Transparent)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(16.dp)
                    .fillMaxWidth(0.76f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(mode.subtitle.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                Text(mode.title, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text(mode.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent,
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Launch ${mode.title}", tint = ObsidianNight, modifier = Modifier.padding(6.dp).size(22.dp))
            }
        }
    }
}

@Composable
private fun CompactModeRow(
    mode: GameMode,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SteelSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, SteelBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(mode.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(mode.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
            }
            Icon(Icons.Default.ChevronRight, null, tint = TextMuted)
        }
    }
}

@Composable
private fun QuickTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SteelSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, SteelBorder),
        modifier = modifier.height(64.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
    }
}
