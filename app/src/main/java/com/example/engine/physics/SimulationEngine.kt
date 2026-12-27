package com.example.engine.physics

import com.example.engine.core.*
import com.example.engine.world.AquaticCrate
import com.example.engine.world.BuildingKind
import com.example.engine.world.ProceduralWorldGenerator
import kotlin.math.*
import kotlin.random.Random

data class ControlInput(
    val throttle: Float = 0f,     // 0..1
    val brake: Float = 0f,        // 0..1
    val steer: Float = 0f,        // -1..1
    val handbrake: Boolean = false,
    val jumpOrBreach: Boolean = false,
    val diveDown: Boolean = false
)

data class PlayerState(
    val x: Float = 0f,
    val y: Float = 260f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val headingRad: Float = 0f,
    val speed: Float = 0f,
    val steerAngle: Float = 0f,
    val suspensionOffset: Float = 0f,
    val wheelSlip: Float = 0f,
    val fuel: Float = 64f,
    val health: Float = 100f,
    val oxygen: Float = 100f,
    val depth: Float = 0f,
    val breachHeight: Float = 0f,
    val breachVz: Float = 0f,
    val isAquatic: Boolean = false,
    val isOnFoot: Boolean = false,
    val footPhase: Float = 0f,
    val headlightsOn: Boolean = false,
    val leftIndicator: Boolean = false,
    val rightIndicator: Boolean = false,
    val brakeLightsOn: Boolean = false,
    val inGasZone: Boolean = false,
    val inBankZone: Boolean = false,
    val inSafehouseZone: Boolean = false,
    val biome: BiomeType = BiomeType.ROAD,
    val odometerKm: Float = 0f,
    val drifting: Boolean = false,
    val wantedStars: Int = 0,
    val wantedCooldownSec: Float = 0f,
    val carryingLootCredits: Int = 0,
    val nearbyVehicleId: Int? = null,
    val nearbyVehicleName: String? = null,
    val nearbyIsBankTruck: Boolean = false
)

data class TrafficAgent(
    val id: Int,
    var x: Float,
    var y: Float,
    var headingRad: Float,
    var speed: Float,
    val targetSpeed: Float,
    val colorHex: Long,
    val width: Float,
    val length: Float,
    val axisHorizontal: Boolean,
    val directionSign: Float,
    val isEmergency: Boolean = false,
    val isBankTruck: Boolean = false,
    val isParked: Boolean = false,
    val vehicleSpecId: String = "meridian_s",
    val vehicleName: String = "Meridian Sedan",
    var lootValue: Int = 0,
    var isChasing: Boolean = false,
    var lod: SimulationLod = SimulationLod.FULL
)

data class PedestrianAgent(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val baseSpeed: Float,
    val shirtColorHex: Long,
    var lod: SimulationLod = SimulationLod.FULL
)

data class WildlifeAgent(
    val id: Int,
    var x: Float,
    var y: Float,
    var angle: Float,
    val speed: Float,
    val isAquaticFish: Boolean,
    val colorHex: Long,
    var lod: SimulationLod = SimulationLod.FULL
)

data class SkidMark(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val alpha: Float
)

data class RippleParticle(
    val x: Float,
    val y: Float,
    val age: Float,
    val maxAge: Float,
    val isWater: Boolean
)

data class EndlessObstacle(
    val id: Int,
    var laneIndex: Int, // -1, 0, 1
    var yOffset: Float,
    val speed: Float,
    val colorHex: Long,
    val length: Float
)

data class ActiveMissionState(
    val mission: MissionDef,
    val remainingSec: Float,
    val cratesCollected: Int = 0,
    val completed: Boolean = false,
    val failed: Boolean = false,
    val elapsedSec: Float = 0f
)

data class WorldEventBanner(
    val text: String,
    val isWarning: Boolean = false,
    val remainingSec: Float = 3.5f
)

data class SimulationSnapshot(
    val player: PlayerState,
    val traffic: List<TrafficAgent>,
    val pedestrians: List<PedestrianAgent>,
    val wildlife: List<WildlifeAgent>,
    val crates: List<AquaticCrate>,
    val skids: List<SkidMark>,
    val ripples: List<RippleParticle>,
    val endlessObstacles: List<EndlessObstacle>,
    val endlessDistanceM: Float,
    val endlessScore: Int,
    val endlessLaneX: Float,
    val endlessSpeed: Float,
    val timeOfDayHours: Float,
    val simTimeSec: Float,
    val weather: WeatherType,
    val season: Season,
    val windAngleRad: Float,
    val activeMission: ActiveMissionState?,
    val banner: WorldEventBanner?,
    val activeFullCount: Int,
    val activeSimCount: Int,
    val activeBgCount: Int,
    val collisionEventTick: Int,
    val pickupEventTick: Int,
    val heistRewardTick: Int,
    val lastHeistReward: Int,
    val safehouseTargetX: Float,
    val safehouseTargetY: Float
)

/**
 * Pure Kotlin real-time simulation kernel powering vehicles, on-foot movement,
 * enter/exit & hijacking (including armored bank trucks), police pursuit AI,
 * bank vault heists, living traffic/signals, pedestrians, wildlife, aquatic buoyancy,
 * endless highway mode, and timed missions.
 */
class SimulationEngine(
    val world: ProceduralWorldGenerator = ProceduralWorldGenerator()
) {
    private val rng = Random(world.seed)

    var currentMode: GameMode = GameMode.FREE_ROAM
    var activeVehicle: VehicleSpec = Catalog.vehicles.first()
    var activeAquatic: AquaticSpec = Catalog.aquaticCharacters.first()
    var vehicleColorHex: Long = activeVehicle.defaultColorHex
    var qualityPreset: QualityPreset = QualityPreset.HIGH
    var trafficDensityMultiplier: Float = 1.0f
    var autoTimeCycle: Boolean = true
    var customGravityMultiplier: Float = 1.0f

    var player = PlayerState(x = 0f, y = 260f, headingRad = 0f, fuel = activeVehicle.fuelCapacity)
    var timeOfDayHours: Float = 16.5f // Golden hour!
    var simTimeSec: Float = 0f
    var weather: WeatherType = WeatherType.CLEAR
    var season: Season = Season.SUMMER
    var windAngleRad: Float = 0.6f

    private var trafficList = mutableListOf<TrafficAgent>()
    private var pedestrianList = mutableListOf<PedestrianAgent>()
    private var wildlifeList = mutableListOf<WildlifeAgent>()
    private var cratesList = world.initialCrates.map { it.copy() }.toMutableList()
    private val skidsList = mutableListOf<SkidMark>()
    private val ripplesList = mutableListOf<RippleParticle>()

    // Endless highway state
    private val endlessObstacles = mutableListOf<EndlessObstacle>()
    private var endlessDistanceM = 0f
    private var endlessScore = 0
    private var endlessLaneX = 0f
    private var endlessSpeed = 180f
    private var nextObstacleId = 1
    private var nextVehicleAgentId = 1000

    var activeMission: ActiveMissionState? = null
    private var banner: WorldEventBanner? = null
    private var collisionTick = 0
    private var pickupTick = 0
    private var heistRewardTick = 0
    private var lastHeistReward = 0
    private var bankRobCooldownSec = 0f
    private var nextWeatherChangeSec = 95f

    init {
        rebuildLivingWorld()
    }

    fun startMode(mode: GameMode, mission: MissionDef? = null) {
        currentMode = mode
        skidsList.clear()
        ripplesList.clear()
        banner = null
        bankRobCooldownSec = 0f

        if (mission != null) {
            cratesList = world.initialCrates.map { it.copy(collected = false) }.toMutableList()
            val startAquatic = mission.isAquatic
            player = player.copy(
                x = mission.startX,
                y = mission.startY,
                vx = 0f, vy = 0f, speed = 0f,
                headingRad = atan2(mission.targetY - mission.startY, mission.targetX - mission.startX),
                isAquatic = startAquatic,
                isOnFoot = false,
                fuel = activeVehicle.fuelCapacity,
                health = 100f,
                oxygen = activeAquatic.maxOxygen,
                depth = if (startAquatic) 10f else 0f,
                breachHeight = 0f,
                breachVz = 0f,
                wantedStars = 0,
                wantedCooldownSec = 0f,
                carryingLootCredits = 0
            )
            activeMission = ActiveMissionState(mission, mission.timeLimitSec.toFloat())
            weather = if (mission.id == "m_midnight_drift") WeatherType.RAIN else weather
            if (mission.id == "m_midnight_drift") {
                timeOfDayHours = 22.5f
                player = player.copy(headlightsOn = true)
            }
            banner = WorldEventBanner("MISSION: ${mission.title.uppercase()}")
        } else {
            activeMission = null
            when (mode) {
                GameMode.AQUATIC_ADVENTURE -> {
                    cratesList = world.initialCrates.map { it.copy(collected = false) }.toMutableList()
                    player = player.copy(
                        x = 420f, y = 1140f, vx = 0f, vy = 0f, speed = 0f,
                        headingRad = 0.2f, isAquatic = true, isOnFoot = false,
                        oxygen = activeAquatic.maxOxygen, depth = 12f, breachHeight = 0f, breachVz = 0f,
                        wantedStars = 0, carryingLootCredits = 0
                    )
                    timeOfDayHours = 12.2f
                    weather = WeatherType.CLEAR
                    banner = WorldEventBanner("AQUATIC REEF — SWIM & COLLECT CRATES")
                }
                GameMode.ENDLESS_ROADS -> {
                    endlessObstacles.clear()
                    endlessDistanceM = 0f
                    endlessScore = 0
                    endlessLaneX = 0f
                    endlessSpeed = 200f
                    spawnInitialEndlessTraffic()
                    player = player.copy(
                        x = 0f, y = 0f, vx = 0f, vy = -endlessSpeed, speed = endlessSpeed,
                        headingRad = (-PI / 2).toFloat(), isAquatic = false, isOnFoot = false,
                        fuel = activeVehicle.fuelCapacity, health = 100f,
                        wantedStars = 0, carryingLootCredits = 0
                    )
                    banner = WorldEventBanner("ENDLESS HIGHWAY — DODGE TRAFFIC")
                }
                GameMode.CITY_LIFE -> {
                    player = player.copy(
                        x = -170f, y = 260f, vx = 0f, vy = 0f, speed = 0f,
                        headingRad = 0f, isAquatic = false, isOnFoot = false,
                        fuel = activeVehicle.fuelCapacity, health = 100f,
                        wantedStars = 0, carryingLootCredits = 0
                    )
                    timeOfDayHours = 19.8f
                    player = player.copy(headlightsOn = true)
                    banner = WorldEventBanner("CITY LIFE — ROB BANKS & HIJACK CARS")
                }
                GameMode.SANDBOX -> {
                    player = player.copy(
                        x = 0f, y = 260f, vx = 0f, vy = 0f, speed = 0f,
                        headingRad = 0f, isAquatic = false, isOnFoot = false,
                        fuel = activeVehicle.fuelCapacity, health = 100f,
                        wantedStars = 0, carryingLootCredits = 0
                    )
                    banner = WorldEventBanner("SANDBOX — LIVE WORLD CONTROLS ACTIVE")
                }
                else -> {
                    player = player.copy(
                        x = 0f, y = 260f, vx = 0f, vy = 0f, speed = 0f,
                        headingRad = 0f, isAquatic = false, isOnFoot = false,
                        fuel = activeVehicle.fuelCapacity, health = 100f,
                        wantedStars = 0, carryingLootCredits = 0
                    )
                    banner = WorldEventBanner("EXIT TO WALK • STEAL ARMORED BANK VANS")
                }
            }
        }
        rebuildLivingWorld()
    }

    /**
     * Exits the current vehicle (leaving it parked right beside the player) OR
     * enters / steals the nearest street vehicle or armored bank truck within reach.
     */
    fun enterOrExitVehicle(): Boolean {
        if (currentMode == GameMode.ENDLESS_ROADS || player.isAquatic) return false

        if (!player.isOnFoot) {
            // Park current vehicle right where the player stops and hop out to driver side
            val parked = TrafficAgent(
                id = nextVehicleAgentId++,
                x = player.x,
                y = player.y,
                headingRad = player.headingRad,
                speed = 0f,
                targetSpeed = 0f,
                colorHex = vehicleColorHex,
                width = activeVehicle.width,
                length = activeVehicle.length,
                axisHorizontal = abs(cos(player.headingRad)) >= abs(sin(player.headingRad)),
                directionSign = 1f,
                isEmergency = false,
                isBankTruck = activeVehicle.id == "armored_bank_van",
                isParked = true,
                vehicleSpecId = activeVehicle.id,
                vehicleName = activeVehicle.name,
                lootValue = if (activeVehicle.id == "armored_bank_van") 0 else 0
            )
            trafficList.add(parked)
            val sideX = -sin(player.headingRad) * (activeVehicle.width * 0.9f + 16f)
            val sideY = cos(player.headingRad) * (activeVehicle.width * 0.9f + 16f)
            player = player.copy(
                x = player.x + sideX,
                y = player.y + sideY,
                vx = 0f, vy = 0f, speed = 0f,
                isOnFoot = true,
                brakeLightsOn = false,
                drifting = false
            )
            banner = WorldEventBanner("ON FOOT — WALK TO ANY VEHICLE OR BANK")
            return true
        }

        // On foot: find closest stealable vehicle within generous reach
        val target = findNearestEnterableVehicle(player.x, player.y, maxRange = 98f) ?: run {
            banner = WorldEventBanner("NO VEHICLE NEARBY — WALK CLOSER", isWarning = true, remainingSec = 2f)
            return false
        }

        trafficList.remove(target)
        val newSpec = Catalog.vehicleById(target.vehicleSpecId)
        activeVehicle = newSpec
        vehicleColorHex = target.colorHex

        var stars = player.wantedStars
        var cooldown = player.wantedCooldownSec
        var loot = player.carryingLootCredits

        when {
            target.isBankTruck && target.lootValue > 0 -> {
                loot += target.lootValue
                stars = maxOf(stars, 3)
                cooldown = 18f
                pickupTick++
                banner = WorldEventBanner("BANK VAN HIJACKED! +$${target.lootValue} LOOT — GET TO SAFEHOUSE!", isWarning = true, remainingSec = 4.5f)
            }
            target.isEmergency -> {
                stars = maxOf(stars, 3)
                cooldown = 18f
                banner = WorldEventBanner("PATROL UNIT STOLEN! 3★ PURSUIT", isWarning = true, remainingSec = 3.5f)
            }
            !target.isParked -> {
                stars = maxOf(stars, 1)
                cooldown = 12f
                banner = WorldEventBanner("STOLE ${target.vehicleName.uppercase()}! 1★ HEAT", isWarning = true, remainingSec = 3f)
            }
            else -> {
                banner = WorldEventBanner("ENTERED ${target.vehicleName.uppercase()}")
            }
        }

        player = player.copy(
            x = target.x,
            y = target.y,
            headingRad = target.headingRad,
            vx = 0f, vy = 0f, speed = 0f,
            isOnFoot = false,
            fuel = newSpec.fuelCapacity,
            health = 100f,
            wantedStars = stars,
            wantedCooldownSec = cooldown,
            carryingLootCredits = loot,
            nearbyVehicleId = null,
            nearbyVehicleName = null,
            nearbyIsBankTruck = false
        )
        return true
    }

    /**
     * Triggers a Bank Vault pickup when standing/stopped in front of a Bank entrance.
     */
    fun robNearbyBank() {
        if (bankRobCooldownSec > 0f) return
        if (!world.isNearBank(player.x, player.y)) return
        bankRobCooldownSec = 35f
        val lootGain = 2000
        player = player.copy(
            carryingLootCredits = player.carryingLootCredits + lootGain,
            wantedStars = maxOf(player.wantedStars, 3),
            wantedCooldownSec = 22f
        )
        pickupTick++
        banner = WorldEventBanner("VAULT HIT! +$$lootGain LOOT — ESCAPE TO SAFEHOUSE!", isWarning = true, remainingSec = 4.5f)
    }

    private fun findNearestEnterableVehicle(px: Float, py: Float, maxRange: Float): TrafficAgent? {
        var best: TrafficAgent? = null
        var bestScore = maxRange
        for (t in trafficList) {
            val d = hypot(t.x - px, t.y - py)
            if (d > maxRange) continue
            val priorityBonus = if (t.isBankTruck && t.lootValue > 0) -28f else 0f
            val score = d + priorityBonus
            if (score < bestScore) {
                bestScore = score
                best = t
            }
        }
        return best
    }

    fun teleportTo(x: Float, y: Float, forceAquatic: Boolean? = null) {
        val water = forceAquatic ?: world.isWaterAt(x, y)
        player = player.copy(
            x = x, y = y, vx = 0f, vy = 0f, speed = 0f,
            isAquatic = water,
            isOnFoot = false,
            depth = if (water) 10f else 0f,
            oxygen = activeAquatic.maxOxygen
        )
        banner = WorldEventBanner(if (water) "DIVED INTO WATER" else "FAST TRAVELED")
    }

    fun toggleAquaticMode() {
        val toAquatic = !player.isAquatic
        val targetX = if (toAquatic && !world.isWaterAt(player.x, player.y)) 420f else player.x
        val targetY = if (toAquatic && !world.isWaterAt(player.x, player.y)) 1140f else if (!toAquatic && world.isWaterAt(player.x, player.y)) 580f else player.y
        player = player.copy(
            x = targetX,
            y = targetY,
            vx = 0f, vy = 0f, speed = 0f,
            isAquatic = toAquatic,
            isOnFoot = false,
            depth = if (toAquatic) 8f else 0f,
            oxygen = activeAquatic.maxOxygen
        )
        banner = WorldEventBanner(if (toAquatic) "AQUATIC MODE" else "VEHICLE MODE")
    }

    fun setQuality(preset: QualityPreset) {
        qualityPreset = preset
        rebuildLivingWorld()
    }

    fun refuelAndRepair() {
        player = player.copy(fuel = activeVehicle.fuelCapacity, health = 100f, oxygen = activeAquatic.maxOxygen)
        banner = WorldEventBanner("VEHICLE REFUELED & REPAIRED")
    }

    fun toggleHeadlights() {
        player = player.copy(headlightsOn = !player.headlightsOn)
    }

    fun toggleLeftIndicator() {
        player = player.copy(leftIndicator = !player.leftIndicator, rightIndicator = false)
    }

    fun toggleRightIndicator() {
        player = player.copy(rightIndicator = !player.rightIndicator, leftIndicator = false)
    }

    fun setTimeOfDay(hours: Float) {
        timeOfDayHours = ((hours % 24f) + 24f) % 24f
    }

    fun setWeatherOverride(newWeather: WeatherType) {
        weather = newWeather
        nextWeatherChangeSec = simTimeSec + 180f
        banner = WorldEventBanner("WEATHER: ${newWeather.label.uppercase()}")
    }

    fun rebuildLivingWorld() {
        trafficList.clear()
        pedestrianList.clear()
        wildlifeList.clear()

        val tCount = (qualityPreset.trafficCount * trafficDensityMultiplier).roundToInt().coerceIn(4, 48)
        val xCols = listOf(-680f, -340f, 0f, 340f, 680f)
        val yRows = listOf(-420f, -80f, 260f, 580f)
        val carChoices = listOf(
            Triple("meridian_s", "Meridian Sedan", 0xFF60A5FAL),
            Triple("apex_gt", "Apex GT Coupe", 0xFFFFB347L),
            Triple("kodiak_4x4", "Kodiak 4x4", 0xFF2EE6D6L),
            Triple("titan_hauler", "Titan Hauler", 0xFFFF6B57L),
            Triple("vortex_rr", "Vortex RR", 0xFF4ADE80L),
            Triple("meridian_s", "City Cruiser", 0xFFE2E8F0L)
        )

        // 1. Parked stealable Armored Bank Trucks & Showcase Street Vehicles
        trafficList.add(
            TrafficAgent(
                id = nextVehicleAgentId++,
                x = 195f, y = 212f, headingRad = 0f,
                speed = 0f, targetSpeed = 0f,
                colorHex = 0xFF283442L, width = 28f, length = 60f,
                axisHorizontal = true, directionSign = 1f,
                isBankTruck = true, isParked = true,
                vehicleSpecId = "armored_bank_van",
                vehicleName = "Reserve Vault Van",
                lootValue = 2500
            )
        )
        trafficList.add(
            TrafficAgent(
                id = nextVehicleAgentId++,
                x = 1420f, y = -35f, headingRad = 0f,
                speed = 0f, targetSpeed = 0f,
                colorHex = 0xFF283442L, width = 28f, length = 60f,
                axisHorizontal = true, directionSign = 1f,
                isBankTruck = true, isParked = true,
                vehicleSpecId = "armored_bank_van",
                vehicleName = "East Vault Van",
                lootValue = 2200
            )
        )
        trafficList.add(
            TrafficAgent(
                id = nextVehicleAgentId++,
                x = -120f, y = 210f, headingRad = 0f,
                speed = 0f, targetSpeed = 0f,
                colorHex = 0xFFFF6B57L, width = 22f, length = 44f,
                axisHorizontal = true, directionSign = 1f,
                isParked = true,
                vehicleSpecId = "apex_gt",
                vehicleName = "Apex GT Coupe"
            )
        )
        trafficList.add(
            TrafficAgent(
                id = nextVehicleAgentId++,
                x = 1140f, y = ProceduralWorldGenerator.AIRFIELD_Y + 46f, headingRad = 0f,
                speed = 0f, targetSpeed = 0f,
                colorHex = 0xFF4ADE80L, width = 12f, length = 30f,
                axisHorizontal = true, directionSign = 1f,
                isParked = true,
                vehicleSpecId = "vortex_rr",
                vehicleName = "Vortex RR"
            )
        )

        // 2. Patrolling AI traffic including armored bank transports & police cruisers
        for (i in 0 until tCount) {
            val horizontal = i % 2 == 0
            val dir = if (i % 4 < 2) 1f else -1f
            val isEmergency = i == 0 || i == 7 || i == 15
            val isBankPatrol = !isEmergency && (i == 3 || i == 11)
            val chosen = carChoices[i % carChoices.size]
            val specId = when {
                isBankPatrol -> "armored_bank_van"
                isEmergency -> "meridian_s"
                else -> chosen.first
            }
            val specName = when {
                isBankPatrol -> "Armored Cash Truck"
                isEmergency -> "Patrol Interceptor"
                else -> chosen.second
            }
            val color = when {
                isBankPatrol -> 0xFF283442L
                isEmergency -> 0xFFEF4444L
                else -> chosen.third
            }
            val width = if (isBankPatrol) 28f else if (specId == "vortex_rr") 12f else 20f
            val length = if (isBankPatrol) 60f else if (specId == "titan_hauler") 62f else 42f
            val speed = when {
                isEmergency -> 165f
                isBankPatrol -> 100f
                else -> 95f + (i % 5) * 18f
            }

            if (horizontal) {
                val laneY = yRows[i % yRows.size] + dir * 16f
                var lx = -1250f + rng.nextFloat() * 2500f
                if (hypot(lx - player.x, laneY - player.y) < 180f) {
                    lx = if (lx >= 0f) lx + 260f else lx - 260f
                }
                trafficList.add(
                    TrafficAgent(
                        id = i, x = lx, y = laneY,
                        headingRad = if (dir > 0) 0f else PI.toFloat(),
                        speed = speed, targetSpeed = speed, colorHex = color,
                        width = width, length = length, axisHorizontal = true, directionSign = dir,
                        isEmergency = isEmergency, isBankTruck = isBankPatrol,
                        vehicleSpecId = specId, vehicleName = specName,
                        lootValue = if (isBankPatrol) 1800 else 0
                    )
                )
            } else {
                val laneX = xCols[i % xCols.size] - dir * 16f
                var ly = -480f + rng.nextFloat() * 1020f
                if (hypot(laneX - player.x, ly - player.y) < 180f) {
                    ly = if (ly >= 0f) ly - 260f else ly + 260f
                }
                trafficList.add(
                    TrafficAgent(
                        id = i, x = laneX, y = ly,
                        headingRad = if (dir > 0) (PI / 2).toFloat() else (-PI / 2).toFloat(),
                        speed = speed, targetSpeed = speed, colorHex = color,
                        width = width, length = length, axisHorizontal = false, directionSign = dir,
                        isEmergency = isEmergency, isBankTruck = isBankPatrol,
                        vehicleSpecId = specId, vehicleName = specName,
                        lootValue = if (isBankPatrol) 1800 else 0
                    )
                )
            }
        }

        val pCount = (qualityPreset.pedestrianCount * trafficDensityMultiplier).roundToInt().coerceIn(4, 48)
        val shirtColors = listOf(0xFFF59E0BL, 0xFF38BDF8L, 0xFFFB7185L, 0xFFA78BFAL, 0xFF4ADE80L, 0xFFF1F5F9L)
        for (i in 0 until pCount) {
            val onRow = i % 2 == 0
            val px = if (onRow) -620f + rng.nextFloat() * 1240f else xCols[i % xCols.size] + if (i % 4 < 2) 48f else -48f
            val py = if (onRow) yRows[i % 3] + if (i % 4 < 2) 48f else -48f else -400f + rng.nextFloat() * 820f
            val spd = 22f + rng.nextFloat() * 16f
            pedestrianList.add(
                PedestrianAgent(
                    id = i, x = px, y = py,
                    vx = if (onRow) spd else 0f,
                    vy = if (onRow) 0f else spd,
                    baseSpeed = spd,
                    shirtColorHex = shirtColors[i % shirtColors.size]
                )
            )
        }

        val wCount = qualityPreset.wildlifeCount
        for (i in 0 until wCount) {
            val wx = (rng.nextFloat() - 0.5f) * 2800f
            val wy = -1400f + rng.nextFloat() * 860f
            wildlifeList.add(
                WildlifeAgent(i, wx, wy, rng.nextFloat() * 6.28f, 34f + rng.nextFloat() * 24f, false, 0xFFD97706L)
            )
        }
        val fCount = qualityPreset.fishCount
        val fishPalette = listOf(0xFF2EE6D6L, 0xFFFFB347L, 0xFFFB7185L, 0xFFFDE047L, 0xFF60A5FAL)
        for (i in 0 until fCount) {
            val fx = (rng.nextFloat() - 0.5f) * 2800f
            val fy = ProceduralWorldGenerator.SHORELINE_Y + 120f + rng.nextFloat() * 980f
            wildlifeList.add(
                WildlifeAgent(100 + i, fx, fy, rng.nextFloat() * 6.28f, 48f + rng.nextFloat() * 38f, true, fishPalette[i % fishPalette.size])
            )
        }
    }

    private fun spawnInitialEndlessTraffic() {
        endlessObstacles.clear()
        for (i in 0 until 8) {
            endlessObstacles.add(
                EndlessObstacle(
                    id = nextObstacleId++,
                    laneIndex = rng.nextInt(-1, 2),
                    yOffset = -300f - i * 260f,
                    speed = 70f + rng.nextFloat() * 60f,
                    colorHex = listOf(0xFFE2E8F0L, 0xFF60A5FAL, 0xFFFF6B57L, 0xFFFFB347L, 0xFF34D399L).random(rng),
                    length = if (i % 4 == 0) 68f else 46f
                )
            )
        }
    }

    fun step(rawDt: Float, input: ControlInput): SimulationSnapshot {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        simTimeSec += dt
        if (bankRobCooldownSec > 0f) {
            bankRobCooldownSec = (bankRobCooldownSec - dt).coerceAtLeast(0f)
        }

        if (autoTimeCycle && currentMode != GameMode.AQUATIC_ADVENTURE) {
            timeOfDayHours = (timeOfDayHours + dt * 0.035f) % 24f
        }
        if (currentMode != GameMode.SANDBOX && simTimeSec > nextWeatherChangeSec) {
            weather = WeatherType.entries[rng.nextInt(WeatherType.entries.size)]
            nextWeatherChangeSec = simTimeSec + 80f + rng.nextFloat() * 60f
            banner = WorldEventBanner("WEATHER SHIFT: ${weather.label.uppercase()}")
        }
        windAngleRad += sin(simTimeSec * 0.12f) * dt * 0.08f

        banner = banner?.let {
            val rem = it.remainingSec - dt
            if (rem <= 0f) null else it.copy(remainingSec = rem)
        }

        when {
            currentMode == GameMode.ENDLESS_ROADS -> stepEndlessMode(dt, input)
            player.isAquatic -> stepAquaticPhysics(dt, input)
            player.isOnFoot -> stepOnFootPhysics(dt, input)
            else -> stepVehiclePhysics(dt, input)
        }

        stepLivingWorld(dt)
        stepBankAndHeistLoop(dt)
        stepCratesAndMission(dt)
        updateParticles(dt)

        val safehouse = world.nearestSafehouse(player.x, player.y)
        var full = 0
        var sim = 0
        var bg = 0
        for (t in trafficList) when (t.lod) {
            SimulationLod.FULL -> full++
            SimulationLod.SIMPLIFIED -> sim++
            SimulationLod.STATISTICAL -> bg++
        }
        for (p in pedestrianList) when (p.lod) {
            SimulationLod.FULL -> full++
            SimulationLod.SIMPLIFIED -> sim++
            SimulationLod.STATISTICAL -> bg++
        }

        return SimulationSnapshot(
            player = player,
            traffic = trafficList.toList(),
            pedestrians = pedestrianList.toList(),
            wildlife = wildlifeList.toList(),
            crates = cratesList.toList(),
            skids = skidsList.toList(),
            ripples = ripplesList.toList(),
            endlessObstacles = endlessObstacles.toList(),
            endlessDistanceM = endlessDistanceM,
            endlessScore = endlessScore,
            endlessLaneX = endlessLaneX,
            endlessSpeed = endlessSpeed,
            timeOfDayHours = timeOfDayHours,
            simTimeSec = simTimeSec,
            weather = weather,
            season = season,
            windAngleRad = windAngleRad,
            activeMission = activeMission,
            banner = banner,
            activeFullCount = full,
            activeSimCount = sim,
            activeBgCount = bg,
            collisionEventTick = collisionTick,
            pickupEventTick = pickupTick,
            heistRewardTick = heistRewardTick,
            lastHeistReward = lastHeistReward,
            safehouseTargetX = safehouse.x,
            safehouseTargetY = safehouse.y + safehouse.height * 0.5f + 34f
        )
    }

    private fun stepOnFootPhysics(dt: Float, input: ControlInput) {
        val sprint = if (input.handbrake) 1.55f else 1.0f
        val walkSpeed = 108f * sprint
        val turnRate = 3.4f
        val newHeading = player.headingRad + input.steer * turnRate * dt
        val movePower = (input.throttle - input.brake * 0.65f)
        val vx = cos(newHeading) * walkSpeed * movePower
        val vy = sin(newHeading) * walkSpeed * movePower

        var nx = player.x + vx * dt
        var ny = player.y + vy * dt

        // Building collision against streamed infinite chunk + core structures
        val radius = 12f
        for (b in world.getBuildingsNear(nx, ny, 220f)) {
            if (b.kind == BuildingKind.GAS_STATION || b.kind == BuildingKind.SOLAR_ARRAY) continue
            val dx = nx - b.x
            val dy = ny - b.y
            val hw = b.width * 0.5f + radius
            val hh = b.height * 0.5f + radius
            if (abs(dx) < hw && abs(dy) < hh) {
                val overlapX = hw - abs(dx)
                val overlapY = hh - abs(dy)
                if (overlapX < overlapY) {
                    nx += if (dx >= 0) overlapX else -overlapX
                } else {
                    ny += if (dy >= 0) overlapY else -overlapY
                }
            }
        }

        val spd = hypot(vx, vy)
        val nearVeh = findNearestEnterableVehicle(nx, ny, maxRange = 98f)
        player = player.copy(
            x = nx, y = ny, vx = vx, vy = vy,
            headingRad = newHeading,
            speed = spd,
            footPhase = player.footPhase + spd * dt * 0.14f,
            steerAngle = input.steer * 0.35f,
            biome = world.getBiomeAt(nx, ny),
            inGasZone = world.isNearGasStation(nx, ny),
            inBankZone = world.isNearBank(nx, ny) && bankRobCooldownSec <= 0f,
            inSafehouseZone = world.isNearSafehouse(nx, ny),
            nearbyVehicleId = nearVeh?.id,
            nearbyVehicleName = nearVeh?.vehicleName,
            nearbyIsBankTruck = nearVeh?.isBankTruck == true && nearVeh.lootValue > 0,
            drifting = false
        )
    }

    private fun stepVehiclePhysics(dt: Float, input: ControlInput) {
        val spec = activeVehicle
        val biome = world.getBiomeAt(player.x, player.y)
        val inWater = world.isWaterAt(player.x, player.y)
        val onRoad = biome == BiomeType.ROAD || biome == BiomeType.BRIDGE || biome == BiomeType.AIRFIELD

        val surfaceGrip = when {
            inWater -> 0.42f
            onRoad -> 1.0f
            biome == BiomeType.CITY -> 0.9f
            biome == BiomeType.DESERT -> 0.72f
            biome == BiomeType.BEACH -> 0.68f
            biome == BiomeType.MOUNTAIN -> 0.64f
            else -> 0.78f
        }
        val effectiveGrip = (spec.grip * surfaceGrip * weather.gripMultiplier).coerceIn(0.32f, 1.0f)

        var vx = player.vx
        var vy = player.vy
        val fx = cos(player.headingRad)
        val fy = sin(player.headingRad)
        val rx = -fy
        val ry = fx

        val forwardSpeed = vx * fx + vy * fy
        val lateralSpeed = vx * rx + vy * ry

        val hasFuel = player.fuel > 0.05f
        val effectiveThrottle = if (hasFuel) input.throttle else 0f

        var newForward = forwardSpeed
        if (effectiveThrottle > 0f) {
            val healthFactor = 0.65f + 0.35f * (player.health / 100f)
            newForward += spec.acceleration * effectiveThrottle * healthFactor * dt
        }
        if (input.brake > 0f) {
            if (forwardSpeed > 18f) {
                newForward -= spec.brakeForce * input.brake * dt
            } else {
                newForward -= spec.acceleration * 0.55f * input.brake * dt
            }
        }
        if (input.handbrake) {
            newForward *= (1f - 2.6f * dt).coerceAtLeast(0f)
        }

        val dragCoeff = if (inWater) 2.2f else if (onRoad) 0.48f else 0.85f
        newForward *= (1f - dragCoeff * dt).coerceAtLeast(0f)

        val maxSpd = if (inWater) spec.maxSpeed * 0.42f else spec.maxSpeed
        newForward = newForward.coerceIn(-maxSpd * 0.36f, maxSpd)

        val steerResponse = (abs(newForward) / 85f).coerceIn(0f, 1f)
        val dirSign = if (newForward >= -2f) 1f else -1f
        val handbrakeTurnBoost = if (input.handbrake) 1.38f else 1f
        val newHeading = player.headingRad + input.steer * spec.turnRate * steerResponse * dirSign * handbrakeTurnBoost * dt

        val lateralDamp = if (input.handbrake) 1.9f else (6.8f * effectiveGrip)
        val newLateral = lateralSpeed * (1f - lateralDamp * dt).coerceAtLeast(0f)

        val nfx = cos(newHeading)
        val nfy = sin(newHeading)
        val nrx = -nfy
        val nry = nfx

        vx = nfx * newForward + nrx * newLateral
        vy = nfy * newForward + nry * newLateral

        if (weather.windStrength > 0.3f) {
            val windScale = (weather.windStrength * 14f) / (spec.massKg / 1500f).coerceAtLeast(0.5f)
            vx += cos(windAngleRad) * windScale * dt
            vy += sin(windAngleRad) * windScale * dt
        }
        if (inWater) {
            val (cx, cy) = world.oceanCurrentAt(player.x, player.y, simTimeSec)
            vx += cx * dt * 1.4f
            vy += cy * dt * 1.4f
        }

        var nx = player.x + vx * dt
        var ny = player.y + vy * dt

        var newHealth = player.health
        val carRadius = spec.width * 0.62f
        for (b in world.getBuildingsNear(nx, ny, 240f)) {
            if (b.kind == BuildingKind.GAS_STATION || b.kind == BuildingKind.SOLAR_ARRAY) continue
            val dx = nx - b.x
            val dy = ny - b.y
            val hw = b.width * 0.5f + carRadius
            val hh = b.height * 0.5f + carRadius
            if (abs(dx) < hw && abs(dy) < hh) {
                val overlapX = hw - abs(dx)
                val overlapY = hh - abs(dy)
                val impactSpeed = hypot(vx, vy)
                if (overlapX < overlapY) {
                    nx += if (dx >= 0) overlapX else -overlapX
                    vx = -vx * 0.35f
                } else {
                    ny += if (dy >= 0) overlapY else -overlapY
                    vy = -vy * 0.35f
                }
                if (impactSpeed > 65f) {
                    newHealth = (newHealth - (impactSpeed * 0.045f)).coerceAtLeast(5f)
                    collisionTick++
                }
            }
        }

        for (t in trafficList) {
            if (t.lod != SimulationLod.FULL) continue
            val dx = nx - t.x
            val dy = ny - t.y
            val minD = 26f
            val d = hypot(dx, dy)
            if (d in 0.1f..minD) {
                val push = (minD - d) * 0.6f
                nx += (dx / d) * push
                ny += (dy / d) * push
                vx *= 0.6f
                vy *= 0.6f
                if (hypot(vx, vy) > 50f) {
                    newHealth = (newHealth - 3.5f).coerceAtLeast(5f)
                    collisionTick++
                }
            }
        }

        val speedMag = hypot(vx, vy)
        val stepDist = hypot(nx - player.x, ny - player.y)

        val bumpAmp = if (onRoad) 0.4f else 2.8f
        val susp = sin(simTimeSec * 14f) * (speedMag / spec.maxSpeed) * bumpAmp * (1f - spec.suspensionStiffness * 0.5f)

        val slip = (abs(newLateral) / 65f).coerceIn(0f, 1f)
        val isDrifting = (slip > 0.34f || input.handbrake) && speedMag > 75f && !inWater

        if (isDrifting) {
            skidsList.add(SkidMark(player.x, player.y, nx, ny, 0.55f))
            if (skidsList.size > 110) skidsList.removeAt(0)
        }
        if (inWater && speedMag > 25f) {
            ripplesList.add(RippleParticle(nx, ny, 0f, 1.0f, true))
        }

        val nearGas = world.isNearGasStation(nx, ny)
        val newFuel = if (nearGas) {
            (player.fuel + 22f * dt).coerceAtMost(spec.fuelCapacity)
        } else {
            (player.fuel - spec.fuelBurnRate * (0.15f + effectiveThrottle * 0.85f) * dt).coerceAtLeast(0f)
        }
        if (nearGas && newHealth < 100f) {
            newHealth = (newHealth + 18f * dt).coerceAtMost(100f)
        }

        if (ny > ProceduralWorldGenerator.SHORELINE_Y + 95f && abs(nx) > 48f && currentMode == GameMode.FREE_ROAM) {
            banner = WorldEventBanner("WATER DETECTED — TAP SWIM TO DIVE", remainingSec = 1.6f)
        }

        player = player.copy(
            x = nx, y = ny, vx = vx, vy = vy,
            headingRad = newHeading,
            speed = speedMag,
            steerAngle = input.steer * 0.55f,
            suspensionOffset = susp,
            wheelSlip = slip,
            fuel = newFuel,
            health = newHealth,
            brakeLightsOn = input.brake > 0.05f || input.handbrake,
            inGasZone = nearGas,
            inBankZone = world.isNearBank(nx, ny) && bankRobCooldownSec <= 0f,
            inSafehouseZone = world.isNearSafehouse(nx, ny),
            biome = biome,
            odometerKm = player.odometerKm + stepDist * 0.002f,
            drifting = isDrifting,
            nearbyVehicleId = null,
            nearbyVehicleName = null,
            nearbyIsBankTruck = false
        )
    }

    private fun stepAquaticPhysics(dt: Float, input: ControlInput) {
        val spec = activeAquatic
        val (curX, curY) = world.oceanCurrentAt(player.x, player.y, simTimeSec)

        val newHeading = player.headingRad + input.steer * spec.turnRate * dt
        val thrust = if (input.handbrake) spec.boostSpeed else spec.swimSpeed
        val movePower = input.throttle - input.brake * 0.65f

        var vx = player.vx + cos(newHeading) * thrust * movePower * dt * 2.2f + curX * dt * 1.15f
        var vy = player.vy + sin(newHeading) * thrust * movePower * dt * 2.2f + curY * dt * 1.15f

        val damp = (1f - (1f - spec.drag) * 14f * dt).coerceIn(0.65f, 0.99f)
        vx *= damp
        vy *= damp

        val nx = player.x + vx * dt
        val ny = player.y + vy * dt

        var depth = player.depth
        var breachH = player.breachHeight
        var breachVz = player.breachVz

        if (breachH > 0f || (input.jumpOrBreach && depth < 6f)) {
            if (breachH == 0f && input.jumpOrBreach) {
                breachVz = 22f * customGravityMultiplier
                ripplesList.add(RippleParticle(nx, ny, 0f, 1.3f, true))
            }
            breachVz -= 34f * customGravityMultiplier * dt
            breachH += breachVz * dt
            if (breachH <= 0f) {
                breachH = 0f
                breachVz = 0f
                depth = 2f
                ripplesList.add(RippleParticle(nx, ny, 0f, 1.2f, true))
            }
        } else {
            val buoyancyPull = -spec.buoyancy * 3.8f
            val diveInput = if (input.diveDown) 9.5f else if (input.jumpOrBreach) -8.5f else 0f
            depth = (depth + (buoyancyPull + diveInput) * dt).coerceIn(0f, 38f)
        }

        val oxy = if (depth < 5f || breachH > 0f) {
            (player.oxygen + 30f * dt).coerceAtMost(spec.maxOxygen)
        } else {
            (player.oxygen - 1.4f * dt).coerceAtLeast(10f)
        }

        if (hypot(vx, vy) > 25f && rng.nextFloat() < 0.35f) {
            ripplesList.add(RippleParticle(nx, ny, 0f, 0.9f, true))
        }

        player = player.copy(
            x = nx, y = ny, vx = vx, vy = vy,
            headingRad = newHeading,
            speed = hypot(vx, vy),
            steerAngle = input.steer * 0.4f,
            depth = depth,
            breachHeight = breachH,
            breachVz = breachVz,
            oxygen = oxy,
            biome = world.getBiomeAt(nx, ny),
            odometerKm = player.odometerKm + hypot(nx - player.x, ny - player.y) * 0.002f,
            drifting = false
        )
    }

    private fun stepEndlessMode(dt: Float, input: ControlInput) {
        val accel = input.throttle * 140f - input.brake * 220f
        endlessSpeed = (endlessSpeed + accel * dt + 4f * dt).coerceIn(110f, activeVehicle.maxSpeed * 1.15f)
        endlessLaneX = (endlessLaneX + input.steer * 210f * dt).coerceIn(-115f, 115f)

        val dDist = endlessSpeed * dt * 0.25f
        endlessDistanceM += dDist
        endlessScore += (dDist * (1f + endlessSpeed / 250f)).roundToInt()

        var hit = false
        for (obs in endlessObstacles) {
            obs.yOffset += (endlessSpeed - obs.speed) * dt
            val ox = obs.laneIndex * 88f
            if (abs(endlessLaneX - ox) < 34f && abs(obs.yOffset) < (obs.length * 0.5f + 22f)) {
                hit = true
                obs.yOffset = -1100f - rng.nextFloat() * 350f
                obs.laneIndex = rng.nextInt(-1, 2)
            }
            if (obs.yOffset > 460f) {
                obs.yOffset = -950f - rng.nextFloat() * 480f
                obs.laneIndex = rng.nextInt(-1, 2)
            }
        }

        val health = if (hit) {
            endlessSpeed *= 0.6f
            collisionTick++
            banner = WorldEventBanner("TRAFFIC IMPACT!", isWarning = true, remainingSec = 1.4f)
            (player.health - 18f).coerceAtLeast(0f)
        } else player.health

        if (health <= 0f) {
            banner = WorldEventBanner("RUN ENDED — RESTARTING", isWarning = true, remainingSec = 2.0f)
            endlessDistanceM = 0f
            endlessScore = 0
            player = player.copy(health = 100f, fuel = activeVehicle.fuelCapacity)
        } else {
            player = player.copy(
                x = endlessLaneX,
                speed = endlessSpeed,
                steerAngle = input.steer * 0.4f,
                health = health,
                brakeLightsOn = input.brake > 0.1f,
                biome = BiomeType.ROAD
            )
        }
    }

    private fun stepLivingWorld(dt: Float) {
        val px = player.x
        val py = player.y
        var closestPoliceDist = Float.MAX_VALUE

        for (t in trafficList) {
            val d = hypot(t.x - px, t.y - py)
            t.lod = when {
                d < SimulationLod.FULL.maxDistance -> SimulationLod.FULL
                d < SimulationLod.SIMPLIFIED.maxDistance -> SimulationLod.SIMPLIFIED
                else -> SimulationLod.STATISTICAL
            }

            if (t.isParked) continue

            // Police patrol pursuit AI when player has wanted stars!
            if (t.isEmergency && player.wantedStars > 0 && currentMode != GameMode.ENDLESS_ROADS) {
                t.isChasing = true
                closestPoliceDist = minOf(closestPoliceDist, d)
                val targetAngle = atan2(py - t.y, px - t.x)
                val chaseSpeed = (135f + player.wantedStars * 18f).coerceAtMost(245f)
                t.headingRad = targetAngle
                t.speed = chaseSpeed
                t.x += cos(targetAngle) * chaseSpeed * dt
                t.y += sin(targetAngle) * chaseSpeed * dt
                continue
            } else {
                t.isChasing = false
            }

            var stopForSignal = false
            if (t.lod != SimulationLod.STATISTICAL && !t.isEmergency) {
                for (sig in world.getTrafficSignalsNear(t.x, t.y, 120f)) {
                    val ds = hypot(t.x - sig.x, t.y - sig.y)
                    if (ds in 34f..72f) {
                        val greenH = world.isSignalGreenHorizontal(sig, simTimeSec)
                        val shouldStop = if (t.axisHorizontal) !greenH else greenH
                        if (shouldStop) {
                            stopForSignal = true
                            break
                        }
                    }
                }
            }

            val spd = if (stopForSignal) 0f else t.targetSpeed
            t.speed = t.speed + (spd - t.speed) * (dt * 4.5f).coerceAtMost(1f)

            if (t.axisHorizontal) {
                t.x += t.directionSign * t.speed * dt
                if (t.x > 1620f) t.x = -1460f
                if (t.x < -1460f) t.x = 1620f
            } else {
                t.y += t.directionSign * t.speed * dt
                if (t.y > 600f) t.y = -600f
                if (t.y < -600f) t.y = 600f
            }
        }

        // Wanted cooldown when player outruns patrol cars
        if (player.wantedStars > 0) {
            val cd = if (closestPoliceDist > 360f) player.wantedCooldownSec - dt else (player.wantedCooldownSec + dt * 0.25f).coerceAtMost(22f)
            if (cd <= 0f) {
                player = player.copy(wantedStars = 0, wantedCooldownSec = 0f)
                banner = WorldEventBanner("WANTED LEVEL CLEARED!")
            } else {
                player = player.copy(wantedCooldownSec = cd)
            }
        }

        val rainHurry = if (weather == WeatherType.RAIN || weather == WeatherType.STORM) 1.45f else 1.0f
        for (p in pedestrianList) {
            val d = hypot(p.x - px, p.y - py)
            p.lod = when {
                d < SimulationLod.FULL.maxDistance -> SimulationLod.FULL
                d < SimulationLod.SIMPLIFIED.maxDistance -> SimulationLod.SIMPLIFIED
                else -> SimulationLod.STATISTICAL
            }
            p.x += p.vx * rainHurry * dt
            p.y += p.vy * rainHurry * dt
            if (p.x > 700f || p.x < -700f) p.vx = -p.vx
            if (p.y > 420f || p.y < -480f) p.vy = -p.vy
        }

        for (w in wildlifeList) {
            val d = hypot(w.x - px, w.y - py)
            w.lod = if (d < 520f) SimulationLod.FULL else if (d < 1200f) SimulationLod.SIMPLIFIED else SimulationLod.STATISTICAL
            w.angle += sin(simTimeSec * 0.9f + w.id) * dt * 0.65f
            w.x += cos(w.angle) * w.speed * dt
            w.y += sin(w.angle) * w.speed * dt
            if (w.isAquaticFish) {
                if (w.y < py - 1100f) w.angle = (PI / 2).toFloat()
                if (w.y > py + 1100f) w.angle = (-PI / 2).toFloat()
            } else {
                if (abs(w.y - py) > 1200f) w.angle = if (w.y > py) (-PI / 2).toFloat() else (PI / 2).toFloat()
            }
            if (abs(w.x - px) > 1600f) w.angle = PI.toFloat() - w.angle
        }
    }

    private fun stepBankAndHeistLoop(dt: Float) {
        if (player.carryingLootCredits > 0 && world.isNearSafehouse(player.x, player.y)) {
            val payout = player.carryingLootCredits
            lastHeistReward = payout
            heistRewardTick++
            player = player.copy(
                carryingLootCredits = 0,
                wantedStars = 0,
                wantedCooldownSec = 0f
            )
            pickupTick++
            banner = WorldEventBanner("HEIST BANKED! +$payout CR", remainingSec = 4.5f)
        }
    }

    private fun stepCratesAndMission(dt: Float) {
        var collectedThisTick = 0
        for (i in cratesList.indices) {
            val c = cratesList[i]
            if (!c.collected && hypot(player.x - c.x, player.y - c.y) < 42f) {
                cratesList[i] = c.copy(collected = true)
                collectedThisTick++
                pickupTick++
                banner = WorldEventBanner("SALVAGE CRATE +${c.value} CR")
            }
        }

        val mState = activeMission ?: return
        if (mState.completed || mState.failed) return

        val newRem = (mState.remainingSec - dt).coerceAtLeast(0f)
        val newElapsed = mState.elapsedSec + dt
        val newCollected = mState.cratesCollected + collectedThisTick

        val won = if (mState.mission.isAquatic && mState.mission.crateGoal > 0) {
            newCollected >= mState.mission.crateGoal
        } else {
            hypot(player.x - mState.mission.targetX, player.y - mState.mission.targetY) < 64f
        }

        if (won) {
            activeMission = mState.copy(
                remainingSec = newRem, elapsedSec = newElapsed,
                cratesCollected = newCollected, completed = true
            )
            pickupTick++
            banner = WorldEventBanner("MISSION COMPLETE! +${mState.mission.rewardCredits} CR")
        } else if (newRem <= 0f) {
            activeMission = mState.copy(remainingSec = 0f, elapsedSec = newElapsed, failed = true)
            banner = WorldEventBanner("MISSION TIME EXPIRED", isWarning = true)
        } else {
            activeMission = mState.copy(remainingSec = newRem, elapsedSec = newElapsed, cratesCollected = newCollected)
        }
    }

    private fun updateParticles(dt: Float) {
        val iter = ripplesList.iterator()
        while (iter.hasNext()) {
            val r = iter.next()
            if (r.age + dt >= r.maxAge) iter.remove()
        }
        for (i in ripplesList.indices) {
            val r = ripplesList[i]
            ripplesList[i] = r.copy(age = r.age + dt)
        }
        if (ripplesList.size > 40) {
            ripplesList.removeAt(0)
        }
    }

    fun applySaveState(x: Float, y: Float, fuel: Float, health: Float, timeHours: Float, weatherStr: String, aquatic: Boolean, odometer: Float) {
        player = player.copy(x = x, y = y, fuel = fuel, health = health, isAquatic = aquatic, isOnFoot = false, odometerKm = odometer)
        timeOfDayHours = timeHours
        weather = WeatherType.entries.find { it.name == weatherStr } ?: WeatherType.CLEAR
        banner = WorldEventBanner("SAVE LOADED")
    }
}
