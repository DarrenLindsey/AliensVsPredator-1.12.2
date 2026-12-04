# Containment Field, version 1

Status: accepted spec; built on `port/1.21.1` (see Built differently, at the end).  
Decision: [ADR 0012](../adr/0012-containment-field.md). Background: [reference notes](CONTAINMENT-FIELD-REFERENCE.md).
Written from scratch; no MFFS code is used.

## Player view

A **Field Projector** is a powered machine. Place it, wire it to the Powerline Network, choose a shape and size,
and switch it on. After a short charge-up it raises a **Containment Field**: glowing, see-through blocks that nothing
can mine, blow up or walk through, except its owner, the people the owner trusts, and their Working Joes. Hitting
the field costs the projector power. Starve it of power (cut the feeder, wait out a colony outage, or let xenos burn
it down with acid) and the field drops.

## Blocks and items

| Id | Kind | Notes |
|---|---|---|
| `avp:field_projector` | block + block entity, item | Faces the way it's placed. The shape is laid out relative to that facing. |
| `avp:containment_field` | block, no item | Not in creative tabs, no loot table, no block entity. |

Register both through `org.avp.registry` (`ModBlocks`, `ModBlockEntities`, `ModItems`), and add the projector to the
AvP machines creative tab.

**Recipe** (shaped, with no tier gate):

```
I P I
S C S
I X I
```
I = iron ingot, P = AvP processor, S = sensor array, C = AvP power supply, X = redstone block.

### `avp:containment_field`
- **State properties:** `shock` (boolean), used only for the visual tint.
- **Look:** translucent render type, a cyan pane texture, culled against neighbouring field blocks, light level 7.
- **Hardness:** -1 (unbreakable). Explosion resistance 3,600,000. Not pushable (`PushReaction.BLOCK`). Not
  replaceable.
- **Collision:** `getCollisionShape` returns a full cube by default. It returns empty when
  `context instanceof EntityCollisionContext` and the entity has access (see Access).
- **Contact:** `entityInside` and `stepOn`, through a shared helper. If shock is on and the entity has no access,
  it takes 4 damage from `avp:field_shock` (a new damage type) at most once every 10 ticks per entity, and the
  projector pays `fieldShockCost`.
- **Damage:** see Damage and power.
- **Tags:**
  - Add it to `avp:acid_meltable`, so the acid breach goal targets it.
  - Add it to `avp:xeno_unbreakable`, so xenos dig and smash elsewhere and only use acid on it.
  - Add it to `minecraft:dragon_immune` and `minecraft:wither_immune`.
- **Random tick:** if `FieldOwnership` has no owner for this position, or the owning projector is unloaded or
  switched off, replace the block with air.

## Field Projector block entity

Saved state:

| Key | Type | Meaning |
|---|---|---|
| `Energy` | int | FE buffer, up to `fieldProjectorBuffer` |
| `Owner` | UUID | the placer |
| `Trusted` | list of UUID | extra people allowed through |
| `Shape` | `WALL`, `BOX` or `DOME` | |
| `Width`, `Height`, `Depth` | int, 1 to `fieldMaxSize` | see Shapes |
| `Offset` | int, 0 to 16 | distance from the projector to the near face of the shape |
| `Shock` | boolean | on by default for a new projector |
| `Mode` | `ON`, `OFF` or `REDSTONE` | redstone mode: on while powered |
| `Up` | boolean | whether the field is currently raised |

The list of positions is **not** saved on the projector. `FieldOwnership` holds it, so a crash between saves can't
leave the two out of step.

### Each tick (server)
1. **Take power:** pull FE into the buffer from the Powerline Network, as the other powered machines do (through
   `IEnergyStorage` on every side).
2. **Decide whether to be up:**
   - **Wants up:** mode is `ON`, or mode is `REDSTONE` and the block has a redstone signal.
   - **Raise:** if it wants up, is down, has at least `blocks × fieldBlockCost × fieldRaiseMultiplier` FE, and at
     least 40 ticks have passed since it last changed, it raises the field. Its pending set becomes the shape's
     positions, minus any that another projector owns.
   - **Lower:** if it doesn't want up, or the buffer is empty, it lowers the field: it removes every field block it
     owns and releases its claims. This also needs 40 ticks since the last change, except when the buffer is empty,
     which drops the field at once.
3. **Place:** while it's up, place pending positions, up to `fieldBlocksPerTick` per tick. A position is placed
   only if:
   - its chunk is loaded,
   - it's air or a replaceable fluid (water or lava; the fluid is removed),
   - and it has no entity in it.

   A position that fails stays pending and is tried again every 20 ticks. When placed, a block is claimed in
   `FieldOwnership`.
4. **Pay upkeep:** once every 20 ticks while up, take `placedBlocks × fieldBlockCost` FE. If the buffer can't
   cover it, the buffer empties and the field drops in the same tick.

Removing the projector (broken, or moved by a piston) lowers its field first. Unloading it doesn't lower the field,
but its field blocks find no running projector on their random tick and turn to air. When the projector loads again
and is still up, it puts back the missing blocks.

### Comparator and status
- **Comparator output:** `round(15 × energy / fieldProjectorBuffer)`, and 0 when the field is down. This is how
  ADR 0002 lab alarms can watch a field.
- **Terminal:** `terminalLines()` reports the state, the shape and size, placed versus total blocks, FE and upkeep
  per second. This works through the existing terminal and inspection paths.

## Shapes

All shapes are worked out in the projector's local frame (forward = its facing), then rotated into the world.
`Offset` pushes the shape forward from the projector.

- **WALL:** a flat panel `Width × Height`, one block thick, centred left and right. Its bottom row is level with the
  projector.
- **BOX:** the hollow shell of a `Width × Height × Depth` cuboid. Only the shell is placed.
- **DOME:** the shell of a half-ellipsoid with radii `Width/2`, `Height` and `Depth/2`, sitting on the projector's
  Y level. A position is in the shell when it is inside the shape and at least one of its 6 neighbours is outside.

The projector itself is never inside its own shape: a shape that would include it is pushed forward by the needed
offset.

## Ownership (`FieldOwnership`)

A `SavedData` for each level, called `avp_field_ownership`.

- **Data:** a map from field position to projector position, plus a reverse index from each projector to the
  positions it owns.
- **Save format:** a long array of position/owner pairs, so it stays small.
- **One owner per position.** A projector's shape skips positions another projector already owns.
- **Self-check:** a field block at a position not in the map is an orphan and turns into air on its next random
  tick.
- **Removal:** `release(projector)` removes every claim and gives back the positions so the projector can clear its
  blocks.

## Damage and power

Every hit costs FE, and the block survives.

| Event | Hook | Cost |
|---|---|---|
| A player starts breaking it (left click) | `attack` | `fieldHitCost`. The player is shocked if shock is on and they have no access. |
| An explosion | `onBlockExploded` is overridden so the block stays | `fieldExplosionCost` |
| Xeno acid | the acid breach goal's `melt(...)` | `fieldAcidCost × amount`, and the block stays (see Xenos) |
| A creative-mode player breaks it | normal break | free. The block is removed; the claim stays and the block is placed again next tick. |
| Any other removal (a mod, `/setblock`) | the projector's upkeep pass sees the block is missing | it's placed again for `fieldBlockCost × fieldRaiseMultiplier` |

## Access

`FieldAccess.allows(projector, entity)`. The order matters:
1. Spectators and creative players pass.
2. The owner and anyone listed under `Trusted` pass.
3. A Working Joe whose owner is the projector's owner or trusted passes. So does a Joe-form player whose own UUID
   passes.
4. Bonded xenos (owned by an owner or trusted player) pass.
5. Every other entity is blocked, items and projectiles included.

**Managing the trust list:** the owner shift-right-clicks the projector with a name tag that has a player's name to
add that player, and does it again to remove them. The screen also lists who is trusted.

## Screen

The screen is opened by right-clicking the projector, and only the owner can change anything. It has:
- shape buttons
- spinners for Width, Height, Depth and Offset
- a shock toggle
- a mode toggle (`ON`, `OFF`, `REDSTONE`)
- an FE gauge
- placed and total blocks, and upkeep per second
- the trusted list

Size changes made while the field is up lower it and raise it again, which counts as a change for the 40-tick wait.
Changes go to the server in one `FieldProjectorConfigPayload`, which the server checks: owner only, and every value
clamped.

## JOE-SCRIPT

| Statement | Effect |
|---|---|
| `field X Y Z on` / `off` / `redstone` | sets the projector's mode |
| `field X Y Z shape wall 9 5` / `box 7 4 7` / `dome 11 6 11` | sets the shape and size (`depth` is ignored for a wall) |

- **Who can do it:** the Joe must be within 4 blocks of the projector, and the Joe's owner must be the projector's
  owner or trusted. Otherwise the statement fails with the fault `not allowed to run that projector`.
- **Expression built-ins:**
  - `field(X, Y, Z)` gives 1 if the field is up and 0 if it's down.
  - `fieldpower(X, Y, Z)` gives the buffer level, 0 to 100.
- **Docs:** `docs/JOE-SCRIPT.md` gets these rows when this ships.

## Xenos

- **Breaking through with acid:** a field block is in `avp:acid_meltable`, so `AcidBreachGoal` picks it when the
  xeno has no other path. In `melt(...)`, when the block is a field block, it doesn't build up melt progress.
  Instead it drains `fieldAcidCost × amount` FE from the owning projector and shows the acid particles.
- **Wearing it down:** once the buffer empties, the whole field drops and the xenos walk through.
- **Hive protection:** `mayBreakTerrain` still applies, so hive-protected ground stays protected.
- **Bonded xenos** pass through the field (see Access).
- **No digging or smashing:** `DigThroughGoal` and smashing skip field blocks, because they're in
  `avp:xeno_unbreakable`.

## Config (`AvpConfig.SERVER`)

Each has `avp.configuration.<name>` and `.tooltip` keys in `en_us.json`.

| Name | Default | Range | Meaning |
|---|---|---|---|
| `containmentFields` | true | | master switch. When false, projectors never raise a field. |
| `fieldProjectorBuffer` | 200,000 | 1,000 to 100,000,000 | FE buffer |
| `fieldProjectorInput` | 2,048 | 1 to 1,000,000 | most FE accepted per tick |
| `fieldBlockCost` | 2 | 0 to 10,000 | FE per placed block per second |
| `fieldRaiseMultiplier` | 10 | 1 to 1,000 | the one-off raising cost, as a multiple of `fieldBlockCost` |
| `fieldBlocksPerTick` | 16 | 1 to 1,024 | how many blocks are placed per tick |
| `fieldMaxSize` | 32 | 3 to 64 | the largest Width, Height or Depth |
| `fieldHitCost` | 200 | 0 to 1,000,000 | FE per player hit |
| `fieldExplosionCost` | 2,000 | 0 to 1,000,000 | FE per exploded block |
| `fieldAcidCost` | 500 | 0 to 1,000,000 | FE per unit of acid |
| `fieldShockCost` | 100 | 0 to 1,000,000 | FE per shock |

**Example:** a 9×5 wall is 45 blocks. It costs 900 FE to raise and 90 FE per second (4.5 FE/t) to keep up. A
powercell feeding 1,024 FE/t easily runs a full 32-wide dome.

## Lang

- `block.avp.field_projector`: Field Projector
- `block.avp.containment_field`: Containment Field
- `death.attack.avp.field_shock`: %1$s touched a containment field
- the screen labels and the config keys

## GameTests (`tools/avp-smoke/java/org/avp/field/ContainmentFieldSmoke.java`)

| Test | Proves |
|---|---|
| `noPowerNoField` | a projector without FE stays down |
| `poweredWallRises` | with FE, a 5×3 wall fully appears within `ceil(15 / fieldBlocksPerTick) + 41` ticks |
| `upkeepDrainsAndCutDropsField` | removing the feeder runs the buffer down and drops the field, and every block becomes air |
| `restoredFeederRaisesAgain` | putting the feeder back raises the field again |
| `brokenBlockReturnsAndCostsPower` | a creative break puts the block back and costs FE |
| `explosionCostsPowerNotBlocks` | an explosion next to the field removes none of it and drains FE |
| `acidDrainsProjector` | `melt(...)` on a field block drains FE and the block stays |
| `ownerJoePassesStrangerBlocked` | the owner's Joe walks through; a stranger's FakePlayer is stopped and shocked |
| `orphanFieldClearsAfterReload` | field blocks with no claim turn to air on a random tick |
| `fieldScriptStatements` | `field X Y Z on` and `field(...)` work from a Joe program |

Add these 10 to `expectedRequiredTests` in the smoke gate, which then becomes 40.

## Files

New:
- `org.avp.field.FieldProjectorBlock`
- `FieldProjectorBlockEntity`
- `ContainmentFieldBlock`
- `FieldOwnership`
- `FieldAccess`
- `FieldShape`
- `FieldProjectorMenu`
- `client.FieldProjectorScreen`
- `FieldProjectorConfigPayload`

Changed:
- `XenoBrain.melt`
- `JoeProgram`, `JoeRunner` and `JoeContext` (the new statements and built-ins)
- `AvpConfig`
- `en_us.json`
- registry classes
- tags
- the recipe
- the damage type
- `docs/JOE-SCRIPT.md`
- a new player guide, `docs/CONTAINMENT-FIELD.md`

## Out of scope

Camouflage, sponge and light fields; field fusion and jammers; block breaking; an Area Defense Station; and a
custom shape renderer (field blocks are ordinary translucent blocks). Fields don't cross dimensions or chunk
boundaries that aren't loaded.

## Decisions (Darren, 2026-12-03)

1. **Shock:** on by default for a new projector.
2. **Creative players** pass through, as spectators do.
3. **Recipe:** no extra tier gate; the shaped recipe above is enough.

## Addition: solid to the owner, Field Boots, punch-out doorway (Darren, 2026-12-03)

- **SOLID setting:** a per-projector toggle (`SolidToTrusted`, panel button 13, off by default). When on, the field is
  a full block to the owner and trusted players, and to their Joes, bonded Xenos and creative players. Spectators
  still pass.
- **Field Boots** (`avp:field_boots`): boots, 1 armour. To someone with access who is standing on top of a field
  block, the block is solid. Sneaking drops them through when SOLID is off.
- **Doorway:**
  - Three punches within 40 ticks, by someone with access, open a 2×2 doorway for 40 ticks.
  - The doorway is the block hit, one block beside it (relative to how the player faces), and the two above or below
    them. Punched from above, the doorway lies flat on the roof.
  - It's free, and the blocks are put back once the gap is clear of entities.
  - The doorway isn't saved: a reload closes it.
- **Tests:**
  - `solidToOwnerSettingBlocksTheOwner`
  - `fieldBootsStandOnTop`
  - `threePunchesOpenADoorwayForTwoSeconds`
  - `strangersPunchesOpenNothing`

  These bring the gate to 45.

## Built differently (2026-12-03)

Where the first build departs from this spec:

- **Screen changes:** they go through the menu's button clicks (`clickMenuButton`, checked on the server: owner
  only, values clamped), not a new `FieldProjectorConfigPayload`.
- **Client access:** the client has no ownership map, so it matches a field block to a loaded, raised projector by
  the shape's bounding box. Overlapping fields can disagree with the server.
- **Shock shape:** with shock on, a field block's solid part is inset by 1/16, so whatever presses against it is
  "inside" and gets hurt. With shock off, it is a full cube.
- **Status on terminals:** not done. The panel and the comparator show the field's state.
- **Tests:**
  - `brokenBlockReturnsAndCostsPower` removes a block with `setBlock`, the "any other removal" path, which costs the
    raising price. A creative break is free.
  - The script test is `JoeFieldScriptSmoke.fieldScriptStatements`. It lives in the Joe package because it reads
    the program's variables.
  - An extra test, `strangersJoeCannotRunTheProjector`, brings the gate to 41.
