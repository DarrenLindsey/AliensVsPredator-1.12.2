# AVP verification

On Windows with Java 21 and the dependencies already cached:

    .\gradlew.bat -I tools/avp-smoke/init.gradle verifyAvpSmokeGate runAvpSmoke jar --offline --console=plain

- The gate checks its own logic with one positive and eight negative controls.
- The NeoForge test run uses a unique disposable world under build/avp-smoke.
  It requires one complete runtime result with exactly sixteen required tests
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
  Shell coverage: the Shell Constructor and Shell Storage place their block
  entities. The Fabrication Chamber builds one boxed Joe for one player
  shell's FE cost across a power cut and save/load, and is craftable and
  listed. Syncing, death resync and client rendering are not GameTested.
  The gate does not verify unscripted hive behavior, production-world
  pathfinding, rendering, modpack compatibility, or deployment.

## Latest run (2026-12-03, port/1.21.1 with the acid breach spill fix)

    .\gradlew.bat -I tools/avp-smoke/init.gradle build verifyAvpSmokeGate runAvpSmoke --console=plain

46 required tests passed on NeoForge 21.1.77 (log SHA-256
`93c648d31e0ff86d8476dbdefcacb61ff6042cc76450969896c29a95ac14980f`), adding
`AcidBreachSmoke.breachWoundSpillsAcid`. A drone wounded by a packmate for its
blood now leaves an acid pool.

## Earlier run (2026-12-03, port/1.21.1 with SOLID, Field Boots and the doorway)

    .\gradlew.bat -I tools/avp-smoke/init.gradle build verifyAvpSmokeGate runAvpSmoke --console=plain

45 required tests passed on NeoForge 21.1.77 (log SHA-256
`767a7d6797a1c8450b2171c9fefd3f07b026b434d6c4979323b9d0573f55faed`), adding four
`ContainmentFieldSmoke` tests for the SOLID setting, Field Boots and the
three-punch doorway. The fake owner player is shared between parallel tests,
so each test moves it into place just before checking.

## Earlier run (2026-12-03, port/1.21.1 with the Containment Field)

    .\gradlew.bat -I tools/avp-smoke/init.gradle build verifyAvpSmokeGate runAvpSmoke --console=plain

41 required tests passed on NeoForge 21.1.77 (log SHA-256
`ceb30e7e0f8218a59e056fc7705809dda40908abd61b8377862d446c6803861c`). This
adds the ten `ContainmentFieldSmoke` tests and the two `JoeFieldScriptSmoke`
tests (ADR 0012). Note: in these tests `GameTestHelper.relativePos` returned
mirrored coordinates, so the field tests compare world positions.

## Previous run (2026-12-02, port/1.21.1 with the JOE-SCRIPT tests added)

    .\gradlew.bat -I tools/avp-smoke/init.gradle build verifyAvpSmokeGate runAvpSmoke --console=plain

30 required tests passed on NeoForge 21.1.77 (log SHA-256
`75d4db28126d5b6765cf1d4b4382969521be094cbd97463876fb9c7b11fd21d4`), including
`JOE_FABRICATION: one kit, 24000 FE`, the Joe Storage tests in
`JoeStorageSmoke` (ADR 0011), and the eight `JoeScriptSmoke` tests that pin
how JOE-SCRIPT programs behave before the interpreter leaves
`WorkingJoeEntity`. A clean build's jar contained no test
classes or fixtures. Earlier NeoSync/AE2 evidence is on branch
`wip/joe-neosync-snapshot`; the AE2 Pattern Provider job has not been
repeated since the chamber moved to the built-in Sync.

## Final client sign-off

Use the [deferred colony outage client checklist](COLONY-OUTAGE-FINAL-PLAYTEST.md).

For connected-player shell acceptance, use the checklist in [SYNC.md](SYNC.md#verification-status).

## Known failure to prevent

One prior Minecraft run logged a startup error but returned success through
Gradle. Use the runtime summary, not just the launcher status. If a check
fails, report what was observed, fix or explain the cause, and rerun the exact
check. Capture a regression guard when the failure is repeatable.
