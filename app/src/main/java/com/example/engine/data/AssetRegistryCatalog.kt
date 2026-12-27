package com.example.engine.data

import java.security.MessageDigest

object AssetRegistryCatalog {

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }

    fun initialCatalog(): List<AssetCatalogEntity> = listOf(
        AssetCatalogEntity(
            assetId = "tex_hero_world", name = "Golden Hour Continent Key Art", category = "Textures",
            filePath = "res/drawable/img_hero_world.jpg", version = "1.0.0", format = "JPEG",
            resolution = "1408×768", memoryCostKb = 4180, license = "Original Generated",
            optimizationStatus = "Coil Async Decoded", sha256Hash = sha256("img_hero_world:1.0.0")
        ),
        AssetCatalogEntity(
            assetId = "tex_mode_city", name = "Wet Boulevard City Key Art", category = "Textures",
            filePath = "res/drawable/img_mode_city.jpg", version = "1.0.0", format = "JPEG",
            resolution = "1024×768", memoryCostKb = 3072, license = "Original Generated",
            optimizationStatus = "Coil Async Decoded", sha256Hash = sha256("img_mode_city:1.0.0")
        ),
        AssetCatalogEntity(
            assetId = "tex_mode_aquatic", name = "Coral Reef Underwater Art", category = "Textures",
            filePath = "res/drawable/img_mode_aquatic.jpg", version = "1.0.0", format = "JPEG",
            resolution = "1024×768", memoryCostKb = 3072, license = "Original Generated",
            optimizationStatus = "Coil Async Decoded", sha256Hash = sha256("img_mode_aquatic:1.0.0")
        ),
        AssetCatalogEntity(
            assetId = "tex_mode_highlands", name = "Alpine Switchbacks Art", category = "Textures",
            filePath = "res/drawable/img_mode_highlands.jpg", version = "1.0.0", format = "JPEG",
            resolution = "1024×768", memoryCostKb = 3072, license = "Original Generated",
            optimizationStatus = "Coil Async Decoded", sha256Hash = sha256("img_mode_highlands:1.0.0")
        ),
        AssetCatalogEntity(
            assetId = "ui_launcher_icon", name = "Adaptive Emblem Icon", category = "UI",
            filePath = "res/drawable/ic_launcher_art.jpg", version = "1.0.0", format = "PNG/Adaptive",
            resolution = "108×108dp", memoryCostKb = 512, license = "Original Generated",
            optimizationStatus = "Multi-Density Mipmap", sha256Hash = sha256("ic_launcher_art:1.0.0")
        ),
        AssetCatalogEntity(
            assetId = "font_rajdhani", name = "Rajdhani Display Font", category = "UI",
            filePath = "res/font/rajdhani.ttf", version = "17", format = "TTF",
            resolution = "Vector", memoryCostKb = 196, license = "SIL OFL 1.1",
            optimizationStatus = "Local Bundled", sha256Hash = sha256("rajdhani.ttf:17")
        ),
        AssetCatalogEntity(
            assetId = "font_space_grotesk", name = "Space Grotesk UI Font", category = "UI",
            filePath = "res/font/space_grotesk.ttf", version = "22", format = "TTF",
            resolution = "Vector", memoryCostKb = 180, license = "SIL OFL 1.1",
            optimizationStatus = "Local Bundled", sha256Hash = sha256("space_grotesk.ttf:22")
        ),
        AssetCatalogEntity(
            assetId = "font_jetbrains_mono", name = "JetBrains Mono Telemetry Font", category = "UI",
            filePath = "res/font/jetbrains_mono.ttf", version = "24", format = "TTF",
            resolution = "Vector", memoryCostKb = 244, license = "SIL OFL 1.1",
            optimizationStatus = "Local Bundled", sha256Hash = sha256("jetbrains_mono.ttf:24")
        ),
        AssetCatalogEntity(
            assetId = "veh_fleet_pack", name = "6-Class Procedural Vehicle Fleet", category = "Vehicles",
            filePath = "engine/core/GameModels.kt", version = "1.0.0", format = "Procedural Vector",
            resolution = "Dynamic", memoryCostKb = 28, license = "Studio Original",
            optimizationStatus = "LOD-Ready Canvas", sha256Hash = sha256("veh_fleet_pack:1.0.0")
        ),
        AssetCatalogEntity(
            assetId = "char_aquatic_pack", name = "Aquatic Swimmer Rig Pack (3)", category = "Characters",
            filePath = "engine/core/GameModels.kt", version = "1.0.0", format = "Procedural Vector",
            resolution = "Dynamic", memoryCostKb = 18, license = "Studio Original",
            optimizationStatus = "Hybrid Fluid Tuned", sha256Hash = sha256("char_aquatic_pack:1.0.0")
        ),
        AssetCatalogEntity(
            assetId = "world_continent_gen", name = "Seeded Continent & Road Network", category = "Terrain",
            filePath = "engine/world/ProceduralWorldGenerator.kt", version = "1.0.0", format = "Procedural Noise",
            resolution = "3600×3600u", memoryCostKb = 64, license = "Studio Original",
            optimizationStatus = "Deterministic Seed", sha256Hash = sha256("world_continent_gen:1.0.0")
        ),
        AssetCatalogEntity(
            assetId = "water_reef_sim", name = "Ocean Currents & Coral Reefs", category = "Water",
            filePath = "engine/physics/SimulationEngine.kt", version = "1.0.0", format = "Procedural Fluid",
            resolution = "Dynamic", memoryCostKb = 22, license = "Studio Original",
            optimizationStatus = "Hybrid Buoyancy", sha256Hash = sha256("water_reef_sim:1.0.0")
        ),
        AssetCatalogEntity(
            assetId = "audio_pcm_synth", name = "Real-Time Engine & Weather Synth", category = "Sound Effects",
            filePath = "engine/audio/ProceduralAudioEngine.kt", version = "1.0.0", format = "PCM 22kHz",
            resolution = "16-bit Mono", memoryCostKb = 32, license = "Studio Original",
            optimizationStatus = "Zero Disk Bloat", sha256Hash = sha256("audio_pcm_synth:1.0.0")
        )
    )
}
