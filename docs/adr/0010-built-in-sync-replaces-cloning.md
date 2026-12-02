# ADR 0010: Build shells and Joe fabrication on AvP's own Sync port

Date: 2026-12-02  
Status: Accepted by Darren; implemented on `port/1.21.1`.  
Supersedes: [0003](0003-powered-cloning-and-recovery.md) and [0009](0009-optional-neosync-working-joe-integration.md).

## Context

Two directions were in progress at once. One kept AvP's own Clone Vat and Shell Storage Pod (`org.avp.cloning`,
ADR 0003) and gave Working Joes a constructor that ran only beside the external NeoSync mod (ADR 0009), reading
NeoSync's energy setting and drawing with NeoSync's renderer by reflection. The other ported iChun's Sync (LGPL-3.0)
into AvP as `org.avp.sync`, on a bundled iChunUtil, and removed `org.avp.cloning`. Darren tested the Sync port in a
dev client and chose to merge the Joe work into it, moving the Joe constructor off NeoSync.

## Decision

- Player shells, syncing and death resync are AvP's Sync port (`org.avp.sync`, see [SYNC.md](../SYNC.md)). The Clone
  Vat, Shell Storage Pod, their recovery path and the `[cloning]` settings are gone.
- The Seegson Fabrication Chamber stays a separate two-block machine with one kit, one boxed result, shared FE and a
  progress comparator, as ADR 0009 described. It is always available: no mod check, no hidden recipes. Its cost is a
  player shell's construction power converted to FE (`shellConstructionPowerRequirement / energyRatio`), captured
  when the kit goes in. The client draws the Sync port's print with the Working Joe model.
- NeoSync is not an integration target. The NeoSync/AE2 compatibility profile and its pinned jars are removed.
- The Service Pod (ADR 0008) is unchanged.

## Trade-offs

One shell system instead of two avoids a player having two kinds of body and two death rules. Building on our own
port removes the reflection seam that a NeoSync update could break, at the cost of maintaining LGPL code in-tree.
Old worlds lose any Clone Vat, Shell Storage Pod and the bodies stored in them; this port isn't a save migration.

## Evidence and limits

`gradlew -I tools/avp-smoke/init.gradle build verifyAvpSmokeGate runAvpSmoke`: 16 required GameTests passed on
NeoForge 21.1.77, including the chamber's 24,000 FE build across a power cut and save/load, its recipes and
creative entry, and placement of the Shell Constructor and Shell Storage. A clean build's jar contains no test
fixtures. In game, syncing out of a storage and back has been checked. Not yet repeated after the move: a real AE2
Pattern Provider job against the chamber, the chamber's print in a client, and the remaining Sync checks listed in
[SYNC.md](../SYNC.md#verification-status). The pre-merge work is kept on branch `wip/joe-neosync-snapshot`.
