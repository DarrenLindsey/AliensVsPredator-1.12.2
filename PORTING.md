# Porting AliensVsPredator to Minecraft 1.21.1

`port/1.21.1` targets Minecraft 1.21.1, Java 21 and NeoForge 21.1.77.
The original 1.12.2 source in `legacy-1.12.2/` is reference-only and
requires its own tooling. This port is not a save migration. Legacy
registry names such as `shippanel.foo` became `shippanel_foo`. MDXLib is
not shipped; the port supplies its own model conversion and rendering.

## Build and verify

From the repository root on Windows with Java 21:

```powershell
.\gradlew.bat runClient
.\gradlew.bat build
```

On macOS or Linux, use `./gradlew` instead. The first build needs network
access to resolve dependencies. The mod JAR goes in `build/libs/`. To
smoke-test the client, create a disposable Creative world and look for
the **AvP:** tabs. If startup or compilation fails, report the first error
and keep the corresponding console output or `run/logs/latest.log`.

A successful build is not runtime sign-off. Follow [AVP verification](docs/VERIFICATION.md)
for the disposable GameTest run and its evidence requirements. If NeoForge
21.1.77 can't be resolved, change `neo_version` in `gradle.properties` to a
newer `21.1.x`; don't change the pin just to work around a missing cache.

## Systems and backlog

| Area | Reference |
| --- | --- |
| Working Joes, automation, and terminals | [JOE-SCRIPT](docs/JOE-SCRIPT.md) |
| Xeno genetics, Queen Cells, and Bio-Reactors | [Xeno genetics guide](docs/XENO-GENETICS.md) |
| Shells, syncing, death resync, and the Joe Fabrication Chamber | [Shell syncing (Sync port)](docs/SYNC.md) |
| Hive founding, rooms, castes, and blueprints | [Xenomorph hives](docs/HIVES.md) |
| Field Projectors and Containment Fields | [Containment Field](docs/CONTAINMENT-FIELD.md) |
| Containment, power-cut response, and repair | [Colony outage pilot](docs/COLONY-OUTAGE-PILOT.md) |
| Architecture and open integration work | [ADR index](docs/adr/README.md) and [systems integration](docs/SYSTEMS-INTEGRATION.md) |
| Batch-by-batch history, legacy ideas, and early validation | [Porting archive](docs/PORTING-ARCHIVE.md) |

Current manual coverage still matters for hive founding, creature model
alignment and animations, and the separate CurseForge pack. Known issue to
check: `avp:deacon_shark` was registered as `MONSTER` but listed under
`WATER_CREATURE` in Varda Badlands and Forest. Confirm the intended spawn
category before changing it.

## Repository layout and config

- `src/main/java/org/avp/`: mod entry point, registries and gameplay.
- `src/main/resources/assets/avp/` and `src/main/resources/data/`:
  models, textures, translations, recipes, loot, tags and worldgen.
- `src/main/templates/META-INF/neoforge.mods.toml`: metadata expanded from
  `gradle.properties`. Config definitions live in
  `src/main/java/org/avp/config/AvpConfig.java` and can be changed in game
  (**Mods > AliensVsPredator > Config**): `config/avp-client.toml` only
  changes what you see; `saves/<world>/serverconfig/avp-server.toml`
  changes gameplay and is sent to everyone who joins.
- `src/main/java/org/avp/sync/` and `textures/sync/`: the Sync port
  (LGPL-3.0, from iChun's Sync). `ichunutil/`: iChunUtil (LGPL-3.0),
  built as its own mod and shipped inside the AvP jar. See
  [CREDITS](CREDITS.md) and `ichunutil/README.md`.
- `tools/avp-smoke/`: GameTests and fixtures, kept out of the mod jar.
- `tools/port_*.py` and `tools/convert_models.py`: legacy conversion
  helpers. `PORTING-skipped.txt` and `PORTING-skipped-recipes.txt` track
  legacy assets and recipes not converted automatically.

## Using the Assembler with Applied Energistics 2

The Assembler works with AE2 through a normal **Processing Pattern** (no extra mod code needed):

1. Place an AE2 **Pattern Provider** against the Assembler (and power the Assembler).
2. In a Pattern Encoding Terminal, make a **Processing** pattern: inputs = the schematic's
   materials (as shown on the Assembler screen), output = the schematic's result.
3. Put the pattern in the provider. Open the Assembler and turn **Auto-Output ON** so results
   are pushed back into the provider (or pull them out with an Import Bus instead).
4. If two schematics use exactly the same materials (the reflective shapes), select it on the
   Assembler screen and press **Lock to this schematic** - one Assembler per locked schematic.

The same input/output buffers work with Create funnels/arms, hoppers and item pipes.
Later: a JEI/EMI plugin so patterns can be encoded straight from the schematic list.
