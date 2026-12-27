package com.example.engine.world

import com.example.engine.core.BiomeType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

data class WorldBuilding(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val floors: Int,
    val kind: BuildingKind,
    val colorSeed: Float
)

enum class BuildingKind {
    SKYSCRAPER,
    APARTMENT,
    MALL,
    RESTAURANT,
    GAS_STATION,
    VILLAGE_HOUSE,
    FARM_BARN,
    BANK,
    SAFEHOUSE,
    OUTPOST_TOWER,
    HANGAR,
    WAREHOUSE,
    LIGHTHOUSE,
    SOLAR_ARRAY,
    RUIN_ARCH
}

data class WorldTree(
    val x: Float,
    val y: Float,
    val radius: Float,
    val kind: Int // 0 = pine, 1 = broadleaf, 2 = palm
)

data class TrafficSignalNode(
    val x: Float,
    val y: Float,
    val phaseOffset: Float
)

data class AquaticCrate(
    val id: String,
    val x: Float,
    val y: Float,
    val collected: Boolean = false,
    val value: Int = 50
)

data class CoralReefNode(
    val x: Float,
    val y: Float,
    val radius: Float,
    val hueIndex: Int
)

data class RoadSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val width: Float,
    val isBridge: Boolean = false,
    val isHighway: Boolean = false
)

data class WorldPointOfInterest(
    val id: String,
    val name: String,
    val category: String,
    val x: Float,
    val y: Float
)

data class DistrictLabel(
    val name: String,
    val x: Float,
    val y: Float
)

data class WorldChunk(
    val cx: Int,
    val cy: Int,
    val biome: BiomeType,
    val roads: List<RoadSegment>,
    val buildings: List<WorldBuilding>,
    val trees: List<WorldTree>,
    val signals: List<TrafficSignalNode>,
    val banks: List<WorldBuilding>,
    val safehouses: List<WorldBuilding>,
    val gasStations: List<WorldBuilding>,
    val reefs: List<CoralReefNode>,
    val districtLabel: DistrictLabel?
)

/**
 * Infinite combined seamless procedural world generator for Wild World.
 *
 * Combines ONE unified endless open world (zero separate maps, zero edge walls):
 * - Core Hub (origin -2200..2200): Downtown Metro, Grand Reserve Bank, Eastside Vault Bank,
 *   West & Desert Safehouses, Horizon Mall, Mesa Desert Airfield, Mount Apex switchbacks,
 *   Emerald Lake, Westport Beach, Bay Suspension Bridge, and Sunlit Coral Reefs.
 * - Infinite Chunk Streaming (720u chunks in every direction forever):
 *   Seamless arterial highways, biome blending across City / Mesa Desert / Redwood Forest /
 *   Alpine Mountains / Valley Farms / Beach / Ocean Reefs, plus deterministic random structures
 *   (Skyscrapers, Banks, Safehouses, Gas Stations, Hangars, Warehouses, Outpost Towers,
 *    Lighthouses, Solar Arrays, Ruin Arches, Barns, Houses, Malls, Restaurants).
 */
class ProceduralWorldGenerator(val seed: Long = 20261226L) {

    companion object {
        const val WORLD_HALF_SIZE = 2200f // Core hand-crafted hub half-extent
        const val CHUNK_SIZE = 720f
        const val MAX_CACHED_CHUNKS = 144

        const val CITY_MIN_X = -760f
        const val CITY_MAX_X = 680f
        const val CITY_MIN_Y = -480f
        const val CITY_MAX_Y = 380f
        const val DESERT_MIN_X = 760f
        const val DESERT_MAX_X = 2050f
        const val DESERT_MIN_Y = -1450f
        const val DESERT_MAX_Y = 380f
        const val AIRFIELD_X1 = 1040f
        const val AIRFIELD_X2 = 1860f
        const val AIRFIELD_Y = -880f
        const val SHORELINE_Y = 760f
    }

    val roadSegments: List<RoadSegment>
    val buildings: List<WorldBuilding>
    val trees: List<WorldTree>
    val trafficSignals: List<TrafficSignalNode>
    val gasStations: List<WorldBuilding>
    val banks: List<WorldBuilding>
    val safehouses: List<WorldBuilding>
    val coralReefs: List<CoralReefNode>
    val initialCrates: List<AquaticCrate>
    val pois: List<WorldPointOfInterest>
    val districtLabels: List<DistrictLabel>
    val lakeCenterX = -1120f
    val lakeCenterY = -120f
    val lakeRadius = 210f

    // LRU chunk cache for infinite streaming without memory growth
    private val chunkCache = object : LinkedHashMap<Long, WorldChunk>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, WorldChunk>?): Boolean {
            return size > MAX_CACHED_CHUNKS
        }
    }

    val cachedChunkCount: Int
        @Synchronized get() = chunkCache.size

    private val sectorPrefixes = arrayOf(
        "NORTH", "SOUTH", "EAST", "WEST", "HIGH", "LOW", "SUN", "IRON", "RED", "BLUE",
        "APEX", "GULF", "MESA", "PINE", "STAR", "GOLD", "ECHO", "NOVA", "DRIFT", "BAY"
    )
    private val citySuffixes = arrayOf("HEIGHTS", "PLAZA", "CROSSING", "DISTRICT", "METRO", "COMMONS")
    private val desertSuffixes = arrayOf("MESA", "FLATS", "CANYON", "BASIN", "ARRAY", "OUTPOST")
    private val forestSuffixes = arrayOf("WOODS", "RIDGE", "GROVE", "PINES", "TRAILS", "HOLLOW")
    private val mountainSuffixes = arrayOf("PEAK", "SUMMIT", "PASS", "CLIFFS", "WATCH", "CREST")
    private val valleySuffixes = arrayOf("FARMS", "VALLEY", "FIELDS", "ESTATES", "MEADOW", "RUN")
    private val oceanSuffixes = arrayOf("REEF", "SHOALS", "TRENCH", "ATOL", "SOUND", "DRIFT")

    init {
        val roads = mutableListOf<RoadSegment>()
        val signals = mutableListOf<TrafficSignalNode>()
        val bldgs = mutableListOf<WorldBuilding>()
        val stations = mutableListOf<WorldBuilding>()
        val bankList = mutableListOf<WorldBuilding>()
        val houseList = mutableListOf<WorldBuilding>()

        // Core city avenue grid + seamless extensions out to the infinite chunk grid edge
        val xCols = listOf(-680f, -340f, 0f, 340f, 680f)
        val yRows = listOf(-420f, -80f, 260f)

        for (x in xCols) {
            val yStart = if (x == 0f) -2160f else -560f
            val yEnd = if (x == 0f) 580f else 580f
            roads.add(RoadSegment(x, yStart, x, yEnd, 68f, isHighway = x == 0f))
        }
        for (y in yRows) {
            val xStart = if (y == 260f) -2160f else -1460f
            val xEnd = if (y == 260f) 2160f else 1620f
            roads.add(RoadSegment(xStart, y, xEnd, y, 72f, isHighway = y == 260f))
        }
        // Infinite gateway connector highways aligned to chunk grid at x = +-2160, y = 0 / +-720 / +-1440 / +-2160
        roads.add(RoadSegment(-2160f, 0f, -1460f, 0f, 70f, isHighway = true))
        roads.add(RoadSegment(1620f, 0f, 2160f, 0f, 70f, isHighway = true))
        roads.add(RoadSegment(0f, -2160f, 0f, -560f, 74f, isHighway = true))
        roads.add(RoadSegment(0f, 920f, 0f, 2160f, 74f, isBridge = true, isHighway = true))

        // Traffic signal intersections inside metropolis
        var phase = 0f
        for (x in xCols) {
            for (y in yRows) {
                signals.add(TrafficSignalNode(x, y, phase))
                phase += 1.7f
            }
        }

        // Winding mountain pass north of city
        val mountainPts = listOf(
            0f to -560f,
            -120f to -740f,
            -420f to -860f,
            -680f to -990f,
            -980f to -1020f,
            -1220f to -860f,
            -1140f to -580f,
            -1020f to -420f
        )
        for (i in 0 until mountainPts.lastIndex) {
            val (x1, y1) = mountainPts[i]
            val (x2, y2) = mountainPts[i + 1]
            roads.add(RoadSegment(x1, y1, x2, y2, 62f))
        }

        // Outer Grand Island Ring Highway
        val ringPts = listOf(
            -1460f to 580f,
            -1720f to 260f,
            -1660f to -640f,
            -1180f to -1380f,
            -260f to -1580f,
            780f to -1420f,
            1620f to -1180f,
            1920f to -420f,
            1880f to 360f,
            1420f to 620f,
            840f to 680f,
            340f to 580f
        )
        for (i in 0 until ringPts.lastIndex) {
            val (x1, y1) = ringPts[i]
            val (x2, y2) = ringPts[i + 1]
            roads.add(RoadSegment(x1, y1, x2, y2, 74f, isHighway = true))
        }

        // Scenic east ridge connector + Mesa Desert airfield access road
        val eastPts = listOf(
            680f to -420f,
            980f to -520f,
            1180f to -300f,
            1260f to 260f,
            1160f to 620f,
            840f to 680f
        )
        for (i in 0 until eastPts.lastIndex) {
            val (x1, y1) = eastPts[i]
            val (x2, y2) = eastPts[i + 1]
            roads.add(RoadSegment(x1, y1, x2, y2, 66f, isHighway = true))
        }
        roads.add(RoadSegment(980f, -520f, 1040f, AIRFIELD_Y, 60f, isHighway = false))
        roads.add(RoadSegment(AIRFIELD_X1, AIRFIELD_Y, AIRFIELD_X2, AIRFIELD_Y, 124f, isHighway = true))

        // Grand suspension bridge stretching over coastal bay (dry deck at x=0, y=580..920)
        roads.add(RoadSegment(0f, 580f, 0f, 920f, 78f, isBridge = true, isHighway = true))
        roads.add(RoadSegment(-1460f, 580f, 1420f, 580f, 64f, isHighway = true))

        // City buildings inside blocks
        for (colIdx in 0 until xCols.lastIndex) {
            for (rowIdx in 0 until yRows.lastIndex) {
                val bxMin = xCols[colIdx] + 64f
                val bxMax = xCols[colIdx + 1] - 64f
                val byMin = yRows[rowIdx] + 64f
                val byMax = yRows[rowIdx + 1] - 64f
                val cx = (bxMin + bxMax) * 0.5f
                val cy = (byMin + byMax) * 0.5f
                val n = hash2D(colIdx, rowIdx)

                when {
                    colIdx == 2 && rowIdx == 0 -> {
                        bldgs.add(WorldBuilding(cx - 52f, cy - 30f, 78f, 96f, 18, BuildingKind.SKYSCRAPER, n))
                        bldgs.add(WorldBuilding(cx + 52f, cy + 28f, 76f, 88f, 14, BuildingKind.SKYSCRAPER, (n + 0.3f) % 1f))
                    }
                    colIdx == 2 && rowIdx == 1 -> {
                        val bank = WorldBuilding(cx, cy, 168f, 118f, 6, BuildingKind.BANK, 0.85f)
                        bldgs.add(bank)
                        bankList.add(bank)
                    }
                    colIdx == 1 && rowIdx == 1 -> {
                        bldgs.add(WorldBuilding(cx, cy, 178f, 128f, 4, BuildingKind.MALL, n))
                    }
                    colIdx == 3 && rowIdx == 1 -> {
                        val gs = WorldBuilding(cx - 24f, cy, 118f, 88f, 1, BuildingKind.GAS_STATION, n)
                        bldgs.add(gs)
                        stations.add(gs)
                        bldgs.add(WorldBuilding(cx + 68f, cy + 16f, 56f, 72f, 2, BuildingKind.RESTAURANT, (n + 0.5f) % 1f))
                    }
                    colIdx == 0 && rowIdx == 1 -> {
                        val gs = WorldBuilding(cx - 22f, cy + 10f, 112f, 82f, 1, BuildingKind.GAS_STATION, n)
                        bldgs.add(gs)
                        stations.add(gs)
                        bldgs.add(WorldBuilding(cx + 66f, cy - 12f, 62f, 84f, 6, BuildingKind.APARTMENT, 0.4f))
                    }
                    else -> {
                        val kind = if (n > 0.5f) BuildingKind.SKYSCRAPER else BuildingKind.APARTMENT
                        bldgs.add(WorldBuilding(cx - 50f, cy - 34f, 78f, 84f, if (kind == BuildingKind.SKYSCRAPER) 11 else 5, kind, n))
                        bldgs.add(WorldBuilding(cx + 50f, cy + 36f, 82f, 80f, if (n > 0.3f) 7 else 3, if (n > 0.7f) BuildingKind.RESTAURANT else BuildingKind.APARTMENT, (n + 0.41f) % 1f))
                    }
                }
            }
        }

        // Eastside Credit Vault Bank
        val eastBank = WorldBuilding(1420f, -140f, 148f, 102f, 4, BuildingKind.BANK, 0.55f)
        bldgs.add(eastBank)
        bankList.add(eastBank)

        // Safehouse Getaway Hideouts
        val westSafehouse = WorldBuilding(-1040f, 420f, 110f, 82f, 2, BuildingKind.SAFEHOUSE, 0.12f)
        val desertSafehouse = WorldBuilding(1680f, -660f, 124f, 84f, 2, BuildingKind.SAFEHOUSE, 0.33f)
        bldgs.add(westSafehouse)
        bldgs.add(desertSafehouse)
        houseList.add(westSafehouse)
        houseList.add(desertSafehouse)

        // Signature random structures scattered inside the core hub (hangars, towers, solar arrays, lighthouse, ruins)
        bldgs.add(WorldBuilding(1240f, -1040f, 136f, 84f, 2, BuildingKind.HANGAR, 0.22f))
        bldgs.add(WorldBuilding(1620f, -1040f, 136f, 84f, 2, BuildingKind.HANGAR, 0.64f))
        bldgs.add(WorldBuilding(1060f, -1040f, 46f, 46f, 7, BuildingKind.OUTPOST_TOWER, 0.71f))
        bldgs.add(WorldBuilding(1620f, -340f, 130f, 92f, 1, BuildingKind.SOLAR_ARRAY, 0.18f))
        bldgs.add(WorldBuilding(-980f, -1140f, 48f, 48f, 8, BuildingKind.OUTPOST_TOWER, 0.44f))
        bldgs.add(WorldBuilding(-540f, 660f, 44f, 44f, 9, BuildingKind.LIGHTHOUSE, 0.88f))
        bldgs.add(WorldBuilding(-1380f, -680f, 108f, 74f, 2, BuildingKind.RUIN_ARCH, 0.36f))
        bldgs.add(WorldBuilding(560f, -660f, 126f, 86f, 3, BuildingKind.WAREHOUSE, 0.59f))

        // West village and farm barns
        val villageCoords = listOf(
            -980f to -300f, -1060f to -310f, -960f to 160f, -1040f to 180f,
            -1200f to 360f, -1320f to 200f, 880f to -280f, 960f to -240f,
            1540f to 120f, 1680f to 140f
        )
        villageCoords.forEachIndexed { i, (vx, vy) ->
            bldgs.add(
                WorldBuilding(
                    vx, vy,
                    if (i % 3 == 0) 68f else 48f,
                    if (i % 3 == 0) 48f else 40f,
                    1,
                    if (i % 3 == 0) BuildingKind.FARM_BARN else BuildingKind.VILLAGE_HOUSE,
                    hash2D(i, 77)
                )
            )
        }

        // East coast gas station
        val eastGs = WorldBuilding(840f, 440f, 118f, 86f, 1, BuildingKind.GAS_STATION, 0.2f)
        bldgs.add(eastGs)
        stations.add(eastGs)

        // Core hub trees
        val generatedTrees = mutableListOf<WorldTree>()
        for (ix in -21..21) {
            for (iy in -19..8) {
                val tx = ix * 96f + (hash2D(ix, iy) - 0.5f) * 58f
                val ty = iy * 96f + (hash2D(iy, ix) - 0.5f) * 58f
                if (isOnRoad(tx, ty, roads, margin = 48f)) continue
                if (bldgs.any { abs(tx - it.x) < it.width * 0.65f + 22f && abs(ty - it.y) < it.height * 0.65f + 22f }) continue
                if (dist(tx, ty, lakeCenterX, lakeCenterY) < lakeRadius + 24f) continue
                if (ty > SHORELINE_Y - 35f) continue
                if (tx in -660f..660f && ty in -400f..260f && hash2D(ix + 100, iy) < 0.72f) continue
                if (tx in DESERT_MIN_X..DESERT_MAX_X && ty in DESERT_MIN_Y..DESERT_MAX_Y && hash2D(ix + 31, iy + 17) < 0.82f) continue

                val treeKind = when {
                    ty > SHORELINE_Y - 120f -> 2
                    ty < -460f -> 0
                    else -> if (hash2D(ix, iy + 50) > 0.45f) 1 else 0
                }
                generatedTrees.add(WorldTree(tx, ty, 16f + hash2D(ix + 7, iy + 3) * 14f, treeKind))
            }
        }

        // Core coral reefs underwater
        val reefs = mutableListOf<CoralReefNode>()
        for (i in 0 until 48) {
            val rx = (hash2D(i, 901) - 0.5f) * 3400f
            val ry = SHORELINE_Y + 140f + hash2D(i, 405) * 1050f
            reefs.add(CoralReefNode(rx, ry, 28f + hash2D(i, 21) * 56f, i % 4))
        }

        val crates = listOf(
            AquaticCrate("crate_1", 520f, 1210f, value = 75),
            AquaticCrate("crate_2", 690f, 1460f, value = 90),
            AquaticCrate("crate_3", 310f, 1340f, value = 85),
            AquaticCrate("crate_4", -180f, 1260f, value = 80),
            AquaticCrate("crate_5", -540f, 1420f, value = 100),
            AquaticCrate("crate_6", 80f, 1610f, value = 120),
            AquaticCrate("crate_7", -920f, 1180f, value = 95),
            AquaticCrate("crate_8", 940f, 1290f, value = 110)
        )

        roadSegments = roads
        buildings = bldgs
        trees = generatedTrees
        trafficSignals = signals
        gasStations = stations
        banks = bankList
        safehouses = houseList
        coralReefs = reefs
        initialCrates = crates

        pois = listOf(
            WorldPointOfInterest("poi_bank_main", "Grand Reserve Bank", "Bank", 170f, 195f),
            WorldPointOfInterest("poi_bank_east", "Eastside Vault Bank", "Bank", 1420f, -45f),
            WorldPointOfInterest("poi_safehouse_w", "West Hideout Safehouse", "Safehouse", -1040f, 520f),
            WorldPointOfInterest("poi_airfield", "Mesa Desert Airfield", "Landmark", 1420f, AIRFIELD_Y),
            WorldPointOfInterest("poi_city", "Skyline Plaza", "City", 0f, -80f),
            WorldPointOfInterest("poi_mall", "Horizon Mall", "Shopping", -170f, 90f),
            WorldPointOfInterest("poi_gas_e", "East Depot Gas", "Fuel", 840f, 440f),
            WorldPointOfInterest("poi_gas_c", "Metro Gas & Diner", "Fuel", 480f, 90f),
            WorldPointOfInterest("poi_peak", "Mount Apex Summit", "Mountain", -980f, -1020f),
            WorldPointOfInterest("poi_lake", "Emerald Lake", "Nature", lakeCenterX, lakeCenterY),
            WorldPointOfInterest("poi_bridge", "Bay Suspension Bridge", "Landmark", 0f, 750f),
            WorldPointOfInterest("poi_reef", "Sunlit Coral Reef", "Aquatic", 520f, 1260f),
            WorldPointOfInterest("poi_farm", "West Valley Farms", "Rural", -1040f, 180f)
        )

        districtLabels = listOf(
            DistrictLabel("DOWNTOWN METRO", -40f, -240f),
            DistrictLabel("MESA DESERT", 1360f, -380f),
            DistrictLabel("AIRFIELD", 1450f, AIRFIELD_Y - 120f),
            DistrictLabel("MOUNT APEX", -720f, -1260f),
            DistrictLabel("VALLEY FARMS", -1240f, 220f),
            DistrictLabel("WESTPORT BEACH", -600f, 680f),
            DistrictLabel("EMERALD BAY", 540f, 1180f)
        )
    }

    // -------------------------------------------------------------------------
    // INFINITE SEAMLESS CHUNK GENERATION & CACHING
    // -------------------------------------------------------------------------

    private fun chunkKey(cx: Int, cy: Int): Long =
        (cx.toLong() shl 32) xor (cy.toLong() and 0xFFFFFFFFL)

    private fun isCoreHubChunk(cx: Int, cy: Int): Boolean {
        // Core hub spans [-2200, 2200], roughly chunks -3..2 (each chunk covers [cx*720, (cx+1)*720])
        val minX = cx * CHUNK_SIZE
        val maxX = minX + CHUNK_SIZE
        val minY = cy * CHUNK_SIZE
        val maxY = minY + CHUNK_SIZE
        return maxX > -WORLD_HALF_SIZE && minX < WORLD_HALF_SIZE &&
            maxY > -WORLD_HALF_SIZE && minY < WORLD_HALF_SIZE
    }

    fun chunkBiomeAt(cx: Int, cy: Int): BiomeType {
        val midX = (cx + 0.5f) * CHUNK_SIZE
        val midY = (cy + 0.5f) * CHUNK_SIZE
        return getProceduralBiome(midX, midY)
    }

    private fun getProceduralBiome(x: Float, y: Float): BiomeType {
        // Blend smoothly south of core hub toward endless archipelago/ocean,
        // and endless combined land continents in all other directions!
        val continent = valueNoise(x * 0.00055f + 13.7f, y * 0.00055f - 7.3f)
        val moisture = valueNoise(x * 0.00072f - 4.1f, y * 0.00072f + 19.2f)
        val elev = valueNoise(x * 0.0009f + 2.5f, y * 0.0009f + 8.1f)

        val southBias = ((y - SHORELINE_Y) / 1400f).coerceIn(-0.25f, 0.48f)
        val landHeight = continent - southBias

        return when {
            landHeight < 0.30f -> BiomeType.DEEP_OCEAN
            landHeight < 0.40f -> BiomeType.CORAL_REEF
            landHeight < 0.45f -> BiomeType.BEACH
            elev > 0.72f -> BiomeType.MOUNTAIN
            moisture < 0.34f -> BiomeType.DESERT
            moisture > 0.66f -> BiomeType.FOREST
            elev in 0.42f..0.60f && valueNoise(x * 0.0014f + 5f, y * 0.0014f - 3f) > 0.58f -> BiomeType.CITY
            else -> BiomeType.VALLEY
        }
    }

    @Synchronized
    private fun getOrGenerateChunk(cx: Int, cy: Int): WorldChunk? {
        if (isCoreHubChunk(cx, cy)) return null
        val key = chunkKey(cx, cy)
        chunkCache[key]?.let { return it }

        val minX = cx * CHUNK_SIZE
        val minY = cy * CHUNK_SIZE
        val midX = minX + CHUNK_SIZE * 0.5f
        val midY = minY + CHUNK_SIZE * 0.5f
        val biome = getProceduralBiome(midX, midY)
        val isWaterBiome = biome == BiomeType.DEEP_OCEAN || biome == BiomeType.CORAL_REEF

        val roads = mutableListOf<RoadSegment>()
        val signals = mutableListOf<TrafficSignalNode>()
        val bldgs = mutableListOf<WorldBuilding>()
        val chunkBanks = mutableListOf<WorldBuilding>()
        val chunkSafehouses = mutableListOf<WorldBuilding>()
        val chunkStations = mutableListOf<WorldBuilding>()
        val chunkTrees = mutableListOf<WorldTree>()
        val chunkReefs = mutableListOf<CoralReefNode>()

        // Infinite continuous highway grid along chunk edges (every 720u)
        val roadHSeed = hash2D(cx, cy * 3 + 17)
        val roadVSeed = hash2D(cx * 5 + 11, cy)
        if (!isWaterBiome || abs(cx) <= 1 || roadHSeed > 0.52f) {
            roads.add(
                RoadSegment(
                    minX, minY, minX + CHUNK_SIZE, minY,
                    width = 68f,
                    isBridge = isWaterBiome,
                    isHighway = (cy % 2 == 0)
                )
            )
        }
        if (!isWaterBiome || cx == 0 || roadVSeed > 0.52f) {
            roads.add(
                RoadSegment(
                    minX, minY, minX, minY + CHUNK_SIZE,
                    width = 68f,
                    isBridge = isWaterBiome,
                    isHighway = (cx % 2 == 0)
                )
            )
        }

        // Intersection traffic signals on non-water crossroads
        if (!isWaterBiome && hash2D(cx + 101, cy - 37) > 0.35f) {
            signals.add(TrafficSignalNode(minX, minY, hash2D(cx, cy) * 12f))
        }

        if (isWaterBiome) {
            // Endless coral reefs + occasional sea lighthouses / ocean rigs
            val reefCount = 2 + (hash2D(cx + 7, cy + 13) * 4f).toInt()
            for (i in 0 until reefCount) {
                val rx = minX + 90f + hash2D(cx * 17 + i, cy * 13) * (CHUNK_SIZE - 180f)
                val ry = minY + 90f + hash2D(cx * 19, cy * 23 + i) * (CHUNK_SIZE - 180f)
                chunkReefs.add(CoralReefNode(rx, ry, 34f + hash2D(i + cx, cy) * 62f, (abs(cx + cy + i)) % 4))
            }
            if (hash2D(cx * 7, cy * 11) > 0.86f) {
                val lx = minX + 260f + hash2D(cx, cy + 9) * 200f
                val ly = minY + 260f + hash2D(cx + 9, cy) * 200f
                bldgs.add(WorldBuilding(lx, ly, 46f, 46f, 9, BuildingKind.LIGHTHOUSE, hash2D(cx, cy)))
            }
        } else {
            // Random procedural structures inside the chunk block (kept safely clear of roads on minX/minY)
            val structureSlots = when (biome) {
                BiomeType.CITY -> 5
                BiomeType.DESERT -> 3
                BiomeType.VALLEY -> 3
                BiomeType.BEACH -> 2
                BiomeType.FOREST -> 2
                BiomeType.MOUNTAIN -> 2
                else -> 2
            }

            for (i in 0 until structureSlots) {
                val h1 = hash2D(cx * 31 + i * 7, cy * 29 + i * 3)
                val h2 = hash2D(cx * 13 + i * 11, cy * 41 + i * 5)
                val hKind = hash2D(cx * 53 + i * 19, cy * 37 + i * 23)
                val colorSeed = hash2D(cx + i, cy - i)

                val bx = minX + 125f + h1 * (CHUNK_SIZE - 230f)
                val by = minY + 125f + h2 * (CHUNK_SIZE - 230f)

                // Pick random biome-blended structure type
                val kind = pickRandomStructureKind(biome, hKind)
                val (w, h, floors) = structureDimensions(kind, colorSeed)

                // Avoid overlapping previously placed structures in the same chunk
                if (bldgs.any { abs(bx - it.x) < (w + it.width) * 0.5f + 26f && abs(by - it.y) < (h + it.height) * 0.5f + 26f }) {
                    continue
                }
                val b = WorldBuilding(bx, by, w, h, floors, kind, colorSeed)
                bldgs.add(b)
                when (kind) {
                    BuildingKind.BANK -> chunkBanks.add(b)
                    BuildingKind.SAFEHOUSE -> chunkSafehouses.add(b)
                    BuildingKind.GAS_STATION -> chunkStations.add(b)
                    else -> Unit
                }
            }

            // Procedural trees / palms / pines around structures
            val treeAttempts = when (biome) {
                BiomeType.FOREST -> 14
                BiomeType.VALLEY -> 8
                BiomeType.MOUNTAIN -> 7
                BiomeType.BEACH -> 5
                BiomeType.CITY -> 3
                BiomeType.DESERT -> 2
                else -> 3
            }
            for (i in 0 until treeAttempts) {
                val tx = minX + 75f + hash2D(cx * 103 + i, cy * 97 + i * 3) * (CHUNK_SIZE - 130f)
                val ty = minY + 75f + hash2D(cx * 89 + i * 5, cy * 73 + i) * (CHUNK_SIZE - 130f)
                if (bldgs.any { abs(tx - it.x) < it.width * 0.65f + 18f && abs(ty - it.y) < it.height * 0.65f + 18f }) continue
                val tKind = when (biome) {
                    BiomeType.BEACH -> 2
                    BiomeType.MOUNTAIN, BiomeType.FOREST -> 0
                    else -> if (hash2D(i + cx, cy * 2) > 0.45f) 1 else 0
                }
                chunkTrees.add(WorldTree(tx, ty, 15f + hash2D(cx + i * 3, cy + i) * 14f, tKind))
            }
        }

        // Procedural sector district label (1 every ~2x2 chunks)
        val label = if (hash2D(cx + 503, cy - 211) > 0.62f) {
            val pIdx = (abs(cx * 7 + cy * 13) % sectorPrefixes.size)
            val suffixes = when (biome) {
                BiomeType.CITY -> citySuffixes
                BiomeType.DESERT -> desertSuffixes
                BiomeType.FOREST -> forestSuffixes
                BiomeType.MOUNTAIN -> mountainSuffixes
                BiomeType.DEEP_OCEAN, BiomeType.CORAL_REEF -> oceanSuffixes
                else -> valleySuffixes
            }
            val sIdx = (abs(cx * 3 + cy * 11) % suffixes.size)
            DistrictLabel("${sectorPrefixes[pIdx]} ${suffixes[sIdx]}", midX, midY)
        } else {
            null
        }

        val chunk = WorldChunk(
            cx = cx, cy = cy, biome = biome,
            roads = roads, buildings = bldgs, trees = chunkTrees,
            signals = signals, banks = chunkBanks, safehouses = chunkSafehouses,
            gasStations = chunkStations, reefs = chunkReefs,
            districtLabel = label
        )
        chunkCache[key] = chunk
        return chunk
    }

    private fun pickRandomStructureKind(biome: BiomeType, h: Float): BuildingKind {
        return when (biome) {
            BiomeType.CITY -> when {
                h < 0.24f -> BuildingKind.SKYSCRAPER
                h < 0.44f -> BuildingKind.APARTMENT
                h < 0.56f -> BuildingKind.MALL
                h < 0.68f -> BuildingKind.RESTAURANT
                h < 0.77f -> BuildingKind.WAREHOUSE
                h < 0.85f -> BuildingKind.GAS_STATION
                h < 0.93f -> BuildingKind.BANK
                else -> BuildingKind.SAFEHOUSE
            }
            BiomeType.DESERT -> when {
                h < 0.26f -> BuildingKind.SOLAR_ARRAY
                h < 0.46f -> BuildingKind.HANGAR
                h < 0.60f -> BuildingKind.OUTPOST_TOWER
                h < 0.74f -> BuildingKind.RUIN_ARCH
                h < 0.84f -> BuildingKind.GAS_STATION
                h < 0.92f -> BuildingKind.SAFEHOUSE
                else -> BuildingKind.BANK
            }
            BiomeType.MOUNTAIN -> when {
                h < 0.34f -> BuildingKind.OUTPOST_TOWER
                h < 0.58f -> BuildingKind.VILLAGE_HOUSE
                h < 0.76f -> BuildingKind.RUIN_ARCH
                h < 0.90f -> BuildingKind.SAFEHOUSE
                else -> BuildingKind.WAREHOUSE
            }
            BiomeType.BEACH -> when {
                h < 0.36f -> BuildingKind.LIGHTHOUSE
                h < 0.64f -> BuildingKind.RESTAURANT
                h < 0.84f -> BuildingKind.VILLAGE_HOUSE
                else -> BuildingKind.SAFEHOUSE
            }
            BiomeType.FOREST -> when {
                h < 0.38f -> BuildingKind.VILLAGE_HOUSE
                h < 0.64f -> BuildingKind.OUTPOST_TOWER
                h < 0.82f -> BuildingKind.RUIN_ARCH
                else -> BuildingKind.SAFEHOUSE
            }
            else -> when {
                h < 0.30f -> BuildingKind.FARM_BARN
                h < 0.56f -> BuildingKind.VILLAGE_HOUSE
                h < 0.70f -> BuildingKind.WAREHOUSE
                h < 0.80f -> BuildingKind.GAS_STATION
                h < 0.88f -> BuildingKind.RUIN_ARCH
                h < 0.94f -> BuildingKind.SAFEHOUSE
                else -> BuildingKind.BANK
            }
        }
    }

    private fun structureDimensions(kind: BuildingKind, s: Float): Triple<Float, Float, Int> {
        return when (kind) {
            BuildingKind.SKYSCRAPER -> Triple(74f + s * 22f, 78f + s * 24f, 10 + (s * 10f).toInt())
            BuildingKind.APARTMENT -> Triple(70f + s * 16f, 68f + s * 16f, 4 + (s * 5f).toInt())
            BuildingKind.MALL -> Triple(142f, 102f, 3)
            BuildingKind.RESTAURANT -> Triple(60f, 54f, 2)
            BuildingKind.GAS_STATION -> Triple(110f, 78f, 1)
            BuildingKind.VILLAGE_HOUSE -> Triple(48f + s * 12f, 42f + s * 10f, 1)
            BuildingKind.FARM_BARN -> Triple(72f, 50f, 1)
            BuildingKind.BANK -> Triple(138f, 96f, 5)
            BuildingKind.SAFEHOUSE -> Triple(102f, 74f, 2)
            BuildingKind.OUTPOST_TOWER -> Triple(46f, 46f, 7 + (s * 3f).toInt())
            BuildingKind.HANGAR -> Triple(130f, 80f, 2)
            BuildingKind.WAREHOUSE -> Triple(124f, 82f, 3)
            BuildingKind.LIGHTHOUSE -> Triple(44f, 44f, 9)
            BuildingKind.SOLAR_ARRAY -> Triple(126f, 86f, 1)
            BuildingKind.RUIN_ARCH -> Triple(92f, 66f, 2)
        }
    }

    private fun chunksInBounds(x: Float, y: Float, radius: Float): List<WorldChunk> {
        val minCx = floor((x - radius) / CHUNK_SIZE).toInt()
        val maxCx = floor((x + radius) / CHUNK_SIZE).toInt()
        val minCy = floor((y - radius) / CHUNK_SIZE).toInt()
        val maxCy = floor((y + radius) / CHUNK_SIZE).toInt()
        val list = mutableListOf<WorldChunk>()
        for (cx in minCx..maxCx) {
            for (cy in minCy..maxCy) {
                getOrGenerateChunk(cx, cy)?.let { list.add(it) }
            }
        }
        return list
    }

    private fun touchesCoreHub(x: Float, y: Float, radius: Float): Boolean {
        return abs(x) < WORLD_HALF_SIZE + radius && abs(y) < WORLD_HALF_SIZE + radius
    }

    // -------------------------------------------------------------------------
    // INFINITE RADIUS QUERY APIS
    // -------------------------------------------------------------------------

    fun getRoadsNear(x: Float, y: Float, radius: Float): List<RoadSegment> {
        val out = mutableListOf<RoadSegment>()
        if (touchesCoreHub(x, y, radius)) {
            for (r in roadSegments) {
                if (distanceToSegment(x, y, r.x1, r.y1, r.x2, r.y2) <= radius + 400f) out.add(r)
            }
        }
        for (c in chunksInBounds(x, y, radius)) out.addAll(c.roads)
        return out
    }

    fun getBuildingsNear(x: Float, y: Float, radius: Float): List<WorldBuilding> {
        val out = mutableListOf<WorldBuilding>()
        if (touchesCoreHub(x, y, radius)) {
            for (b in buildings) {
                if (abs(b.x - x) <= radius + b.width && abs(b.y - y) <= radius + b.height) out.add(b)
            }
        }
        for (c in chunksInBounds(x, y, radius)) {
            for (b in c.buildings) {
                if (abs(b.x - x) <= radius + b.width && abs(b.y - y) <= radius + b.height) out.add(b)
            }
        }
        return out
    }

    fun getTreesNear(x: Float, y: Float, radius: Float): List<WorldTree> {
        val out = mutableListOf<WorldTree>()
        if (touchesCoreHub(x, y, radius)) {
            for (t in trees) {
                if (abs(t.x - x) <= radius && abs(t.y - y) <= radius) out.add(t)
            }
        }
        for (c in chunksInBounds(x, y, radius)) {
            for (t in c.trees) {
                if (abs(t.x - x) <= radius && abs(t.y - y) <= radius) out.add(t)
            }
        }
        return out
    }

    fun getTrafficSignalsNear(x: Float, y: Float, radius: Float): List<TrafficSignalNode> {
        val out = mutableListOf<TrafficSignalNode>()
        if (touchesCoreHub(x, y, radius)) {
            for (s in trafficSignals) {
                if (abs(s.x - x) <= radius && abs(s.y - y) <= radius) out.add(s)
            }
        }
        for (c in chunksInBounds(x, y, radius)) out.addAll(c.signals)
        return out
    }

    fun getBanksNear(x: Float, y: Float, radius: Float): List<WorldBuilding> {
        val out = mutableListOf<WorldBuilding>()
        if (touchesCoreHub(x, y, radius)) {
            for (b in banks) {
                if (abs(b.x - x) <= radius && abs(b.y - y) <= radius) out.add(b)
            }
        }
        for (c in chunksInBounds(x, y, radius)) out.addAll(c.banks)
        return out
    }

    fun getSafehousesNear(x: Float, y: Float, radius: Float): List<WorldBuilding> {
        val out = mutableListOf<WorldBuilding>()
        if (touchesCoreHub(x, y, radius)) {
            for (h in safehouses) {
                if (abs(h.x - x) <= radius && abs(h.y - y) <= radius) out.add(h)
            }
        }
        for (c in chunksInBounds(x, y, radius)) out.addAll(c.safehouses)
        return out
    }

    fun getGasStationsNear(x: Float, y: Float, radius: Float): List<WorldBuilding> {
        val out = mutableListOf<WorldBuilding>()
        if (touchesCoreHub(x, y, radius)) {
            for (g in gasStations) {
                if (abs(g.x - x) <= radius && abs(g.y - y) <= radius) out.add(g)
            }
        }
        for (c in chunksInBounds(x, y, radius)) out.addAll(c.gasStations)
        return out
    }

    fun getReefsNear(x: Float, y: Float, radius: Float): List<CoralReefNode> {
        val out = mutableListOf<CoralReefNode>()
        if (touchesCoreHub(x, y, radius)) {
            for (r in coralReefs) {
                if (abs(r.x - x) <= radius && abs(r.y - y) <= radius) out.add(r)
            }
        }
        for (c in chunksInBounds(x, y, radius)) out.addAll(c.reefs)
        return out
    }

    fun getDistrictLabelsNear(x: Float, y: Float, radius: Float): List<DistrictLabel> {
        val out = mutableListOf<DistrictLabel>()
        if (touchesCoreHub(x, y, radius)) {
            for (d in districtLabels) {
                if (abs(d.x - x) <= radius && abs(d.y - y) <= radius) out.add(d)
            }
        }
        for (c in chunksInBounds(x, y, radius)) {
            c.districtLabel?.let { out.add(it) }
        }
        return out
    }

    // -------------------------------------------------------------------------
    // ELEVATION, BIOME, WATER & INTERACTION HELPERS
    // -------------------------------------------------------------------------

    fun getElevation(x: Float, y: Float): Float {
        if (abs(x) < WORLD_HALF_SIZE && abs(y) < WORLD_HALF_SIZE) {
            if (y > SHORELINE_Y) {
                return -((y - SHORELINE_Y) / 400f).coerceIn(0f, 2f)
            }
            val ld = dist(x, y, lakeCenterX, lakeCenterY)
            if (ld < lakeRadius) {
                return -0.5f * (1f - ld / lakeRadius)
            }
            val northFactor = ((-y - 320f) / 1100f).coerceIn(0f, 1f)
            val noise = valueNoise(x * 0.0022f, y * 0.0022f)
            return (noise * 0.55f + northFactor * 1.4f).coerceIn(0f, 2f)
        }
        val b = getProceduralBiome(x, y)
        return when (b) {
            BiomeType.DEEP_OCEAN -> -1.4f
            BiomeType.CORAL_REEF -> -0.5f
            BiomeType.MOUNTAIN -> 1.4f + valueNoise(x * 0.003f, y * 0.003f) * 0.6f
            else -> 0.25f + valueNoise(x * 0.0022f, y * 0.0022f) * 0.55f
        }
    }

    fun getBiomeAt(x: Float, y: Float): BiomeType {
        if (abs(x) < WORLD_HALF_SIZE && abs(y) < WORLD_HALF_SIZE) {
            if (y > SHORELINE_Y) {
                return if (abs(x) < 42f && y in 580f..920f) BiomeType.BRIDGE
                else if (y > SHORELINE_Y + 520f) BiomeType.DEEP_OCEAN
                else BiomeType.CORAL_REEF
            }
            if (dist(x, y, lakeCenterX, lakeCenterY) < lakeRadius) return BiomeType.CORAL_REEF
            if (x in AIRFIELD_X1..AIRFIELD_X2 && abs(y - AIRFIELD_Y) < 72f) return BiomeType.AIRFIELD
            if (isOnRoad(x, y, roadSegments, margin = 0f)) return BiomeType.ROAD
            if (y > SHORELINE_Y - 110f) return BiomeType.BEACH
            if (x in CITY_MIN_X..CITY_MAX_X && y in CITY_MIN_Y..CITY_MAX_Y) return BiomeType.CITY
            if (x in DESERT_MIN_X..DESERT_MAX_X && y in DESERT_MIN_Y..DESERT_MAX_Y) return BiomeType.DESERT
            val elev = getElevation(x, y)
            return when {
                elev > 1.05f -> BiomeType.MOUNTAIN
                elev > 0.52f -> BiomeType.FOREST
                else -> BiomeType.VALLEY
            }
        }
        val localRoads = getRoadsNear(x, y, 80f)
        if (isOnRoad(x, y, localRoads, margin = 0f)) return BiomeType.ROAD
        return getProceduralBiome(x, y)
    }

    fun isWaterAt(x: Float, y: Float): Boolean {
        if (abs(x) < WORLD_HALF_SIZE && abs(y) < WORLD_HALF_SIZE) {
            if (abs(x) < 42f && y in 570f..930f) return false
            if (y > SHORELINE_Y) return true
            if (dist(x, y, lakeCenterX, lakeCenterY) < lakeRadius - 10f) return true
            return false
        }
        val localRoads = getRoadsNear(x, y, 70f)
        if (isOnRoad(x, y, localRoads, margin = 4f)) return false // Highways over water are dry bridges!
        val b = getProceduralBiome(x, y)
        return b == BiomeType.DEEP_OCEAN || b == BiomeType.CORAL_REEF
    }

    fun oceanCurrentAt(x: Float, y: Float, timeSec: Float): Pair<Float, Float> {
        if (!isWaterAt(x, y)) return 0f to 0f
        val cx = 24f * sin(y * 0.005f + timeSec * 0.45f) + 14f
        val cy = 12f * cos(x * 0.004f + timeSec * 0.35f)
        return cx to cy
    }

    fun isSignalGreenHorizontal(node: TrafficSignalNode, timeSec: Float): Boolean {
        val cycle = (timeSec + node.phaseOffset) % 12f
        return cycle < 6f
    }

    fun isNearGasStation(x: Float, y: Float): Boolean {
        return getGasStationsNear(x, y, 160f).any { dist(x, y, it.x, it.y) < 110f }
    }

    fun isNearBank(x: Float, y: Float): Boolean {
        return getBanksNear(x, y, 160f).any { dist(x, y, it.x, it.y + it.height * 0.5f + 26f) < 92f }
    }

    fun nearestSafehouse(x: Float, y: Float): WorldBuilding {
        val local = getSafehousesNear(x, y, 1600f)
        return (if (local.isNotEmpty()) local else safehouses)
            .minByOrNull { dist(x, y, it.x, it.y) } ?: safehouses.first()
    }

    fun isNearSafehouse(x: Float, y: Float): Boolean {
        return getSafehousesNear(x, y, 160f).any { dist(x, y, it.x, it.y + it.height * 0.5f + 34f) < 95f }
    }

    fun isOnRoad(x: Float, y: Float, roads: List<RoadSegment> = roadSegments, margin: Float = 0f): Boolean {
        for (r in roads) {
            if (distanceToSegment(x, y, r.x1, r.y1, r.x2, r.y2) <= r.width * 0.5f + margin) {
                return true
            }
        }
        return false
    }

    fun distanceToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return dist(px, py, x1, y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = x1 + t * dx
        val projY = y1 + t * dy
        return dist(px, py, projX, projY)
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return sqrt(dx * dx + dy * dy)
    }

    private fun hash2D(ix: Int, iy: Int): Float {
        var h = (ix * 374761393L) xor (iy * 668265263L) xor (seed * 1442695041L)
        h = (h xor (h ushr 13)) * 1274126177L
        h = h xor (h ushr 16)
        return ((h and 0xFFFFFFL).toFloat() / 0xFFFFFFL.toFloat())
    }

    private fun valueNoise(x: Float, y: Float): Float {
        val xi = floor(x).toInt()
        val yi = floor(y).toInt()
        val xf = x - xi
        val yf = y - yi
        val u = xf * xf * (3f - 2f * xf)
        val v = yf * yf * (3f - 2f * yf)
        val n00 = hash2D(xi, yi)
        val n10 = hash2D(xi + 1, yi)
        val n01 = hash2D(xi, yi + 1)
        val n11 = hash2D(xi + 1, yi + 1)
        val nx0 = n00 + u * (n10 - n00)
        val nx1 = n01 + u * (n11 - n01)
        return nx0 + v * (nx1 - nx0)
    }
}
