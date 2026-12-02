# AVP known changes

Backfilled 2026-11-30 from the local branch, working-tree diffs, and recorded
test output. This is an implementation ledger, not a list of new approvals.
[ADR index](README.md) records lasting choices. [PORTING.md](../../PORTING.md)
has the earlier port baseline and the broader feature inventory, including
power, machinery, logistics, dimensions, and creatures.

## Committed local changes

Branch `port/1.21.1`, observed base `a5e4636a`, observed HEAD `28e4abd4`.

| Commit | Date | Change |
| --- | --- | --- |
| dcb69f4a | 2026-11-22 | Default to Resin Descent XL and improve drone commitment |
| c1442dc8 | 2026-11-22 | Keep pace with fleeing villagers and route early royal births |
| caa8e9ba | 2026-11-22 | Keep villager pursuits grounded and responsive |
| 64c70888 | 2026-11-22 | Remodel the Queen and coordinate hive population and combat |
| 1a2e3976 | 2026-11-22 | Add hive food jelly and finish the Queen ovipositor and tail |
| ed7df6b8 | 2026-11-22 | Keep the Matriarch visible when its egg sac enters view |
| 3606df44 | 2026-11-22 | Seed village hives with Royal Drones and fix Facehugger attachment |
| 2813201b | 2026-11-22 | Fit the attached Facehugger tail around the host neck |
| 3acf0fed | 2026-11-26 | Deploy Queen egg sacs at the hive seat and restore acid pools |
| 8f43c899 | 2026-11-26 | Give Facehuggers an acid counter to Iron Golems |
| 9d75b0a6 | 2026-11-26 | Add powered cloning vats and personal shell storage |
| dca4427e | 2026-11-26 | Recover players in their nearest stored clone after death |
| fefc6333 | 2026-11-26 | Run clone recovery after vanilla finishes respawning |
| 267a358b | 2026-11-26 | Model the Clone Vat and full-height Shell Storage Pod |
| 85c84985 | 2026-11-26 | Use Blender textures and remove overlapping cloning machine faces |
| cb825779 | 2026-11-26 | Align cloning machine fronts and light the panels |
| bdda00b9 | 2026-11-26 | Render animated clone bodies behind tinted pod glass |
| 1318b022 | 2026-11-26 | Animate lab machinery and the Chestburster slither |
| 2a203351 | 2026-11-26 | Animate and detail hive castes for their roles |
| e6f7b0cd | 2026-11-28 | Preserve recovered equipment and isolate courier delivery cargo |
| 28e4abd4 | 2026-11-28 | Bind Xenomorph chitin to DNA-grown clone bodies |

## Working-tree changes at time of backfill

- Cryostasis Tube comparator: 0 intact, 7 cracked, 15 breached.
  See [ADR 0002](0002-containment-damage-signal.md).
- JOE-SCRIPT: entity interaction with optional held item and radius; block
  use and entity interaction now share one inventory-return path.
- Seegson Terminal: rearranged header and status line; clipped button labels
  to available width. Client appearance not signed off.
- Textures: hive core top, standard resin, hive stone and natural resin;
  builder/coater weavers, Drone, Matriarch, Ovamorph, Praetorian, village
  royal Ovamorph and Warrior. In-game appearance not signed off.
- Opt-in disposable-world tests, port notes, systems integration review, and
  the ADR index and records. See [ADR 0005](0005-isolated-runtime-validation.md).

## Evidence and open work

The latest offline build and four required NeoForge GameTests passed on the
working copy, and test fixtures were not present in the JAR. This is not
sign-off for powered cloning or real respawn, actual Joe entity actions,
the full outage-to-delivery loop, hive AI, client visuals, or CurseForge.
Review priorities and proposed integrations are in
[systems integration](../SYSTEMS-INTEGRATION.md). No push or release is recorded.
