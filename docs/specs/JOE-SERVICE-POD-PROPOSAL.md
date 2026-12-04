# Working Joe Service Pod

Status: docking and charging implemented locally. New-Joe assembly is the
separate Fabrication Chamber; damaged-Joe rebuild remains a proposal.

## First slice: physical docking and charging

The Service Pod is an AVP block, not a player shell. Craft it from two Copper
Ingots, a Power Supply, a Processor and two Iron Ingots. Connect it to low-voltage AVP power. The pod
accepts FE and holds energy in the same-sized buffer as the legacy pad. A
buffer can keep charging the Joe briefly after the feeder is severed.

- An active, non-rogue Joe at low battery can interrupt its work and walk onto
  the pod. The programmable `charge` command also recognizes pods.
- The Joe has to stand on the berth, not beside it. At most one Joe receives
  energy per charge pulse. The pod favors the Joe nearest the berth center
  if positions overlap. The indicator shows physical occupancy, not FE or a
  powered state. When the berth clears, the indicator goes out.
- When the buffer is empty, charging pauses without inventing energy.
  Restoring power resumes charging. At the existing top-up threshold, the
  Joe relinquishes the charging goal and resumes its program.
- The legacy Joe Charger was removed on 2026-12-02. The Service Pod is
  Joe-only; Power Loaders charge at the Power Loader Charger (the old pad,
  now loaders only) or from lithium ingots. No owner, inventory, or shell identity
  is transferred. Current occupancy is rechecked, not saved as a reservation.

## Seegson Fabrication Chamber

The [decision to build on AvP's own Sync port](../adr/0010-built-in-sync-replaces-cloning.md)
keeps the Fabrication Chamber and the charging pod separate. The two-block
chamber and its kit are ordinary AvP blocks and items; no other mod is needed.
Player-facing details are in [SYNC.md](../SYNC.md#seegson-fabrication-chamber-working-joes).

- **Build:** craft the chamber from a Synchronisation Core, AVP Processor,
  AVP Power Supply and an iron block. Place with room above. The copper
  edge is the output face. Supply low-voltage AVP FE to either half.
- **Sample:** craft the kit from two iron blocks, a Sensor Array,
  Motherboard, Processor, Power Supply and Servo. Use it on either half
  to begin a build. FE advances the Shell Constructor's print effect
  against one player shell's cost in FE (shellConstructionPowerRequirement /
  energyRatio, 24,000 FE by default); a power cut freezes it.
- **Collect:** a complete boxed Working Joe stays in the machine until
  collected or exported. Right-click empty-handed to collect it. Use the
  box on clear ground to deploy an ordinary Working Joe and claim it
  normally. The comparator reads zero when empty and 1-15 during printing
  or when ready. Breaking the machine drops its remaining kit or box once;
  progress is not transferred to the dropped chamber.
- **AE2:** encode a Processing Pattern for 1 Working Joe Fabrication Kit
  -> 1 boxed Working Joe. Put it in a Pattern Provider touching the lower
  copper face. The provider delivers the sample, the chamber draws separate
  FE, and the result returns through the same provider to the network. No
  NPC spawns during item autocrafting. This path was verified against a real
  AE2 job only in the earlier NeoSync build; it is untested since the move.

## Later proposal: rebuild a damaged Joe

An explicit repair order can move an offline Joe's unique core, owner,
program, and upgrades into a replacement chassis. Use one durable owner
for the core at each stage; never leave a live Joe and a replacement with
the same identity. Keep carried equipment out of the shared AE2 drive, and
do not add undocumented player-shell adapters.

## Verification

See the [runner](../VERIFICATION.md) for autonomous docking, AVP feeder
power, outlet interruption, serialized constructor reload, kit/output
conservation. A real AE2 processing request and the construction visual
are separate checks, not yet repeated on the built-in Sync. Rebuild also needs exact
identity/program/inventory preservation and no duplication.