# ADR 0011: Let players sync into Working Joes through a Seegson Joe Storage

Date: 2026-12-02  
Status: Accepted by Darren; implemented on `port/1.21.1`.  
Builds on: [0010](0010-built-in-sync-replaces-cloning.md).

## Context

Darren asked for Seegson variants of the Shell Constructor and Shell Storage for Working Joes. The Fabrication
Chamber already prints Joes, so the constructor variant is a restyle. The storage variant should dock and recharge a
Joe, and let its owner sync into it and play as that Joe, with a Joe's properties.

## Decision

- **Seegson Joe Storage** (`org.avp.entity.joe.JoeStorageBlock`): a Shell Storage subclass in Seegson colours.
  - **Dock:** an empty hand docks the owner's nearest non-rogue Joe at the door. The Joe is packed into the block
    entity and removed from the world.
  - **Release:** an empty hand again puts the Joe back outside the door.
  - **Breaking the storage** releases the docked Joe.
  - **Charging:** FE charges the docked Joe's battery, up to `joeChargeRate` per tick.
  - **Sync menu:** a powered, docked Joe is registered as a shell of the Joe's owner, so only that owner can sync
    into it.
- **Joe form:**
  - **Becoming the Joe:** syncing into a docked Joe makes the player that Joe. The packed Joe moves into the
    player's NeoForge data under `avp_body_form` (`ShellMachineBlockEntity.BODY_FORM`), so it travels with the body
    through Sync's save, load and death paths.
  - **What the body has:**
    - The Joe's health, armour, attack, knockback resistance and step height. Plating and servo upgrades apply.
    - No need for air or food.
    - Its battery in place of hunger. Battery modules enlarge it. It drains faster when sprinting or swinging, and
      at 0 movement drops by 80%.
    - It sprays milk when hit, and other players see the Working Joe model.
  - **Cargo:** the Joe's cargo goes into the player's inventory.
- **Leaving:**
  - **Where to sync out:** a Joe-form body may only be left in a Joe Storage, and a human body never can be
    (`ShellStorageBlockEntity.acceptsBodyOf`).
  - **Docking again:** once no sync is running, the left-behind Joe body docks again as an NPC with its program,
    charge, upgrades and health. The player's items go into its cargo, and anything left over drops at the door.
  - **Other machines:** any other machine a player syncs into strips the body form (`bodyLoaded`).
- **Death and malfunction:**
  - Dying as a Joe destroys it, and the player resyncs or respawns human.
  - A player-controlled Joe can't go rogue. The malfunction chance is part of the NPC only.
- **Fabrication Chamber:** it keeps its logic, block entity and save data. It is now drawn with the Shell
  Constructor's frame, printer and doors, tinted Seegson cream. The doors stay shut while it prints, and it is a full
  two-block machine.
- **Changes to the LGPL port:** the Sync port gained small hooks, all marked "AvP" in its files:
  - `BODY_FORM`
  - `bodyLoaded`
  - `frameTint`
  - `acceptsBodyOf`
  - `joeBodyTexture`
  - a protected storage constructor
  - a frame tint in `ShellRenderer`
  - `renderConstructorVariant`
  - a rejection message in `PacketSyncRequest`

## Alternatives

- **Let the player control the Joe entity remotely.** This avoids a second kind of body, but it means writing a
  separate camera and input path and keeping the player's real body somewhere. Sync already does both.
- **Keep the form in a data attachment.** NeoForge 21.1 attachments don't sync to clients, and a persisted
  NeoForge-data tag already travels with Sync's body NBT.

## Trade-offs

- **Things a Joe-form player loses:**
  - Its NPC-only upgrades: drill, sensor, fabricator, anchor and cargo size.
  - Its program while worn.
  - Held-item and armour rendering on the Joe model.
  - A first-person Joe arm.
- **Crash risk:** a crash between the moment a player syncs into a docked Joe and the next save could lose that Joe.
  Sync's save guard protects the body left behind, not the target.
- **Save data:** old worlds are unaffected. The chamber's block entity data didn't change, but its old block models
  are gone.

## Evidence and limits

- **GameTests:** `gradlew -I tools/avp-smoke/init.gradle build verifyAvpSmokeGate runAvpSmoke`. 20 of 20 required
  GameTests passed on NeoForge 21.1.77. The four new ones in `JoeStorageSmoke` cover:
  - Docking, FE recharge, registration in the owner's sync list, and release with owner, name and charge.
  - Breaking a storage with a docked Joe.
  - A plated Joe form's 60 health and 16 armour, and their removal.
  - Which storage accepts which body.
  - A left-behind Joe body docking with the player's items and its health and charge.
- **Not yet verified in a client:**
  - A full sync into and out of a Joe.
  - The Joe player model.
  - The tinted machines.
  - Battery drain feel.
  - Death as a Joe.
