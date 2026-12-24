# ProspectingCraft — NeoForge 1.21.1 port

Port of the 1.7.10 ProspectingCraft mod (NTNH variant, originally by Greg Ewing) to
**Minecraft 1.21.1 / NeoForge 21.1.x / Java 21**.

## Build

Requires JDK 21. Dependencies (NeoForge, Minecraft, Parchment mappings) are resolved by Gradle:

```bash
./gradlew build
```

The mod jar is written to `build/libs/prospectingcraft-1.0.0.jar`.
GitHub Actions (`.github/workflows/build.yml`) builds the same way and uploads the jar as an artifact.

## Gameplay

- Place a **Geological Surveyor** (Base / Steel / Desh) and at least three **Geophones** around it
  (geophones must be well separated, roughly 7.5+ blocks apart, within a 31x31 area).
- Claim ownership by opening the Surveyor once, then load: paper, one ink bottle of each color
  (black, magenta, yellow, cyan), and gunpowder.
- Press **Start** in the GUI or apply a fresh redstone signal. The scan covers a 128x128 area from the
  bottom of the world up to the Surveyor's level, one row per tick.
- Ore results are stored per player on the server. Open the **Geological Survey** item
  (`prospectingcraft:seismic_survey`, right-click) to view the built-in survey map (drag to pan).
- `/pcsurvey ores` shows the current ore display selection;
  `/pcsurvey ores all|none|only <ore>...` changes it.

Tier defaults (configurable in `config/prospectingcraft-common.toml`): Base = coarse 24-block cells,
Steel = 12-block cells, Desh = exact per-block columns.

## Port notes vs. the 1.7.10 original

- Rewritten for modern NeoForge registries, `BlockEntityType`s, menus/screens, data components,
  payload networking (`CustomPacketPayload`), `SavedData`, and the common config.
- Ore detection uses NeoForge common block tags (`c:ores/<material>`) with a `*_ore` registry-path
  fallback instead of the old OreDictionary.
- The 1.7.10 Navigator/Xaero world-map layer has no 1.21.1 equivalent, so results are viewed with the
  built-in survey map screen; the versioned snapshot wire codec and tier-limited server views are preserved.
- Steel/Desh recipes use the `c:ingots/steel` / `c:ingots/desh` tags plus a comparator as the circuit
  component (the original NTNH recipes required HBM-only circuit boards).
- Legacy items (Sow's Ear, Eyeglass, Magnetometer, Naquadah Detector, Prospecting Pick, Geological
  Sample, Litmus Paper, Redtooth gear, Test Tube) and the hidden GSA Kit are kept registered;
  detector/pick/eyeglass behaviors are implemented, the rest are simple items as before.
- `.smeg` models were converted to vanilla JSON block models using the original textures.

License: MIT (see `src/main/resources/LICENSE`). Based on the original ProspectingCraft by Greg Ewing.
