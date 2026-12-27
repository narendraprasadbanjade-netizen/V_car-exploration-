package com.example.engine.core

import androidx.compose.ui.graphics.Color

enum class AppDestination(val label: String) {
    MENU("Hub"),
    PLAY("Play"),
    MAP("Map"),
    GARAGE("Garage"),
    MISSIONS("Missions"),
    SAVES("Saves"),
    STUDIO("Studio")
}

enum class GameMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val startsAquatic: Boolean = false
) {
    FREE_ROAM(
        id = "free_roam",
        title = "Free Roam",
        subtitle = "Open Continent",
        description = "Drive seamlessly from skyscrapers to alpine peaks and dive straight into the bay."
    ),
    ENDLESS_ROADS(
        id = "endless_roads",
        title = "Endless Roads",
        subtitle = "Coastal Highway Run",
        description = "High-speed traffic weaving on an endless streaming highway with combo scoring."
    ),
    CITY_LIFE(
        id = "city_life",
        title = "City Life",
        subtitle = "Living Traffic & AI",
        description = "Navigate signalized intersections, pedestrians, malls, and weather-reactive streets."
    ),
    AQUATIC_ADVENTURE(
        id = "aquatic",
        title = "Aquatic Adventure",
        subtitle = "Coral Reef & Currents",
        description = "Swim with buoyancy physics, currents, fish schools, jumping breaches, and salvage crates.",
        startsAquatic = true
    ),
    MISSIONS(
        id = "missions",
        title = "Missions",
        subtitle = "8 Timed Objectives",
        description = "Complete cargo runs, reef salvage dives, alpine switchbacks, and night rain drifts."
    ),
    SANDBOX(
        id = "sandbox",
        title = "Sandbox",
        subtitle = "World Controls",
        description = "Manipulate weather, time of day, traffic density, wind, and vehicle physics live."
    )
}

enum class WeatherType(
    val label: String,
    val gripMultiplier: Float,
    val fogAlpha: Float,
    val windStrength: Float,
    val rainIntensity: Float
) {
    CLEAR("Clear", 1.0f, 0.0f, 0.15f, 0f),
    FOG("Coastal Fog", 0.92f, 0.34f, 0.25f, 0f),
    RAIN("Rain", 0.72f, 0.18f, 0.50f, 0.65f),
    STORM("Storm", 0.56f, 0.28f, 0.95f, 1.0f),
    SNOW("Alpine Snow", 0.48f, 0.22f, 0.60f, 0.55f)
}

enum class Season(val label: String, val foliageTint: Long) {
    SPRING("Spring", 0xFF3E8C54),
    SUMMER("Summer", 0xFF2D6E42),
    AUTUMN("Autumn", 0xFF9C662F),
    WINTER("Winter", 0xFF8CA5B5)
}

enum class QualityPreset(
    val label: String,
    val trafficCount: Int,
    val pedestrianCount: Int,
    val wildlifeCount: Int,
    val fishCount: Int,
    val shadowDetail: Boolean,
    val particleMultiplier: Float,
    val viewScale: Float
) {
    LOW("Low", 8, 8, 6, 12, false, 0.4f, 0.85f),
    MEDIUM("Medium", 16, 16, 12, 22, true, 0.7f, 1.0f),
    HIGH("High", 24, 24, 18, 34, true, 1.0f, 1.1f),
    ULTRA("Ultra", 34, 34, 26, 48, true, 1.35f, 1.2f)
}

enum class CameraMode(val label: String) {
    THIRD_PERSON("3rd Person"),
    COCKPIT("Cockpit")
}

enum class BiomeType(val label: String, val isWater: Boolean = false) {
    DEEP_OCEAN("Deep Ocean", true),
    CORAL_REEF("Coral Reef", true),
    BEACH("Sandy Beach"),
    VALLEY("Green Valley"),
    FOREST("Pine Forest"),
    MOUNTAIN("Alpine Peak"),
    CITY("Metropolis"),
    DESERT("Mesa Desert"),
    AIRFIELD("Desert Airfield"),
    ROAD("Asphalt Road"),
    BRIDGE("Suspension Bridge")
}

enum class SimulationLod(val label: String, val maxDistance: Float) {
    FULL("FULL", 420f),
    SIMPLIFIED("SIM", 1050f),
    STATISTICAL("BG", Float.MAX_VALUE)
}

data class VehicleSpec(
    val id: String,
    val name: String,
    val category: String,
    val maxSpeed: Float,       // world units/sec (~pixels/sec, scaled to km/h)
    val acceleration: Float,
    val brakeForce: Float,
    val turnRate: Float,       // rad/sec
    val grip: Float,           // 0..1
    val suspensionStiffness: Float,
    val massKg: Int,
    val fuelCapacity: Float,
    val fuelBurnRate: Float,
    val width: Float,
    val length: Float,
    val defaultColorHex: Long,
    val costCredits: Int,
    val description: String
)

data class AquaticSpec(
    val id: String,
    val name: String,
    val category: String,
    val swimSpeed: Float,
    val boostSpeed: Float,
    val turnRate: Float,
    val buoyancy: Float,
    val drag: Float,
    val maxOxygen: Float,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val description: String
)

object Catalog {
    val vehicles: List<VehicleSpec> = listOf(
        VehicleSpec(
            id = "apex_gt",
            name = "Apex GT Coupe",
            category = "Sports Car",
            maxSpeed = 380f,
            acceleration = 260f,
            brakeForce = 360f,
            turnRate = 2.8f,
            grip = 0.94f,
            suspensionStiffness = 0.92f,
            massKg = 1420,
            fuelCapacity = 64f,
            fuelBurnRate = 0.58f,
            width = 22f,
            length = 44f,
            defaultColorHex = 0xFFFFB347,
            costCredits = 0,
            description = "Razor-sharp aero coupe tuned for wet city boulevards and coastal sweepers."
        ),
        VehicleSpec(
            id = "meridian_s",
            name = "Meridian Sedan",
            category = "Sedan",
            maxSpeed = 290f,
            acceleration = 185f,
            brakeForce = 290f,
            turnRate = 2.5f,
            grip = 0.88f,
            suspensionStiffness = 0.68f,
            massKg = 1640,
            fuelCapacity = 72f,
            fuelBurnRate = 0.42f,
            width = 23f,
            length = 46f,
            defaultColorHex = 0xFF60A5FA,
            costCredits = 0,
            description = "Balanced daily cruiser with compliant damping and forgiving traction."
        ),
        VehicleSpec(
            id = "kodiak_4x4",
            name = "Kodiak 4x4",
            category = "SUV",
            maxSpeed = 255f,
            acceleration = 170f,
            brakeForce = 260f,
            turnRate = 2.3f,
            grip = 0.96f,
            suspensionStiffness = 0.55f,
            massKg = 2380,
            fuelCapacity = 95f,
            fuelBurnRate = 0.66f,
            width = 26f,
            length = 50f,
            defaultColorHex = 0xFF2EE6D6,
            costCredits = 250,
            description = "Long-travel off-road suspension built for alpine snow and forest trails."
        ),
        VehicleSpec(
            id = "titan_hauler",
            name = "Titan Hauler",
            category = "Cargo Truck",
            maxSpeed = 210f,
            acceleration = 120f,
            brakeForce = 215f,
            turnRate = 1.65f,
            grip = 0.82f,
            suspensionStiffness = 0.45f,
            massKg = 5400,
            fuelCapacity = 160f,
            fuelBurnRate = 0.85f,
            width = 30f,
            length = 68f,
            defaultColorHex = 0xFFFF6B57,
            costCredits = 400,
            description = "Heavy diesel rig with high inertia, wide turning radius, and massive tank."
        ),
        VehicleSpec(
            id = "metro_coach",
            name = "Metro Transit Bus",
            category = "Bus",
            maxSpeed = 195f,
            acceleration = 105f,
            brakeForce = 200f,
            turnRate = 1.45f,
            grip = 0.80f,
            suspensionStiffness = 0.40f,
            massKg = 9200,
            fuelCapacity = 210f,
            fuelBurnRate = 1.05f,
            width = 30f,
            length = 80f,
            defaultColorHex = 0xFFE2E8F0,
            costCredits = 550,
            description = "City commuter coach built for steady avenue cruising and passenger routes."
        ),
        VehicleSpec(
            id = "vortex_rr",
            name = "Vortex RR",
            category = "Motorcycle",
            maxSpeed = 420f,
            acceleration = 340f,
            brakeForce = 390f,
            turnRate = 3.55f,
            grip = 0.84f,
            suspensionStiffness = 0.85f,
            massKg = 210,
            fuelCapacity = 22f,
            fuelBurnRate = 0.34f,
            width = 12f,
            length = 30f,
            defaultColorHex = 0xFF4ADE80,
            costCredits = 300,
            description = "Ultra-agile superbike; explosive acceleration, sensitive to wet roads."
        ),
        VehicleSpec(
            id = "armored_bank_van",
            name = "Reserve Vault Van",
            category = "Armored Truck",
            maxSpeed = 240f,
            acceleration = 148f,
            brakeForce = 245f,
            turnRate = 1.95f,
            grip = 0.86f,
            suspensionStiffness = 0.58f,
            massKg = 6800,
            fuelCapacity = 140f,
            fuelBurnRate = 0.78f,
            width = 28f,
            length = 60f,
            defaultColorHex = 0xFF334155,
            costCredits = 0,
            description = "Reinforced armored bullion transport — steal it on the streets for massive bank heist payouts."
        )
    )

    val aquaticCharacters: List<AquaticSpec> = listOf(
        AquaticSpec(
            id = "azure_dolphin",
            name = "Tide Dancer",
            category = "Pelagic Dolphin",
            swimSpeed = 185f,
            boostSpeed = 310f,
            turnRate = 3.2f,
            buoyancy = 0.6f,
            drag = 0.92f,
            maxOxygen = 100f,
            primaryColorHex = 0xFF2EE6D6,
            accentColorHex = 0xFFE0FFFC,
            description = "Graceful swimmer capable of high leaps across ocean surface waves."
        ),
        AquaticSpec(
            id = "reef_manta",
            name = "Coral Glider",
            category = "Reef Manta",
            swimSpeed = 155f,
            boostSpeed = 260f,
            turnRate = 2.6f,
            buoyancy = 0.35f,
            drag = 0.95f,
            maxOxygen = 120f,
            primaryColorHex = 0xFF38BDF8,
            accentColorHex = 0xFF0F172A,
            description = "Wide hydrofoil wings glide effortlessly through strong underwater currents."
        ),
        AquaticSpec(
            id = "abyss_diver",
            name = "Deep Explorer",
            category = "Research Diver",
            swimSpeed = 135f,
            boostSpeed = 220f,
            turnRate = 2.8f,
            buoyancy = 0.1f,
            drag = 0.88f,
            maxOxygen = 140f,
            primaryColorHex = 0xFFFFB347,
            accentColorHex = 0xFF1F2F3C,
            description = "Dual-tank salvage specialist equipped for deep crate recovery dives."
        )
    )

    val paintSwatches: List<Long> = listOf(
        0xFFFFB347, // Amber Gold
        0xFF2EE6D6, // Teal Horizon
        0xFF60A5FA, // Cobalt Sky
        0xFFFF6B57, // Signal Coral
        0xFF4ADE80, // Emerald
        0xFFE2E8F0, // Glacier Silver
        0xFFA78BFA, // Dusk Violet
        0xFFFB7185  // Sunset Rose
    )

    fun vehicleById(id: String): VehicleSpec = vehicles.find { it.id == id } ?: vehicles.first()
    fun aquaticById(id: String): AquaticSpec = aquaticCharacters.find { it.id == id } ?: aquaticCharacters.first()
}

data class MissionDef(
    val id: String,
    val title: String,
    val biomeLabel: String,
    val mode: GameMode,
    val targetX: Float,
    val targetY: Float,
    val startX: Float,
    val startY: Float,
    val timeLimitSec: Int,
    val rewardCredits: Int,
    val difficulty: String,
    val description: String,
    val recommendedVehicleId: String,
    val isAquatic: Boolean = false,
    val crateGoal: Int = 0
)

object MissionCatalog {
    val all: List<MissionDef> = listOf(
        MissionDef(
            id = "m_city_express",
            title = "Harbor Express",
            biomeLabel = "City",
            mode = GameMode.CITY_LIFE,
            startX = -520f, startY = 80f,
            targetX = 520f, targetY = -360f,
            timeLimitSec = 65,
            rewardCredits = 180,
            difficulty = "Easy",
            description = "Deliver telemetry across downtown boulevards before the signal lock closes.",
            recommendedVehicleId = "apex_gt"
        ),
        MissionDef(
            id = "m_fuel_run",
            title = "Bay Fuel Run",
            biomeLabel = "Coast",
            mode = GameMode.FREE_ROAM,
            startX = -200f, startY = 300f,
            targetX = 820f, targetY = 340f,
            timeLimitSec = 75,
            rewardCredits = 220,
            difficulty = "Easy",
            description = "Cross the suspension bridge to the coastal service depot under tight fuel economy.",
            recommendedVehicleId = "meridian_s"
        ),
        MissionDef(
            id = "m_alpine_pass",
            title = "Alpine Switchbacks",
            biomeLabel = "Mountains",
            mode = GameMode.FREE_ROAM,
            startX = 120f, startY = -520f,
            targetX = -980f, targetY = -1020f,
            timeLimitSec = 90,
            rewardCredits = 320,
            difficulty = "Medium",
            description = "Climb the winding north ridge road to reach the summit weather station.",
            recommendedVehicleId = "kodiak_4x4"
        ),
        MissionDef(
            id = "m_coral_salvage",
            title = "Coral Crate Salvage",
            biomeLabel = "Ocean Reef",
            mode = GameMode.AQUATIC_ADVENTURE,
            startX = 420f, startY = 1120f,
            targetX = 680f, targetY = 1480f,
            timeLimitSec = 100,
            rewardCredits = 300,
            difficulty = "Medium",
            description = "Collect 3 sunken explorer crates scattered along the sunlit coral reef.",
            recommendedVehicleId = "apex_gt",
            isAquatic = true,
            crateGoal = 3
        ),
        MissionDef(
            id = "m_midnight_drift",
            title = "Midnight Rain Run",
            biomeLabel = "City",
            mode = GameMode.CITY_LIFE,
            startX = -680f, startY = -200f,
            targetX = 420f, targetY = 260f,
            timeLimitSec = 60,
            rewardCredits = 350,
            difficulty = "Hard",
            description = "Navigate wet neon avenues with reduced tire traction in heavy night rain.",
            recommendedVehicleId = "vortex_rr"
        ),
        MissionDef(
            id = "m_heavy_cargo",
            title = "Freight Corridor",
            biomeLabel = "Highway",
            mode = GameMode.FREE_ROAM,
            startX = -1080f, startY = 260f,
            targetX = 960f, targetY = -140f,
            timeLimitSec = 110,
            rewardCredits = 400,
            difficulty = "Hard",
            description = "Haul heavy industrial supplies from the west valley farm to the east pier.",
            recommendedVehicleId = "titan_hauler"
        ),
        MissionDef(
            id = "m_reef_sprint",
            title = "Current Sprint",
            biomeLabel = "Deep Ocean",
            mode = GameMode.AQUATIC_ADVENTURE,
            startX = -460f, startY = 1180f,
            targetX = 240f, targetY = 1640f,
            timeLimitSec = 85,
            rewardCredits = 380,
            difficulty = "Hard",
            description = "Ride ocean currents and breach waves while recovering 4 submerged beacons.",
            recommendedVehicleId = "apex_gt",
            isAquatic = true,
            crateGoal = 4
        ),
        MissionDef(
            id = "m_grand_tour",
            title = "Wild World Grand Tour",
            biomeLabel = "Continent",
            mode = GameMode.FREE_ROAM,
            startX = -1120f, startY = -880f,
            targetX = 1180f, targetY = 760f,
            timeLimitSec = 135,
            rewardCredits = 550,
            difficulty = "Expert",
            description = "Full coast-to-peak expedition across every biome in the continent.",
            recommendedVehicleId = "apex_gt"
        )
    )
}

data class PerformanceStats(
    val fps: Int = 60,
    val frameTimeMs: Float = 16.6f,
    val usedMemoryMb: Int = 42,
    val activeEntitiesFull: Int = 0,
    val activeEntitiesSim: Int = 0,
    val activeEntitiesBg: Int = 0,
    val loadedChunks: Int = 0
)

fun Long.toComposeColor(): Color = Color(this)
