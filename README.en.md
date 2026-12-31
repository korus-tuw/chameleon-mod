**English** | [Русский](README.md)

# Reptiles & Dinosaurs — a mod for Minecraft 26.1.2 (Fabric)

[![Build](https://github.com/korus-tuw/reptiles-and-dinosaurs/actions/workflows/build.yml/badge.svg)](https://github.com/korus-tuw/reptiles-and-dinosaurs/actions/workflows/build.yml)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.1.2-5B8731)](https://www.minecraft.net/)
[![Fabric API](https://img.shields.io/badge/Fabric%20API-0.150.0%2B26.1.2-8B8B8B?labelColor=222222)](https://fabricmc.net/)
[![Release](https://img.shields.io/github/v/release/korus-tuw/reptiles-and-dinosaurs?label=Release)](https://github.com/korus-tuw/reptiles-and-dinosaurs/releases)
[![License](https://img.shields.io/badge/License-MIT-E6B880?labelColor=222222)](LICENSE)

Adds eight creatures to the game: a chameleon that knows how to hide and to shoot its tongue, a lizard that climbs
walls, three big herbivorous dinosaurs, and three more — the pteranodon, a flying fisher, the stegosaurus, a walking
fortress, and the therizinosaurus, a living shearer. Each with a mechanic of its own.

| Triceratops | Brachiosaurus |
|---|---|
| ![A triceratops](screenshots/triceratops.png) | ![A brachiosaurus](screenshots/brachiosaurus.png) |
| The parasaurolophus calls and throws monsters back | All three |
| ![The call of a parasaurolophus](screenshots/parasaurolophus_call.png) | ![A triceratops, a brachiosaurus and a parasaurolophus](screenshots/dinosaurs.png) |
| Stegosaurus | Therizinosaurus |
| ![A stegosaurus](screenshots/stegosaurus.png) | ![A therizinosaurus](screenshots/therizinosaurus.png) |
| The pteranodon circles above the water | The pteranodon has brought its catch to the player |
| ![A pteranodon in flight](screenshots/pteranodon_flight.png) | ![A pteranodon with its catch next to the player](screenshots/pteranodon_delivery.png) |
| A transparent chameleon near the player | The tongue of a chameleon |
| ![A transparent chameleon near the player](screenshots/transparent_near_player.png) | ![The tongue of a chameleon](screenshots/tongue.png) |
| Lizards in different colours | A lizard on a wall |
| ![Lizards in different colours](screenshots/lizard_colours.png) | ![A lizard climbing a wall](screenshots/lizard_climbing.png) |

Second row, left: the parasaurolophus on the left calls with its head thrown back, and the zombie on the right
flies back. Fourth row, right: the pteranodon has sat down next to the player and dropped a cod. Fifth row, left: the
chameleon 3.5 blocks away from the player has become almost invisible, while the one 4.6 blocks away is still opaque.
Bottom right, a sand lizard sits on the wall two blocks above the ground.

## Dinosaurs

All of them except the pteranodon are bigger than the camel (1.7 × 2.4 blocks), eat plants and never attack first. They
cannot be tamed and do not breed.

- **Triceratops** — 2.2 × 2.5 blocks, 30 hearts. Peaceful until someone touches it. When hit, it lowers its horns and
  charges: it runs twice as fast as it walks, and a hit takes 4 hearts and throws the attacker 8–11 blocks. It stays
  angry for about half a minute, like a polar bear; hit one triceratops, and the whole family nearby goes to fight.
- **Brachiosaurus** — 2.8 × 4.5 blocks, 50 hearts. The biggest animal of the game and the only one that eats high up:
  its neck reaches the leaves 2.5–6.5 blocks above the ground. It walks up to a tree, chews for two seconds — and the
  leaf is gone (without drops, like grass eaten by a sheep; with `mobGriefing` off the leaves stay). The pause between
  the leaves is 4–8 seconds, so one tree is not stripped in a minute. It cannot be pushed.
- **Parasaurolophus** — 1.8 × 3.2 blocks, 20 hearts. When a monster appears within 8 blocks, when it is hit or on a
  right click it blows its crest (the sound of a goat horn, lowered). The call clears a circle of 12 blocks: it throws
  every hostile mob back and slows them down for 3 seconds, and arrows bounce off while the call lasts. The pause
    between the calls is 5 seconds. A living alarm system for a base.
- **Pteranodon** — the flyer: body 1.2 × 0.9 blocks, wing span 5.5 blocks, 15 hearts. A fisher. It circles above the
  water where it has settled, watches for fish (cod, salmon, tropical fish), dives and pulls one out. The catch goes to
  the nearest player within 32 blocks: it lands next to them and drops the fish as an item; when nobody is near it
  eats the fish itself. After a delivery it rests on the ground for 3–5 seconds and does not fish for 1–3 minutes.
  Shy: when hit, it climbs steeply and keeps away for 5 seconds. It only appears near water.
- **Stegosaurus** — 1.9 × 2.8 blocks, 40 hearts. A walking fortress: it goes after nobody, not even in return. Arrows
  and other projectiles always bounce off its plates, back towards whoever shot. A blow from the front (within ±60°)
  goes through in full; a blow from the side or from behind takes only a quarter of the damage from the stegosaurus,
  while the attacker loses 2 hearts and is thrown back — and its tail sweeps towards them. A living shield for a base:
  zombies that do not strike from the front lose health themselves.
- **Therizinosaurus** — 1.8 × 3.4 blocks, 30 hearts. A living shearer: it notices a sheep with its wool on within 24
  blocks, walks up and one sweep of its long claws shears the sheep — the wool falls to the ground like under shears
  (with `mobGriefing` off the wool stays). The pause between shearings is 15 seconds. Shy: when hit, it runs away.

| The brachiosaurus reaches for the leaves | The triceratops charges |
|---|---|
| ![A brachiosaurus at a tree](screenshots/brachiosaurus_eating.png) | ![A triceratops runs at its attacker](screenshots/triceratops_charge.png) |
| The pteranodon pulls a fish out of the water | The stegosaurus sweeps its tail |
| ![A pteranodon with a fish in its beak](screenshots/pteranodon_catch.png) | ![A stegosaurus sweeps its tail](screenshots/stegosaurus_tail.png) |
| The therizinosaurus shears a sheep | |
| ![A therizinosaurus shears a sheep](screenshots/therizinosaurus_shearing.png) | |

The triceratops, the brachiosaurus and the stegosaurus only appear in open biomes (weight 2, 1 and 2, in groups of
1–2, alone and 1–2), the parasaurolophus and the therizinosaurus in every biome of the Overworld (weight 4 and 2, in
groups of 1–3 and 1–2), like the chameleon and the lizard. The pteranodon — in every biome, but never more than 6
blocks from water (weight 3, in groups of 1–2). There are none in the Nether or the End.

## Chameleon and lizard

- **Spawns in every biome.** Chameleons and lizards appear in every biome of the Overworld (including deserts,
  mountains and mushroom fields — unlike other animals they do not need grass): chameleons in groups of 1–3, lizards
  in groups of 1–2.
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
- **Spawn eggs** for all eight animals in the "Spawn Eggs" tab, an icon in the mod list, names in English and Russian.

Chameleons cannot be tamed, all the animals do not despawn when the player leaves, and they can swim. A chameleon has
5 hearts, a lizard 4. The sounds of the chameleon and the lizard come from the turtle, the frog and the axolotl; of the
dinosaurs from the polar bear, the camel, the ravager and the goat horn; of the pteranodon from the parrot and the
phantom; of the stegosaurus from the armadillo; of the therizinosaurus from the sniffer — all lowered in pitch.

## Updating from Chameleon 1.x

The mod used to be called Chameleon and has become Reptiles & Dinosaurs.

1. Remove the old `chameleon-1.0.0.jar` or `chameleon-1.1.0.jar` from the `mods` folder and put
   `reptiles-and-dinosaurs-2.1.0.jar` there. If the old jar stays next to it, Fabric Loader stops with a message about
   incompatible mods — this is intended, so that two mods never register the same animals.
2. The chameleons, lizards and their eggs in old worlds, chests and inventories stay where they were: their identifiers
   (`chameleon:chameleon`, `chameleon:lizard` and both eggs) have not changed. The commands for them are the same.

From 2.0.0 to 2.1.0 simply replace the jar: the identifiers of all the animals have not changed.

This is checked automatically, see [Update check](#update-check).

## Installation

1. Download `reptiles-and-dinosaurs-2.1.0.jar` from the [Releases](https://github.com/korus-tuw/reptiles-and-dinosaurs/releases) page.
2. Put it into the `mods` folder.

Required: Minecraft 26.1.2, Fabric Loader 0.19.3 or newer, Fabric API 0.150.0 or newer, Java 25 or newer.

## Getting them in the game

- In survival all eight are found all over the Overworld in lit places (the pteranodon near water).
- In creative all eight eggs are on the "Spawn Eggs" tab.
- With cheats:

  ```
  /give @s chameleon:chameleon_spawn_egg
  /give @s chameleon:lizard_spawn_egg
  /give @s reptiles-and-dinosaurs:triceratops_spawn_egg
  /give @s reptiles-and-dinosaurs:brachiosaurus_spawn_egg
  /give @s reptiles-and-dinosaurs:parasaurolophus_spawn_egg
  /give @s reptiles-and-dinosaurs:pteranodon_spawn_egg
  /give @s reptiles-and-dinosaurs:stegosaurus_spawn_egg
  /give @s reptiles-and-dinosaurs:therizinosaurus_spawn_egg
  /summon chameleon:chameleon
  /summon chameleon:chameleon ~ ~ ~ {Age:-24000}      (a baby chameleon)
  /summon chameleon:lizard ~ ~ ~ {variant:2}          (a lizard of a given colour)
  /summon reptiles-and-dinosaurs:triceratops
  /summon reptiles-and-dinosaurs:brachiosaurus
  /summon reptiles-and-dinosaurs:parasaurolophus
  /summon reptiles-and-dinosaurs:pteranodon
  /summon reptiles-and-dinosaurs:stegosaurus
  /summon reptiles-and-dinosaurs:therizinosaurus
  ```

  The colours of the lizard: 0 green, 1 sand, 2 blue, 3 orange, 4 gray, 5 red. The identifiers of the chameleon and the
  lizard come from the old mod — this is intended, so that old worlds keep working.

## What to change

All the numbers are at the top of the classes:

| Constant | Value | Meaning |
|---|---|---|
| `CAMOUFLAGE_RADIUS` | 4.0 | the distance (in blocks) at which a player turns on the transparency |
| `INTERACTION_CAMOUFLAGE_TICKS` | 100 | how many ticks (20 per second) the transparency lasts after an interaction or a hit |
| `CAMOUFLAGE_ALPHA` | 0.15 | the opacity while transparent (1 = normal, 0 = invisible) |
| `FADE_PER_TICK` | 0.075 | the speed of the smooth transition |
| `TONGUE_MIN_INTERVAL_TICKS`, `TONGUE_MAX_INTERVAL_TICKS` | 80, 240 | the pause between two tongue flicks is picked from this range |
| `TONGUE_FLICK_TICKS` | 12 | the length of one flick: 3 ticks out, 4 held, 4 back in |
| `CHARGE_SPEED`, `CHARGE_DAMAGE`, `CHARGE_KNOCKBACK` | 2.0, 8, 2.0 | the charge of the triceratops: how many times faster, the damage and the strength of the throw |
| `REACH_MIN_Y`, `REACH_MAX_Y`, `REACH_HORIZONTAL` | 2.5, 6.5, 4.0 | the leaves the brachiosaurus reaches: the height above its feet and the distance from the middle of its body |
| `BITE_TICKS`, `MIN_PAUSE_TICKS`, `MAX_PAUSE_TICKS` | 40, 80, 160 | how long it chews one leaf and the pause between the leaves |
| `TRIGGER_RADIUS`, `CALL_RADIUS`, `CALL_KNOCKBACK` | 8, 12, 1.6 | the call of the parasaurolophus: when a monster is close, how far the call reaches and how hard it throws |
| `CALL_TICKS`, `CALL_COOLDOWN_TICKS` | 30, 100 | the length of the call and the pause between the calls |
| `SOAR_RADIUS`, `SOAR_HEIGHT` | 10, 8 | where the pteranodon circles: the radius and the height above the place it has settled |
| `FISH_RADIUS`, `FISH_DEPTH`, `DIVE_HEIGHT` | 24, 24, 6 | where it looks for fish (around and below itself) and from which height it dives |
| `DELIVER_RADIUS` | 32 | how far it flies to a player with its catch |
| `MIN_DELIVER_COOLDOWN_TICKS`, `MAX_DELIVER_COOLDOWN_TICKS` | 1200, 3600 | the pause between the fishings after a delivery |
| `MIN_REST_TICKS`, `MAX_REST_TICKS`, `ESCAPE_TICKS` | 60, 100, 100 | the rest on the ground after a delivery and how long it keeps away from whoever hurt it |
| `WATER_RADIUS` | 6 | water no further away than this is needed for a pteranodon to appear |
| `FRONT_ARC_DEGREES`, `SIDE_DAMAGE_FACTOR` | 60, 0.25 | the stegosaurus: the sector in front from which a blow goes through in full, and the share of the damage from the other sides |
| `REFLECT_DAMAGE`, `REFLECT_KNOCKBACK`, `TAIL_SWING_TICKS` | 4, 1.0, 20 | what an attacker from the side or from behind gets, and how long the tail sweeps |
| `SHEAR_RADIUS`, `SHEAR_RANGE` | 24, 2.8 | the therizinosaurus: where it notices a sheep and how close it has to come |
| `SHEAR_TICKS`, `SHEAR_COOLDOWN_TICKS` | 20, 300 | the length of the sweep of the claws and the pause between the shearings |

The first six are in `src/main/java/dev/korus/reptilesanddinosaurs/entity/Chameleon.java`, the others in
`entity/dinosaur/Triceratops.java`, `Brachiosaurus.java`, `Parasaurolophus.java`, `Pteranodon.java`, `Stegosaurus.java` and
`Therizinosaurus.java`. The length of the tongue is
`TONGUE_LENGTH` in `ChameleonModel.java` (24 units of the model, which is 1.2 blocks). The colours of the lizard are the
list `VARIANTS` in `Lizard.java` and the palettes `LIZARD_VARIANTS` in `tools/make_textures.py`, the palettes of the
dinosaurs are in `tools/dinosaur_skins.py`. The weight and the group size of the spawns, and the size of the hitbox of
every animal, are in `ReptilesAndDinosaursMod.java`. The textures are generated by `tools/make_textures.py` and the
icon by `tools/make_icon.py`; both need Python 3 and numpy.

## Building from source

```
./gradlew build          (Windows: gradlew.bat build)
```

Needs JDK 25 or newer in `JAVA_HOME`. On Windows you can create a file `tools\jdk.cmd` that sets `JAVA_HOME` instead
(it is not part of the repository) and run `tools\gradle.cmd build`. The result is
`build/libs/reptiles-and-dinosaurs-2.1.0.jar` and `-sources.jar`. The test mods in `smoketest` and `upgradecheck` are not
part of the jar; `gradlew smoketestJar` and `gradlew upgradeCheckJar` build their jars for the game.

## Project layout

| Folder | What is there |
|---|---|
| `src/main/java` | the common part: the entities `Chameleon` (breeding, camouflage, tongue, sounds, saving), `Lizard` (colours, climbing) and the package `entity/dinosaur` (the common class `Dinosaur` and the six dinosaurs), registration and spawning in `ReptilesAndDinosaursMod` |
| `src/client/java` | the client: the models, the renderers (with the transparency for the chameleon, the colour textures for the lizard and a shared render state for the dinosaurs), the model layers |
| `src/main/resources` | `fabric.mod.json`, the textures, the icon, the translations, the egg models; in `assets/chameleon/` lie only the files of the two old eggs — their identifiers have not changed |
| `smoketest/` | the test mod: an automated check in the real client |
| `upgradecheck/` | a test mod that does not depend on the mod: the check of the update from the old version |
| `tools/` | the generators of the textures and the icon, the scripts that run the checks |
| `screenshots/` | the screenshots for this file |

## Automated check in the game

```
tools\run-smoketest.cmd
```

Opens the real 26.1.2 client, creates a normal world by itself (not a flat one: Fabric checks the biomes through the
biome source of the world, and a flat world only has plains) and builds a platform at height 200, then checks step by
step: all the animals are registered in the right biomes and in none of the Nether and the End; chameleons, lizards and
parasaurolophuses appear when chunks are generated on the platform; the spawn rules (stone, sand and grass by day —
yes, in the dark — no); opacity from afar; transparency when the player comes close (one chameleon 3.5 blocks away is
transparent, the other 4.6 blocks away is not); transparency after an interaction and its end; that raw cod does not
cause love and an apple does; the birth of a baby and the cooldown of the parents; the spawn egg of the chameleon;
transparency after a hit; that the tongue comes fully out and goes back in — both when the test starts it and by itself
a few seconds later; that there are several colours among 12 lizards; that a lizard climbs over a wall 3 blocks high;
the spawn egg of the lizard. Then the dinosaurs: each one is bigger than the camel; the brachiosaurus eats a leaf of a
tree put there while a far away leaf stays; the triceratops takes the one that hurt it for its target, catches up and
throws it (a cow flies 8–11 blocks); the parasaurolophus drives a zombie away with its call and turns an arrow around;
all three eggs spawn their animals. Then the new animals: the pteranodon takes off, circles above the pool of the
platform (its spawn rule is checked at the water and away from it), dives at a cod and brings it to the player — the
cod appears as an item next to the player, two are left in the pool; an arrow bounces off the stegosaurus without
hurting it; a cow that strikes it from behind loses 4 health and is thrown back, while the stegosaurus loses only 1;
the same cow from the front loses nothing, while the stegosaurus loses 4; the therizinosaurus walks up to a sheep and
shears it, the wool lies on the ground; all three eggs spawn their animals. In the end, that all six dinosaurs are
alive and that the animals and eggs with the old identifiers load from saved
data. Screenshots are taken on the way (`run\screenshots\chameleon_01…07`, `lizard_01…03`, `dino_01…16`; the dinosaur
pictures of this file are cut out of them by `python tools/crop_screenshots.py`). At the end the log says
`[test] PASSED` or `[test] FAILED` with the reason, and the client closes by itself. The same can be run
from any project folder with `gradlew runClient` and `-Dreptiles-and-dinosaurs.smoketest=true`.

### Check in a real installation

```
tools\gradle.cmd build smoketestJar
powershell -File tools\run-prod-check.ps1 -Install <game folder> -GameDir <a separate folder> ^
    -ModJar build\libs\reptiles-and-dinosaurs-2.1.0.jar -TestJar build\libs\reptiles-and-dinosaurs-smoketest.jar
```

Starts the game the way the launcher does (libraries, natives and assets are only read from the installation), but with
its own folder that gets a copy of the `mods`, `config`, `resourcepacks` and `options.txt` of the installation plus the
jars of the mod and of the test mod. Nothing is written into the installation. It is the same scenario; the result is
in the game log. The name of the launcher profile and the version of the game can be set with `-Profile` and
`-MinecraftVersion`.

### Update check

```
tools\gradle.cmd upgradeCheckJar
powershell -File tools\run-upgrade-check.ps1 -Install <game folder> -GameDir <a separate folder> ^
    -OldJar chameleon-1.1.0.jar -NewJar build\libs\reptiles-and-dinosaurs-2.1.0.jar ^
    -CheckJar build\libs\reptiles-and-dinosaurs-upgrade-check.jar
```

Starts the game twice in a separate folder. The first start is with the old Chameleon 1.1.0: the check creates
chameleons with `summon` commands (one with a camouflage timer, one baby), lizards of three colours, and puts eggs into
a chest and into the hotbar. The second start is with the new mod instead of the old one: it opens the same world and
checks that all the animals are there with their data, that the eggs in the chest and in the hotbar are the same items,
and that an egg from the chest still spawns a chameleon. The logs `<folder>\upgrade-prepare.log` and
`upgrade-verify.log` hold the lines `[upgrade] prepared` and `[upgrade] PASSED`.

## License

[MIT](LICENSE).
