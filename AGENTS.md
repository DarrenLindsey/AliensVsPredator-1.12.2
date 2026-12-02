# Agent brief: AliensVsPredator 1.21.1 port

NeoForge 21.1.77, Minecraft 1.21.1, Java 21. Work on branch `port/1.21.1`.

## Read when the task calls for it
- `CONTEXT.md`: the project glossary. Use its terms in code, comments, commits and docs; it lists words to avoid.
- `PORTING.md`: what's ported, how systems behave, the build steps and settings.
- `docs/XENO-GENETICS.md`: the lab, bonded Xenos, the Queen Containment Cell and the Bio-Reactor.
- `docs/JOE-SCRIPT.md`: the Working Joe language, terminal and couriers.
- AI-coding vocabulary (handoff, compaction, automated check, spec, ticket...): The AI Coding Dictionary,
  https://github.com/mattpocock/dictionary-of-ai-coding

## Licensed code inside this repo
- `ichunutil/`: iChunUtil by iChun (LGPL-3.0), bundled as its own mod (jar-in-jar). Change it only as its README allows.
- `src/main/java/org/avp/sync/` and `textures/sync/`: the Sync port (LGPL-3.0, derived from iChun's Sync). Keep the
  licence header on every file; new files there get the same header.

## Conventions
- Register everything through the DeferredRegisters in `org.avp.registry`.
- Every server setting goes in `AvpConfig.SERVER` with `avp.configuration.<name>` and `.tooltip` keys in `en_us.json`.
- Allman braces, 4-space indent; import classes rather than writing fully qualified names inline.
- A change that alters documented behaviour updates the doc in the same commit, and says so in the commit message.

## Automated checks
- Must compile: `./gradlew build` (or `javac` against the NeoForge jar with every source file).
- Nothing is verified in game until the user runs the client; say what you couldn't test.
