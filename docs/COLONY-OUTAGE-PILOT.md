# Colony outage pilot: design notes

Status: both rounds agreed; see the [local v1 spec](specs/COLONY-OUTAGE-V1.md).
These notes record design choices, not gameplay results.

## Agreed with Darren (2026-11-30)

1. Alert when a power-deprived, occupied Cryostasis Tube first cracks,
   not on power loss alone.
2. Use a wired comparator and a programmed Working Joe in the first
   playable slice; do not add automatic colony-wide discovery.
3. Have the Joe fetch one spare powerline from a designated chest for
   the player to install. Manual pickup and repair remain possible.
   APOLLO and PneuPost are not required in this slice.
4. Deliver exactly one spare to a marked repair chest near the lab. Report
   delivery only after the chest accepts it.
5. Report missing stock or blocked handoff without automatic retry. A spare
   already picked up remains available for manual recovery. Starting a Joe
   while the alarm is already high does not dispatch it automatically.
6. Restored feeder power stops further thawing if the specimen is still
   contained. Only repairing the glass clears the damage alarm.

These choices apply to this pilot, not every future colony. See
[ADR 0001](adr/0001-colony-systems.md) for project direction and
[ADR 0002](adr/0002-containment-damage-signal.md) for the damage signal.
The existing comparator passed a local GameTest; the full incident has
not been exercised. See [systems integration](SYSTEMS-INTEGRATION.md).
