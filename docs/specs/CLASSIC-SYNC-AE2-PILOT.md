# Classic Sync, AVP, and AE2 pilot

Status: proposed optional integration, not a required AVP dependency or a
save migration. Use isolated development worlds for all of these checks.

## Division of responsibility

- NeoSync owns the classic Shell Constructor, Shell Storage, Treadmill,
  radial selector, and body transfer. For the pilot, NeoSync alone owns
  death recovery: set AVP `[cloning] deathRecovery = false` in the test
  instance's `config/avp-server.toml`. This does not remove AVP pods,
  stop live AVP switching, or migrate parked bodies into NeoSync.
- AVP supplies colony power infrastructure. First verify AVP Forge Energy
  directly powers a NeoSync constructor and a separate branch powers the
  AE2 Energy Acceptor. The acceptor turns FE into AE for the ME network;
  do not route FE to NeoSync via ME cables. Keep the classic treadmill as
  an alternate source.
- AE2 stores materials and crafts ordinary recipe items, such as Sync
  hardware. The staged NeoSync JAR contains standard recipes for the Sync
  Core, Shell Constructor, and Shell Storage. Server-side AE2 execution is
  verified for the Sync Core. Later, consider an owner-controlled staging inventory for supplies and spare
  gear, with no live link into a player or clone inventory. Do not expose
  a pod as shared ME storage or treat a living shell as a crafting output.
- AVP DNA/chitin belongs to AVP bodies today. If we want it on classic
  shells, first find a supported NeoSync extension point and specify
  how it follows one body across switching, death and reconnect. Do not
  copy attributes blindly or make either external mod a hard dependency.

## Compatibility baseline

- AVP's original development pin is NeoForge 21.1.77.
- NeoSync 1.21.1-1.7.8 declares NeoForge `[21.1,22)`.
- AE2 19.2.20 declares NeoForge `[21.1.169,)` and GuideME `[21.1.1,)`.
  GuideME 21.1.22 was selected for the isolated pilot. The repo's pin
  remains unchanged until a loader update is separately approved.

## Acceptance order

1. Start all three mods together in an isolated NeoForge 1.21.1 run.
   Record exact mod versions, dependency integrity and server logs.
2. Start a shell before testing power. The constructor only accepts FE
   while a shell is under construction. Prove nonzero FE moves from AVP
   into the NeoSync constructor and
   separately into the AE2 acceptor. Show shell growth and an online ME
   network; remove each supply in turn and check the intended response.
3. Play Survival with a real client. Enable NeoSync's low-health sampling
   warning in this instance before testing; default sampling can be fatal.
   Compare separate shell loadouts before
   and after switching and reconnect. Test death with `keepInventory`
   on and off, then verify one recovery and no missing or duplicate gear.
   Test a cross-dimension transfer and the fallback when no shell is usable.
4. Encode and execute an ordinary Sync hardware crafting job in AE2 if
   available. If anything moves into or out of shell custody, reject the
   design until ownership and item conservation are demonstrated.

## Verified in the disposable pilot

All 15 required GameTests passed on NeoForge 21.1.169 with AVP, NeoSync,
AE2 and GuideME loaded. The power test started with empty sources and
measured 25,000 FE in the NeoSync constructor and 12,450 AE in an AE2
Energy Cell fed through an adjacent Energy Acceptor, after charging two
separate AVP power cells connected by low-voltage Powerlines. One shared
source charged the constructor only in the first attempt; do not assume
equal delivery from a single shared setup. Do not connect either receiver
directly to AVP high voltage; they do not qualify as high-voltage devices
in AVP's power rules.

The optional fixture is under `tools/avp-sync-compat/java`; it is not
registered by the default AVP smoke runner. The isolated run used the AVP
smoke gate plus this fixture, a temporary NeoForge version override, and
the three verified optional JARs. At the time of that 15-test run, real-client shell switching, completed
shell growth, respawn arbitration, ME terminal operation, and live AE2
autocrafting remain unverified.

Evidence: `build/avp-sync-compat/runs/0391142e-90a5-4a48-ac57-f9fac0731791/evidence.json`.

## Connected client retest

A disposable Survival client completed a shell from AVP power at 102,400 FE.
The new shell was visible in the radial menu before reconnecting, and
selecting it transferred the player into the new body. In the
keepInventory-off case, fall damage returned the player to the original body
with three diamonds and seven XP levels. Both persisted after saving and
reopening the world. Screenshots and the console log were saved. The second
body's item setup was not confirmed, so this is not a complete inventory
conservation check. An unexpected fall interrupted setup for the
keepInventory-on case before the intended handoff. That case is inconclusive.

### keepInventory-on rerun

Verified separately in a new Survival save with NeoSync as the sole recovery
handler and `keepInventory` confirmed true. The original body had three
diamonds and seven XP levels; the new body began empty, then received two
emeralds and three levels. Controlled fall damage triggered the transfer back.
The original body had both stacks, with exactly three diamonds and two
emeralds, and kept its seven levels. A localized item-entity check found no
emerald drop; XP orbs were present at the death site. The two stacks also
persisted after saving and reopening the disposable world. This result is not
a full check of every item category or a separate client–dedicated server test.

Evidence: local `build/avp-sync-compat/keep-on-ae0580eba7574caf99f9fe98c314391a`
(`console.log` and the original in-game screenshots). No changes pushed.

## Follow-up automated verification

16 required GameTests passed, including the completed NeoSync constructor at
102,400 FE and an actual AE2 crafting job requested through the server API.
The ME inventory began with zero Sync Cores and nine recipe ingredients. It
ended with exactly one Sync Core and none of those inputs, while the AVP
power cell supplied 10,240 FE during the job window. That is observed supply
during the window, not a per-core energy cost. This confirms execution but does
not substitute for a graphical Pattern Encoding or ME Terminal walkthrough.

Evidence: `build/avp-sync-compat/runs/a272404b-e960-49e7-8fc5-0dba5dd0253f/evidence.json`.
The reproducible 16-test runner and pinned dependency setup are documented
in [AVP verification](../VERIFICATION.md#optional-classic-sync-and-ae2-baseline).

## Connected Survival and ME acceptance checklist

Use a fresh disposable client world on the verified versions. Keep AVP death
recovery off and the constructor and ME on separate AVP low-voltage branches.

- Record the actual NeoSync config before starting. The staged 1.7.8 fixture
  generated `shellConstructorCapacity = 256000` and
  `shellConstructionSpeed = 2.5`; the implementation divides capacity by
  speed, so that fixture requires 102,400 FE. The earlier 25,000 FE measurement
  proved partial charging, not shell completion. Check for a completed shell.
- Start in Survival with enough effective health for the configured sampling
  damage (20 HP in the staged fixture). Turn on the low-health refusal warning
  for this pilot and record any other config changes. Keep the destination
  Shell Storage continuously and independently powered before the first
  switch and through death and reconnect. The staged fixture accepts redstone
  and allows only 20 unpowered ticks.
- Give the two bodies different named gear and XP. Observe the completed shell
  in the radial selector before any reconnect, switch out and back, and compare
  inventory and XP. Then use an eligible damage source after checking resolved
  NeoSync damage-type tags; a tag may intentionally suppress the handoff.
  Record the destination, inventory counts, XP, drops and reconnect result.
  Test both keepInventory settings in separate disposable runs.
- Start the ME run with zero Sync Cores and put exactly the staged recipe's
  ingredients into ME storage: two daylight detectors, one lapis block, two
  nether quartz, one ender pearl, two emeralds and one redstone block. Encode
  the installed `neosync:sync_core` recipe as a crafting pattern. Insert it
  into a Pattern Provider adjacent to a Molecular Assembler. With a Crafting
  CPU available, request one core from the ME terminal. Check for one returned
  core, exact ingredient debits, and a finished job. To claim sustained
  integration, also observe live AVP input during the job; stored AE alone is
  not proof. Leave player and shell gear outside ME storage.

Sources: [NeoSync release](https://modrinth.com/mod/neosync/version/1.21.1-1.7.8),
[AE2 releases](https://github.com/AppliedEnergistics/Applied-Energistics-2/releases),
[AE2 Energy Acceptor](https://guide.appliedenergistics.org/1.21.1/items-blocks-machines/energy_acceptor/),
[AE2 Pattern Provider](https://guide.appliedenergistics.org/1.21.1/items-blocks-machines/pattern_provider/).
