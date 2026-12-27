package com.example.engine.builder

/**
 * 100-Role AAA Studio Engineering Registry (10 disciplines x 10 roles).
 *
 * NOTE: This is a structured production task & role catalog used to track
 * concrete Android and external PC engineering deliverables. It does NOT
 * simulate or claim to run 100 autonomous AI processes inside the app.
 */
enum class AgentDiscipline(val label: String) {
    CORE_ENGINE("Core Engine"),
    WORLD_GEN("World Gen"),
    LIVING_AI("Living AI"),
    VEHICLES("Vehicles"),
    AQUATIC("Aquatic"),
    RENDERING("Rendering"),
    ANDROID_OPT("Android Opt"),
    PC_CROSSPLAT("PC / UE5"),
    CLOUD_SEC("Cloud & Save"),
    QA_DEVOPS("QA & Ops")
}

enum class TargetPlatformScope(val label: String) {
    ANDROID("ANDROID"),
    PC("PC"),
    BOTH("BOTH")
}

enum class RoleDeliveryStatus(val label: String) {
    LIVE("LIVE"),
    PLANNED("PLANNED"),
    EXTERNAL("EXTERNAL")
}

data class StudioAgentRole(
    val id: String,
    val discipline: AgentDiscipline,
    val title: String,
    val platform: TargetPlatformScope,
    val targetFile: String,
    val goal: String,
    val status: RoleDeliveryStatus
)

object StudioAgentFleet {

    private data class SeedSpec(
        val title: String,
        val platform: TargetPlatformScope,
        val path: String,
        val goal: String,
        val status: RoleDeliveryStatus
    )

    fun allRoles(): List<StudioAgentRole> {
        val result = mutableListOf<StudioAgentRole>()
        var counter = 1

        fun addGroup(discipline: AgentDiscipline, specs: List<SeedSpec>) {
            specs.forEach { s ->
                result.add(
                    StudioAgentRole(
                        id = "AG-${counter.toString().padStart(3, '0')}",
                        discipline = discipline,
                        title = s.title,
                        platform = s.platform,
                        targetFile = s.path,
                        goal = s.goal,
                        status = s.status
                    )
                )
                counter++
            }
        }

        addGroup(
            AgentDiscipline.CORE_ENGINE,
            listOf(
                SeedSpec("Fixed-Timestep Loop Lead", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Maintain deterministic clamped physics tick across 60/120Hz displays", RoleDeliveryStatus.LIVE),
                SeedSpec("State Architecture Engineer", TargetPlatformScope.ANDROID, "ui/GameViewModel.kt", "Keep single-source StateFlow reactive updates leak-free", RoleDeliveryStatus.LIVE),
                SeedSpec("Event Bus Specialist", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Dispatch collision, pickup, and weather transitions cleanly", RoleDeliveryStatus.LIVE),
                SeedSpec("Memory Pool Engineer", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Cap skid marks and ripple ring buffers to avoid GC spikes", RoleDeliveryStatus.LIVE),
                SeedSpec("Math & Vector Systems Lead", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Accurate segment projection, noise interpolation, and trig bounds", RoleDeliveryStatus.LIVE),
                SeedSpec("Coordinate Streaming Architect", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Synchronize 4400x4400 multi-district island bounds across radar, map, and physics", RoleDeliveryStatus.LIVE),
                SeedSpec("Replay & Telemetry Recorder", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Record deterministic input streams for ghost races", RoleDeliveryStatus.PLANNED),
                SeedSpec("Localization Core Engineer", TargetPlatformScope.BOTH, "res/values/strings.xml", "Extract all UI copy for multi-language string tables", RoleDeliveryStatus.PLANNED),
                SeedSpec("Haptic Feedback Engineer", TargetPlatformScope.ANDROID, "ui/screens/GameplayScreen.kt", "Trigger subtle tactile vibration on drift, crash, and breach", RoleDeliveryStatus.PLANNED),
                SeedSpec("Plugin & Modding Interface Lead", TargetPlatformScope.PC, "engine/builder/ProjectBuilderAgent.kt", "Expose clean contract for external vehicle/map packages", RoleDeliveryStatus.EXTERNAL)
            )
        )

        addGroup(
            AgentDiscipline.WORLD_GEN,
            listOf(
                SeedSpec("Noise Heightmap Engineer", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Seeded value noise shaping valleys, desert mesas, highlands, and ocean drop-off", RoleDeliveryStatus.LIVE),
                SeedSpec("Biome Classifier Specialist", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Map ocean, reef, beach, city, mesa desert, airfield, valley, forest, and alpine peaks", RoleDeliveryStatus.LIVE),
                SeedSpec("Road Spline Architect", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Generate city grid, ring island highway, desert airfield runway, and switchbacks", RoleDeliveryStatus.LIVE),
                SeedSpec("Suspension Bridge Engineer", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Keep elevated bay bridge dry over animated ocean channel", RoleDeliveryStatus.LIVE),
                SeedSpec("City Block & Bank Designer", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Place skyscrapers, Grand Reserve Bank, Eastside Vault, mall, and gas stations", RoleDeliveryStatus.LIVE),
                SeedSpec("Vegetation Placement Artist", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Scatter pines, palms, and broadleaf trees clear of roads and runway", RoleDeliveryStatus.LIVE),
                SeedSpec("Rural Valley & Safehouse Lead", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Populate western valley farms plus West & Desert getaway safehouses", RoleDeliveryStatus.LIVE),
                SeedSpec("POI & Fast-Travel Designer", TargetPlatformScope.BOTH, "ui/screens/WorldMapScreen.kt", "Author 13 landmarks, 7 district labels, banks, safehouses, and dive sites", RoleDeliveryStatus.LIVE),
                SeedSpec("Tunnel & Underpass Engineer", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Add layered mountain tunnels with interior lighting transition", RoleDeliveryStatus.PLANNED),
                SeedSpec("Procedural Waterfall Sculptor", TargetPlatformScope.PC, "targets/windows-ue5/", "High-poly river cascades feeding Emerald Lake in UE5", RoleDeliveryStatus.EXTERNAL)
            )
        )

        addGroup(
            AgentDiscipline.LIVING_AI,
            listOf(
                SeedSpec("Traffic Lane AI Engineer", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Keep autonomous vehicles aligned to directional road lanes", RoleDeliveryStatus.LIVE),
                SeedSpec("Signal Intersection Controller", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Stop oncoming AI traffic smoothly at red signal phases", RoleDeliveryStatus.LIVE),
                SeedSpec("Emergency & Pursuit AI Lead", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Active police pursuit scaling with wanted stars 1–5 and cooldown escape", RoleDeliveryStatus.LIVE),
                SeedSpec("Pedestrian Weather AI", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Pedestrians hurry and open umbrellas during rain and storms", RoleDeliveryStatus.LIVE),
                SeedSpec("3-Tier Distance LOD Architect", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Switch NPCs cleanly between FULL, SIM, and BG tiers", RoleDeliveryStatus.LIVE),
                SeedSpec("On-Foot & Hijack Gameplay Lead", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Visible player stride, one-tap exit/enter, and Armored Bank Van theft", RoleDeliveryStatus.LIVE),
                SeedSpec("Fish Schooling Boids Lead", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Colorful reef fish swim dynamically inside ocean bounds", RoleDeliveryStatus.LIVE),
                SeedSpec("Bank Vault & Safehouse Loop Lead", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Coordinate vault raids, hot loot tracking, and safehouse cash-out payouts", RoleDeliveryStatus.LIVE),
                SeedSpec("Shop Hours Schedule AI", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Adjust mall/diner density dynamically by hour of day", RoleDeliveryStatus.PLANNED),
                SeedSpec("Road Accident Recovery AI", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Dynamic tow-truck rerouting around player pile-ups", RoleDeliveryStatus.PLANNED)
            )
        )

        addGroup(
            AgentDiscipline.VEHICLES,
            listOf(
                SeedSpec("Suspension Physics Engineer", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Spring-damper vertical pitch response across road vs off-road", RoleDeliveryStatus.LIVE),
                SeedSpec("Tire Grip & Drift Specialist", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Lateral friction, slip ratio, handbrake drift, and skid marks", RoleDeliveryStatus.LIVE),
                SeedSpec("Wet & Snow Traction Tuner", TargetPlatformScope.BOTH, "engine/core/GameModels.kt", "Scale grip accurately under Rain, Storm, and Alpine Snow", RoleDeliveryStatus.LIVE),
                SeedSpec("Aerodynamic Drag & Wind Lead", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Mass-scaled crosswind forces and speed-dependent drag", RoleDeliveryStatus.LIVE),
                SeedSpec("7-Class Fleet Handling Designer", TargetPlatformScope.BOTH, "engine/core/GameModels.kt", "Balance Sports, Sedan, SUV, Truck, Bus, Superbike, and Reserve Vault Van", RoleDeliveryStatus.LIVE),
                SeedSpec("Fuel & Refueling Systems Lead", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Throttle-scaled burn rate and gas station auto-service", RoleDeliveryStatus.LIVE),
                SeedSpec("Damage & Repair Mechanic", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Impact-velocity hull damage reducing top performance", RoleDeliveryStatus.LIVE),
                SeedSpec("Lighting & Signals Engineer", TargetPlatformScope.BOTH, "ui/screens/GameplayCanvas.kt", "Headlight cones, vault van gold strobes, brake lamps, and indicators", RoleDeliveryStatus.LIVE),
                SeedSpec("Manual Gearbox & Clutch Tuner", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Optional shiftable gears with RPM redline curves", RoleDeliveryStatus.PLANNED),
                SeedSpec("Wheel Deformation Tech Artist", TargetPlatformScope.PC, "targets/windows-ue5/", "Dynamic tire sidewall flex and mud tread shader", RoleDeliveryStatus.EXTERNAL)
            )
        )

        addGroup(
            AgentDiscipline.AQUATIC,
            listOf(
                SeedSpec("Hybrid Buoyancy Engineer", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Balance upward buoyancy against diving inputs per species", RoleDeliveryStatus.LIVE),
                SeedSpec("Fluid Drag Specialist", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Smooth hydrodynamic damping for vehicles and swimmers", RoleDeliveryStatus.LIVE),
                SeedSpec("Ocean Current Vector Designer", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Time-varying sin/cos currents guiding underwater navigation", RoleDeliveryStatus.LIVE),
                SeedSpec("Surface Breach & Jump Physics", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Launch dolphins above waves with gravity-scaled arcs", RoleDeliveryStatus.LIVE),
                SeedSpec("Oxygen & Dive Depth Designer", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Refill O2 on surface breach; manage deep salvage dives", RoleDeliveryStatus.LIVE),
                SeedSpec("Coral Reef Ecology Builder", TargetPlatformScope.BOTH, "engine/world/ProceduralWorldGenerator.kt", "Distribute multi-hue reefs and glowing salvage beacons", RoleDeliveryStatus.LIVE),
                SeedSpec("3-Character Aquatic Rig Lead", TargetPlatformScope.BOTH, "engine/core/GameModels.kt", "Tune Dolphin, Reef Manta, and Research Diver stats", RoleDeliveryStatus.LIVE),
                SeedSpec("Salvage Crate Mission Designer", TargetPlatformScope.BOTH, "engine/core/GameModels.kt", "Build underwater beacon & crate recovery objectives", RoleDeliveryStatus.LIVE),
                SeedSpec("Underwater Puzzle Architect", TargetPlatformScope.BOTH, "engine/physics/SimulationEngine.kt", "Add pressure-activated reef gates and pearl ring chains", RoleDeliveryStatus.PLANNED),
                SeedSpec("GPU Fluid & Caustics Artist", TargetPlatformScope.PC, "targets/webgpu/", "Real-time WGSL water surface refraction and foam sim", RoleDeliveryStatus.EXTERNAL)
            )
        )

        addGroup(
            AgentDiscipline.RENDERING,
            listOf(
                SeedSpec("Dynamic Speed Camera Lead", TargetPlatformScope.ANDROID, "ui/screens/GameplayCanvas.kt", "Zoom out dynamically at highway speed for clear sightlines", RoleDeliveryStatus.LIVE),
                SeedSpec("Cloud Shadow & Atmosphere Artist", TargetPlatformScope.ANDROID, "ui/screens/GameplayCanvas.kt", "Drifting overhead clouds with soft moving terrain shadows", RoleDeliveryStatus.LIVE),
                SeedSpec("Water Caustics Shimmer Artist", TargetPlatformScope.ANDROID, "ui/screens/GameplayCanvas.kt", "Animated sunlight caustic bands over ocean and alpine lake", RoleDeliveryStatus.LIVE),
                SeedSpec("Speed Lines & Feel VFX Lead", TargetPlatformScope.ANDROID, "ui/screens/GameplayCanvas.kt", "Subtle peripheral velocity streaks above 110 km/h", RoleDeliveryStatus.LIVE),
                SeedSpec("Day/Night Cycle Lighting Lead", TargetPlatformScope.ANDROID, "ui/screens/GameplayCanvas.kt", "Dawn, noon, golden hour, and night sky/window transitions", RoleDeliveryStatus.LIVE),
                SeedSpec("Cockpit Dashboard Artist", TargetPlatformScope.ANDROID, "ui/screens/GameplayCanvas.kt", "First-person perspective road, steering wheel, and wipers", RoleDeliveryStatus.LIVE),
                SeedSpec("Weather VFX Specialist", TargetPlatformScope.ANDROID, "ui/screens/GameplayCanvas.kt", "Rain streaks, snow flurries, fog haze, and wind tree sway", RoleDeliveryStatus.LIVE),
                SeedSpec("Key Art & Brand Illustrator", TargetPlatformScope.BOTH, "res/drawable/", "Custom adaptive icon and golden-hour biome key artwork", RoleDeliveryStatus.LIVE),
                SeedSpec("WGSL Shader Pipeline Lead", TargetPlatformScope.PC, "targets/webgpu/", "PBR shaders, atmospheric scattering, and dynamic shadows", RoleDeliveryStatus.EXTERNAL),
                SeedSpec("Lumen & Nanite Technical Artist", TargetPlatformScope.PC, "targets/windows-ue5/", "UE5 real-time GI and high-density foliage meshes", RoleDeliveryStatus.EXTERNAL)
            )
        )

        addGroup(
            AgentDiscipline.ANDROID_OPT,
            listOf(
                SeedSpec("Edge-to-Edge Inset Engineer", TargetPlatformScope.ANDROID, "ui/WildWorldApp.kt", "Safe notch, status bar, and gesture navigation spacing", RoleDeliveryStatus.LIVE),
                SeedSpec("Adaptive Layout Specialist", TargetPlatformScope.ANDROID, "ui/WildWorldApp.kt", "Switch compact bottom bar to tablet NavigationRail at 700dp", RoleDeliveryStatus.LIVE),
                SeedSpec("Touch Target Accessibility Lead", TargetPlatformScope.ANDROID, "ui/screens/GameplayScreen.kt", "Enforce 48dp minimum interactive targets on all controls", RoleDeliveryStatus.LIVE),
                SeedSpec("Quality Preset Scaler", TargetPlatformScope.ANDROID, "engine/core/GameModels.kt", "Low/Medium/High/Ultra entity counts, shadows, and particles", RoleDeliveryStatus.LIVE),
                SeedSpec("Live Perf Monitor Engineer", TargetPlatformScope.ANDROID, "ui/screens/GameplayScreen.kt", "Display live FPS, frame ms, heap MB, and LOD counts", RoleDeliveryStatus.LIVE),
                SeedSpec("Async Image Decoder Lead", TargetPlatformScope.ANDROID, "ui/screens/MainMenuScreen.kt", "Use Coil AsyncImage to prevent first-frame jank", RoleDeliveryStatus.LIVE),
                SeedSpec("Bundled Typography Engineer", TargetPlatformScope.ANDROID, "ui/theme/Type.kt", "Ship Rajdhani, Space Grotesk, and JetBrains Mono locally", RoleDeliveryStatus.LIVE),
                SeedSpec("PCM Audio Thread Specialist", TargetPlatformScope.ANDROID, "engine/audio/ProceduralAudioEngine.kt", "Zero-bloat off-main-thread 22kHz AudioTrack synth", RoleDeliveryStatus.LIVE),
                SeedSpec("R8 Shrinking & ProGuard Lead", TargetPlatformScope.ANDROID, "app/proguard-rules.pro", "Optimize release APK size while preserving Room & serialization models", RoleDeliveryStatus.PLANNED),
                SeedSpec("120Hz Frame Pacing Engineer", TargetPlatformScope.ANDROID, "ui/GameViewModel.kt", "Sync physics loop against Choreographer vsync callback", RoleDeliveryStatus.PLANNED)
            )
        )

        addGroup(
            AgentDiscipline.PC_CROSSPLAT,
            listOf(
                SeedSpec("UE5 Project Scaffold Lead", TargetPlatformScope.PC, "targets/windows-ue5/", "Bootstrap Unreal Engine 5 desktop solution outside Android", RoleDeliveryStatus.EXTERNAL),
                SeedSpec("WebGPU Engine Architect", TargetPlatformScope.PC, "targets/webgpu/", "TypeScript + WebGPU pipeline with WebGL2 fallback", RoleDeliveryStatus.EXTERNAL),
                SeedSpec("Gamepad & Wheel Input Lead", TargetPlatformScope.PC, "targets/windows-ue5/", "Support Xbox/DualSense controllers and force-feedback wheels", RoleDeliveryStatus.EXTERNAL),
                SeedSpec("4K Texture Streaming Lead", TargetPlatformScope.PC, "targets/windows-ue5/", "Virtual texturing and mipmap streaming for 1GB+ packs", RoleDeliveryStatus.EXTERNAL),
                SeedSpec("Chunked CDN Download Lead", TargetPlatformScope.BOTH, "targets/cdn/", "HTTP Range resumable downloads with SHA-256 verification", RoleDeliveryStatus.EXTERNAL),
                SeedSpec("Windows Installer Packager", TargetPlatformScope.PC, "targets/windows-ue5/", "Automated BuildCookRun and signed Windows installer", RoleDeliveryStatus.EXTERNAL),
                SeedSpec("Browser Memory Budget Lead", TargetPlatformScope.PC, "targets/webgpu/", "Progressive chunk unloading inside desktop browser limits", RoleDeliveryStatus.EXTERNAL),
                SeedSpec("Cross-Save Schema Architect", TargetPlatformScope.BOTH, "engine/data/WildWorldDatabase.kt", "Keep local SQLite save JSON schema portable across PC and Android", RoleDeliveryStatus.LIVE),
                SeedSpec("Ultrawide HUD Layout Designer", TargetPlatformScope.PC, "targets/windows-ue5/", "Scale minimap and speedometer cleanly for 21:9/32:9", RoleDeliveryStatus.EXTERNAL),
                SeedSpec("Audio Spatialization Engineer", TargetPlatformScope.PC, "targets/windows-ue5/", "3D Doppler traffic and underwater reverb acoustics", RoleDeliveryStatus.EXTERNAL)
            )
        )

        addGroup(
            AgentDiscipline.CLOUD_SEC,
            listOf(
                SeedSpec("App Check Attestation Engineer", TargetPlatformScope.ANDROID, "engine/ai/AppCheckInit.kt", "Debug token commit + release reCAPTCHA Enterprise wiring", RoleDeliveryStatus.LIVE),
                SeedSpec("Gemini AI Logic Integrator", TargetPlatformScope.ANDROID, "engine/ai/GeminiStudioAssistant.kt", "Principal-grade streaming chat & structured sprint planner with failover", RoleDeliveryStatus.LIVE),
                SeedSpec("Zero-Login Local Security Lead", TargetPlatformScope.ANDROID, "engine/data/WildWorldRepository.kt", "Keep game offline-first with zero sign-in walls and validated saves", RoleDeliveryStatus.LIVE),
                SeedSpec("Error Telemetry Handler", TargetPlatformScope.ANDROID, "ui/StudioAiViewModel.kt", "Surface transparent Gemini AI & timeout errors cleanly", RoleDeliveryStatus.LIVE),
                SeedSpec("SQLite Offline Room Lead", TargetPlatformScope.ANDROID, "engine/data/WildWorldDatabase.kt", "Multi-slot offline save persistence with reactive Flows", RoleDeliveryStatus.LIVE),
                SeedSpec("SHA-256 Integrity Specialist", TargetPlatformScope.ANDROID, "engine/data/WildWorldRepository.kt", "Hash every save snapshot and detect tampered files", RoleDeliveryStatus.LIVE),
                SeedSpec("Corruption Recovery Engineer", TargetPlatformScope.ANDROID, "engine/data/WildWorldRepository.kt", "Restore broken save slots automatically from backups", RoleDeliveryStatus.LIVE),
                SeedSpec("Asset Manifest Auditor", TargetPlatformScope.ANDROID, "engine/data/AssetRegistryCatalog.kt", "Track license, format, version, and hash of real assets", RoleDeliveryStatus.LIVE),
                SeedSpec("Backup Migration Test Author", TargetPlatformScope.ANDROID, "engine/data/WildWorldRepository.kt", "Verify deterministic save backup restoration and heist credit persistence", RoleDeliveryStatus.LIVE),
                SeedSpec("Anti-Cheat Server Validator", TargetPlatformScope.BOTH, "targets/backend/", "Server-side mission time verification for leaderboards", RoleDeliveryStatus.EXTERNAL)
            )
        )

        addGroup(
            AgentDiscipline.QA_DEVOPS,
            listOf(
                SeedSpec("Project Builder Contract Lead", TargetPlatformScope.BOTH, "engine/builder/ProjectBuilderAgent.kt", "Track modules, milestones, and target build status", RoleDeliveryStatus.LIVE),
                SeedSpec("Android Build Script Engineer", TargetPlatformScope.ANDROID, "scripts/build_android.sh", "One-command Kotlin compile, test, and debug APK build", RoleDeliveryStatus.LIVE),
                SeedSpec("Verification Gate Engineer", TargetPlatformScope.ANDROID, "scripts/verify_project.sh", "Check required files and block prohibited auth patterns", RoleDeliveryStatus.LIVE),
                SeedSpec("GitHub Actions CI Engineer", TargetPlatformScope.BOTH, ".github/workflows/android-ci.yml", "Auto-build debug APK artifact and publish releases on tags", RoleDeliveryStatus.LIVE),
                SeedSpec("World-Gen Unit Test Author", TargetPlatformScope.ANDROID, "src/test/java/com/example/ExampleUnitTest.kt", "Verify 4.4km island, bridge dry deck, desert, banks, and safehouses", RoleDeliveryStatus.LIVE),
                SeedSpec("Physics & Heist Test Author", TargetPlatformScope.ANDROID, "src/test/java/com/example/ExampleUnitTest.kt", "Test driving, swimming, on-foot hijack, vault loot, and cash-out", RoleDeliveryStatus.LIVE),
                SeedSpec("Architecture Docs Curator", TargetPlatformScope.BOTH, "docs/PHASE1_ARCHITECTURE.md", "Maintain accurate repo layout and multi-platform roadmap", RoleDeliveryStatus.LIVE),
                SeedSpec("Release Metadata Sync Lead", TargetPlatformScope.ANDROID, "metadata.json", "Keep app name, description, and icons synchronized", RoleDeliveryStatus.LIVE),
                SeedSpec("Robolectric UI Test Author", TargetPlatformScope.ANDROID, "src/test/java/com/example/", "Automate hub, garage, map, and pause menu flows", RoleDeliveryStatus.PLANNED),
                SeedSpec("Crash & Perf Profiling Lead", TargetPlatformScope.BOTH, "targets/qa/", "Sustained thermal, memory, and frame-drop soak testing", RoleDeliveryStatus.PLANNED)
            )
        )

        return result
    }
}
