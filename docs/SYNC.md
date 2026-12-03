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

A Shell Constructor in Seegson colours that prints a **Working Joe** the way a Shell Constructor prints a shell. It holds no player
shell state, does not sync anyone, and never touches player inventory, health or respawn.

- Craft it from a Processor, Power Supply, Iron Block and Synchronisation Core. Craft a **Working Joe Fabrication
  Kit** from two Iron Blocks, a Sensor Array, Motherboard, Processor, Power Supply and Servo.
- Use a kit on either half, or have an AE2 Pattern Provider insert one: the build starts at once. Both halves share
  one kit slot, one result slot, one FE input and one comparator signal (build progress).
- The cost is one player shell's, in FE: shellConstructionPowerRequirement / energyRatio (24,000 FE by default),
  captured when the kit goes in. FE is credited straight to the build, at most joeFabricationRate FE per tick
  (60 by default, so a print takes 20 seconds); a power cut pauses it.
- When it finishes, the kit becomes one boxed Working Joe. Take it with an empty hand, or it is pushed into an
  item handler on the copper-strip face (a Pattern Provider, so an AE2 processing pattern completes). Deploy the box
  as usual to spawn and own the Joe.
- The client draws the Shell Constructor (frame, printer heads and doors, tinted Seegson cream) printing the Working
  Joe in grey layers, then fading in its skin. The doors stay shut while it prints.
- The Joe Service Pod is a separate charging berth; see the
  [pod spec](specs/JOE-SERVICE-POD-PROPOSAL.md).

## Seegson Joe Storage (playing as a Working Joe)

A Shell Storage in Seegson colours that holds a **Working Joe** instead of a human body
([ADR 0011](adr/0011-joe-storage-and-joe-form.md)).

- **Crafting:** a Shell Storage recipe with White Concrete in place of Obsidian and a Joe Service Pod in place of the
  Iron Block. It needs a redstone signal, like any storage.
- **Dock and release:**
  - Dock: right-click the storage with an empty hand while one of your Joes is within 4 blocks of it. The Joe steps
    in and disappears from the world. The chat says if the storage still needs a redstone signal.
  - Release: right-click again, and it walks back out with everything it had. Breaking the storage also releases it.
- **Recharge:** FE fed into the storage charges the docked Joe, up to `joeChargeRate` per tick. A player in Joe form
  standing in the storage charges the same way.
- **Sync in:** a powered, docked Joe appears in its owner's sync menu like any shell, drawn as a Working Joe under its
  name. Syncing in makes you that Joe
  (**Joe form**):
  - Stats: the Joe's health, armour, attack, knockback resistance and step height. Plating adds +20 health and +10
    armour, and servos add 35% speed.
  - No air or food needed. The battery replaces hunger:
    - Size: battery modules enlarge it.
    - Drain: it runs down faster when you sprint or swing.
    - A battery bar takes the hunger bar's place: a smooth fill with the charge to a tenth of a percent, green,
      then yellow below 50%, then red and flashing at 25% or less.
    - Warnings at 25% and when flat; flat cuts your speed by 80%.
  - The Joe's cargo is put in your inventory.
  - Other players see a Working Joe, you see its arm in first person, and you spray milk when hit.
  - Xenomorph castes don't hunt you and facehuggers don't try to infect you, as with NPC Joes (`xenosIgnoreJoes`,
    on by default).
- **Sync out:** you can only leave a Joe body in a Joe Storage, and a human body never goes in one. When the sync
  finishes, the Joe stands there as an NPC again with its program, charge, upgrades and health. What you carried goes
  into its cargo, and anything that doesn't fit drops at the door.
- **Death:** dying as a Joe destroys that Joe. You resync to a shell, or respawn human.
- **Limits:**
  - A player-controlled Joe can't go rogue.
  - The drill, sensor, fabricator and anchor upgrades only work on the NPC.
  - The Joe model shows no held items or armour.

## Changes from Sync

- Shells are keyed by player UUID, not name.
- Death resync cancels the death instead of reviving a dead player.
- The shell list sends clients only a stored body's visible gear.
- No stencil buffer: the printed skin fades in, the shatter effect samples the skin per pixel, and unfinished
  shells in the menu are dim silhouettes.
- Mid-sync save guard (Sync's canSavePlayer): for 3 s after a sync starts, world saves leave out the body just
  left, so a crash can't duplicate it. This applies to saves only; clients always see the body.
- The click that picks a shell in the menu is ignored until the button is released, and no one can break the
  machine they stand in or a shell machine while their sync runs: a held click used to break the storage being left.
- Not ported: Waila/The One Probe, Morph, hardcore recipes. API: `org.avp.sync.api.SyncStartEvent`.

## Verification status

- GameTests (`tools/avp-smoke`, see [VERIFICATION](VERIFICATION.md)): the Shell Constructor and Shell Storage place
  their block entities; the Fabrication Chamber builds one boxed Joe for the configured cost across a power cut and
  a save/load, and is craftable and listed; the Joe Storage docks, recharges, registers and releases a Joe, gives
  Joe form its stats, accepts only the right body, and docks a left-behind Joe body with the player's items.
- In game (2026-12-02, dev client): both mods load; syncing out of a storage leaves the old body visible, and
  syncing back returns its inventory.
- Not yet verified: constructor printing in game, death resync, breaking machines with bodies in them, the
  treadmill, relog/restart mid-sync, cross-dimension sync, `/avpsync clear`, the chamber's print in game, and a real
  AE2 Pattern Provider job against the chamber, and in-game Joe Storage use (syncing into and out of a Joe, the Joe
  player model, the tinted machines, battery drain, death as a Joe). Possible tuning: radial mouse sensitivity, zoom camera,
  model/skin alignment.
