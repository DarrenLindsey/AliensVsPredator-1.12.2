# Colony outage v1: containment and manual recovery

**Status:** Local spec. Six design choices agreed with Darren on 2026-11-30.
The Working Joe slice is implemented locally. A controlled feeder-cut-to-repair
GameTest passed; a second GameTest verified a cut by live Drone AI. A normal-client playthrough is pending.

## Problem

Power, containment, Working Joes, and supplies should feel like one AVP colony.
Players need a visible consequence when a feeder is cut, something useful for
a Joe to do, and a way to recover even when automation fails.

## Player experience

A cut isolates the lab feeder. Once the occupied tube loses power and cracks,
a wired comparator triggers the programmed Working Joe. The Joe reports the
crack, fetches exactly one spare powerline from the designated supply chest,
and leaves it in a marked repair chest near the lab. The player installs the
segment to restore power and repairs the tube separately with Industrial Glass.
A working branch outside the cut stays online.

## User stories

1. As a colony builder, I can wire the alarm and assign a Joe without automatic discovery.
2. As an operator, I get an alert for a crack, not a harmless power interruption.
3. As a player, I can retrieve the delivered spare even if I was away during the handoff.
4. As an operator, I know if the spare was delivered or if I need to intervene.
5. As a player, I can still fetch and install a spare without a functioning Joe.
6. As an operator, I can tell restored power apart from repaired containment.

## Decisions

- Use the existing grid, Cryostasis Tube damage output, and programmed Joe.
  Route the comparator line away from the tube so it cannot act as backup power.
  The Joe must observe the healthy low line before a new rising edge.
- Report **delivered** only when the repair chest actually accepts the item.
  Neither a pickup, an attempted insertion, nor an item dropped on the ground
  counts. If the spare is unavailable or the handoff is blocked, report the
  failure. Do not retry automatically. If a spare was picked up, retain it
  for manual recovery rather than fetching a second one. Verify that recovery
  is possible through intended gameplay; do not assume a Joe inventory UI exists.
- A Joe starting with an already-high line does not dispatch on its own.
  Preserve item custody across save/reload; do not silently duplicate work
  or announce success after an interrupted or failed handoff.
- Restoring power stops further thawing of a still-contained specimen, but
  does not clear glass damage. The alarm stays on until glass repair.
  Restoring power or repairing glass does not recapture an escaped specimen.

## Acceptance tests

Run in a disposable NeoForge world. Use a repeatable feeder cut for automated
tests, then run a separate normal-play check for the actual hive sabotage.
Verify player-visible and world-visible outcomes rather than private variables.

| Scenario | Pass condition |
| --- | --- |
| Healthy feeder or short outage | No crack, report, or item move. |
| Isolated feeder cut | Only the lab loses supply. An occupied tube cracks and the comparator rises; the separate branch stays online. |
| Empty tube | Power loss does not trigger the containment crack alarm. |
| Successful delivery | Supply chest loses one matching spare; repair chest gains exactly one. One completion report follows insertion. No second delivery while the wire stays high. |
| Missing spare | Report that the spare is missing; no transfer, success report, or auto-retry. |
| Blocked or full repair chest | Report the failed handoff; the picked-up spare is manually recoverable. No extra withdrawal or false completion. |
| Missing Joe or restart while high | No automatic delivery. Manual pickup and installation still work. A restart during the incident does not duplicate cargo. |
| Power restored before breach | The specimen stays inside, thawing stops, and the alarm stays on until the player repairs the glass. Repair clears the signal. |
| Power remains off through breach | The existing breach behavior releases one specimen. Repair or restored power does not recapture it. |

## Working Joe cargo scope

The first pass is limited to the colony outage pilot. This job handles only
the spare it actually picked up. It must not deliver or remove any cargo
Joe was already carrying, even if it is the same item type. General JOE-SCRIPT
haul, farming, and APOLLO courier behavior are unchanged.

Add a success and a blocked-handoff test with a marked spare already on Joe.
On success the source loses one, the repair chest gains exactly the job spare,
and the older spare stays on Joe. On failure the older spare stays untouched,
the job spare remains recoverable, and Joe does not announce success or retry.

### Manual recovery and reload

- If the repair chest cannot accept the spare, only the owner standing next
  to Joe can use **Recover spare**. Joe gives up only the job's spare; the
  action does not repack Joe or touch his other cargo.
- Reload after pickup and before acceptance does not resume the delivery.
  Joe retains the spare for manual recovery. Test that no second withdrawal
  or completion occurs after reload and that the owner can still recover it.
- Test an adjacent owner, a non-owner, and an owner out of reach. Verify
  that a successful recovery cannot hand over the same spare twice.

See [ADR 0006](../adr/0006-outage-spare-custody.md).

## Out of scope

Automatic colony-wide incident discovery, APOLLO/PneuPost dispatch, automatic
grid or glass repair, clone behavior, and changes to global power or thaw
settings.

## Pilot setup

Load a program with an explicit watch point and two different chest positions.
The watch point must be on the comparator circuit, not the tube itself.

```text
when redstone 10 64 10: repairspare 12 64 10 -> 16 64 10
```

Replace the three positions with the wired watch point, supply chest and
repair chest. Use separate ordinary or trapped chests (not two halves of a double chest), accessible to Joe, and place
a powerline item in the supply chest. Let Joe see the watch point unpowered
first. A high signal on startup does not count as a new crack. Watch for
Joe's report or read the Seegson log. If Joe is holding a spare after a
blocked handoff or interruption, the owner can stand within three blocks and
right-click Joe with an empty main hand, without sneaking, to recover it.
This takes only the job's spare. Joe will not fetch another while holding it.
The player still installs the spare and then repairs the glass separately.

## Evidence and references

[Design notes](../COLONY-OUTAGE-PILOT.md) record the agreed choices.
[ADR 0001](../adr/0001-colony-systems.md) and
[ADR 0002](../adr/0002-containment-damage-signal.md) set the design boundaries.
`feederCutTriggersJoeAndSeparateGlassRepair` uses a charged power cell,
two powerline branches, an occupied tube, a comparator, and a live Working Joe.
A brief cut does not signal damage. A sustained cut only depowers the lab:
the comparator signals the crack and Joe walks one spare to the repair chest.
A test player installs the delivered segment, restoring power without clearing
the crack; using Industrial Glass separately clears the comparator.
Evidence: `build/avp-smoke/3a5b4089-cc29-4dd6-9aa6-f4977c71c3c8/evidence.json`.
`droneSabotageTriggersJoeAndSeparateGlassRepair` uses the same repair chain,
but the sustained feeder cut is made by a spawned Drone using normal AI; the
fixture never removes the cable in that phase. A separate control tube stays
powered. The fixture removes the Drone after the first cut to isolate a single
incident. Evidence: `build/avp-smoke/69a58dee-df0d-468f-8e99-c07861705388/evidence.json`.
`breachReleasesOneSpecimenWithoutRedispatchOrRecapture` verified one live
Ovamorph released into a clear adjacent space, no second Joe delivery across
the crack-to-breach signal rise, and an empty tube after both FE restoration
and glass repair. The first test run caught the old spawn inside the solid
tube; the exit search corrected the open-space case. A separate diagnostic reproduced the fully sealed fallback: the tube released
one Ovamorph inside the solid tube and it died after in-wall damage.
Evidence: `build/avp-smoke/b76ac4d0-c3b3-4378-9bb9-2eb767c43f8c/evidence.json`.
[ADR 0007](../adr/0007-dont-spawn-specimens-inside-solid-tubes.md) replaces
that fallback: blocked exits leave the breached specimen pending and the alarm
high even after power returns. Open an exit before attempting glass repair.
The sealed-breach regression failed before the change and passed after it
(`build/avp-smoke/f660b95f-da93-4dfa-b89f-0436ee2b3754/evidence.json`).
Evidence: `build/avp-smoke/2b268619-0c71-4a8f-a084-b618bf0e4d9b/evidence.json`.
The fixtures do not exercise a real client, natural hive spawning, or repeat
sabotage after repair.
