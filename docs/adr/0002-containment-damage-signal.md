# 0002: Expose containment damage through redstone

**Date:** 2026-11-30  
**Status:** Implemented locally; controlled incident verified  
**Related:** [ADR 0001](0001-colony-systems.md)

## Decision

A Cryostasis Tube exposes comparator levels 0 (intact), 7 (cracked), and 15
(breached). The signal describes damage, not current power. Restoring power
does not repair the glass. Repair clears the damage. A Working Joe can watch
a separate powered block through its existing rising-edge redstone handler.

## Alternatives and trade-offs

Directly broadcasting to every Joe or adding a new network event would reduce
wiring, but would need ownership, routing, and duplicate-notification rules.
A comparator works with existing automation. A simple rising-edge watcher
cannot distinguish crack from breach once the line is already high, and a Joe
starting after the signal goes high may not report it. Route the output away
from the tube; feeding it back can power the tube with the default settings.

## Evidence

In a disposable NeoForge world, a comparator picked up the cracked state; the
test also checked intact/empty output and the breached-state value. The offline
four-test baseline passed. A later [controlled incident test](../specs/COLONY-OUTAGE-V1.md#evidence-and-references)
verified the physical feeder cut, comparator signal, Joe delivery and manual
repair in one sequence. A follow-up GameTest also verified the cut by live Drone AI. A normal-client playthrough remains separate.
