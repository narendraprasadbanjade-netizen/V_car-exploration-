package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.core.BiomeType
import com.example.engine.world.BuildingKind
import com.example.engine.world.ProceduralWorldGenerator
import com.example.ui.GameUiState
import com.example.ui.GameViewModel
import com.example.ui.theme.*

@Composable
fun WorldMapScreen(
    uiState: GameUiState,
    viewModel: GameViewModel,
    contentPadding: PaddingValues
) {
    val world = viewModel.engine.world
    val snap = uiState.snapshot
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("INFINITE WORLD MAP", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text(
                    "One seamless world • (${snap.player.x.toInt()}, ${snap.player.y.toInt()}) • ${world.cachedChunkCount} chunks cached",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            TextButton(onClick = { zoom = 1f; pan = Offset.Zero }) {
                Text("RESET", color = AmberGold)
            }
        }

        // Interactive Full Island Map Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF1A2B24))
                .border(1.5.dp, SteelBorder, RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    detectTransformGestures { _, panChange, zoomChange, _ ->
                        zoom = (zoom * zoomChange).coerceIn(0.32f, 3.6f)
                        pan += panChange
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseScale = minOf(size.width, size.height) / (ProceduralWorldGenerator.WORLD_HALF_SIZE * 2.02f)
                val s = baseScale * zoom
                // Center map view on player + user pan offset so you can scroll infinitely!
                val centerWX = snap.player.x - pan.x / s
                val centerWY = snap.player.y - pan.y / s
                val viewRadius = (maxOf(size.width, size.height) * 0.65f) / s
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                fun sx(wx: Float) = cx + (wx - centerWX) * s
                fun sy(wy: Float) = cy + (wy - centerWY) * s

                // Infinite streamed biome chunks across the visible viewport
                val chunkSize = ProceduralWorldGenerator.CHUNK_SIZE
                val minCx = kotlin.math.floor((centerWX - viewRadius) / chunkSize).toInt()
                val maxCx = kotlin.math.floor((centerWX + viewRadius) / chunkSize).toInt()
                val minCy = kotlin.math.floor((centerWY - viewRadius) / chunkSize).toInt()
                val maxCy = kotlin.math.floor((centerWY + viewRadius) / chunkSize).toInt()
                for (gcx in minCx..maxCx) {
                    for (gcy in minCy..maxCy) {
                        val tx = gcx * chunkSize
                        val ty = gcy * chunkSize
                        val overlapsCore = tx + chunkSize > -2200f && tx < 2200f && ty + chunkSize > -2200f && ty < 2200f
                        if (overlapsCore) continue
                        val cCol = when (world.chunkBiomeAt(gcx, gcy)) {
                            BiomeType.DEEP_OCEAN -> Color(0xFF0A3D4D)
                            BiomeType.CORAL_REEF -> Color(0xFF0E6070)
                            BiomeType.BEACH -> Color(0xFFCBB182)
                            BiomeType.DESERT -> Color(0xFF9C7244)
                            BiomeType.CITY -> Color(0xFF334155)
                            BiomeType.MOUNTAIN -> Color(0xFF475569)
                            BiomeType.FOREST -> Color(0xFF1F3B2B)
                            else -> Color(0xFF284632)
                        }
                        drawRect(cCol, Offset(sx(tx), sy(ty)), Size(chunkSize * s + 1f, chunkSize * s + 1f))
                    }
                }

                // Core hub highlights
                drawRect(Color(0xFF3E4E56), Offset(sx(-2200f), sy(-2200f)), Size(4400f * s, 1750f * s))
                drawRect(
                    Color(0xFF9C7244),
                    Offset(sx(ProceduralWorldGenerator.DESERT_MIN_X), sy(ProceduralWorldGenerator.DESERT_MIN_Y)),
                    Size(
                        (ProceduralWorldGenerator.DESERT_MAX_X - ProceduralWorldGenerator.DESERT_MIN_X) * s,
                        (ProceduralWorldGenerator.DESERT_MAX_Y - ProceduralWorldGenerator.DESERT_MIN_Y) * s
                    )
                )
                drawRect(Color(0xFFCBB182), Offset(sx(-2200f), sy(ProceduralWorldGenerator.SHORELINE_Y - 90f)), Size(4400f * s, 100f * s))
                drawRect(Color(0xFF0E6070), Offset(sx(-2200f), sy(ProceduralWorldGenerator.SHORELINE_Y)), Size(4400f * s, 1440f * s))
                drawCircle(Color(0xFF1A9CA0), world.lakeRadius * s, Offset(sx(world.lakeCenterX), sy(world.lakeCenterY)))
                drawRect(
                    Color(0xFF334155),
                    Offset(sx(ProceduralWorldGenerator.CITY_MIN_X), sy(ProceduralWorldGenerator.CITY_MIN_Y)),
                    Size((ProceduralWorldGenerator.CITY_MAX_X - ProceduralWorldGenerator.CITY_MIN_X) * s, (ProceduralWorldGenerator.CITY_MAX_Y - ProceduralWorldGenerator.CITY_MIN_Y) * s)
                )

                // Coral Reefs (infinite streamed)
                for (r in world.getReefsNear(centerWX, centerWY, viewRadius)) {
                    drawCircle(TealHorizon.copy(alpha = 0.25f), r.radius * s, Offset(sx(r.x), sy(r.y)))
                }

                // Roads & Endless Highway Network
                for (r in world.getRoadsNear(centerWX, centerWY, viewRadius)) {
                    drawLine(
                        color = if (r.isHighway) AmberGold.copy(alpha = 0.92f) else Color(0xFF94A3B8),
                        start = Offset(sx(r.x1), sy(r.y1)),
                        end = Offset(sx(r.x2), sy(r.y2)),
                        strokeWidth = if (r.isHighway) 3.4f else 1.8f
                    )
                }

                // Subtle footprints for random generated structures when zoomed in
                if (zoom > 0.65f) {
                    for (b in world.getBuildingsNear(centerWX, centerWY, viewRadius)) {
                        if (b.kind == BuildingKind.BANK || b.kind == BuildingKind.SAFEHOUSE || b.kind == BuildingKind.GAS_STATION) continue
                        drawRect(
                            Color.White.copy(alpha = 0.16f),
                            Offset(sx(b.x - b.width * 0.5f), sy(b.y - b.height * 0.5f)),
                            Size(maxOf(2.5f, b.width * s), maxOf(2.5f, b.height * s))
                        )
                    }
                }

                // Live traffic, armored bank trucks & police cruisers
                for (t in snap.traffic) {
                    when {
                        t.isBankTruck && t.lootValue > 0 -> {
                            drawCircle(Color(0xFFFFD54F), 6.5f, Offset(sx(t.x), sy(t.y)))
                            drawCircle(Color.Black, 6.5f, Offset(sx(t.x), sy(t.y)), style = Stroke(1.5f))
                        }
                        t.isEmergency -> {
                            drawCircle(if (t.isChasing) SignalCoral else Color(0xFF3B82F6), 3.8f, Offset(sx(t.x), sy(t.y)))
                        }
                        else -> {
                            drawCircle(Color.White.copy(alpha = 0.35f), 1.8f, Offset(sx(t.x), sy(t.y)))
                        }
                    }
                }

                // Banks (gold square)
                for (b in world.getBanksNear(centerWX, centerWY, viewRadius)) {
                    val bx = sx(b.x)
                    val by = sy(b.y)
                    drawRect(AmberGold, Offset(bx - 6.5f, by - 6.5f), Size(13f, 13f))
                    drawRect(Color.Black, Offset(bx - 6.5f, by - 6.5f), Size(13f, 13f), style = Stroke(1.5f))
                }

                // Safehouses (emerald circle)
                for (h in world.getSafehousesNear(centerWX, centerWY, viewRadius)) {
                    drawCircle(EmeraldVerified, 6.0f, Offset(sx(h.x), sy(h.y)))
                }

                // Gas Stations
                for (g in world.getGasStationsNear(centerWX, centerWY, viewRadius)) {
                    drawCircle(TealHorizon, 4.2f, Offset(sx(g.x), sy(g.y)))
                }

                // Core + Procedural Infinite Sector Labels
                val labelPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(220, 241, 245, 249)
                    textSize = 20f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                    isFakeBoldText = true
                    setShadowLayer(4f, 0f, 1f, android.graphics.Color.BLACK)
                }
                for (d in world.getDistrictLabelsNear(centerWX, centerWY, viewRadius)) {
                    drawContext.canvas.nativeCanvas.drawText(d.name, sx(d.x), sy(d.y), labelPaint)
                }

                // Active mission target
                snap.activeMission?.let { ms ->
                    drawCircle(SignalCoral, 10f, Offset(sx(ms.mission.targetX), sy(ms.mission.targetY)), style = Stroke(2.5f))
                }

                // Player marker
                drawCircle(Color.White, 6.5f, Offset(sx(snap.player.x), sy(snap.player.y)))
                drawCircle(AmberGold, 11.5f, Offset(sx(snap.player.x), sy(snap.player.y)), style = Stroke(2.2f))
            }

            // Legend
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianNight.copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("● You", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                Text("■ Bank", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                Text("● Van $", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFD54F))
                Text("● Hideout", style = MaterialTheme.typography.labelSmall, color = EmeraldVerified)
                Text("● Fuel", style = MaterialTheme.typography.labelSmall, color = TealHorizon)
            }
        }

        Text("FAST TRAVEL LOCATIONS (${world.pois.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary)

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(world.pois) { poi ->
                Surface(
                    onClick = {
                        viewModel.fastTravel(poi.x, poi.y, isAquatic = poi.category == "Aquatic")
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = SteelSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier.fillMaxWidth().testTag("poi_${poi.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = when (poi.category) {
                                "Bank" -> Icons.Default.AccountBalance
                                "Safehouse" -> Icons.Default.Home
                                "Fuel" -> Icons.Default.LocalGasStation
                                "Aquatic" -> Icons.Default.Water
                                "Mountain" -> Icons.Default.Terrain
                                "Shopping" -> Icons.Default.ShoppingBag
                                else -> Icons.Default.LocationOn
                            },
                            contentDescription = null,
                            tint = when (poi.category) {
                                "Bank" -> AmberGold
                                "Safehouse" -> EmeraldVerified
                                "Aquatic", "Fuel" -> TealHorizon
                                else -> TextPrimary
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(poi.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${poi.category} • (${poi.x.toInt()}, ${poi.y.toInt()})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Text("TRAVEL", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                    }
                }
            }
        }
    }
}
