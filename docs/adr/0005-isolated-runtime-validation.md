# 0005: Validate gameplay in a disposable NeoForge world

**Status:** Implemented locally  
**Recorded:** 2026-11-30

## Context and decision

A successful compile or Gradle exit does not prove Minecraft loaded or tests
ran. The Minecraft launcher once exited zero after logging a startup failure.
Use the opt-in GameTest runner, a new world under build output, and the
Minecraft test summary as evidence. Exclude fixtures from the distributable
JAR. Keep client rendering and CurseForge compatibility separate.

## Trade-offs and evidence

Headless tests are repeatable without touching a player's world, but do not
replace client playthroughs or a real multiplayer lifecycle test. At backfill,
the last run passed four required tests: Clone Vat block-entity placement,
Working Joe argument parsing, single-count interaction inventory return, and
Cryostasis Tube comparator response. Verified no fixtures in the JAR.

See [PORTING.md](../../PORTING.md) for the runner and
[known changes](KNOWN-CHANGES.md) for what was not tested.
