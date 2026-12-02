# ADR 0009: Give Working Joes a NeoSync-style constructor and AE2 output

Date: 2026-11-30  
Status: Superseded by [0010](0010-built-in-sync-replaces-cloning.md) (2026-12-02): the chamber now builds on AvP's own Sync port, not NeoSync.

## Context and evidence

Darren requested a second constructor that appears when AVP and NeoSync are
installed together and behaves like the player-shell constructor wherever
the rules apply to a Working Joe. He explicitly approved a separate
Joe-specific system if the original player-shell type cannot be used. The
earlier manual-commissioning and live-spawn prototype is superseded.

In the tested NeoSync 1.21.1-1.7.8 JAR (SHA-256
`237f62f8a15f6c2f9721f1e11f069156b374c8d4b6ec81ebc894c648ae6c2505`),
the player Constructor starts with `ShellState.empty(ServerPlayer, BlockPos)`.
Its occupancy check admits one sample at a time, incoming FE advances
normalized progress directly against NeoSync's configured energy requirement,
and a comparator exposes build progress. Its common API does not register a
new non-player shell type. The tested client `ShellModel` can render AVP's
Working Joe humanoid and skin without creating any shell state. See the
[NeoSync project](https://github.com/breakinblocks/NeoSync).

## Decision

Use a distinct two-block Seegson Joe Constructor. Both halves share one
lower block entity, FE input, physical sample and result, and progress signal.
Right-click either half with a Working Joe Fabrication Kit or have an AE2
Pattern Provider insert one. The job starts on admission, not on a second
interaction. The configured NeoSync energy requirement is captured at sample
admission and saved with the job. Incoming FE is credited directly; a cut
cannot advance the build. The client uses NeoSync's actual print/paint
renderer and displays the complete figure until the result is collected.

At completion, exchange the single sample for one standard boxed Working Joe.
Take it with an empty hand or return it through the face shown by the copper
strip to a neighboring item-handler, such as the Pattern Provider. This lets
a real AE2 processing pattern receive its promised result and complete. The
boxed item uses normal AVP deployment to spawn and assign ownership. It
does not contain player shell state, transfer consciousness, draw player
health, or affect inventory, XP, player-shell storage and respawn. The
[Service Pod](0008-physical-joe-service-dock.md) remains a charging device.

Registry IDs are stable, but when NeoSync is missing hide both recipes and
creative entries, deny ordinary placement, and pause saved machines.
NeoSync is not a required AVP dependency; AE2 is optional even when
NeoSync is installed. The two NeoSync access points are isolated: config
lookup at sample admission and optional client rendering. A changed
NeoSync renderer can fall back to status/comparator without losing a job.
If the config lookup is unavailable, use NeoSync's 256,000 FE base value
and emit a warning on lookup failure.

## Alternatives and limits

Replacing NeoSync's original block entity or fabricating a fake ServerPlayer
would risk player shell data and couple AVP to a private implementation.
Having the Joe walk out automatically would look good but cannot satisfy an
AE2 item processing request. A boxed Joe is an actual item, not a token or a
claimed living output. Keeping the kit staged until completion makes the
sample/result exchange part of one block-entity save. It does not make
cross-inventory writes atomic across power loss or a process crash.

The structure and NPC handoff are AVP's, not copies of the player chamber's
door or player-entry mechanics. Comparator follows progress (no separate
player inventory mode). Treadmills use standard FE in principle, but their
real entity-powered cycle with this constructor has not been signed off.
Returning a damaged or destroyed Joe from a unique core remains a separate
proposal.

See the [player instructions](../specs/JOE-SERVICE-POD-PROPOSAL.md) and
[verification runner](../VERIFICATION.md).

