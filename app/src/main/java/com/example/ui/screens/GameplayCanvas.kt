package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.engine.core.*
import com.example.engine.physics.SimulationSnapshot
import com.example.engine.world.BuildingKind
import com.example.engine.world.ProceduralWorldGenerator
import kotlin.math.*

@Composable
fun GameplayCanvas(
    snapshot: SimulationSnapshot,
    world: ProceduralWorldGenerator,
    mode: GameMode,
    vehicle: VehicleSpec,
    aquatic: AquaticSpec,
    vehicleColorHex: Long,
    cameraMode: CameraMode,
    quality: QualityPreset,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (mode == GameMode.ENDLESS_ROADS) {
            drawEndlessHighway(snapshot, vehicle, vehicleColorHex, cameraMode)
        } else if (cameraMode == CameraMode.COCKPIT && !snapshot.player.isAquatic) {
            drawCockpitPerspective(snapshot, world, vehicle, vehicleColorHex)
        } else {
            drawOpenWorldThirdPerson(snapshot, world, vehicle, aquatic, vehicleColorHex, quality)
        }

        // Drifting cloud shadows for atmospheric depth
        if (!snapshot.player.isAquatic && quality.shadowDetail) {
            drawCloudShadows(snapshot)
        }
        // High-speed peripheral velocity lines
        val speedRatio = if (snapshot.player.isAquatic) 0f else (snapshot.player.speed / vehicle.maxSpeed.coerceAtLeast(1f))
        if (speedRatio > 0.62f && !snapshot.player.isAquatic) {
            drawSpeedLines(snapshot.simTimeSec, ((speedRatio - 0.62f) / 0.38f).coerceIn(0f, 1f))
        }
        // Weather overlay (rain / snow / fog)
        drawWeatherOverlay(snapshot, quality)
        // Day/night atmosphere tint
        drawDayNightTint(snapshot.timeOfDayHours, snapshot.player.isAquatic)
        drawCinematicFinish()
    }
}

private fun DrawScope.drawOpenWorldThirdPerson(
    snap: SimulationSnapshot,
    world: ProceduralWorldGenerator,
    vehicle: VehicleSpec,
    aquatic: AquaticSpec,
    vehicleColorHex: Long,
    quality: QualityPreset
) {
    val p = snap.player
    val speedFactor = (p.speed / vehicle.maxSpeed.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val dynamicZoomOut = if (p.isAquatic) 0f else speedFactor * 0.22f
    val zoom = quality.viewScale * ((if (p.isAquatic) 1.05f else 0.96f) - dynamicZoomOut)
    val cx = size.width * 0.5f
    val cy = size.height * 0.48f

    // Background continent grass/water base
    drawRect(
        color = if (p.isAquatic) Color(0xFF063442) else Color(0xFF23382C)
    )

    withTransform({
        translate(cx, cy + p.suspensionOffset)
        scale(zoom, zoom, Offset.Zero)
        translate(-p.x, -p.y)
    }) {
        // Infinite seamless biome ground tiles around the camera (outside core hub)
        val chunkSize = ProceduralWorldGenerator.CHUNK_SIZE
        val minCx = kotlin.math.floor((p.x - 1350f) / chunkSize).toInt()
        val maxCx = kotlin.math.floor((p.x + 1350f) / chunkSize).toInt()
        val minCy = kotlin.math.floor((p.y - 1350f) / chunkSize).toInt()
        val maxCy = kotlin.math.floor((p.y + 1350f) / chunkSize).toInt()
        for (gcx in minCx..maxCx) {
            for (gcy in minCy..maxCy) {
                val tx = gcx * chunkSize
                val ty = gcy * chunkSize
                val overlapsCore = tx + chunkSize > -2200f && tx < 2200f && ty + chunkSize > -2200f && ty < 2200f
                if (overlapsCore) continue
                val cBiome = world.chunkBiomeAt(gcx, gcy)
                val tileCol = when (cBiome) {
                    BiomeType.DEEP_OCEAN -> Color(0xFF072D3C)
                    BiomeType.CORAL_REEF -> Color(0xFF0E6070)
                    BiomeType.BEACH -> Color(0xFFCBB182)
                    BiomeType.DESERT -> Color(0xFFA27646)
                    BiomeType.CITY -> Color(0xFF2B353F)
                    BiomeType.MOUNTAIN -> Color(0xFF4C5B63)
                    BiomeType.FOREST -> Color(0xFF1F3829)
                    else -> Color(0xFF2A4431)
                }
                drawRect(tileCol, topLeft = Offset(tx - 1f, ty - 1f), size = Size(chunkSize + 2f, chunkSize + 2f))
            }
        }

        // Core hub alpine highland terrain wash
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF5D6B73), Color(0xFF394E40), Color(0xFF23382C)),
                startY = -2200f,
                endY = -300f
            ),
            topLeft = Offset(-2200f, -2200f),
            size = Size(4400f, 1950f)
        )

        // City concrete district pad
        drawRect(
            color = Color(0xFF273138),
            topLeft = Offset(ProceduralWorldGenerator.CITY_MIN_X - 40f, ProceduralWorldGenerator.CITY_MIN_Y - 40f),
            size = Size(
                ProceduralWorldGenerator.CITY_MAX_X - ProceduralWorldGenerator.CITY_MIN_X + 80f,
                ProceduralWorldGenerator.CITY_MAX_Y - ProceduralWorldGenerator.CITY_MIN_Y + 80f
            )
        )

        // Mesa Desert warm sandy plateau (east/north-east)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF9C7244), Color(0xFFB38652), Color(0xFF8A6740)),
                startY = ProceduralWorldGenerator.DESERT_MIN_Y,
                endY = ProceduralWorldGenerator.DESERT_MAX_Y
            ),
            topLeft = Offset(ProceduralWorldGenerator.DESERT_MIN_X, ProceduralWorldGenerator.DESERT_MIN_Y),
            size = Size(
                ProceduralWorldGenerator.DESERT_MAX_X - ProceduralWorldGenerator.DESERT_MIN_X,
                ProceduralWorldGenerator.DESERT_MAX_Y - ProceduralWorldGenerator.DESERT_MIN_Y
            )
        )

        // Desert Airfield runway markings
        drawLine(
            color = Color.White.copy(alpha = 0.72f),
            start = Offset(ProceduralWorldGenerator.AIRFIELD_X1 + 40f, ProceduralWorldGenerator.AIRFIELD_Y),
            end = Offset(ProceduralWorldGenerator.AIRFIELD_X2 - 40f, ProceduralWorldGenerator.AIRFIELD_Y),
            strokeWidth = 5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 22f), 0f)
        )

        // Beach sand strip
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF314635), Color(0xFFCBB182), Color(0xFFE0C89B)),
                startY = ProceduralWorldGenerator.SHORELINE_Y - 120f,
                endY = ProceduralWorldGenerator.SHORELINE_Y + 12f
            ),
            topLeft = Offset(-2000f, ProceduralWorldGenerator.SHORELINE_Y - 120f),
            size = Size(4000f, 140f)
        )

        // Ocean & Coral Reef depth gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF198A92), Color(0xFF0E5E70), Color(0xFF072D3C)),
                startY = ProceduralWorldGenerator.SHORELINE_Y,
                endY = 2000f
            ),
            topLeft = Offset(-2000f, ProceduralWorldGenerator.SHORELINE_Y),
            size = Size(4000f, 1400f)
        )

        // Animated shoreline foam wave
        val waveShift = sin(snap.simTimeSec * 2.1f) * 8f
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(-2000f, ProceduralWorldGenerator.SHORELINE_Y + waveShift),
            end = Offset(2000f, ProceduralWorldGenerator.SHORELINE_Y + waveShift),
            strokeWidth = 6f
        )

        // Underwater ocean current ribbons & caustic sunlight shimmer
        if (p.y > 420f) {
            for (i in -6..6) {
                val ry = ProceduralWorldGenerator.SHORELINE_Y + 120f + ((i + 6) * 80f)
                val rxShift = (snap.simTimeSec * 42f + i * 70f) % 400f
                drawLine(
                    color = Color(0xFF2EE6D6).copy(alpha = 0.22f),
                    start = Offset(p.x - 500f + rxShift, ry),
                    end = Offset(p.x - 360f + rxShift, ry + sin(snap.simTimeSec + i) * 12f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
            if (quality.shadowDetail) {
                for (c in 0..7) {
                    val cxCaustic = p.x - 420f + ((c * 145f + sin(snap.simTimeSec * 0.7f + c) * 55f) % 880f)
                    val cyCaustic = ProceduralWorldGenerator.SHORELINE_Y + 80f + (c * 110f)
                    drawOval(
                        color = Color(0xFFB5FFF8).copy(alpha = 0.08f + 0.05f * sin(snap.simTimeSec * 1.6f + c)),
                        topLeft = Offset(cxCaustic, cyCaustic),
                        size = Size(130f, 34f)
                    )
                }
            }
        }

        // Coral reefs (streamed across core + infinite ocean chunks)
        for (reef in world.getReefsNear(p.x, p.y, 1100f)) {
            val col = when (reef.hueIndex) {
                0 -> Color(0xFF2EE6D6)
                1 -> Color(0xFFFF7F66)
                2 -> Color(0xFF38BDF8)
                else -> Color(0xFFFBBF24)
            }
            drawCircle(col.copy(alpha = 0.25f), reef.radius * 1.15f, Offset(reef.x, reef.y))
            drawCircle(col.copy(alpha = 0.48f), reef.radius * 0.65f, Offset(reef.x, reef.y))
        }

        // Emerald alpine lake
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0E6E78), Color(0xFF1A9CA0), Color(0xFFC8B48A)),
                center = Offset(world.lakeCenterX, world.lakeCenterY),
                radius = world.lakeRadius + 16f
            ),
            radius = world.lakeRadius + 16f,
            center = Offset(world.lakeCenterX, world.lakeCenterY)
        )

        // Procedural road network (core + infinite highway chunks)
        for (r in world.getRoadsNear(p.x, p.y, 1300f)) {
            // Sidewalk / shoulder
            drawLine(
                color = if (r.isBridge) Color(0xFF64748B) else Color(0xFF475569),
                start = Offset(r.x1, r.y1),
                end = Offset(r.x2, r.y2),
                strokeWidth = r.width + 14f,
                cap = StrokeCap.Round
            )
            // Asphalt deck
            drawLine(
                color = if (snap.weather == WeatherType.RAIN || snap.weather == WeatherType.STORM) Color(0xFF1E242B) else Color(0xFF2A3138),
                start = Offset(r.x1, r.y1),
                end = Offset(r.x2, r.y2),
                strokeWidth = r.width,
                cap = StrokeCap.Round
            )
            // Center dashes
            drawLine(
                color = if (r.isHighway) Color(0xFFFFB347).copy(alpha = 0.85f) else Color(0xFFE2E8F0).copy(alpha = 0.55f),
                start = Offset(r.x1, r.y1),
                end = Offset(r.x2, r.y2),
                strokeWidth = 2.6f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f), 0f)
            )
        }

        // Skid marks
        for (sk in snap.skids) {
            drawLine(
                color = Color(0xFF0B0F12).copy(alpha = sk.alpha),
                start = Offset(sk.x1, sk.y1),
                end = Offset(sk.x2, sk.y2),
                strokeWidth = 4.5f
            )
        }

        // Ripples
        for (rp in snap.ripples) {
            val t = (rp.age / rp.maxAge).coerceIn(0f, 1f)
            drawCircle(
                color = Color(0xFF9DF7EE).copy(alpha = (1f - t) * 0.55f),
                radius = 12f + t * 38f,
                center = Offset(rp.x, rp.y),
                style = Stroke(width = 2.2f)
            )
        }

        // Traffic signals (core + infinite intersections)
        for (sig in world.getTrafficSignalsNear(p.x, p.y, 900f)) {
            val greenH = world.isSignalGreenHorizontal(sig, snap.simTimeSec)
            drawCircle(if (greenH) Color(0xFF4ADE80) else Color(0xFFEF4444), 6f, Offset(sig.x + 38f, sig.y - 38f))
            drawCircle(if (!greenH) Color(0xFF4ADE80) else Color(0xFFEF4444), 6f, Offset(sig.x - 38f, sig.y + 38f))
        }

        // Salvage Crates underwater
        for (c in snap.crates) {
            if (c.collected) continue
            val pulse = 1f + sin(snap.simTimeSec * 4f) * 0.14f
            drawCircle(Color(0xFFFFB347).copy(alpha = 0.25f), 26f * pulse, Offset(c.x, c.y))
            drawRoundRect(
                color = Color(0xFFD99A36),
                topLeft = Offset(c.x - 13f, c.y - 11f),
                size = Size(26f, 22f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = Color(0xFF4A3110),
                topLeft = Offset(c.x - 13f, c.y - 11f),
                size = Size(26f, 22f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(2f)
            )
        }

        // Bank Vault pickup rings (core + infinite chunks)
        for (bank in world.getBanksNear(p.x, p.y, 1100f)) {
            val rx = bank.x
            val ry = bank.y + bank.height * 0.5f + 26f
            val pulse = 1f + sin(snap.simTimeSec * 4.5f) * 0.14f
            drawCircle(Color(0xFFFFB347).copy(alpha = 0.22f), 42f * pulse, Offset(rx, ry))
            drawCircle(Color(0xFFFFB347), 30f, Offset(rx, ry), style = Stroke(2.8f))
        }

        // Safehouse getaway drop-off rings (core + infinite chunks)
        for (house in world.getSafehousesNear(p.x, p.y, 1100f)) {
            val rx = house.x
            val ry = house.y + house.height * 0.5f + 34f
            val pulse = if (p.carryingLootCredits > 0) 1f + sin(snap.simTimeSec * 5.5f) * 0.22f else 1f
            drawCircle(Color(0xFF4ADE80).copy(alpha = if (p.carryingLootCredits > 0) 0.34f else 0.15f), 48f * pulse, Offset(rx, ry))
            drawCircle(Color(0xFF4ADE80), 36f, Offset(rx, ry), style = Stroke(if (p.carryingLootCredits > 0) 4f else 2f))
        }

        // Guidance line to nearest Safehouse when carrying heist loot
        if (p.carryingLootCredits > 0) {
            drawLine(
                color = Color(0xFF4ADE80).copy(alpha = 0.55f),
                start = Offset(p.x, p.y),
                end = Offset(snap.safehouseTargetX, snap.safehouseTargetY),
                strokeWidth = 3.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
            )
        }

        // Active Mission Waypoint Beacon
        snap.activeMission?.let { ms ->
            if (!ms.completed && !ms.failed && !ms.mission.isAquatic) {
                val pulse = 1f + sin(snap.simTimeSec * 5f) * 0.2f
                drawCircle(Color(0xFFFFB347).copy(alpha = 0.28f), 58f * pulse, Offset(ms.mission.targetX, ms.mission.targetY))
                drawCircle(Color(0xFFFFB347), 44f, Offset(ms.mission.targetX, ms.mission.targetY), style = Stroke(3.5f))
                drawLine(
                    color = Color(0xFFFFB347).copy(alpha = 0.35f),
                    start = Offset(p.x, p.y),
                    end = Offset(ms.mission.targetX, ms.mission.targetY),
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))
                )
            }
        }

        // Pedestrians (umbrella in rain!)
        val raining = snap.weather == WeatherType.RAIN || snap.weather == WeatherType.STORM
        for (ped in snap.pedestrians) {
            if (ped.lod == SimulationLod.STATISTICAL) continue
            if (abs(ped.x - p.x) > 780f || abs(ped.y - p.y) > 780f) continue
            drawCircle(Color(ped.shirtColorHex), 4.5f, Offset(ped.x, ped.y))
            if (raining) {
                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.8f), 7f, Offset(ped.x, ped.y))
            }
        }

        // Wildlife & schooling fish
        for (wl in snap.wildlife) {
            if (wl.lod == SimulationLod.STATISTICAL) continue
            if (abs(wl.x - p.x) > 820f || abs(wl.y - p.y) > 820f) continue
            rotate(Math.toDegrees(wl.angle.toDouble()).toFloat(), Offset(wl.x, wl.y)) {
                drawOval(
                    color = Color(wl.colorHex),
                    topLeft = Offset(wl.x - if (wl.isAquaticFish) 9f else 7f, wl.y - 4f),
                    size = Size(if (wl.isAquaticFish) 18f else 14f, 8f)
                )
            }
        }

        // AI Traffic Vehicles, Parked Stealable Cars & Armored Bank Trucks
        val isDark = snap.timeOfDayHours < 6.2f || snap.timeOfDayHours > 18.8f
        for (t in snap.traffic) {
            if (t.lod == SimulationLod.STATISTICAL) continue
            if (abs(t.x - p.x) > 950f || abs(t.y - p.y) > 950f) continue

            // Pulsing target ring for nearby stealable vehicle when on foot
            val isTarget = p.isOnFoot && p.nearbyVehicleId == t.id
            if (isTarget) {
                val pulse = 1f + sin(snap.simTimeSec * 7f) * 0.14f
                drawCircle(
                    color = if (t.isBankTruck) Color(0xFFFFD54F).copy(alpha = 0.42f) else Color(0xFF2EE6D6).copy(alpha = 0.35f),
                    radius = (t.length * 0.68f) * pulse,
                    center = Offset(t.x, t.y)
                )
                drawCircle(
                    color = if (t.isBankTruck) Color(0xFFFFB347) else Color(0xFF2EE6D6),
                    radius = (t.length * 0.68f) * pulse,
                    center = Offset(t.x, t.y),
                    style = Stroke(3f)
                )
            } else if (t.isBankTruck && t.lootValue > 0) {
                // High-visibility gold vault aura on un-robbed Armored Bank Trucks
                val pulse = 1f + sin(snap.simTimeSec * 4.5f) * 0.12f
                drawCircle(Color(0xFFFFB347).copy(alpha = 0.24f), 46f * pulse, Offset(t.x, t.y))
            }

            rotate(Math.toDegrees(t.headingRad.toDouble()).toFloat(), Offset(t.x, t.y)) {
                if (quality.shadowDetail) {
                    drawRoundRect(
                        Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(t.x - t.length * 0.5f + 3f, t.y - t.width * 0.5f + 4f),
                        size = Size(t.length, t.width),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                }
                drawRoundRect(
                    Color(t.colorHex),
                    topLeft = Offset(t.x - t.length * 0.5f, t.y - t.width * 0.5f),
                    size = Size(t.length, t.width),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                if (t.isBankTruck) {
                    // Gold bullion armor stripe & vault door trim
                    drawRect(
                        color = Color(0xFFFFB347),
                        topLeft = Offset(t.x - t.length * 0.45f, t.y - 3f),
                        size = Size(t.length * 0.9f, 6f)
                    )
                    drawRoundRect(
                        Color(0xFF0F172A),
                        topLeft = Offset(t.x + t.length * 0.16f, t.y - t.width * 0.36f),
                        size = Size(t.length * 0.24f, t.width * 0.72f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    val flashGold = ((snap.simTimeSec * 6f).toInt() % 2 == 0)
                    if (t.lootValue > 0) {
                        drawCircle(if (flashGold) Color(0xFFFFD54F) else Color(0xFFFF8F00), 6.5f, Offset(t.x - 4f, t.y))
                    }
                } else {
                    drawRoundRect(
                        Color(0xFF0F172A),
                        topLeft = Offset(t.x - t.length * 0.22f, t.y - t.width * 0.36f),
                        size = Size(t.length * 0.48f, t.width * 0.72f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
                if (t.isEmergency) {
                    val flashBlue = ((snap.simTimeSec * (if (t.isChasing) 14f else 8f)).toInt() % 2 == 0)
                    drawCircle(
                        if (flashBlue) Color(0xFF3B82F6) else Color(0xFFEF4444),
                        if (t.isChasing) 8.5f else 7f,
                        Offset(t.x, t.y)
                    )
                }
                if (isDark) {
                    drawLine(
                        color = Color(0xFFFFF3C4).copy(alpha = 0.22f),
                        start = Offset(t.x + t.length * 0.5f, t.y),
                        end = Offset(t.x + t.length * 0.5f + 56f, t.y),
                        strokeWidth = 22f
                    )
                }
            }
        }

        // Player: Aquatic Swimmer, On-Foot Character, OR Vehicle
        when {
            p.isAquatic -> drawAquaticPlayer(p, aquatic, snap.simTimeSec)
            p.isOnFoot -> drawOnFootPlayer(p, snap.simTimeSec)
            else -> drawPlayerVehicle(p, vehicle, vehicleColorHex, isDark, snap.simTimeSec, quality.shadowDetail)
        }

        // Buildings & Random Procedural Structures (core + infinite streamed chunks)
        for (b in world.getBuildingsNear(p.x, p.y, 1100f)) {
            val roofCol = when (b.kind) {
                BuildingKind.SKYSCRAPER -> Color(0xFF283B4A)
                BuildingKind.APARTMENT -> Color(0xFF3B4650)
                BuildingKind.MALL -> Color(0xFF42525E)
                BuildingKind.RESTAURANT -> Color(0xFF6B4539)
                BuildingKind.GAS_STATION -> Color(0xFF1F4E5F)
                BuildingKind.VILLAGE_HOUSE -> Color(0xFF6E5341)
                BuildingKind.FARM_BARN -> Color(0xFF7C322A)
                BuildingKind.BANK -> Color(0xFF2C333E)
                BuildingKind.SAFEHOUSE -> Color(0xFF1D4032)
                BuildingKind.OUTPOST_TOWER -> Color(0xFF4A5568)
                BuildingKind.HANGAR -> Color(0xFF545F69)
                BuildingKind.WAREHOUSE -> Color(0xFF3E4C59)
                BuildingKind.LIGHTHOUSE -> Color(0xFFE2E8F0)
                BuildingKind.SOLAR_ARRAY -> Color(0xFF102A43)
                BuildingKind.RUIN_ARCH -> Color(0xFF9E876B)
            }
            val left = b.x - b.width * 0.5f
            val top = b.y - b.height * 0.5f
            val right = b.x + b.width * 0.5f
            val bottom = b.y + b.height * 0.5f
            val depth = (b.floors * 1.8f).coerceIn(8f, 30f)
            if (quality.shadowDetail && b.kind != BuildingKind.SOLAR_ARRAY) {
                drawRect(
                    Color.Black.copy(alpha = 0.34f),
                    topLeft = Offset(left + depth, top + depth),
                    size = Size(b.width, b.height)
                )
            }
            if (b.kind != BuildingKind.SOLAR_ARRAY && b.kind != BuildingKind.RUIN_ARCH) {
                val side = Path().apply {
                    moveTo(right, top)
                    lineTo(right + depth, top + depth * 0.55f)
                    lineTo(right + depth, bottom + depth * 0.55f)
                    lineTo(right, bottom)
                    close()
                }
                drawPath(
                    side,
                    roofCol.copy(
                        red = roofCol.red * 0.58f,
                        green = roofCol.green * 0.58f,
                        blue = roofCol.blue * 0.58f
                    )
                )
                val front = Path().apply {
                    moveTo(left, bottom)
                    lineTo(right, bottom)
                    lineTo(right + depth, bottom + depth * 0.55f)
                    lineTo(left + depth, bottom + depth * 0.55f)
                    close()
                }
                drawPath(
                    front,
                    roofCol.copy(
                        red = roofCol.red * 0.72f,
                        green = roofCol.green * 0.72f,
                        blue = roofCol.blue * 0.72f
                    )
                )
            }
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        roofCol.copy(
                            red = (roofCol.red * 1.18f).coerceAtMost(1f),
                            green = (roofCol.green * 1.18f).coerceAtMost(1f),
                            blue = (roofCol.blue * 1.18f).coerceAtMost(1f)
                        ),
                        roofCol
                    ),
                    start = Offset(left, top),
                    end = Offset(right, bottom)
                ),
                topLeft = Offset(left, top),
                size = Size(b.width, b.height),
                cornerRadius = CornerRadius(4f, 4f)
            )
            if (b.kind == BuildingKind.SKYSCRAPER || b.kind == BuildingKind.APARTMENT) {
                val columns = (b.width / 22f).toInt().coerceIn(2, 7)
                val rows = b.floors.coerceIn(2, 9)
                val windowColor = if (isDark) Color(0xFFFFD18A) else Color(0xFFB9D2DD)
                for (row in 0 until rows) {
                    for (column in 0 until columns) {
                        val lit = isDark && (row * 7 + column * 11 + b.x.toInt()).mod(4) != 0
                        val windowAlpha = if (lit) 0.78f else 0.34f
                        val wx = left + (column + 0.5f) * b.width / columns
                        val wy = top + (row + 0.5f) * b.height / rows
                        drawRoundRect(
                            color = windowColor.copy(alpha = windowAlpha),
                            topLeft = Offset(wx - 2.4f, wy - 3.5f),
                            size = Size(4.8f, 7f),
                            cornerRadius = CornerRadius(1f)
                        )
                    }
                }
            }
            val borderCol = when (b.kind) {
                BuildingKind.BANK -> Color(0xFFFFB347)
                BuildingKind.SAFEHOUSE -> Color(0xFF4ADE80)
                BuildingKind.SOLAR_ARRAY -> Color(0xFF38BDF8)
                BuildingKind.LIGHTHOUSE -> Color(0xFFEF4444)
                BuildingKind.GAS_STATION -> if (isDark) Color(0xFF2EE6D6) else Color.White.copy(alpha = 0.25f)
                else -> Color.White.copy(alpha = 0.14f)
            }
            drawRoundRect(
                color = borderCol,
                topLeft = Offset(b.x - b.width * 0.5f, b.y - b.height * 0.5f),
                size = Size(b.width, b.height),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(if (b.kind == BuildingKind.BANK || b.kind == BuildingKind.SAFEHOUSE) 3.5f else 2f)
            )
            when (b.kind) {
                BuildingKind.GAS_STATION -> drawCircle(Color(0xFF2EE6D6).copy(alpha = 0.45f), 14f, Offset(b.x, b.y))
                BuildingKind.BANK -> {
                    drawCircle(Color(0xFFFFB347), 18f, Offset(b.x, b.y), style = Stroke(3.5f))
                    drawCircle(Color(0xFFFFB347).copy(alpha = 0.3f), 12f, Offset(b.x, b.y))
                }
                BuildingKind.SAFEHOUSE -> drawCircle(Color(0xFF4ADE80), 14f, Offset(b.x, b.y), style = Stroke(3f))
                BuildingKind.OUTPOST_TOWER -> {
                    drawLine(Color(0xFFCBD5E1), Offset(b.x - 14f, b.y - 14f), Offset(b.x + 14f, b.y + 14f), 2.5f)
                    drawLine(Color(0xFFCBD5E1), Offset(b.x + 14f, b.y - 14f), Offset(b.x - 14f, b.y + 14f), 2.5f)
                    val blink = (sin(snap.simTimeSec * 4.5f) + 1f) * 0.5f
                    drawCircle(Color(0xFFFF6B57).copy(alpha = 0.4f + blink * 0.6f), 7f, Offset(b.x, b.y))
                }
                BuildingKind.HANGAR -> {
                    for (ri in -2..2) {
                        val rx = b.x + ri * (b.width * 0.18f)
                        drawLine(Color.White.copy(alpha = 0.25f), Offset(rx, b.y - b.height * 0.46f), Offset(rx, b.y + b.height * 0.46f), 2.5f)
                    }
                }
                BuildingKind.WAREHOUSE -> {
                    drawLine(Color(0xFF64748B), Offset(b.x - b.width * 0.4f, b.y), Offset(b.x + b.width * 0.4f, b.y), 3f)
                    drawCircle(Color(0xFF94A3B8), 8f, Offset(b.x - b.width * 0.22f, b.y - b.height * 0.22f))
                    drawCircle(Color(0xFF94A3B8), 8f, Offset(b.x + b.width * 0.22f, b.y + b.height * 0.22f))
                }
                BuildingKind.LIGHTHOUSE -> {
                    drawCircle(Color(0xFFEF4444), 16f, Offset(b.x, b.y))
                    drawCircle(Color(0xFFFFE082), 8f, Offset(b.x, b.y))
                    val sweep = snap.simTimeSec * 1.4f
                    drawLine(
                        Color(0xFFFFE082).copy(alpha = 0.28f),
                        Offset(b.x, b.y),
                        Offset(b.x + cos(sweep) * 140f, b.y + sin(sweep) * 140f),
                        14f
                    )
                }
                BuildingKind.SOLAR_ARRAY -> {
                    for (sc in -2..2) {
                        val sx = b.x + sc * (b.width * 0.18f)
                        drawLine(Color(0xFF38BDF8).copy(alpha = 0.55f), Offset(sx, b.y - b.height * 0.45f), Offset(sx, b.y + b.height * 0.45f), 2f)
                    }
                    drawLine(Color(0xFF38BDF8).copy(alpha = 0.55f), Offset(b.x - b.width * 0.45f, b.y), Offset(b.x + b.width * 0.45f, b.y), 2f)
                }
                BuildingKind.RUIN_ARCH -> {
                    drawRect(Color(0xFF5C4B3B), Offset(b.x - b.width * 0.3f, b.y - b.height * 0.22f), Size(b.width * 0.6f, b.height * 0.44f))
                    drawCircle(Color(0xFFC8B48A), 7f, Offset(b.x - b.width * 0.36f, b.y))
                    drawCircle(Color(0xFFC8B48A), 7f, Offset(b.x + b.width * 0.36f, b.y))
                }
                BuildingKind.SKYSCRAPER -> if (isDark) {
                    drawRect(
                        Color(0xFFFFB347).copy(alpha = 0.55f),
                        topLeft = Offset(b.x - b.width * 0.3f, b.y - b.height * 0.3f),
                        size = Size(b.width * 0.6f, 6f)
                    )
                }
                else -> Unit
            }
        }

        // Dynamic Trees swayed by wind (core + infinite streamed chunks)
        val foliageColor = Color(snap.season.foliageTint)
        val windSway = sin(snap.simTimeSec * 1.8f) * snap.weather.windStrength * 4f
        for (tree in world.getTreesNear(p.x, p.y, 950f)) {
            val col = if (tree.kind == 2) Color(0xFF2C8254) else if (snap.weather == WeatherType.SNOW) Color(0xFF9EB3BF) else foliageColor
            if (quality.shadowDetail) {
                drawCircle(Color.Black.copy(alpha = 0.25f), tree.radius, Offset(tree.x + 6f, tree.y + 7f))
            }
            drawCircle(col, tree.radius, Offset(tree.x + windSway, tree.y))
            drawCircle(col.copy(alpha = 0.5f).compositeOver(Color.White.copy(alpha = 0.14f)), tree.radius * 0.55f, Offset(tree.x - 3f + windSway, tree.y - 3f))
        }
    }
}

private fun DrawScope.drawPlayerVehicle(
    p: com.example.engine.physics.PlayerState,
    spec: VehicleSpec,
    colorHex: Long,
    isDark: Boolean,
    timeSec: Float,
    shadow: Boolean
) {
    val deg = Math.toDegrees(p.headingRad.toDouble()).toFloat()
    rotate(deg, Offset(p.x, p.y)) {
        // Headlight beams
        if (p.headlightsOn || isDark) {
            val cone = Path().apply {
                moveTo(p.x + spec.length * 0.48f, p.y - spec.width * 0.35f)
                lineTo(p.x + spec.length * 0.48f + 180f, p.y - 58f)
                lineTo(p.x + spec.length * 0.48f + 180f, p.y + 58f)
                lineTo(p.x + spec.length * 0.48f, p.y + spec.width * 0.35f)
                close()
            }
            drawPath(
                cone,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFFF3C4).copy(alpha = 0.36f), Color.Transparent),
                    startX = p.x + spec.length * 0.48f,
                    endX = p.x + spec.length * 0.48f + 180f
                )
            )
        }

        if (shadow) {
            drawRoundRect(
                Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(p.x - spec.length * 0.5f + 4f, p.y - spec.width * 0.5f + 5f),
                size = Size(spec.length, spec.width),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }

        val wheelX = spec.length * 0.29f
        val wheelY = spec.width * 0.43f
        for (x in listOf(-wheelX, wheelX)) {
            for (y in listOf(-wheelY, wheelY)) {
                drawRoundRect(
                    color = Color(0xFF080D12),
                    topLeft = Offset(p.x + x - 5f, p.y + y - 3.8f),
                    size = Size(10f, 7.6f),
                    cornerRadius = CornerRadius(2.5f)
                )
                drawLine(
                    color = Color(0xFF72808A).copy(alpha = 0.75f),
                    start = Offset(p.x + x - 2.5f, p.y + y),
                    end = Offset(p.x + x + 2.5f, p.y + y),
                    strokeWidth = 1.2f
                )
            }
        }

        // Body
        val bodyColor = Color(colorHex)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    bodyColor.copy(alpha = 0.76f),
                    bodyColor,
                    bodyColor.copy(
                        red = bodyColor.red * 0.72f,
                        green = bodyColor.green * 0.72f,
                        blue = bodyColor.blue * 0.72f
                    )
                ),
                start = Offset(p.x, p.y - spec.width * 0.5f),
                end = Offset(p.x, p.y + spec.width * 0.5f)
            ),
            topLeft = Offset(p.x - spec.length * 0.5f, p.y - spec.width * 0.5f),
            size = Size(spec.length, spec.width),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(p.x - spec.length * 0.38f, p.y - spec.width * 0.38f),
            size = Size(spec.length * 0.72f, spec.width * 0.08f),
            cornerRadius = CornerRadius(2f)
        )
        // Cabin / windshield
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF6D8795), Color(0xFF0D1720), Color(0xFF1E394A)),
                start = Offset(p.x - spec.length * 0.2f, p.y - spec.width * 0.36f),
                end = Offset(p.x + spec.length * 0.2f, p.y + spec.width * 0.36f)
            ),
            topLeft = Offset(p.x - spec.length * 0.24f, p.y - spec.width * 0.36f),
            size = Size(spec.length * 0.52f, spec.width * 0.72f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawLine(
            color = Color(0xFFB9D5E1).copy(alpha = 0.65f),
            start = Offset(p.x + spec.length * 0.02f, p.y - spec.width * 0.31f),
            end = Offset(p.x + spec.length * 0.18f, p.y - spec.width * 0.17f),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(p.x - spec.length * 0.5f, p.y - spec.width * 0.5f),
            size = Size(spec.length, spec.width),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1.2f)
        )
        val headlightColor = if (p.headlightsOn || isDark) Color(0xFFFFF1C2) else Color(0xFFB9C7CE)
        drawRoundRect(
            headlightColor,
            Offset(p.x + spec.length * 0.4f, p.y - spec.width * 0.36f),
            Size(spec.length * 0.09f, spec.width * 0.18f),
            CornerRadius(2f)
        )
        drawRoundRect(
            headlightColor,
            Offset(p.x + spec.length * 0.4f, p.y + spec.width * 0.18f),
            Size(spec.length * 0.09f, spec.width * 0.18f),
            CornerRadius(2f)
        )
        // Brake lights
        if (p.brakeLightsOn) {
            drawCircle(Color(0xFFFF2E2E), 4.5f, Offset(p.x - spec.length * 0.48f, p.y - spec.width * 0.32f))
            drawCircle(Color(0xFFFF2E2E), 4.5f, Offset(p.x - spec.length * 0.48f, p.y + spec.width * 0.32f))
        }
        // Turn indicators blinking
        val blink = ((timeSec * 3.5f).toInt() % 2 == 0)
        if (p.leftIndicator && blink) {
            drawCircle(Color(0xFFFFB347), 4.2f, Offset(p.x + spec.length * 0.44f, p.y - spec.width * 0.42f))
        }
        if (p.rightIndicator && blink) {
            drawCircle(Color(0xFFFFB347), 4.2f, Offset(p.x + spec.length * 0.44f, p.y + spec.width * 0.42f))
        }
    }
}

private fun DrawScope.drawOnFootPlayer(
    p: com.example.engine.physics.PlayerState,
    timeSec: Float
) {
    val deg = Math.toDegrees(p.headingRad.toDouble()).toFloat()
    val stride = sin(p.footPhase) * if (p.speed > 5f) 6f else 0f
    val pulse = 1f + sin(timeSec * 5f) * 0.1f

    // Crisp player visibility ring so the character is always effortless to spot
    drawCircle(Color(0xFFFFB347).copy(alpha = 0.25f), 24f * pulse, Offset(p.x, p.y))
    drawCircle(Color.White.copy(alpha = 0.72f), 18f, Offset(p.x, p.y), style = Stroke(2f))

    rotate(deg, Offset(p.x, p.y)) {
        // Shadow
        drawOval(Color.Black.copy(alpha = 0.38f), Offset(p.x - 9f, p.y - 8f), Size(18f, 18f))
        // Striding shoes/legs
        drawCircle(Color(0xFF0F172A), 4f, Offset(p.x + stride, p.y - 6f))
        drawCircle(Color(0xFF0F172A), 4f, Offset(p.x - stride, p.y + 6f))
        // Shoulders / jacket
        drawRoundRect(
            color = Color(0xFF2EE6D6),
            topLeft = Offset(p.x - 6f, p.y - 10f),
            size = Size(12f, 20f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        // Directional arms swinging
        drawLine(Color(0xFFE2E8F0), Offset(p.x, p.y - 9f), Offset(p.x + 5f - stride * 0.8f, p.y - 9f), strokeWidth = 3.5f, cap = StrokeCap.Round)
        drawLine(Color(0xFFE2E8F0), Offset(p.x, p.y + 9f), Offset(p.x + 5f + stride * 0.8f, p.y + 9f), strokeWidth = 3.5f, cap = StrokeCap.Round)
        // Head + amber visor indicating facing
        drawCircle(Color(0xFFFFE0B2), 6.5f, Offset(p.x + 1f, p.y))
        drawCircle(Color(0xFFFFB347), 3.2f, Offset(p.x + 5.5f, p.y))
    }
}

private fun DrawScope.drawAquaticPlayer(
    p: com.example.engine.physics.PlayerState,
    spec: AquaticSpec,
    timeSec: Float
) {
    val scale = 1f + p.breachHeight * 0.04f
    val deg = Math.toDegrees(p.headingRad.toDouble()).toFloat()
    val tailWag = sin(timeSec * (5f + p.speed * 0.05f)) * 7f

    rotate(deg, Offset(p.x, p.y)) {
        // Breach shadow below
        drawOval(
            color = Color.Black.copy(alpha = 0.25f),
            topLeft = Offset(p.x - 18f, p.y - 8f + p.breachHeight * 0.6f),
            size = Size(36f, 16f)
        )
        // Body oval
        drawOval(
            color = Color(spec.primaryColorHex),
            topLeft = Offset(p.x - 20f * scale, p.y - 9f * scale),
            size = Size(40f * scale, 18f * scale)
        )
        // Tail fin
        drawLine(
            color = Color(spec.accentColorHex),
            start = Offset(p.x - 18f * scale, p.y),
            end = Offset(p.x - 32f * scale, p.y + tailWag),
            strokeWidth = 6f * scale,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCockpitPerspective(
    snap: SimulationSnapshot,
    world: ProceduralWorldGenerator,
    vehicle: VehicleSpec,
    vehicleColorHex: Long
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.46f
    val p = snap.player
    val isDark = snap.timeOfDayHours < 6.2f || snap.timeOfDayHours > 18.8f

    // Sky gradient
    val skyTop = if (isDark) Color(0xFF060D14) else Color(0xFF1A4B6B)
    val skyBottom = if (isDark) Color(0xFF162432) else Color(0xFFF3A762)
    drawRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyBottom), startY = 0f, endY = horizonY),
        size = Size(w, horizonY)
    )

    // Sun / moon glow
    drawCircle(
        color = if (isDark) Color(0xFFE2E8F0).copy(alpha = 0.7f) else Color(0xFFFFD580).copy(alpha = 0.85f),
        radius = 36f,
        center = Offset(w * 0.72f, horizonY * 0.48f)
    )

    // Ground & perspective road
    drawRect(
        color = if (p.biome.isWater) Color(0xFF0C5866) else Color(0xFF213128),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )
    val roadPath = Path().apply {
        moveTo(w * 0.44f - p.steerAngle * 90f, horizonY)
        lineTo(w * 0.56f - p.steerAngle * 90f, horizonY)
        lineTo(w * 0.94f, h * 0.76f)
        lineTo(w * 0.06f, h * 0.76f)
        close()
    }
    drawPath(roadPath, Color(0xFF1F262E))

    // Animated center lane lines
    val dashOffset = (snap.simTimeSec * p.speed * 0.02f) % 1f
    for (i in 0..5) {
        val t = (i / 6f + dashOffset / 6f).coerceIn(0f, 1f)
        val y = horizonY + (h * 0.76f - horizonY) * t * t
        val len = 10f + t * 28f
        drawLine(
            color = Color(0xFFFFB347),
            start = Offset(w * 0.5f - p.steerAngle * 90f * (1f - t), y),
            end = Offset(w * 0.5f - p.steerAngle * 90f * (1f - t), y + len),
            strokeWidth = 3f + t * 5f
        )
    }

    // Windshield wiper in rain
    if (snap.weather == WeatherType.RAIN || snap.weather == WeatherType.STORM) {
        val wipeAngle = sin(snap.simTimeSec * 4.5f) * 0.6f
        val pivot = Offset(w * 0.5f, h * 0.73f)
        val tip = Offset(pivot.x + sin(wipeAngle) * h * 0.34f, pivot.y - cos(wipeAngle) * h * 0.34f)
        drawLine(Color(0xFF0A0F14), pivot, tip, strokeWidth = 6f, cap = StrokeCap.Round)
    }

    // Cockpit dashboard hood + cowl
    drawRect(
        color = Color(vehicleColorHex).copy(alpha = 0.85f),
        topLeft = Offset(0f, h * 0.69f),
        size = Size(w, h * 0.08f)
    )
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF121A22), Color(0xFF080D12)), startY = h * 0.73f, endY = h),
        topLeft = Offset(0f, h * 0.73f),
        size = Size(w, h * 0.27f)
    )

    // Steering wheel reacting live to player input
    val wheelCenter = Offset(w * 0.34f, h * 0.85f)
    val wheelRadius = min(w, h) * 0.14f
    rotate(Math.toDegrees((p.steerAngle * 1.4f).toDouble()).toFloat(), wheelCenter) {
        drawCircle(Color(0xFF283541), wheelRadius, wheelCenter, style = Stroke(14f))
        drawLine(Color(0xFFFFB347), Offset(wheelCenter.x, wheelCenter.y - wheelRadius), Offset(wheelCenter.x, wheelCenter.y - wheelRadius + 14f), strokeWidth = 6f)
        drawLine(Color(0xFF1C2730), Offset(wheelCenter.x - wheelRadius, wheelCenter.y), Offset(wheelCenter.x + wheelRadius, wheelCenter.y), strokeWidth = 10f)
        drawLine(Color(0xFF1C2730), wheelCenter, Offset(wheelCenter.x, wheelCenter.y + wheelRadius), strokeWidth = 10f)
    }
}

private fun DrawScope.drawEndlessHighway(
    snap: SimulationSnapshot,
    vehicle: VehicleSpec,
    vehicleColorHex: Long,
    cameraMode: CameraMode
) {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF1F362C))

    val roadW = 300f
    val cx = w * 0.5f
    drawRect(Color(0xFF475569), Offset(cx - roadW * 0.5f - 16f, 0f), Size(roadW + 32f, h))
    drawRect(Color(0xFF232B33), Offset(cx - roadW * 0.5f, 0f), Size(roadW, h))

    // Scrolling dashed lane markers
    val scroll = (snap.simTimeSec * snap.endlessSpeed * 1.4f) % 80f
    for (lane in listOf(-44f, 44f)) {
        var y = -80f + scroll
        while (y < h + 80f) {
            drawLine(
                color = Color(0xFFFFB347).copy(alpha = 0.8f),
                start = Offset(cx + lane, y),
                end = Offset(cx + lane, y + 36f),
                strokeWidth = 4f
            )
            y += 80f
        }
    }

    // Traffic obstacles
    val playerScreenY = h * 0.68f
    for (obs in snap.endlessObstacles) {
        val ox = cx + obs.laneIndex * 88f
        val oy = playerScreenY + obs.yOffset
        if (oy < -100f || oy > h + 100f) continue
        drawRoundRect(
            color = Color(obs.colorHex),
            topLeft = Offset(ox - 20f, oy - obs.length * 0.5f),
            size = Size(40f, obs.length),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }

    // Player car
    val px = cx + snap.endlessLaneX
    rotate(snap.player.steerAngle * 14f, Offset(px, playerScreenY)) {
        drawRoundRect(
            color = Color(vehicleColorHex),
            topLeft = Offset(px - 18f, playerScreenY - 32f),
            size = Size(36f, 64f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = Color(0xFF0E1720),
            topLeft = Offset(px - 13f, playerScreenY - 12f),
            size = Size(26f, 26f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

private fun DrawScope.drawWeatherOverlay(snap: SimulationSnapshot, quality: QualityPreset) {
    val w = size.width
    val h = size.height
    if (snap.weather.fogAlpha > 0f) {
        drawRect(Color(0xFFBACCD6).copy(alpha = snap.weather.fogAlpha * 0.45f))
    }
    if (snap.weather == WeatherType.RAIN || snap.weather == WeatherType.STORM) {
        val drops = (55 * quality.particleMultiplier * snap.weather.rainIntensity).toInt()
        for (i in 0 until drops) {
            val sx = ((i * 97 + snap.simTimeSec * 240f) % (w + 100f)) - 50f
            val sy = ((i * 53 + snap.simTimeSec * 720f) % (h + 60f)) - 30f
            drawLine(
                color = Color(0xFFCDE7F5).copy(alpha = 0.42f),
                start = Offset(sx, sy),
                end = Offset(sx - 8f, sy + 22f),
                strokeWidth = 1.6f
            )
        }
    } else if (snap.weather == WeatherType.SNOW) {
        val flakes = (45 * quality.particleMultiplier).toInt()
        for (i in 0 until flakes) {
            val sx = ((i * 83 + sin(snap.simTimeSec + i) * 30f + w) % w)
            val sy = ((i * 61 + snap.simTimeSec * 120f) % h)
            drawCircle(Color.White.copy(alpha = 0.72f), 2.5f + (i % 3), Offset(sx, sy))
        }
    }
}

private fun DrawScope.drawDayNightTint(hours: Float, isAquatic: Boolean) {
    if (isAquatic) {
        drawRect(Color(0xFF0A4A5C).copy(alpha = 0.14f))
        return
    }
    val tint = when {
        hours in 6.5f..15.5f -> Color.Transparent
        hours in 15.5f..19.0f -> Color(0xFFFF9B42).copy(alpha = 0.11f) // Golden hour
        hours in 5.0f..6.5f -> Color(0xFFFFB870).copy(alpha = 0.10f)   // Dawn
        else -> Color(0xFF050D1A).copy(alpha = 0.42f)                  // Night
    }
    if (tint != Color.Transparent) drawRect(tint)
}

private fun DrawScope.drawCinematicFinish() {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF071018).copy(alpha = 0.04f),
                Color(0xFF071018).copy(alpha = 0.28f)
            ),
            center = Offset(size.width * 0.5f, size.height * 0.48f),
            radius = max(size.width, size.height) * 0.82f
        )
    )
    drawRect(Color(0xFFFFC987).copy(alpha = 0.025f))
}

private fun DrawScope.drawCloudShadows(snap: SimulationSnapshot) {
    val w = size.width
    val h = size.height
    val drift = snap.simTimeSec * (12f + snap.weather.windStrength * 28f)
    for (i in 0..3) {
        val cx = ((i * w * 0.42f + drift) % (w + 360f)) - 180f
        val cy = (i * h * 0.28f + 40f) % h
        drawOval(
            color = Color(0xFF0A141C).copy(alpha = 0.08f + snap.weather.fogAlpha * 0.12f),
            topLeft = Offset(cx - 140f, cy - 60f),
            size = Size(280f, 120f)
        )
    }
}

private fun DrawScope.drawSpeedLines(timeSec: Float, intensity: Float) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val count = 14
    for (i in 0 until count) {
        val angle = (i * (2f * PI.toFloat() / count)) + sin(timeSec * 2f + i) * 0.06f
        val startR = min(w, h) * (0.34f + ((timeSec * 3.5f + i * 0.19f) % 0.18f))
        val endR = startR + min(w, h) * 0.18f
        drawLine(
            color = Color.White.copy(alpha = intensity * 0.22f),
            start = Offset(cx + cos(angle) * startR, cy + sin(angle) * startR),
            end = Offset(cx + cos(angle) * endR, cy + sin(angle) * endR),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
    }
}

