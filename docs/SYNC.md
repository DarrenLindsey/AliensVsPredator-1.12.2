# Shell syncing (Sync port)

`org.avp.sync` is a port of **Sync by iChun** (github.com/iChun/Sync, MC 1.12.2, LGPL-3.0) to NeoForge 1.21.1,
built on the bundled **iChunUtil 1.0.3** (`ichunutil/`, LGPL-3.0, jar-in-jar). Files in `org.avp.sync` carry the
LGPL notice; the licence texts ship in `META-INF/licenses/sync/`. Textures are Sync's (`textures/sync/`); models
were converted with `tools/convert_models.py`. It replaced AvP's earlier Clone Vat and Shell Storage Pod
(`org.avp.cloning`); see [ADR 0010](adr/0010-built-in-sync-replaces-cloning.md).

## Machines

- **W-Y Shell Constructor** (2 tall): use it to give it your DNA (2 half-hearts, configurable). It prints an empty
  shell of you, powered by treadmills in the 3x3 around it or FE (max 24 FE/t, 1 FE = 2 units; 48,000 units per
  shell). Creative: use it again to finish instantly.
- **W-Y Shell Storage** (2 tall): needs a redstone signal (and power if shellStoragePowerRequirement > 0). Walk in and
  the radial sync menu opens: move the mouse to a shell, left click to sync, right click to cancel. Your current
  body stays in the storage (with its inventory), shown standing inside; the camera zooms out and into the other
  shell. Name tag: names the storage. Bed: marks it as a home shell (cyan light), preferred when you die.
- **Death**: with shells available you don't die; the body you were in drops its inventory (unless keepInventory)
  and you wake in your nearest finished shell (home first; cross-dimension if allowed).
  overrideDeathIfThereAreAvailableShells: 0 off, 1 storages only, 2 storages or finished constructors.
  reduceHealthOnDeathSync lowers max health each time.
- **Treadmill** (2 long): lead a pig (2) or wolf (4) on and use it, or use a pig/wolf spawn egg on it in creative.
  Power grows with run time; tamed runners give less; right-click the runner to take it off. Pushes FE into
  adjacent machines.
- **Synchronisation Core**: crafting part (Sync's recipe). Recipes are Sync's.
- Shells keep their chunks loaded (allowChunkLoading) so you can sync to them from anywhere. Breaking a storage with
  a stored body drops that body's gear; breaking the shell someone is syncing into kills them ("synced into a dead
  shell").
- `/avpsync clear <player>`: unstick a player left mid-sync.

## Seegson Fabrication Chamber (Working Joes)

A two-block chamber that prints a **Working Joe** the way a Shell Constructor prints a shell. It holds no player
shell state, does not sync anyone, and never touches player inventory, health or respawn.

- Craft it from a Processor, Power Supply, Iron Block and Synchronisation Core. Craft a **Working Joe Fabrication
  Kit** from two Iron Blocks, a Sensor Array, Motherboard, Processor, Power Supply and Servo.
- Use a kit on either half, or have an AE2 Pattern Provider insert one: the build starts at once. Both halves share
  one kit slot, one result slot, one FE input and one comparator signal (build progress).
- The cost is one player shell's, in FE: shellConstructionPowerRequirement / energyRatio (24,000 FE by default),
  captured when the kit goes in. FE is credited straight to the build; a power cut pauses it.
- When it finishes, the kit becomes one boxed Working Joe. Take it with an empty hand, or it is pushed into an
  item handler on the copper-strip face (a Pattern Provider, so an AE2 processing pattern completes). Deploy the box
  as usual to spawn and own the Joe.
- The client draws the Shell Constructor's grey layer-by-layer print and skin fade with the Working Joe model.
- The Joe Service Pod is a separate charging berth; see the
  [pod spec](specs/JOE-SERVICE-POD-PROPOSAL.md).

## Changes from Sync

- Shells are keyed by player UUID, not name.
- Death resync cancels the death instead of reviving a dead player.
- The shell list sends clients only a stored body's visible gear.
- No stencil buffer: the printed skin fades in, the shatter effect samples the skin per pixel, and unfinished
  shells in the menu are dim silhouettes.
- Mid-sync save guard (Sync's canSavePlayer): for 3 s after a sync starts, world saves leave out the body just
  left, so a crash can't duplicate it. This applies to saves only; clients always see the body.
- Not ported: Waila/The One Probe, Morph, hardcore recipes. API: `org.avp.sync.api.SyncStartEvent`.

## Verification status

- GameTests (`tools/avp-smoke`, see [VERIFICATION](VERIFICATION.md)): the Shell Constructor and Shell Storage place
  their block entities; the Fabrication Chamber builds one boxed Joe for the configured cost across a power cut and
  a save/load, and is craftable and listed.
- In game (2026-12-02, dev client): both mods load; syncing out of a storage leaves the old body visible, and
  syncing back returns its inventory.
- Not yet verified: constructor printing in game, death resync, breaking machines with bodies in them, the
  treadmill, relog/restart mid-sync, cross-dimension sync, `/avpsync clear`, the chamber's print in game, and a real
  AE2 Pattern Provider job against the chamber. Possible tuning: radial mouse sensitivity, zoom camera,
  model/skin alignment.
