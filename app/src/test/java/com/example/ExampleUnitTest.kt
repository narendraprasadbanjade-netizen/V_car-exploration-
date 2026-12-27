package com.example

import com.example.engine.core.Catalog
import com.example.engine.core.GameMode
import com.example.engine.data.AssetRegistryCatalog
import com.example.engine.physics.ControlInput
import com.example.engine.physics.SimulationEngine
import com.example.engine.world.ProceduralWorldGenerator
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun worldGeneratorCreatesCityRoadsBridgeAndOcean() {
        val world = ProceduralWorldGenerator(seed = 20261226L)
        assertTrue(world.roadSegments.size >= 15)
        assertTrue(world.buildings.size >= 10)
        assertTrue(world.gasStations.isNotEmpty())
        assertTrue(world.trafficSignals.isNotEmpty())
        assertTrue(world.coralReefs.isNotEmpty())
        // Bridge deck must stay dry while flanking bay is water
        assertFalse(world.isWaterAt(0f, 750f))
        assertTrue(world.isWaterAt(260f, 920f))
    }

    @Test
    fun vehicleAcceleratesBurnsFuelAndRespondsToSteer() {
        val engine = SimulationEngine()
        engine.startMode(GameMode.FREE_ROAM)
        val initialFuel = engine.player.fuel
        val startX = engine.player.x

        repeat(40) {
            engine.step(0.016f, ControlInput(throttle = 1f, steer = 0.25f))
        }

        assertTrue(
            "Vehicle should gain speed (got speed=${engine.player.speed}, x=${engine.player.x}, y=${engine.player.y}, fuel=${engine.player.fuel}, hp=${engine.player.health})",
            engine.player.speed > 40f
        )
        assertTrue("Vehicle should move forward", engine.player.x > startX + 10f)
        assertTrue("Vehicle should consume fuel", engine.player.fuel < initialFuel)
        assertTrue("Heading should respond to steer", engine.player.headingRad > 0f)
    }

    @Test
    fun aquaticModeSwimsBuoyantlyAndBreaches() {
        val engine = SimulationEngine()
        engine.startMode(GameMode.AQUATIC_ADVENTURE)
        assertTrue(engine.player.isAquatic)
        val startX = engine.player.x

        repeat(35) {
            engine.step(0.016f, ControlInput(throttle = 1f))
        }

        assertTrue(engine.player.speed > 20f)
        assertTrue(engine.player.x != startX)
        assertEquals(3, Catalog.aquaticCharacters.size)
        assertEquals(7, Catalog.vehicles.size)
    }

    @Test
    fun expandedIslandMapIncludesDesertAirfieldBanksAndSafehouses() {
        val world = ProceduralWorldGenerator(seed = 20261226L)
        assertTrue(ProceduralWorldGenerator.WORLD_HALF_SIZE >= 2200f)
        assertTrue("Expected at least 2 banks", world.banks.size >= 2)
        assertTrue("Expected at least 2 safehouses", world.safehouses.size >= 2)
        assertTrue("Expected district labels", world.districtLabels.size >= 6)
        assertTrue(world.pois.size >= 10)
    }

    @Test
    fun onFootExitHijackBankVanAndCashOutAtSafehouse() {
        val engine = SimulationEngine()
        engine.startMode(GameMode.FREE_ROAM)
        assertFalse(engine.player.isOnFoot)

        // Pull up next to the parked Reserve Vault Van at (195f, 212f) and exit vehicle
        engine.teleportTo(195f, 180f)
        assertTrue(engine.enterOrExitVehicle())
        assertTrue(engine.player.isOnFoot)
        var snap = engine.step(0.016f, ControlInput())
        repeat(4) {
            snap = engine.step(0.016f, ControlInput())
        }
        assertTrue("Reserve Vault Van should be hijackable nearby", engine.player.nearbyIsBankTruck)

        // Hijack the Armored Bank Van
        assertTrue(engine.enterOrExitVehicle())
        assertFalse(engine.player.isOnFoot)
        assertTrue("Hijacking bank van grants loot", engine.player.carryingLootCredits >= 1800)
        assertTrue("Hijacking bank van triggers police pursuit", engine.player.wantedStars >= 3)

        // Escape to the nearest safehouse drop-off zone
        val safehouse = engine.world.nearestSafehouse(engine.player.x, engine.player.y)
        val dropY = safehouse.y + safehouse.height * 0.5f + 34f
        val prevTick = snap.heistRewardTick
        engine.teleportTo(safehouse.x, dropY)
        repeat(4) {
            snap = engine.step(0.016f, ControlInput())
        }

        assertEquals("Loot should cash out at safehouse", 0, engine.player.carryingLootCredits)
        assertEquals("Wanted stars should clear on safehouse banking", 0, engine.player.wantedStars)
        assertTrue(
            "Heist reward tick should increment",
            snap.heistRewardTick > prevTick
        )
    }

    @Test
    fun assetCatalogAndChecksumsAreDeterministic() {
        val c1 = AssetRegistryCatalog.initialCatalog()
        val c2 = AssetRegistryCatalog.initialCatalog()
        assertTrue(c1.size >= 10)
        assertEquals(c1.first().sha256Hash, c2.first().sha256Hash)
        assertNotEquals(
            AssetRegistryCatalog.sha256("payload_a"),
            AssetRegistryCatalog.sha256("payload_b")
        )
    }

    @Test
    fun infiniteWorldStreamsChunksAndRandomStructuresForever() {
        val world = ProceduralWorldGenerator(seed = 20261226L)
        // Far north-east and far west coordinates well outside the core 4400x4400 hub
        val farBuildings = world.getBuildingsNear(10500f, -8400f, 1200f)
        val farRoads = world.getRoadsNear(10500f, -8400f, 1200f)
        assertTrue("Far infinite region should stream random structures", farBuildings.isNotEmpty())
        assertTrue("Far infinite region should stream continuous roads", farRoads.isNotEmpty())
        assertTrue("Chunks should be cached after streaming", world.cachedChunkCount > 0)

        // Confirm simulation lets the player drive past the old WORLD_HALF_SIZE wall
        val engine = SimulationEngine()
        engine.startMode(GameMode.FREE_ROAM)
        engine.teleportTo(ProceduralWorldGenerator.WORLD_HALF_SIZE + 500f, 0f)
        repeat(15) {
            engine.step(0.016f, ControlInput(throttle = 1f))
        }
        assertTrue(
            "Player must move freely beyond old world edge wall (x=${engine.player.x})",
            engine.player.x > ProceduralWorldGenerator.WORLD_HALF_SIZE + 500f
        )
    }

    @Test
    fun studioFleetContainsExactly100UniqueRoles() {
        val roles = com.example.engine.builder.StudioAgentFleet.allRoles()
        assertEquals(100, roles.size)
        assertEquals(100, roles.map { it.id }.toSet().size)
        assertEquals(10, roles.map { it.discipline }.toSet().size)
    }
}
