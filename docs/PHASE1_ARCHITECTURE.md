# Wild World – Beyond the Roads: Phase 1 Architecture

## Repository Layout (Android Edition)
- `app/src/main/java/com/example/engine/core/` — Shared data models, 6 vehicle classes, 3 aquatic characters, 8 missions, LOD types.
- `app/src/main/java/com/example/engine/world/` — Deterministic seeded continent, road network, bridge, city grid, traffic signals, lake & coral reefs.
- `app/src/main/java/com/example/engine/physics/` — Fixed-timestep driving, wet-road traction, suspension, collisions, AI traffic/pedestrians, aquatic buoyancy & ocean currents.
- `app/src/main/java/com/example/engine/audio/` — Real-time 22 kHz PCM procedural sound synthesizer.
- `app/src/main/java/com/example/engine/data/` — Offline-first Room/SQLite database, SHA-256 save verification & rolling backup snapshots.
- `app/src/main/java/com/example/engine/cloud/` — Cloud Firestore sync repository (named database ID from `firebase_applet_config.xml`) + structured error handler.
- `app/src/main/java/com/example/engine/builder/` — Phase 1 `ProjectBuilderAgentContract` module registry, milestones, and target specs.
- `app/src/main/java/com/example/ui/` — Jetpack Compose UI, Credential Manager Google Sign-In (`AuthScreen`), open-world/cockpit/endless `Canvas` renderer, adaptive Hub/Map/Garage/Missions/Saves/Studio screens.
- `scripts/` — `build_android.sh`, `verify_project.sh`.
- `firebase-blueprint.json`, `firestore.rules`, `firebase.json`, `firestore.test.js` — Zero-trust Firestore rules & tests.

## Cross-Platform & GitHub Workflow
- Use AI Studio's **GitHub** panel to push this project to a public GitHub repository.
- Use AI Studio's **Publish** panel to deploy a shareable live link.
- Native **Windows PC (Unreal Engine 5)** and **WebGPU (TypeScript/WGSL)** targets require separate repositories/toolchains outside this Android container; they are documented in `AndroidProjectBuilderAgent` as external targets.
- For automated background code improvements on GitHub, configure standard CI workflows (e.g., GitHub Actions running `./scripts/verify_project.sh` and `./gradlew :app:testDebugUnitTest` on pull requests). An installed Android app cannot safely rewrite and recompile its own source code autonomously at runtime.
