# Cubic Earth

Fabric mod for **Minecraft Java 1.21.1** (Fabric Loader 0.16.9, Fabric API 0.116.9+1.21.1, Yarn 1.21.1+build.3, Java 21).

Cubic Earth turns the Overworld into a finite cube-shaped planet with five size presets. Each world
has six faces. Players and entities cannot leave the cube, and players get warnings as they approach an edge.

## Status

This is an honest snapshot of what has and has not been verified. Read it before relying on the mod.

**Implemented**

- Five size presets (Small 2048, Medium 4096, Big 8192, Really Big 16384, Ultra 32768) plus a `CUSTOM` option.
- Configuration file `config/cubic-earth.json`, with validation and safe fallbacks for bad values.
- Per-world planet file `cubicearth-planet.json` in each world folder. The size is saved when the world is
  created and is not changed by later config edits, so it stays the same after restarts.
- Existing worlds (those with region files before the mod was installed) are marked legacy and left unbounded.
- Six-face boundary enforcement for the Overworld: players are teleported back inside, projectiles that leave
  the cube are discarded, and other entities are moved back and stopped.
- Configurable buffer (distance from the face where entities are returned to) and warning distance.
- Edge warnings as an action-bar message, plus a particle wall on the nearest face.
- `/cubicearth` command: shows the planet size, bounds, and the caller's distance to each face.
- Atomic writes for the world planet file.

**Not implemented (explicitly out of scope for this build)**

- **No custom terrain generator.** The Overworld uses vanilla terrain. Replacing it with a cube-aware generator
  means registering a custom chunk generator and dimension, which I did not build or test. Terrain is therefore
  not generated differently inside the cube.
- **Chunks outside the cube are not blocked from generating.** The boundary stops players and entities, but a
  view distance that reaches past an edge still generates vanilla chunks there.
- **No graphical size-selection screen.** The size is chosen through `config/cubic-earth.json` (`planetSize`)
  before the world is created. The size menu was not implemented.
- **Vertical extent is limited by the vanilla build height.** The Y dimension is clamped to the world height
  (-64 to 320 by default), so values above it have no effect vertically.
- **Not compiled or launched in the development environment.** See "Build" below.

## Configuration

`config/cubic-earth.json` is created on first launch:

```json
{
  "configVersion": 1,
  "planetSize": "MEDIUM",
  "customDimensions": { "x": 4096, "y": 4096, "z": 4096 },
  "boundary": {
    "enabled": true,
    "buffer": 4,
    "warningDistance": 48,
    "showParticles": true
  }
}
```

- `planetSize`: `SMALL`, `MEDIUM`, `BIG`, `REALLY_BIG`, `ULTRA`, or `CUSTOM`. Read only when a new world is created.
- `customDimensions`: used when `planetSize` is `CUSTOM`. Each axis must be between 256 and 32768 for X and Z,
  and between 64 and 32768 for Y, and a multiple of 16.
- `boundary.buffer`: 0 to 64 blocks. Entities are returned to this distance inside the face.
- `boundary.warningDistance`: 8 to 1024 blocks.

Invalid values are logged and replaced with defaults.

## Build

Requirements: JDK 21 and Gradle 8.10 or newer (or the Gradle wrapper, once generated).

```
gradle wrapper --gradle-version 8.10   # first time only, generates ./gradlew
./gradlew build
```

The mod JAR is written to `build/libs/cubic-earth-1.0.0.jar`. Install it together with Fabric API.

## Source layout

| Package | Purpose |
| --- | --- |
| `com.cubicearth` | Mod entry point and event wiring |
| `com.cubicearth.config` | `cubic-earth.json` loading, validation and defaults |
| `com.cubicearth.planet` | Planet sizes, dimensions, bounds math, per-world file, world setup |
| `com.cubicearth.boundary` | Per-tick enforcement and edge warnings |
| `com.cubicearth.command` | `/cubicearth` info command |

No mixins are used. Every Minecraft and Fabric API member used was checked against the Yarn 1.21.1
mappings and the Fabric API 1.21.1 source.

## Verification

- Syntax of all Java sources was checked with a Java grammar parser. Every `net.minecraft` and `net.fabricmc`
  import resolves to a class in Yarn 1.21.1 or Fabric API 1.21.1. Each Minecraft method was checked against
  the Yarn mappings.
- **Not verified:** compilation with `javac`, a Gradle/Loom build, and in-game testing. The sandbox where this
  was written had no JDK compiler, and Gradle, Maven and the Minecraft and Fabric artifact hosts were unreachable.
  Run `./gradlew build` and launch the client before relying on the mod.
