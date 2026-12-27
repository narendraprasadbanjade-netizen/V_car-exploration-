package com.example.engine.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey val slotId: Int, // 0 = Autosave, 1..4 = Manual slots
    val slotName: String,
    val gameModeId: String,
    val activeVehicleId: String,
    val activeAquaticId: String,
    val playerX: Float,
    val playerY: Float,
    val fuel: Float,
    val health: Float,
    val odometerKm: Float,
    val credits: Int,
    val timeOfDayHours: Float,
    val weatherName: String,
    val isAquatic: Boolean,
    val worldSeed: Long,
    val timestampMs: Long,
    val sha256Checksum: String,
    val isCorrupted: Boolean = false
)

@Entity(tableName = "backup_snapshots")
data class BackupSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val backupId: Int = 0,
    val sourceSlotId: Int,
    val serializedPayload: String,
    val sha256Checksum: String,
    val createdAtMs: Long
)

@Entity(tableName = "player_settings")
data class PlayerSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val qualityPresetName: String = "HIGH",
    val cameraModeName: String = "THIRD_PERSON",
    val masterVolume: Float = 0.7f,
    val musicVolume: Float = 0.6f,
    val engineVolume: Float = 0.65f,
    val ambientVolume: Float = 0.55f,
    val sfxVolume: Float = 0.8f,
    val showPerfMonitor: Boolean = true,
    val autosaveEnabled: Boolean = true,
    val trafficDensity: Float = 1.0f,
    val autoTimeCycle: Boolean = true,
    val credits: Int = 600,
    val selectedVehicleId: String = "apex_gt",
    val selectedAquaticId: String = "azure_dolphin",
    val selectedPaintHex: Long = 0xFFFFB347
)

@Entity(tableName = "vehicle_ownership")
data class VehicleOwnershipEntity(
    @PrimaryKey val vehicleId: String,
    val unlocked: Boolean,
    val paintColorHex: Long,
    val fuel: Float,
    val health: Float,
    val odometerKm: Float,
    val maintenanceScore: Float = 100f
)

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
    @PrimaryKey val missionId: String,
    val completed: Boolean,
    val bestTimeSec: Float?,
    val attempts: Int
)

@Entity(tableName = "asset_catalog")
data class AssetCatalogEntity(
    @PrimaryKey val assetId: String,
    val name: String,
    val category: String,
    val filePath: String,
    val version: String,
    val format: String,
    val resolution: String,
    val memoryCostKb: Int,
    val license: String,
    val optimizationStatus: String,
    val sha256Hash: String,
    val verified: Boolean = true
)

@Dao
interface WildWorldDao {
    // Save slots
    @Query("SELECT * FROM save_slots ORDER BY slotId ASC")
    fun observeSaveSlots(): Flow<List<SaveSlotEntity>>

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId")
    suspend fun getSaveSlot(slotId: Int): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSaveSlot(slot: SaveSlotEntity)

    @Query("DELETE FROM save_slots WHERE slotId = :slotId")
    suspend fun deleteSaveSlot(slotId: Int)

    // Backups
    @Insert
    suspend fun insertBackup(backup: BackupSnapshotEntity)

    @Query("SELECT * FROM backup_snapshots WHERE sourceSlotId = :slotId ORDER BY createdAtMs DESC LIMIT 1")
    suspend fun getLatestBackup(slotId: Int): BackupSnapshotEntity?

    @Query("SELECT COUNT(*) FROM backup_snapshots")
    fun observeBackupCount(): Flow<Int>

    // Settings
    @Query("SELECT * FROM player_settings WHERE id = 1")
    fun observeSettings(): Flow<PlayerSettingsEntity?>

    @Query("SELECT * FROM player_settings WHERE id = 1")
    suspend fun getSettingsOnce(): PlayerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: PlayerSettingsEntity)

    // Vehicles
    @Query("SELECT * FROM vehicle_ownership")
    fun observeVehicles(): Flow<List<VehicleOwnershipEntity>>

    @Query("SELECT * FROM vehicle_ownership WHERE vehicleId = :id")
    suspend fun getVehicle(id: String): VehicleOwnershipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicle(vehicle: VehicleOwnershipEntity)

    // Missions
    @Query("SELECT * FROM mission_progress")
    fun observeMissions(): Flow<List<MissionProgressEntity>>

    @Query("SELECT * FROM mission_progress WHERE missionId = :id")
    suspend fun getMission(id: String): MissionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMission(mission: MissionProgressEntity)

    // Asset Catalog
    @Query("SELECT * FROM asset_catalog ORDER BY category ASC, name ASC")
    fun observeAssets(): Flow<List<AssetCatalogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssets(assets: List<AssetCatalogEntity>)
}

@Database(
    entities = [
        SaveSlotEntity::class,
        BackupSnapshotEntity::class,
        PlayerSettingsEntity::class,
        VehicleOwnershipEntity::class,
        MissionProgressEntity::class,
        AssetCatalogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class WildWorldDatabase : RoomDatabase() {
    abstract fun dao(): WildWorldDao

    companion object {
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_settings ADD COLUMN musicVolume REAL NOT NULL DEFAULT 0.6"
                )
            }
        }
    }
}
