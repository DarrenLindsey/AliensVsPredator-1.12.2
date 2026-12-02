# Working on the AVP port

- Start with [PORTING.md](PORTING.md), the [ADR index](docs/adr/README.md),
  and the relevant spec. Preserve unrelated local edits.
- For coding work, follow the engineering framework: clarify decisions, define
  acceptance and a small slice, reproduce the gap, implement, verify, and review
  against both standards and spec. Save evidence and note remaining limits.
- Use one reviewable change at a time. Verify changed behavior in a disposable
  world; keep tests with fixes and do not weaken assertions just to pass.
- Follow the [AVP verification guide](docs/VERIFICATION.md). Report the exact
  commands, results, and what was not tested. A build or process exit does not
  prove runtime behavior.
- On Darren's dev PC, the shared baseline lives at
  C:/Users/darre/source/Engineering Standards/CODING-STANDARDS.md.
  If that folder is unavailable, these repo-local instructions still apply.
- Darren approves major design, destructive or security-sensitive changes,
  and production deployment. This file does not authorize those actions.
