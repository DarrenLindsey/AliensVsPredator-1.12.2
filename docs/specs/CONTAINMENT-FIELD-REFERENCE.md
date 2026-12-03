# Containment field: reference notes from MFFS

Status: reference for a future spec. The direction is accepted in ADR 0012; nothing is built.

These notes describe how Modular Forcefield System (MFFS) works, in our own words. They're for designing an
AvP containment field from scratch, mapped onto NeoForge 1.21.1 and AvP's systems.

## Licence: read before opening the reference code

| Source | Local copy | Licence | Use |
|---|---|---|---|
| MFFS 1.12 (GaeaKat/nekosune, from Thunderdark's original) | `../mffs-1.12-reference` | GPL-3.0 (file headers) | Read only. **Copy no code.** GPL code can't go into this LGPL mod. |
| MFFS rewrite for 1.19.3 (KatCodesMods/mffs) | `../mffs-reference` | LGPL-3.0 (`LICENSE.md`) | Has only the power side (generator, capacitor, network names), no fields. Compatible, but there's little to reuse. |
| MFFS on Modrinth (BuiltBrokenModding/MFFS_Classic) | not cloned | All Rights Reserved | Don't read its code for this. |

Both local copies are outside this repo, beside it under `source/repos`. Write AvP's version from this document and
from AvP's own code, not with a reference file open next to the new one.

## How MFFS works

### Parts
- **Capacitor:** stores force energy and has a link range. Projectors draw from a capacitor they're linked to by an
  ID card.
- **Projector:** a block entity with item slots:
  - one **shape module**: wall, diagonal wall, tube, cube, advanced cube, sphere, containment, or deflector
  - **focus items**, which set the direction for walls
  - **distance and strength modulators**, which set the size and thickness
  - up to three **option modules**, which add behaviour
- **Force field block:** an unbreakable placeholder block that the projector writes into the world.
- **Area Defense Station:** a separate block that pushes back or hurts entities in a zone and takes banned items
  from players.

### Shape, then place
1. **Work out the shape.** The projector asks its shape module for a set of offsets: the shell, and for 3D shapes
   the interior. This happens only when the projector turns on or its slots change, not every tick.
2. **Claim positions.** Each position goes into a world-wide map from position to a stack of claims (projector ID,
   capacitor ID, field type). When fields overlap, both claims are kept, so when one projector turns off the other
   can still hold the block.
3. **Place gradually.** Once a second, the projector walks its shell and places at most N field blocks per tick (a
   config value), and only where the position is air or liquid and the chunk is loaded. Each position is marked as
   placed so it isn't done again.
4. **Pay upkeep.** Each cycle costs `blocks × cost`. Turning on costs `blocks × cost × createModifier` up front.
   Some field types multiply the cost: zapper ×3, camouflage ×2, light ×4.
5. **Switch off.** If there's no power, no shape module, or the redstone mode says off, the projector removes every
   block it placed and drops its claims. It switches at most once every 40 ticks (2 seconds), so a flickering
   signal can't make it flicker.

### What the field block does
- **Can't be broken, and repairs itself.** If something breaks a field block while its projector is on, the block
  is put straight back and the projector pays the creation cost again. Explosions are resisted, but each hit costs
  power. **Damage turns into power drain**, which is the part worth copying.
- **Lets the right people through.** Access modes: no one gets through (only a configured admin list), everyone,
  anyone the capacitor's security allows, or anyone the projector's security allows. Players without access take
  heavy shock damage and get a warning. Players with access take a tiny shock.
- **Zapper type:** a slightly smaller collision box, so mobs walk into it and take damage.
- **Removes itself when orphaned.** On a random tick, a field block whose claim is gone, or whose projector is off,
  turns back into air. A field left behind by a crash or an unloaded projector cleans itself up.

### Option modules (each a small rule plugged into the projector)
Block breaker (clears the shell and puts the drops in an attached chest); camouflage (looks like a chosen block);
field fusion (fields on the same capacitor merge instead of overlapping); jammer (stops other projectors claiming
inside); mob defence and player defence (hurt or eject what's inside); sponge (removes liquid inside); touch damage;
light.

### Where MFFS falls short
- Positions are keyed by `hashCode()` in a static map that is never saved, so the field is rebuilt from scratch every
  time the world loads.
- Projectors and capacitors are found by an integer ID in a world-wide grid, and the cards break when that grid
  goes wrong.
- Placing and removing blocks runs every second on the server, with every position in the world map. Big spheres
  are costly.
- Item slots work as configuration: the shape depends on what's in which slot, which is hard to learn.

## What AvP should take, and how it maps to 1.21.1

| Idea from MFFS | AvP version |
|---|---|
| Capacitor plus link card | None. The projector is a machine on the **Powerline Network** that draws FE through `IEnergyStorage`, like the other `PowerMachineBlockEntity` kinds. A projector on the **Lab Feeder** goes down in a colony outage, which is the point. |
| Shape modules in slots | A few fixed shapes (wall, box, dome) with sizes set in a screen or by a terminal, also usable from JOE-SCRIPT. No item-slot configuration. |
| World map of claim stacks | A `SavedData` per level (or a chunk attachment) keyed by `BlockPos`, saved, with one owner per position. Overlapping fields only if a design needs it. |
| Placing N blocks per tick | Keep it, as a server config option (`AvpConfig.SERVER`, `avp.configuration.fieldBlocksPerTick` with a `.tooltip` key). |
| Damage costs power | Keep it. Breaking, explosions and **xeno acid** drain the projector instead of breaking the field. When the buffer runs out the field drops, which is what a hive raid aims for. |
| Access modes | Owner, plus a whitelist or team, as Joe ownership works. Working Joes and Joe-form players follow the owner's rules. |
| Orphaned blocks removing themselves | Keep it: on a random tick, a field block with no owner turns to air. |
| Zapper, mob and player defence | One "shock" setting: whatever touches the field without access takes damage that costs power. Xenos can be set to ignore the shock and attack the field. |
| Camouflage, sponge, fusion, jammer, light, block breaker | Leave them out of the first version. |
| Field block entity | Not needed. The field type is a `BlockState` property, and the owner comes from the saved map. |

### Suggested 1.21.1 building blocks
- `ContainmentFieldBlock`: translucent, `noLootTable`, high explosion resistance. It uses `entityInside` or
  `getCollisionShape` with a `CollisionContext` check, so people with access can walk through. It hooks
  `onDestroyedByPlayer` and `onBlockExploded` to drain power and put itself back.
- `FieldProjectorBlockEntity`: an FE buffer, the shape and size, a set of owned positions, a placement queue, and
  hysteresis on switching on and off.
- `FieldOwnership` (`SavedData`): maps each position to its projector position, and saves.
- Xeno integration: an acid hit or `AcidBreachGoal` on a field block drains the projector instead of melting the
  block (see `XenoBrain.AcidBreachGoal`).
- GameTests: a field goes up only with power; a broken field block comes back and costs power; a field comes down
  when its feeder is cut; a field left with no projector after a reload removes itself.

## Before building
This is a major gameplay change, so per `AGENTS.md` it needs Darren's approval and a new ADR in `docs/adr/`,
followed by a spec under `docs/specs/`. New glossary terms (Containment Field, Field Projector) go into `CONTEXT.md`
when the spec is accepted.
