<div align="center">
  <img src="app/src/main/res/drawable/ic_launcher_art.jpg" width="110" alt="Wild World Logo" />
  <h1>WILD WORLD — Beyond the Roads</h1>
  <p><strong>Infinite Seamless Open-World Driving, Living City, Heist Sandbox & Aquatic Exploration</strong></p>
  <p>
    Built with Kotlin & Jetpack Compose • Adaptive PC & Mobile Display • Offline Room/SQLite Saves • Free Gemini AI Studio Roster
  </p>
</div>

---

<p align="center">
  <img src="app/src/main/res/drawable/img_hero_world.jpg" width="100%" alt="Wild World Hero Banner" />
</p>

## Downloads

| Platform | Package | Status | How to Download |
| :--- | :--- | :--- | :--- |
| **Android (Mobile / Tablet)** | `app-debug.apk` | ✅ Auto-built on GitHub Actions | Open **Actions → Wild World Android APK Build & Release → Artifacts → `wild-world-debug-apk`**, or grab the attached `.apk` on any `v*` **GitHub Release**. |
| **Windows PC (`.exe`)** | Native desktop binary | 🚧 External target roadmap | This repository ships the Kotlin/Android app & CI APK pipeline. Native Windows `.exe` packaging requires building an external desktop/Unreal Engine 5 target on a Windows runner (not bundled inside this Android project). |
| **PC / Chromebook Play** | Adaptive wide display + keyboard | ✅ Included in app | Run the APK inside any Android desktop emulator, ChromeOS, or tablet — automatically switches to **PC WIDE** mode with a larger radar and live keyboard guide (`WASD` / Arrows). |

---

## World Showcase

<table>
  <tr>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_mode_city.jpg" alt="Downtown Metro & Heists" />
      <br /><strong>Downtown Metro & Banks</strong>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_mode_highlands.jpg" alt="Mount Apex & Desert" />
      <br /><strong>Desert, Airfield & Peaks</strong>
    </td>
    <td align="center" width="33%">
      <img src="app/src/main/res/drawable/img_mode_aquatic.jpg" alt="Emerald Bay Aquatic World" />
      <br /><strong>Infinite Ocean & Reefs</strong>
    </td>
  </tr>
</table>

---

## Key Features

- **One Infinite Seamless World (Zero Boundaries):** Drive, walk, or swim endlessly past the core hub (`Downtown Metro`, `Mesa Desert`, `Airfield`, `Mount Apex`, `Valley Farms`, `Westport Beach`, `Emerald Lake`, and `Coral Reefs`). A deterministic 720-unit chunk streamer keeps highways, traffic signals, biomes, and named sectors flowing seamlessly forever.
- **Enhanced Cinematic 2.5D Graphics:** Shaded extruded building facades, animated skyline windows, reflective vehicle paint and glass, detailed wheels, and a subtle cinematic vignette deepen the existing Compose-rendered world. This is a stylized 2D game, not a full 3D AAA engine.
- **15 Random & Core Structure Types:**
  - Core landmarks: `Skyscrapers`, `Apartments`, `Malls`, `Restaurants`, `Gas Stations`, `Village Houses`, `Farm Barns`, `Banks`, `Safehouses`
  - Procedural infinite additions: `Outpost Towers` (blinking beacons), `Aircraft Hangars`, `Cargo Warehouses`, `Coastal Lighthouses` (rotating beam), `Solar Arrays`, and `Ancient Ruin Arches`
- **On-Foot Player, Hijacking & Bank Heists:** Exit any vehicle, walk around openly, steal street cars or **Armored Reserve Vault Vans**, raid **Bank Vaults**, trigger **1–5 star Police pursuit AI**, and escape to the nearest **Safehouse** to bank your loot locally.
- **Adaptive 3-Track Procedural Soundtrack:** Real-time synthesized 22.05 kHz PCM audio with **Sunset Boulevard** (cruise), **Vault Pursuit** (high-heat chase + sirens), and **Deep Emerald** (underwater ambience), plus engine RPM, rain, horn, collisions, and heist fanfare — zero bulky MP3 files.
- **PC & Mobile Adaptive Display:** Switches automatically between thumb-friendly **Mobile** touch layout (`< 700dp`) and **PC WIDE** desktop/tablet layout (`≥ 700dp`) with side `NavigationRail`, larger scrolling radar, and live keybind strip.
- **100-Role Engineering Roster + Free Gemini AI:** Built-in 100-role AAA studio directory with on-demand free Gemini consultation and sprint planning via Firebase AI Logic + App Check (no API key or user login required).
- **Offline-First Local Persistence:** Multi-slot Room/SQLite saves with SHA-256 checksums and automatic backup recovery.

---

## Controls (PC Keyboard + Mobile Touch)

| Action | PC Keyboard | Mobile Touch |
| :--- | :--- | :--- |
| Drive / Walk / Swim | `W` `A` `S` `D` or Arrow Keys | `L` `R` + `GAS` / `WALK` / `SWIM` |
| Drift / Run / Jump | `Space` | `DRIFT` / `RUN` / `JUMP` |
| Enter / Exit / Steal Vehicle | `E` | `EXIT CAR` / `ENTER` / `STEAL BANK $` |
| Rob Bank Vault | `R` | `ROB BANK` (at gold vault ring) |
| Horn | `H` | Horn icon |
| Toggle Music Track | `M` | Music note icon |
| Switch Camera (3rd / Cockpit) | `C` | Camera icon |
| Pause Menu | `Esc` | Pause icon |

---

## Build Locally & Create Releases

```bash
# Run project verification checks
bash scripts/verify_project.sh

# Run all JVM unit tests
./gradlew :app:testDebugUnitTest

# Build Android debug APK
./gradlew :app:assembleDebug
```

To publish a downloadable APK release on GitHub:

```bash
git tag v1.0.0
git push origin v1.0.0
```

GitHub Actions automatically tests the project, compiles `app-debug.apk`, and attaches it to the new GitHub Release.
