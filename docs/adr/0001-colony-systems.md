# 0001: Make colony systems interact through gameplay

**Date:** 2026-11-30  
**Status:** Accepted direction

## Context

The port is an expanded Aliens vs. Predator mod. Darren wants systems to depend
on one another in play so the world feels like AVP, rather than a catalog of
unrelated machines and mobs.

## Decision

Connect systems through visible consequences: power and containment failures
create incidents; Working Joes and logistics help players respond. Build and
verify one facility incident at a time. Prefer existing in-world interfaces
(power, redstone and item transfers) over adding a global coordinator up front.
Keep manual recovery available so a single failure does not make the colony
impossible to recover.

## Alternatives and trade-offs

- Independent features are easier to test in isolation but do not create a
  connected colony.
- Hard dependencies everywhere make failures dramatic but can trap players in
  unrecoverable loops. Explicit interfaces trade some setup for clear causes
  and more opportunities to automate or troubleshoot.

## Validation

The initial implemented link is [ADR 0002](0002-containment-damage-signal.md).
The proposed pilot is one feeder outage that affects containment, gets reported
by a Joe, and leads to a spare delivery and player repair. The full incident is
not implemented or verified end to end. Track it in
[systems integration](../SYSTEMS-INTEGRATION.md).
