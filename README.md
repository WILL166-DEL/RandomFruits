# Random Fruits

A Fabric mod for Minecraft 26.4.x. Every block and mob drops a random item, 39 fruits give you
powers that you collect and keep, a God Fruit is hidden in every world, and every 30 minutes a deathmatch pulls everyone into a shrinking arena.

## What you need

| Needed | Version | Where it goes |
| --- | --- | --- |
| Minecraft Java Edition | 26.4.1 | |
| Fabric Loader | 0.20.1 or newer | Server and every player |
| [Fabric API](https://modrinth.com/mod/fabric-api) | The version for 26.4.1 | `mods/` folder: server and every player |
| Random Fruits | `randomfruits-1.4.0.jar` | `mods/` folder: server and every player |
| Java | 25 or newer | Server and every player |

**Fabric API is the only other mod you need.** The mod will not start without it. You do not need any
Blox Fruits, random-drop or deathmatch mod: those features are built in.

Items from other mods are optional. If you install any, their items join the random drops automatically.

## Install

1. Install Fabric Loader for Minecraft 26.4.1.
2. Put the Fabric API jar and `randomfruits-1.4.0.jar` in the `mods/` folder. Do not use the jar ending
   in `-sources`, and delete any older Random Fruits jar.
3. Start the game or server.

To play with friends, the server and every player need the same two jars.

**Mobile launchers:** add on-screen buttons bound to the keys Z, X, C, V and K. Without V, use `/powers` in chat
to switch.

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

Get any fruit with this command, then eat it. Replace `frost` with a name from the table, in lowercase:

```
/give @s randomfruits:frost_fruit
```

For something to aim at, use `/summon minecraft:husk`. Husks do not burn in daylight.

| Fruit | Rarity | Always on | Z | X | C |
| --- | --- | --- | --- | --- | --- |
| Flame | Uncommon | Fire resistance | Fire Bullet | Flame Flight | Fire Beam |
| Tide | Uncommon | Breathe underwater | Water Lance | Crest Ride | Undertow |
| Stone | Uncommon | Take less damage | Boulder Toss | Bedrock Skin | Ground Breaker |
| Gale | Uncommon | Move faster, no fall damage | Air Blade | Updraft | Whirlwind |
| Spore | Uncommon | A little extra luck | Spore Pod | Mushroom Hop | Rot Garden |
| Honey | Uncommon | Slow regeneration | Sticky Glob | Sugar Rush | Angry Swarm |
| Gilded | Uncommon | Extra luck, mine faster | Coin Toss | Golden Guard | Payday |
| Bounce | Uncommon | Jump higher, no fall damage | Rubber Shot | Super Jump | Belly Flop |
| Lantern | Uncommon | Mine faster | Lamp Throw | Safe Light | Flashburst |
| Needle | Uncommon | Move faster | Needle Rain | Pin Cushion | Long Stitch |
| Ink | Uncommon | Breathe underwater | Ink Blot | Slip Away | Spilled Sea |
| Pepper | Uncommon | Fire resistance | Hot Breath | Spice Rush | Fever |
| Frost | Rare | Move faster | Icicle Fan | Black Ice Slide | Deep Winter |
| Bloom | Rare | Slow regeneration | Thorn Fan | Petal Mend | Root Snare |
| Caldera | Rare | Fire resistance | Slag Lob | Vent Leap | Ashfall |
| Echo | Rare | Attack and mine faster | Double Note | Tempo | Encore |
| Mirror | Rare | Move faster | Shard Spray | Trade Places | Silver Shell |
| Howl | Rare | Stronger attacks | Pounce | War Howl | Triple Rend |
| Magnet | Rare | Take less damage | Rail Spike | Grapple | Polarity |
| Dice | Rare | A lot of extra luck | Loaded Shot | House Rules | All In |
| Anchor | Rare | Take less damage | Chain Haul | Moored | Shipwreck |
| Moth | Rare | Jump higher, no fall damage | Dust Cloud | Night Flight | Drawn to Flame |
| Bell | Rare | Take less damage | Toll | Clear Tone | Great Silence |
| Feast | Rare | Never go hungry | Pie Toss | Second Helping | Food Fight |
| Leech | Rare | Slow regeneration | Drain | Blood Pact | Bad Harvest |
| Light | Legendary | Move much faster | Light Ray | Light Flight | None |
| Storm | Legendary | Move much faster | Forked Bolt | Spark Jump | Thunderhead |
| Comet | Legendary | Fire resistance, no fall damage | Star Shower | Comet Ride | Last Light |
| Wraith | Legendary | Move faster | Soul Sip | Fade | Dread |
| Aurora | Legendary | Slow regeneration | Ribbon | Sky Walk | Dawn |
| Puppet | Legendary | Move faster | Strings | Understudy | Puppet Show |
| Eclipse | Legendary | Stronger attacks | Crescent | Umbra Walk | Totality |
| Totem | Legendary | Take less damage, slow regeneration | Carved Charge | Spirit Ward | Ancestors |
| Dark | Mythical | Take less damage | Dark Hole | Shadow Step | Black Spiral |
| Orbit | Mythical | Jump higher, no fall damage | Press Down | Weightless | Moonfall |
| Clockwork | Mythical | Mine and move faster | Lost Second | Rewind | Stopped Clock |
| Rift | Mythical | Take less damage, no fall damage | Rift Lance | Far Step | Scatter |
| Paradox | Mythical | Move much faster, extra luck, no fall damage | Cause and Effect | Elsewhere | Unmake |
| Titan | Mythical | Much stronger, take less damage, no fall damage | Giant Step | Mountain Leap | Earthshaker |

Hold the mouse over a fruit in your inventory to see its powers. Cooldowns show above the hotbar.

Also check that:

- The fruit name and cooldowns show above the hotbar.
- Your powers are still there after you leave the world and rejoin.

### 3. The power roster

Every fruit you eat stays in your roster for good, even after you die.

| Key | What it does |
| --- | --- |
| Z, X, C | Use the selected power |
| V | Switch to the next power (sneak and press V for the previous one) |
| K | List your powers in chat; click a name to select it |

1. Eat two or three different fruits.
2. Press V. The name above the hotbar changes, and Z, X and C now use that power.
3. Press K and click a power to jump straight to it.
4. Run `/powers all` to get all 40 powers at once for testing, and `/powers clear` to remove them.

Good to know:

- The "always on" effects of every fruit you own work together. If two fruits give the same effect, the
  stronger one counts.
- Each power has its own cooldowns, so you can switch while one recharges.
- Eating a fruit you already own selects it and does not use up the fruit.

### 4. The God Fruit

Every world secretly picks one kind of block out of 35, such as amethyst, clay or glowstone. The first
player to break one in Survival finds the only God Fruit, and the whole server is told. It never appears
as a random drop.

1. Run `/godfruit reveal` to see the hiding place.
2. Break that kind of block in Survival. A glowing God Fruit drops.
3. Eat it. Nothing can hurt you except the void and `/kill`, and you can fly by double-tapping jump.
4. Try Z (Smite), X (Omnipresence, a long teleport) and C (Judgement, which hits everything nearby).
5. Run `/godfruit hide` to hide a new one.

Or skip the search with `/give @s randomfruits:god_fruit`.

**During a deathmatch a god can be hurt, cannot fly, and the God powers deal a quarter of the damage**, so other
players can still win.

### 5. The arena: the Sundered Crown

![The Sundered Crown](docs/arena-overview.png)

Deathmatches take place in a ruined colosseum on a floating island, 150 blocks wide. The mod builds it by
itself, high in the sky and far from the world center, so it does not touch the land below.

- **Frost** (north-west): giant ice crystals, a frozen floor and broken arches
- **Void** (north-east): a shattered obsidian ring and floating steps to climb
- **Verdant** (south-west): an ancient tree with arching roots, a pond and glowing fruit
- **Ember** (south-east): a volcano with a lava crater, and basalt columns
- **Center**: a raised star floor under a gold crown with a beam of light. The border closes here.

Good to know:

- 36 supply crates (barrels) are spread around the arena. Break one for three random items.
- The rest of the arena cannot be broken, except in Creative.
- Stairs in each quarter lead up to a raised walkway.
- Lava and magma hurt. Falling off the island costs two hearts and puts you back in the middle.
- Before each match the arena repairs itself, refills the crates and removes blocks that players placed.

To look around, run `/deathmatch start`, then `/gamemode creative`.

### 6. Deathmatch on your own

1. Run `/deathmatch`. It shows the time until the next match.
2. Run `/deathmatch start`. The first time, wait while the arena is built; the bar at the top shows the
   progress. Then you are moved to the arena and nothing can hurt you for 15 seconds.
3. Watch the bar at the top. The border shrinks from 150 to 6 blocks over 5 minutes.
4. Run `/deathmatch stop`. You return to where you were.

### 7. Deathmatch with friends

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
| `/powers` | Lists your powers; click one to select it | Everyone |
| `/powers use frost` | Selects a power you own | Everyone |
| `/powers all` | Gives you every power | Operators |
| `/powers clear` | Removes all your powers | Operators |
| `/godfruit` | Shows whether the God Fruit is still hidden | Everyone |
| `/godfruit reveal` | Shows the secret block | Operators |
| `/godfruit hide` | Hides a new God Fruit in a new block | Operators |
| `/deathmatch` | Shows the time until the next match | Everyone |
| `/deathmatch start` | Starts a match now | Operators |
| `/deathmatch stop` | Ends the match and sends everyone back | Operators |
| `/deathmatch setarena` | Builds the next arena above where you stand (Overworld only). An arena that was already built stays | Operators |

In single-player, turning cheats on makes you an operator. On a server, type `op YourName` in the server
console.

## Settings

`config/randomfruits.json` is created the first time the mod runs. Restart the game or server after
changing it.

| Setting | Default | Meaning |
| --- | --- | --- |
| `fruitChance` | `0.05` | Chance of a fruit per drop (0.05 is 5%) |
| `uncommonFruitWeight`, `rareFruitWeight`, `legendaryFruitWeight`, `mythicalFruitWeight` | `50`, `30`, `14`, `6` | How often each fruit rarity comes up |
| `rareChance` | `0.02` | Chance of a powerful item when the drop is not a fruit |
| `uncommonChance` | `0.18` | Chance of an uncommon item when the drop is not a fruit |
| `deathmatchEnabled` | `true` | Turns the automatic timer on or off |
| `deathmatchMinutes` | `30` | Playtime before each match |
| `deathmatchRepeats` | `true` | Restarts the timer after each match |
| `customArena` | `true` | Fight in the Sundered Crown. If `false`, use natural land |
| `arenaStartSize`, `arenaEndSize` | `150`, `6` | Border width in blocks. The start size only applies to natural land |
| `arenaShrinkSeconds` | `300` | How long the border takes to close |
| `arenaGraceSeconds` | `15` | Safe time at the start |

## If something goes wrong

| Problem | Fix |
| --- | --- |
| The game says Fabric API is missing | Add the Fabric API jar for 26.4.1 to `mods/` |
| A friend cannot join | Give them the same two jars and the same Minecraft version |
| Z, X, C, V or K does nothing | Eat a fruit first, then look for "Random Fruits" in the key bind settings |
| Commands are not recognized | Turn cheats on, or make yourself an operator |
| Blocks drop nothing | Switch to Survival with `/gamemode survival` |
| Players cannot hurt each other | Turn PvP on for the server |
| The game crashes | Send the newest file in `crash-reports/`, or `logs/latest.log` |

## Build it yourself

Every push to GitHub builds the mod. Open **Actions**, choose the latest successful run and download
**Artifacts**.

To build on a computer, install JDK 25 and run `./gradlew build` (`gradlew.bat build` on Windows). The jar
appears in `build/libs/`.
