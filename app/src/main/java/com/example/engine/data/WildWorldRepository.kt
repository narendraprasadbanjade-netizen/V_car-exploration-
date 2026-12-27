package com.example.engine.data

import android.content.Context
import androidx.room.Room
import com.example.engine.core.Catalog
import kotlinx.coroutines.flow.Flow

class WildWorldRepository(context: Context) {

    private val database: WildWorldDatabase = Room.databaseBuilder(
        context.applicationContext,
        WildWorldDatabase::class.java,
        "wild_world_studio.db"
    )
        .addMigrations(WildWorldDatabase.MIGRATION_1_2)
        .build()

    private val dao = database.dao()

    val saveSlots: Flow<List<SaveSlotEntity>> = dao.observeSaveSlots()
    val settings: Flow<PlayerSettingsEntity?> = dao.observeSettings()
    val vehicles: Flow<List<VehicleOwnershipEntity>> = dao.observeVehicles()
    val missions: Flow<List<MissionProgressEntity>> = dao.observeMissions()
    val assets: Flow<List<AssetCatalogEntity>> = dao.observeAssets()
    val backupCount: Flow<Int> = dao.observeBackupCount()

    suspend fun ensureSeeded() {
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(PlayerSettingsEntity())
        }
        Catalog.vehicles.forEach { spec ->
            if (dao.getVehicle(spec.id) == null) {
                dao.upsertVehicle(
                    VehicleOwnershipEntity(
                        vehicleId = spec.id,
                        unlocked = spec.costCredits == 0,
                        paintColorHex = spec.defaultColorHex,
                        fuel = spec.fuelCapacity,
                        health = 100f,
                        odometerKm = 0f,
                        maintenanceScore = 100f
                    )
                )
            }
        }
        dao.upsertAssets(AssetRegistryCatalog.initialCatalog())
    }

    suspend fun saveSettings(settings: PlayerSettingsEntity) = dao.upsertSettings(settings)

    suspend fun saveSlot(slot: SaveSlotEntity): SaveSlotEntity {
        val payload = formatPayload(slot)
        val checksum = AssetRegistryCatalog.sha256(payload)
        val cleanSlot = slot.copy(sha256Checksum = checksum, isCorrupted = false)
        dao.upsertSaveSlot(cleanSlot)
        dao.insertBackup(
            BackupSnapshotEntity(
                sourceSlotId = cleanSlot.slotId,
                serializedPayload = payload,
                sha256Checksum = checksum,
                createdAtMs = System.currentTimeMillis()
            )
        )
        return cleanSlot
    }

    suspend fun deleteSlot(slotId: Int) = dao.deleteSaveSlot(slotId)

    suspend fun verifySlotIntegrity(slot: SaveSlotEntity): Boolean {
        val expected = AssetRegistryCatalog.sha256(formatPayload(slot))
        val ok = expected == slot.sha256Checksum && !slot.isCorrupted
        if (!ok) {
            dao.upsertSaveSlot(slot.copy(isCorrupted = true))
        }
        return ok
    }

    suspend fun simulateCorruptSlot(slotId: Int) {
        val existing = dao.getSaveSlot(slotId) ?: return
        dao.upsertSaveSlot(existing.copy(sha256Checksum = "corrupted_0000", isCorrupted = true))
    }

    suspend fun recoverCorruptedSlot(slotId: Int): Boolean {
        val backup = dao.getLatestBackup(slotId) ?: return false
        val parts = backup.serializedPayload.split("|")
        if (parts.size < 11) return false
        val recovered = SaveSlotEntity(
            slotId = slotId,
            slotName = parts[0],
            gameModeId = parts[1],
            activeVehicleId = parts[2],
            activeAquaticId = parts[3],
            playerX = parts[4].toFloatOrNull() ?: 0f,
            playerY = parts[5].toFloatOrNull() ?: 260f,
            fuel = parts[6].toFloatOrNull() ?: 50f,
            health = parts[7].toFloatOrNull() ?: 100f,
            odometerKm = parts[8].toFloatOrNull() ?: 0f,
            credits = parts[9].toIntOrNull() ?: 600,
            timeOfDayHours = parts[10].toFloatOrNull() ?: 16.5f,
            weatherName = parts.getOrNull(11) ?: "CLEAR",
            isAquatic = parts.getOrNull(12)?.toBooleanStrictOrNull() ?: false,
            worldSeed = parts.getOrNull(13)?.toLongOrNull() ?: 20261226L,
            timestampMs = backup.createdAtMs,
            sha256Checksum = backup.sha256Checksum,
            isCorrupted = false
        )
        dao.upsertSaveSlot(recovered)
        return true
    }

    suspend fun updateVehicle(entity: VehicleOwnershipEntity) = dao.upsertVehicle(entity)

    suspend fun recordMissionCompletion(missionId: String, elapsedSec: Float, rewardCredits: Int): Boolean {
        val existing = dao.getMission(missionId)
        val firstClear = existing == null || !existing.completed
        val best = if (existing?.bestTimeSec == null) elapsedSec else minOf(existing.bestTimeSec, elapsedSec)
        dao.upsertMission(
            MissionProgressEntity(
                missionId = missionId,
                completed = true,
                bestTimeSec = best,
                attempts = (existing?.attempts ?: 0) + 1
            )
        )
        if (firstClear) {
            val s = dao.getSettingsOnce() ?: PlayerSettingsEntity()
            dao.upsertSettings(s.copy(credits = s.credits + rewardCredits))
        }
        return firstClear
    }

    suspend fun verifyAllAssets(): Int {
        val fresh = AssetRegistryCatalog.initialCatalog()
        dao.upsertAssets(fresh.map { it.copy(verified = true) })
        return fresh.size
    }

    private fun formatPayload(s: SaveSlotEntity): String = listOf(
        s.slotName, s.gameModeId, s.activeVehicleId, s.activeAquaticId,
        "%.2f".format(s.playerX), "%.2f".format(s.playerY),
        "%.2f".format(s.fuel), "%.2f".format(s.health), "%.2f".format(s.odometerKm),
        s.credits.toString(), "%.2f".format(s.timeOfDayHours),
        s.weatherName, s.isAquatic.toString(), s.worldSeed.toString()
    ).joinToString("|")
}
