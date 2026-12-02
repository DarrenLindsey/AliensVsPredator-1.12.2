# Agent brief: AliensVsPredator 1.21.1 port

NeoForge 21.1.77, Minecraft 1.21.1, Java 21. Work on branch `port/1.21.1`. Darren approves major design,
destructive or security-sensitive changes, and production deployment; this file does not authorize those.

## Read first
- `PORTING.md`: build steps, layout, settings, and a table of every system guide.
- `docs/adr/README.md`: the architecture decisions. Read the relevant record before changing system boundaries,
  save formats, permissions, or major gameplay rules; supersede a record rather than rewriting it.
- `CONTEXT.md`: the project glossary. Use its terms in code, comments, commits and docs; it lists words to avoid.
- The guide for the system you're touching: `docs/SYNC.md`, `docs/HIVES.md`, `docs/XENO-GENETICS.md`,
  `docs/JOE-SCRIPT.md`, or a spec under `docs/specs/`.
- On Darren's dev PC the shared baseline is `C:/Users/darre/source/Engineering Standards/CODING-STANDARDS.md`.
  If it's unavailable, this file still applies.
- AI-coding vocabulary (handoff, compaction, automated check, spec, ticket...): The AI Coding Dictionary,
  https://github.com/mattpocock/dictionary-of-ai-coding

## Licensed code inside this repo
- `ichunutil/`: iChunUtil by iChun (LGPL-3.0), bundled as its own mod (jar-in-jar). Change it only as its README
  allows, and record the change there.
- `src/main/java/org/avp/sync/` and `textures/sync/`: the Sync port (LGPL-3.0, derived from iChun's Sync). Keep the
  licence header on every file; new files there get the same header.

## Conventions
- Register everything through the DeferredRegisters in `org.avp.registry`.
- Every server setting goes in `AvpConfig.SERVER` with `avp.configuration.<name>` and `.tooltip` keys in `en_us.json`.
- Allman braces, 4-space indent; import classes rather than writing fully qualified names inline.
- One reviewable change at a time. Preserve unrelated local edits.
- A change that alters documented behaviour updates the doc in the same commit, and says so in the commit message.

## Verifying
- Must compile: `./gradlew build`.
- GameTests: follow `docs/VERIFICATION.md`. Keep tests with fixes and don't weaken assertions to make them pass.
  A build or a process exit is not runtime proof.
- Nothing is verified in game until the user runs the client. Report the exact commands, the results, and what you
  couldn't test.
