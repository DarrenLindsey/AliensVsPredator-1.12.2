# Colony outage: final client acceptance test

**Status: deferred for final sign-off.** The dev client started and accepted the
temporary data pack, but no graphical or audio acceptance result was recorded.
The 11 passing server GameTests are prerequisites, not a client pass.

## Repeatable setup

- Use Minecraft 1.21.1, NeoForge 21.1.77, and the exact AVP build under review.
  Start a fresh, isolated client world, not a player save. Record the JAR hash,
  build revision, client settings, and any resource packs. Turn on subtitles.
- Follow the [pilot setup](specs/COLONY-OUTAGE-V1.md#pilot-setup). Place a Power
  Cell, lab branch with an occupied tube, separately powered control load,
  comparator with a visible lamp facing away from the tube, Joe, a stocked
  supply chest, and an empty repair chest. Arm it with the watch line low.
- Use Creative only for setup; use Survival for interactions that must consume
  or retain an item. Repeat from a fresh copy for each branch below.

## Acceptance checks

| Check | Pass condition |
| --- | --- |
| Intact and crack | Observe the specimen through the intact glass. Cut only the feeder. No alert for an interruption that ends before the crack. With a sustained cut, compare intact and cracked art from the same angle; glass-hit sound/subtitle occurs once. The comparator lamp lights and the untouched branch stays powered. |
| Joe handoff | Observe Joe move to each chest and the owner-facing report. Supply loses one, repair gains one, and Joe announces completion once, after the handoff. |
| Restore before breach | Install the delivered spare. The tube powers up and the specimen remains; the crack and lit alarm lamp stay. One Industrial Glass repairs the appearance and clears the lamp. |
| Sealed breach | Block all release spaces, including above; use transparent full blocks where possible. Let the retained specimen reach breach. Compare crack and shattered art and check the separate shatter sound/subtitle. Restore FE while still sealed. The lamp stays on. Attempt Industrial Glass in Survival: the item count does not change, the glass remains shattered, and the clear-exit message is readable. |
| Release and repair | Open one exit and observe exactly one specimen appear in the world. From the same viewpoint, verify the in-tube specimen disappears without reopening the world. Joe does not deliver again. Apply one Industrial Glass: the repaired appearance returns, the lamp clears, and the specimen is not recaptured. |

Record **Pass / Fail / Not observed** per row. Capture matching before/after
screenshots and, if possible, a short clip or subtitles for the audio cues.
Keep the redstone lamp observation separate from sound verification. Client
startup alone does not pass any row.
