# Working Joe Service Pod

Status: docking and charging implemented locally. New-Joe assembly is a
separate optional block; damaged-Joe rebuild remains a proposal.

## First slice: physical docking and charging

The Service Pod is an AVP block, not a NeoSync player shell. Craft it from a
Joe Charger and a Processor. Connect it to low-voltage AVP power. The pod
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
- Legacy Joe Chargers keep their proximity charging for Joes and Power
  Loaders. The Service Pod is Joe-only. No owner, inventory, or shell identity
  is transferred. Current occupancy is rechecked, not saved as a reservation.

## Seegson Joe Constructor (NeoSync compatibility)

The [integration decision](../adr/0009-optional-neosync-working-joe-integration.md)
keeps the player Constructor and Joe charging pod separate. The two-block
Joe Constructor and its kit appear in AVP's creative tab and recipes only
when NeoSync is installed. An existing constructor is inert if NeoSync is
removed; its sample, result or progress is retained.

- **Build:** craft the constructor from a NeoSync Sync Core, AVP Processor,
  AVP Power Supply and an iron block. Place with room above. The copper
  edge is the output face. Supply low-voltage AVP FE to either half.
- **Sample:** craft the kit from two iron blocks, a Sensor Array,
  Motherboard, Processor, Power Supply and Servo. Use it on either half
  to begin a build. FE advances the actual NeoSync construction effect
  against the installed constructor energy setting; a power cut freezes it.
- **Collect:** a complete boxed Working Joe stays in the machine until
  collected or exported. Right-click empty-handed to collect it. Use the
  box on clear ground to deploy an ordinary Working Joe and claim it
  normally. The comparator reads zero when empty and 1–15 during printing
  or when ready. Breaking the machine drops its remaining kit or box once;
  progress is not transferred to the dropped constructor.
- **AE2:** encode a Processing Pattern for 1 Working Joe Fabrication Kit
  → 1 boxed Working Joe. Put it in a Pattern Provider touching the lower
  copper face. Request a boxed Working Joe at the terminal. The provider
  delivers the sample, the constructor draws separate FE, and the result
  automatically returns through the same provider to the network. AE2 can
  also craft the ordinary kit from a separate crafting pattern. No NPC
  spawns during item autocrafting.

## Later proposal: rebuild a damaged Joe

An explicit repair order can move an offline Joe's unique core, owner,
program, and upgrades into a replacement chassis. Use one durable owner
for the core at each stage; never leave a live Joe and a replacement with
the same identity. Keep carried equipment out of the shared AE2 drive, and
do not add undocumented player-shell adapters.

## Verification

See the [runner](../VERIFICATION.md) for autonomous docking, AVP feeder
power, outlet interruption, serialized constructor reload, kit/output
conservation, and a real AE2 processing request. The construction visual is
a separate real-client check. Rebuild also needs exact
identity/program/inventory preservation and no duplication.