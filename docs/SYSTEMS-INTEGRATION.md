# AVP systems integration and review

Scope: local Minecraft 1.21.1 / NeoForge port. This is a source-level pass over
the gameplay and multiplayer boundaries, not a line-by-line proof of all classes.
The design goal is for events in one system to change what players do in another.
Use explicit inputs and outputs at each boundary; keep an emergency/manual path
so a single blackout is playable, not an unrecoverable dependency loop.

## Build one colony incident end to end

See [colony outage pilot design notes](COLONY-OUTAGE-PILOT.md) for agreed choices and open questions.

| Loop | Connections already in source | Integration to prove or add |
| --- | --- | --- |
| Hive → grid → containment | Xenomorph AI can attack powerlines; containment uses power; the Bio-Reactor accepts contained ovamorphs and royal jelly. | Prove a cut can interrupt one connected containment device while an isolated branch remains online. Give the breached facility one readable event and a manual recovery path. |
| Containment → Seegson → logistics | Working Joes have alarms, chargers and maintenance programs; APOLLO and PneuPost handle deliveries. | Bridge a meaningful containment transition to a local alarm, then let a Joe fetch one spare or route it through PneuPost. Acknowledge actual delivery, not just assignment. |
| Lab → survival → recovery | Clone Vat uses power and biomass/DNA; shell storage and death recovery exist; Acheron atmosphere uses powered equipment. | Qualify growth, body switch and survival respawn separately. Then verify a blackout pauses new growth without making a previously ready shell require a live grid unless that rule is chosen deliberately. |
| Surface work → colony recovery | Mining, refining, assembly, power generation and logistics already exist. | Choose one repair part whose recipe, supply, delivery and installation form a short playable loop. Keep a low-tier way to restore the grid when high-tier production is offline. |

First vertical slice: a hive cuts one lab feeder → an unpowered containment cell
begins its existing failure behavior → the terminal shows one incident → a Joe
delivers a spare → a player restores the feeder. Controls: intact feeder, isolated
branch, no spare, missing Joe, save/reload while the incident is open. Do not
declare this slice working based on one machine's smoke test.

## First link: cryostasis damage to colony automation

Read a Cryostasis Tube with a comparator: 0 = intact, 7 = cracked,
15 = breached. Damage stays visible after power returns; use Industrial Glass
to repair and clear the signal. This is not an early power-loss sensor: an
intact tube does not signal. For a Working Joe, wire the comparator to a
separate nearby block and point its existing `when redstone X Y Z` handler at
that powered block. Route the output away from the tube: with the default
redstone-powered-machine setting, feeding the alarm back into the tube can
power it and interrupt thawing. Let the Joe observe the healthy low line first.
The handler reacts to the rising edge; it will not
announce a second event when 7 rises to 15 without an intervening reset.
A staged alarm or delivery acknowledgement is a separate integration step.


## Review priorities

- Working Joe item conservation: block use used to return hand stacks separately
  and again as inventory slots; entity interaction returned just the main hand.
  Both now use one cleanup path. Coverage is for item custody, not protection
  mod compatibility or all gameplay interactions.
- APOLLO courier jobs are removed from the queue when claimed, before handoff (`ApolloCoreBlockEntity.nextJob`, `Courier.tick`).
  Interruption or partial pickup can leave the request without a retry. Track a
  durable job ID, claim, cargo count and completion, with explicit failure and
  recovery states. Test cancellation and save/reload at each stage.
- Clone recovery (`CloneMachineBlockEntity.recoverAfterDeath`) sorts the full candidate list and synchronously loads candidates
  on the server thread. Profile a large set of cold or stale pods before release;
  use a bounded search that retains the agreed nearest-eligible rule and fallback.
- Machine permissions are inconsistent. For example, Assembler actions in `ModNetwork` check distance and block type, but do not enforce an explicit withdrawal or settings policy. Define which actions are meant to be
  public, reserve destructive settings and withdrawal according to that policy,
  and verify it on the server. Do not assume the client screen is a permission
  boundary.
- Build reproducibility: pin ModDevGradle, add the published Gradle distribution
  checksum ([Gradle Wrapper guide](https://docs.gradle.org/current/userguide/gradle_wrapper.html#sec:verification)), and replace the legacy Java 8 CI script with a Java 21 port pipeline.
  Have CI assert the required test names/count, not only a successful process.
- NeoForge reports a Deacon Shark category mismatch in two Varda biomes. Align
  the biome data and generator with the intended hostile aquatic design, then
  check water placement separately from the startup warning.
