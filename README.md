# Random Fruits (Fabric, Minecraft 26.4.x)

Every block and mob drops a random item. Rare fruits grant elemental powers on Z, X and C.

## Build

You need JDK 25. From this folder:

- Windows: `gradlew.bat build`
- macOS / Linux: `./gradlew build`

The mod is `build/libs/randomfruits-1.0.0.jar`. Ignore the `-sources` jar.

No JDK? Push this folder to a GitHub repository. The included workflow builds it, and the jar
is under Actions > latest run > Artifacts.

## Install

1. Server: install Fabric Loader 0.20.1 or newer for Minecraft 26.4.x.
2. Put `randomfruits-1.0.0.jar` and Fabric API (for the same Minecraft version) in `mods/`.
3. Every player needs the same two jars in their own `mods/` folder.
4. Restart the server.

On a mobile launcher, add on-screen buttons bound to the Z, X and C keys.

## Commands (operator)

- `/randomdrops` shows the current mode
- `/randomdrops mode shuffled|chaotic|off`
- `/randomdrops reshuffle` regenerates the shuffled table
- `/give @s randomfruits:flame_fruit` (also `dark_fruit`, `light_fruit`)

## Settings

`config/randomfruits.json` is created on first start. Restart after editing.
`fruitChance` is 0.05 (5%) by default.
