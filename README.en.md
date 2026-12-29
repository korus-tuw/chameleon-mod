**English** | [Русский](README.md)

# Chameleon — a mod for Minecraft 26.1.2 (Fabric)

[![Build](https://github.com/korus-tuw/chameleon-mod/actions/workflows/build.yml/badge.svg)](https://github.com/korus-tuw/chameleon-mod/actions/workflows/build.yml)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.1.2-5B8731)](https://www.minecraft.net/)
[![Fabric API](https://img.shields.io/badge/Fabric%20API-0.150.0%2B26.1.2-8B8B8B?labelColor=222222)](https://fabricmc.net/)
[![Release](https://img.shields.io/github/v/release/korus-tuw/chameleon-mod?label=Release)](https://github.com/korus-tuw/chameleon-mod/releases)
[![License](https://img.shields.io/badge/License-MIT-E6B800?labelColor=222222)](LICENSE)

Adds two small lizards to the game: a chameleon that knows how to hide and to shoot its tongue, and a lizard that
climbs walls.

| Turns transparent near a player | Shoots its tongue |
|---|---|
| ![A transparent chameleon near the player](screenshots/transparent_near_player.png) | ![The tongue of a chameleon](screenshots/tongue.png) |
| Lizards in different colours | A lizard on a wall |
| ![Lizards in different colours](screenshots/lizard_colours.png) | ![A lizard climbing a wall](screenshots/lizard_climbing.png) |

Top left, the chameleon 3.5 blocks away from the player has become almost invisible, while the one 4.6 blocks away
is still opaque. Bottom right, a sand lizard sits on the wall two blocks above the ground.

## Features

- **Spawns in every biome.** Chameleons and lizards appear in every biome of the Overworld (including deserts,
  mountains and mushroom fields — unlike other animals they do not need grass): chameleons in groups of 1–3, lizards
  in groups of 1–2. There are none in the Nether or the End.
- **Chameleons breed like cats, food — apples.** Feed an apple to two chameleons (right click): hearts appear, they run
  to each other and a baby is born. Chameleons are tempted by an apple in the hand, and an apple makes a baby grow up
  faster. After the birth the parents need a break of 5 minutes, like cats. No other food works. Like cats, a chameleon
  in love no longer follows the apple in the hand but goes looking for a partner.
- **The tongue.** Every 4 to 12 seconds a chameleon shoots its tongue out 1.2 blocks — three times its own body
  length — and pulls it back. You can hear it.
- **Transparency.** When a player comes closer than 4 blocks, interacts with a chameleon (right click with any hand,
  even an empty one) or hits it, the chameleon smoothly turns almost invisible (15 % opacity remain, its shadow fades
  too). After an interaction or a hit it stays transparent for 5 more seconds, then fades back just as smoothly.
- **Lizards in six colours** — green, sand, blue, orange, gray and red; the colour is picked when the lizard appears.
  They climb vertical walls and get over obstacles like spiders: touching a wall while walking is enough. They cannot
  be tamed and do not breed.
- **Spawn eggs** for both animals in the "Spawn Eggs" tab, an icon in the mod list, names in English and Russian.

Chameleons cannot be tamed, both animals do not despawn when the player leaves, they can swim and they run away when
hit. A chameleon has 5 hearts, a lizard 4. Their sounds come from the turtle, the frog and the axolotl, but higher.

## Installation

1. Download `chameleon-1.1.0.jar` from the [Releases](https://github.com/korus-tuw/chameleon-mod/releases) page.
2. Put it into the `mods` folder.

Required: Minecraft 26.1.2, Fabric Loader 0.19.3 or newer, Fabric API 0.150.0 or newer, Java 25 or newer.

## Getting them in the game

- In survival they are found all over the Overworld in lit places.
- In creative both eggs are on the "Spawn Eggs" tab.
- With cheats:

  ```
  /give @s chameleon:chameleon_spawn_egg
  /give @s chameleon:lizard_spawn_egg
  /summon chameleon:chameleon
  /summon chameleon:chameleon ~ ~ ~ {Age:-24000}      (a baby chameleon)
  /summon chameleon:lizard ~ ~ ~ {variant:2}          (a lizard of a given colour)
  ```

  The colours of the lizard: 0 green, 1 sand, 2 blue, 3 orange, 4 gray, 5 red.

## What to change

All the numbers are at the top of `src/main/java/dev/korus/chameleon/entity/Chameleon.java`:

| Constant | Value | Meaning |
|---|---|---|
| `CAMOUFLAGE_RADIUS` | 4.0 | the distance (in blocks) at which a player turns on the transparency |
| `INTERACTION_CAMOUFLAGE_TICKS` | 100 | how many ticks (20 per second) the transparency lasts after an interaction or a hit |
| `CAMOUFLAGE_ALPHA` | 0.15 | the opacity while transparent (1 = normal, 0 = invisible) |
| `FADE_PER_TICK` | 0.075 | the speed of the smooth transition |
| `TONGUE_MIN_INTERVAL_TICKS`, `TONGUE_MAX_INTERVAL_TICKS` | 80, 240 | the pause between two tongue flicks is picked from this range |
| `TONGUE_FLICK_TICKS` | 12 | the length of one flick: 3 ticks out, 4 held, 4 back in |

The length of the tongue is `TONGUE_LENGTH` in `ChameleonModel.java` (24 units of the model, which is 1.2 blocks).
The colours of the lizard are the list `VARIANTS` in `Lizard.java` and the palettes `LIZARD_VARIANTS` in
`tools/make_textures.py`. The weight and the group size of the spawns are the constants `*_SPAWN_*` in
`ChameleonMod.java`. The textures are generated by `tools/make_textures.py` and the icon by `tools/make_icon.py`;
both need Python 3 and numpy.

## Building from source

```
./gradlew build          (Windows: gradlew.bat build)
```

Needs JDK 25 or newer in `JAVA_HOME`. On Windows you can create a file `tools\jdk.cmd` that sets `JAVA_HOME` instead
(it is not part of the repository) and run `tools\gradle.cmd build`. The result is `build/libs/chameleon-1.1.0.jar`
and `-sources.jar`. The test mod in `smoketest` is not part of the jar; `gradlew smoketestJar` builds its jar for the game.

## Project layout

| Folder | What is there |
|---|---|
| `src/main/java` | the common part: the entities `Chameleon` (breeding, camouflage, tongue, sounds, saving) and `Lizard` (colours, climbing), registration and spawning in `ChameleonMod` |
| `src/client/java` | the client: the models, the renderers (with the transparency for the chameleon and the colour textures for the lizard), the model layers |
| `src/main/resources` | `fabric.mod.json`, the textures, the icon, the translations, the egg models |
| `smoketest/` | the test mod: an automated check in the real client |
| `tools/` | the generators of the textures and the icon, the scripts that run the checks |
| `screenshots/` | the screenshots for this file |

## Automated check in the game

```
tools\run-smoketest.cmd
```

Opens the real 26.1.2 client, creates a normal world by itself (not a flat one: Fabric checks the biomes through the
biome source of the world, and a flat world only has plains) and builds a platform at height 200, then checks step by
step: both animals are registered in every biome of the Overworld and in none of the Nether and the End; both appear
when chunks are generated on the platform; the spawn rules (stone, sand and grass by day — yes, in the dark — no);
opacity from afar; transparency when the player comes close (one chameleon 3.5 blocks away is transparent, the other
4.6 blocks away is not); transparency after an interaction and its end; that raw cod does not cause love and an apple
does; the birth of a baby and the cooldown of the parents; the spawn egg of the chameleon; transparency after a hit;
that the tongue comes fully out and goes back in — both when the test starts it and by itself a few seconds later;
that there are several colours among 12 lizards; that a lizard climbs over a wall 3 blocks high; the spawn egg of the
lizard. Screenshots are taken on the way (`run\screenshots\chameleon_01…07`, `lizard_01…03`). At the end the log says
`[test] PASSED` or `[test] FAILED` with the reason, and the client closes by itself. The same can be run from any
project folder with `gradlew runClient` and `-Dchameleon.smoketest=true`.

### Check in a real installation

```
tools\gradle.cmd build smoketestJar
powershell -File tools\run-prod-check.ps1 -Install <game folder> -GameDir <a separate folder> ^
    -ModJar build\libs\chameleon-1.1.0.jar -TestJar build\libs\chameleon-smoketest.jar
```

Starts the game the way the launcher does (libraries, natives and assets are only read from the installation), but with
its own folder that gets a copy of the `mods`, `config`, `resourcepacks` and `options.txt` of the installation plus the
jar of the mod and of the test mod; Dynamic FPS is switched off in that copy, because it would slow the unfocused test
window down. Nothing is written into the installation. It is the same scenario; the result is in the game log. The name
of the launcher profile and the version of the game can be set with `-Profile` and `-MinecraftVersion`.

## License

[MIT](LICENSE).
