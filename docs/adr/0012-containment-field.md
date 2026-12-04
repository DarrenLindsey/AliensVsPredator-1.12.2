# ADR 0012: Build AvP's own powered Containment Field

Date: 2026-12-03  
Status: Accepted by Darren on 2026-12-03; not built yet.  
Builds on: [0001](0001-colony-systems.md), [0002](0002-containment-damage-signal.md).  
Reference: [Containment field reference notes](../specs/CONTAINMENT-FIELD-REFERENCE.md).

## Context

Darren asked for force fields in AvP, using Modular Forcefield System (MFFS) as the reference. MFFS fits the setting:
colony lockdowns, lab containment, and perimeters that a hive raid has to break. Bringing it in has problems:

- **Licences:** the 1.12 field code is GPL-3.0, which can't go into this LGPL mod. The maintained 1.20 to 1.21 build
  on Modrinth is All Rights Reserved. The LGPL-3.0 rewrite for 1.19.3 has no field code at all.
- **Fit:** MFFS uses its own power (capacitors and link cards), configures fields through item slots, and has a dozen
  option modules. None of that touches AvP's Powerline Network, outages, Working Joes or xenos.

Players who want MFFS itself can install a NeoForge build next to AvP. This record is about AvP's own field.

## Decision

Build a small **Containment Field** from scratch. No MFFS code is copied, and the reference notes are the only input.

- **Field Projector:** a machine on the **Powerline Network** that draws FE through `IEnergyStorage`.
  - A projector on the **Lab Feeder** goes down in a colony outage, and comes back up when the outage is over.
  - It switches on or off at most once every 2 seconds, so a flickering supply doesn't make the field flicker.
- **Shapes:**
  - The first version has three: wall, box and dome, sized in the projector's screen.
  - They're also settable from a terminal and from JOE-SCRIPT, so a Working Joe can raise or lower a field.
  - There are no item-slot modules.
- **Field blocks:**
  - The projector places a limited number of field blocks per tick (`AvpConfig.SERVER` `fieldBlocksPerTick`).
  - It places them only in air or liquid, and only in loaded chunks.
  - Field blocks are translucent, drop nothing, and have no block entity.
- **Ownership:**
  - A per-level `SavedData` maps each field position to its projector, and is saved, so a field survives a reload.
  - On a random tick, a field block with no owner, or whose projector is off, turns into air.
- **Damage costs power:**
  - Breaking, explosions and **xeno acid** drain the projector's FE, and the field block comes back.
  - When the buffer is empty the field drops. This gives hives a way through: wear the field down, or cut its
    feeder.
- **Access:**
  - The owner and a whitelist pass through, and so do their Working Joes and Joe-form players.
  - Anyone else is blocked and, if the projector's shock setting is on, takes damage that also costs power.
- **Redstone:** the projector outputs its buffer level as a comparator signal, in line with ADR 0002.
- **Upkeep:** an FE cost per block, plus a higher one-off cost when the field goes up. The rates are server config
  values.
- **Out of scope for the first version:** camouflage, sponge, field fusion, jammers, block breaking, light fields,
  and an Area Defense Station.

## Alternatives

- **Port MFFS 1.12:** it's GPL-3.0, so it can't go into this mod, and its fields aren't saved.
- **Bundle the Modrinth MFFS:** it's All Rights Reserved, so we can't. Players may still install it.
- **Integrate with MFFS as an optional dependency:** for example, xenos treating MFFS fields as targets. This
  could come later, next to our own field. It doesn't replace it.
- **No force field; use blast doors and reinforced blocks:** simpler, but there's no powered defence to tie into
  outages and raids.

## Trade-offs

- **New block and save format:** a new block, a block entity and a saved map. Removing the feature later would mean
  migrating worlds.
- **Hive AI:** xenos will need to recognise fields, either by attacking them or routing around them. Without that,
  a field could make hives stall at the perimeter.
- **Server cost:** placing and checking blocks costs CPU. The per-tick cap and the no-unloaded-chunks rule limit it,
  but a large dome still costs something.
- **PvP:** a field with shock damage can be used to trap players. Access lists and the server config are the guard.

## Validation (planned)

GameTests, following `docs/VERIFICATION.md`:

- A field goes up only with power.
- A broken field block comes back and costs FE.
- A field drops when its feeder is cut, and comes back when the feeder is restored.
- Acid drains the projector instead of the block.
- An owner's Joe passes through, and a stranger doesn't.
- A field left with no projector removes itself after a reload.

Playtesting in the client is still needed for how it looks, how hives behave, and performance.

## Approval

If accepted: write a spec in `docs/specs/`, add **Containment Field** and **Field Projector** to `CONTEXT.md`, then
build it.
