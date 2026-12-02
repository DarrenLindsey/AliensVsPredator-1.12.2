# AVP verification

On Windows with Java 21 and the dependencies already cached:

    .\gradlew.bat -I tools/avp-smoke/init.gradle verifyAvpSmokeGate runAvpSmoke jar --offline --console=plain

- The gate checks its own logic with one positive and eight negative controls.
- The NeoForge test run uses a unique disposable world under build/avp-smoke.
  It requires one complete runtime result with exactly nineteen required tests
  passing; if intentionally adding a required test, update the count in the
  runner. A matching count does not verify test identities or assertions.
- The runner prints the Minecraft log path and writes evidence.json beside the
  logs directory, recording the count and log SHA-256 only after the guard
  passes. Keep the JSON and its corresponding log together.
- Review the diff and run targeted tests for the behavior changed. This gate
  covers Joe's chest handoff, serialized reload, and a short walking route in
  three feeder-cut-to-repair scenarios: a controlled cut, a cut by a live
  Drone's normal sabotage AI, and a sustained cut through specimen release.
  The Service Pod coverage includes physical docking, FE cut and restore,
  departing to resume work, and a legacy proximity-charging control.
  Clone coverage includes powered growth, independent live loadouts, and
  recovery after vanilla's player-copy step with keepInventory on and off.
  The recovery fixtures verify same-dimension shell selection, blocked exits,
  no-shell fallback, gear/XP conservation, overflow, and DNA-grown chitin.
  They do not run a connected player's death/respawn event or client sync.
  The gate does not verify unscripted hive behavior, production-world
  pathfinding, rendering, modpack compatibility, or deployment.

## Optional Classic Sync and AE2 baseline

This profile adds three tests without adding production dependencies or changing
the default NeoForge pin. Use Java 21. Download and stage these exact jars in
`build/avp-sync-compat/deps` (or pass `-PavpSyncDeps=<directory>`):

- [NeoSync 1.21.1-1.7.8](https://modrinth.com/mod/neosync/version/1.21.1-1.7.8)
- [AE2 19.2.20](https://github.com/AppliedEnergistics/Applied-Energistics-2/releases/tag/neoforge/v19.2.20)
- [GuideME](https://modrinth.com/mod/guideme/versions), file `guideme-21.1.22.jar`

Run from the repository root in PowerShell:

    .\gradlew.bat -I tools/avp-smoke/init.gradle -PavpSyncCompat '-Pneo_version=21.1.169' verifyAvpSmokeGate runAvpSmoke jar --offline --console=plain

Omit `--offline` only when the Gradle/NeoForge dependencies still need to be
cached. The runner verifies the three SHA-512 hashes before staging only
those jars. It creates the isolated config itself and uses a new world
under `build/avp-sync-compat/compile/avp-smoke`. No prior run is required.
The 22-test profile requires player shell completion, Sync Core crafting,
Joe fabrication and AE2 Joe processing markers, not only a test count. Its evidence JSON records the loader and
optional jar names. This is not the graphical ME terminal or production-world
acceptance test. See the [pilot spec](specs/CLASSIC-SYNC-AE2-PILOT.md).

## Seegson Joe Constructor evidence (2026-11-30)

- Base profile: 19 required tests passed, stock NeoForge 21.1.77 with
  NeoSync absent. Run `24e96f2f-e13a-4223-970e-9e63d2afad83`, log SHA-256
  `5309eb1ac4c1ac60cf8a5129143b4e2182ffb15ccc0fccc2345cd31b7df7f17e`.
- Combined profile: 22 required tests passed, NeoForge 21.1.169 with the
  pinned optional stack. Run `eca0c8ad-e11b-4bac-b91a-03b8c66c1dbb`, log
  SHA-256 `67455330689e02dc9cf27fee35b384fe947a05ae2068dd4b36afe24c66344db7`.
  Both halves shared one machine. A 12,800 FE partial charge produced
  12.5% of a 102,400 FE build, paused on outage and survived block-entity
  save/load. The ready box also survived serialization. Breaking the upper
  half returned one chamber and its one in-progress sample.
  An actual AE2 Processing Pattern, Pattern Provider, CPU and drive
  consumed one sample and received exactly one boxed Joe. That run drew
  102,400 FE into the separate constructor feeder. No NPC was spawned.
- The first red run failed on “Inserting a kit must start construction
  without a manual click.” Later runs exposed an unrelated existing docking
  GameTest isolation issue: a Joe could see the world-wide powered charger
  index before its own pad had power. The harness now precharges its own
  pad through the real FE feeder before spawning the same low-battery Joe.
- Integrated client: `build/avp-client-qa/joe-classic-96807f2feefe48519dd09cc914bbefa8`
  (log SHA-256 `9ce435d72814250c2fafc52180812e7378c580ac5d0c3a5d906cc4e66377be38`).
  Used the kit on the upper half; the NeoSync mesh stayed at 37.5% for
  65 ticks during a cut. It resumed into the paint pass and stayed
  visible at 100% until manually collected as one boxed Joe. This
  client fixture did not request the Joe from a graphical ME terminal;
  the dedicated test verifies the real AE2 job at the crafting service.
- Not covered: hard-crash consistency of output across storage chunks,
  a real treadmill as the power source, and a fresh full world restart
  rather than block-entity serialization. The player-specific NeoSync
  door, shell switching, and inventory comparator mode are not part of
  the Joe Constructor.

## Final client sign-off

Use the [deferred colony outage client checklist](COLONY-OUTAGE-FINAL-PLAYTEST.md).

For connected-player clone acceptance, use two disposable Survival worlds
with the same setup: a bed at the normal respawn point, two owned shells with
different gear, and separately identifiable carried gear and XP. Take an
inventory snapshot before each death.

1. With `keepInventory false`, die near the closer shell. Confirm the respawn
   is at that shell and only its gear is equipped. Check that the old gear
   remains at the death location instead of following the player.
2. With `keepInventory true`, block the closer shell, fill the farther shell's
   main inventory, and leave one unit of room in a stack. Retain four matching
   items on death. Verify that the player wakes at the farther shell, one item
   merges and three drop at the exit; the closer shell remains intact.
3. Block every eligible exit (or consume all shells) before a repeat death.
   Verify the normal bed respawn, with inventory governed only by vanilla.
4. In successful cases, open the client inventory and check the selected
   hotbar slot, gear, XP and chitin bonus before and after reconnecting. Save
   the run's game log, screenshots and observed counts before signing off.

## Known failure to prevent

One prior Minecraft run logged a startup error but returned success through
Gradle. Use the runtime summary, not just the launcher status. If a check
fails, report what was observed, fix or explain the cause, and rerun the exact
check. Capture a regression guard when the failure is repeatable.
