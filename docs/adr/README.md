# AVP Architecture Decision Records

Read this index and the relevant records before changing system boundaries, save
formats, permissions, or major gameplay rules. Use [PORTING.md](../../PORTING.md)
for build and test instructions and [systems integration](../SYSTEMS-INTEGRATION.md)
for experiments, implementation status, and open work.

| Record | Status |
| --- | --- |
| [0001: Make colony systems interact through gameplay](0001-colony-systems.md) | Accepted direction |
| [0002: Expose containment damage through redstone](0002-containment-damage-signal.md) | Implemented locally |
| [0003: Keep clone equipment with its body](0003-powered-cloning-and-recovery.md) | Superseded by 0010 |
| [0004: Prefer Resin Descent XL for automatic hive founding](0004-hive-founding.md) | Implemented locally; gameplay verification pending |
| [0005: Validate gameplay in a disposable NeoForge world](0005-isolated-runtime-validation.md) | Implemented locally |
| [0006: Keep the outage spare with its delivery job](0006-outage-spare-custody.md) | Implemented locally; GameTest coverage |
| [0007: Defer specimen release when all exits are blocked](0007-dont-spawn-specimens-inside-solid-tubes.md) | Implemented locally; GameTest coverage |
| [0008: Keep Working Joe docking separate from shell transfer](0008-physical-joe-service-dock.md) | Implemented locally |
| [0009: Optional NeoSync integration for Working Joes](0009-optional-neosync-working-joe-integration.md) | Superseded by 0010 |
| [0010: Build shells and Joe fabrication on AvP's own Sync port](0010-built-in-sync-replaces-cloning.md) | Accepted; implemented |
| [0011: Let players sync into Working Joes through a Seegson Joe Storage](0011-joe-storage-and-joe-form.md) | Accepted; implemented |
| [0012: Build AvP's own powered Containment Field](0012-containment-field.md) | Accepted; not built |

For the full list of changes known at backfill, see [Known changes](KNOWN-CHANGES.md).

## Maintaining the record

Add the next numbered Markdown file when a choice has lasting consequences.
Record the date, status, context, decision, alternatives, trade-offs, and what
has or has not been validated. Keep options **Proposed** until decided. Darren
retains final approval for significant design changes, destructive changes,
production deployments, and security-sensitive operations. If another decision
replaces an accepted one, link them and mark the older record **Superseded**
rather than rewriting its rationale. Keep routine fixes out of the ADR log.
