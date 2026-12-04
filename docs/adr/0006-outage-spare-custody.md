# 0006: Keep the outage spare with its delivery job

**Status:** Implemented locally; automated GameTests passed. Controlled cut and live Drone sabotage passed in GameTests; real-client playthrough pending.
**Related:** [ADR 0001](0001-colony-systems.md),
[ADR 0002](0002-containment-damage-signal.md),
and the [outage spec](../specs/COLONY-OUTAGE-V1.md).

## Decision

Scope this change to the colony outage pilot. Joe handles exactly the item
picked up for this job without loading or unloading pre-existing cargo.
A delivery is complete only when the repair chest accepts the spare.

For a blocked delivery, the owner can use a dedicated **Recover spare**
action while next to Joe. This returns only the held spare without packing
up the Joe. After a world reload between pickup and acceptance, Joe
keeps the spare for manual recovery rather than resuming the delivery.

## Trade-offs

Reusing the general haul operation as-is could unload older matching cargo.
A pilot-only change keeps that operation, farming, and APOLLO unchanged.
Resuming a delivery transparently after reload would be more convenient, but
would add replay and reconciliation rules to a pilot intended to have manual
fallback. The pilot uses a direct redstone handler and an empty-main-hand action when Joe has a recoverable spare.

## Verification

Use a marked older spare already on Joe, and check source, Joe, destination,
and the report. Test blocked delivery, adjacent owner recovery, disallowed
recovery, and reload after pickup. Confirm the older spare is untouched,
the job spare is neither lost nor duplicated, and there is no false
completion or automatic second pickup.
