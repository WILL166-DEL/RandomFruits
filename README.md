# Random Fruits

A Fabric mod for Minecraft 26.4.x. Every block and mob drops a random item, rare fruits give you
elemental powers, and every 30 minutes a deathmatch pulls everyone into a shrinking arena.

## What you need

| Needed | Version | Where it goes |
| --- | --- | --- |
| Minecraft Java Edition | 26.4.1 | |
| Fabric Loader | 0.20.1 or newer | Server and every player |
| [Fabric API](https://modrinth.com/mod/fabric-api) | The version for 26.4.1 | `mods/` folder: server and every player |
| Random Fruits | `randomfruits-1.1.0.jar` | `mods/` folder: server and every player |
| Java | 25 or newer | Server and every player |

**Fabric API is the only other mod you need.** The mod will not start without it. You do not need any
Blox Fruits, random-drop or deathmatch mod: those features are built in.

Items from other mods are optional. If you install any, their items join the random drops automatically.

## Install

1. Install Fabric Loader for Minecraft 26.4.1.
2. Put the Fabric API jar and `randomfruits-1.1.0.jar` in the `mods/` folder. Do not use the jar ending
   in `-sources`, and delete any older Random Fruits jar.
3. Start the game or server.

To play with friends, the server and every player need the same two jars.

**Mobile launchers:** add on-screen buttons bound to the keys Z, X and C, or the powers cannot be used.

## Test it

Create a new single-player world in **Survival** with **cheats on**. Blocks broken in Creative drop
nothing, so stay in Survival for the drop tests.

### 1. Random drops

| Do this | You should see |
| --- | --- |
| `/randomdrops` | "Random drops mode is chaotic" |
| Break several blocks of the same type | A different random item nearly every time |
| `/summon minecraft:pig`, then kill it | One random item instead of pork |
| `/randomdrops mode shuffled`, then break several dirt blocks | The same item every time |
| `/randomdrops reshuffle`, then break dirt again | Almost always a different item, the same every time |
| `/randomdrops mode off`, then break dirt | Normal dirt |
| `/randomdrops mode chaotic` | Random drops again |

About 1 drop in 20 is a fruit. It glows on the ground, and a chat message appears if you broke the block
or killed the mob yourself.

### 2. Fruit powers

Get a fruit with one of these commands, then eat it:

```
/give @s randomfruits:flame_fruit
/give @s randomfruits:dark_fruit
/give @s randomfruits:light_fruit
```

For something to aim at, use `/summon minecraft:husk`. Husks do not burn in daylight.

| Fruit | Always on | Z | X | C |
| --- | --- | --- | --- | --- |
| Flame | Fire resistance | Fire Bullet: exploding shot (2s) | Flame Flight: fly for 8 seconds (20s) | Fire Beam: burns mobs in a line (6s) |
| Dark | Take less damage | Dark Hole: pulls mobs in (12s) | Shadow Step: teleport up to 10 blocks (3s) | Black Spiral: knocks back and blinds (8s) |
| Light | Speed | Light Ray: piercing beam (2.5s) | Light Flight: dash for 3 seconds (10s) | None |

The time in brackets is the cooldown.

Also check that:

- The fruit name and cooldowns show above the hotbar.
- Eating a second fruit replaces the first.
- Your fruit is still active after you leave the world and rejoin.

### 3. Deathmatch on your own

1. Run `/deathmatch`. It shows the time until the next match.
2. Run `/deathmatch start`. You are moved to the arena and nothing can hurt you for 15 seconds.
3. Watch the bar at the top. The border shrinks from 150 to 6 blocks over 5 minutes.
4. Run `/deathmatch stop`. You return to where you were.

### 4. Deathmatch with friends

This needs at least two players and PvP turned on.

1. Run `/deathmatch start`.
2. Fight until one player is left.
3. Check that beaten players become spectators and keep their items.
4. Check that the winner is announced and everyone returns home after 10 seconds.

To test the automatic timer without waiting 30 minutes, close the game or server, set
`deathmatchMinutes` to `1` in `config/randomfruits.json` and start again. A timed match waits until two
players are online. Set `arenaShrinkSeconds` to `30` for a faster border.

## All commands

| Command | What it does | Who can use it |
| --- | --- | --- |
| `/randomdrops` | Shows the current mode | Operators |
| `/randomdrops mode shuffled` | Each block or mob type has one fixed drop | Operators |
| `/randomdrops mode chaotic` | Every drop is random (default) | Operators |
| `/randomdrops mode off` | Normal Minecraft drops | Operators |
| `/randomdrops reshuffle` | Makes a new shuffled table | Operators |
| `/deathmatch` | Shows the time until the next match | Everyone |
| `/deathmatch start` | Starts a match now | Operators |
| `/deathmatch stop` | Ends the match and sends everyone back | Operators |
| `/deathmatch setarena` | Puts the arena center where you stand (Overworld only) | Operators |

In single-player, turning cheats on makes you an operator. On a server, type `op YourName` in the server
console.

## Settings

`config/randomfruits.json` is created the first time the mod runs. Restart the game or server after
changing it.

| Setting | Default | Meaning |
| --- | --- | --- |
| `fruitChance` | `0.05` | Chance of a fruit per drop (0.05 is 5%) |
| `rareChance` | `0.02` | Chance of a powerful item when the drop is not a fruit |
| `uncommonChance` | `0.18` | Chance of an uncommon item when the drop is not a fruit |
| `deathmatchEnabled` | `true` | Turns the automatic timer on or off |
| `deathmatchMinutes` | `30` | Playtime before each match |
| `deathmatchRepeats` | `true` | Restarts the timer after each match |
| `arenaStartSize`, `arenaEndSize` | `150`, `6` | Border width in blocks |
| `arenaShrinkSeconds` | `300` | How long the border takes to close |
| `arenaGraceSeconds` | `15` | Safe time at the start |

## If something goes wrong

| Problem | Fix |
| --- | --- |
| The game says Fabric API is missing | Add the Fabric API jar for 26.4.1 to `mods/` |
| A friend cannot join | Give them the same two jars and the same Minecraft version |
| Z, X or C does nothing | Eat a fruit first, then look for "Random Fruits" in the key bind settings |
| Commands are not recognized | Turn cheats on, or make yourself an operator |
| Blocks drop nothing | Switch to Survival with `/gamemode survival` |
| Players cannot hurt each other | Turn PvP on for the server |
| The game crashes | Send the newest file in `crash-reports/`, or `logs/latest.log` |

## Build it yourself

Every push to GitHub builds the mod. Open **Actions**, choose the latest successful run and download
**Artifacts**.

To build on a computer, install JDK 25 and run `./gradlew build` (`gradlew.bat build` on Windows). The jar
appears in `build/libs/`.
