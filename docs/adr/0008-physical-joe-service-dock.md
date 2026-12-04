# ADR 0008: Keep Working Joe docking separate from shell transfer

Date: 2026-11-30  
Status: Implemented locally; client and multiplayer edge cases pending.

## Context

A Working Joe needs an AVP-powered service point that makes its battery
visible in colony gameplay. NeoSync handles player shells; Joes are NPCs.
Changing existing Joe Chargers into contact-only devices would break nearby
Joe and Power Loader charging on existing builds.

## Decision

Add a separate Joe Service Pod and reuse the low-voltage FE path, energy
buffer, and battery thresholds. Deliver energy to at most one Joe physically
on a berth. Derive occupancy from live geometry on the server. Do not
persist a Joe reservation, transfer ownership, or create another entity in
this slice. Leave existing chargers intact as a separate block.

## Trade-offs

A walk-on berth is simpler to pathfind to and test than an enclosed shell
machine. It advertises occupancy without needing an independent inventory,
a player representation, or a multiblock. Simultaneous arrivals have no
queue reservation; validating obstructed, overlapping, or mutually blocked
approaches remains follow-up work. The separate block allows an opt-in
transition without migrating old pad data.

See the [pod spec](../specs/JOE-SERVICE-POD-PROPOSAL.md) and
[verification runner](../VERIFICATION.md).

