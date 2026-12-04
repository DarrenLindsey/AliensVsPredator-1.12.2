# 0007: Defer specimen release when all exits are blocked

**Status:** Accepted and locally verified, 2026-11-30.
**Related:** [ADR 0002](0002-containment-damage-signal.md) and [outage spec](../specs/COLONY-OUTAGE-V1.md).

A breach with no clear exit remains shattered and signals comparator 15.
The specimen stays pending until a loaded, collision-free space beside or
above the tube opens. Power restoration does not cancel release or restart
jelly harvesting. Glass repair and sneak-retrieval are refused while release
is pending. After the entity actually spawns, the contents are cleared once.
Glass repair remains a separate action.

The existing block damage and stored item encode the pending state; there is
no new save tag. The blocked tube checks up to five adjacent exits about once
a second instead of forcing chunk loads or spawning inside a wall.

The new GameTest failed on the old behavior, then passed with all 11 required
tests. It verifies comparator output, block-entity data round-trip, restored
power, refused early glass repair, one release, and subsequent glass repair.
A joined graphical client and an actual server restart were not tested.
