# Porting AliensVsPredator to Minecraft 1.21.1 (NeoForge)

This branch (`port/1.21.1`) is a rebuild of the mod on NeoForge 1.21.1.
The original 1.12.2 code is kept in `legacy-1.12.2/` as a reference - it is **not** compiled.

## How to build and test

You need **Java 21** (Gradle can download it for you) and an internet connection the first time.

```
git fetch
git checkout port/1.21.1
./gradlew runClient        # Windows: gradlew.bat runClient
```

The first run downloads Minecraft and NeoForge, which takes a while.
When the game opens, make a Creative world and look for the **AvP:** creative tabs.

To build a jar you can drop into a normal `mods` folder: `./gradlew build` → `build/libs/`.

If something fails, copy the **first** error from the console (or `run/logs/latest.log`).

## Layout

| Path | What it is |
|---|---|
| `src/main/java/org/avp/AliensVsPredator.java` | Mod entry point |
| `src/main/java/org/avp/registry/` | Blocks, items and creative tabs |
| `src/main/resources/assets/avp/` | Textures, models, blockstates, `lang/en_us.json` |
| `src/main/resources/data/` | Loot tables (block drops), tool tags, item tags |
| `src/main/templates/META-INF/neoforge.mods.toml` | Mod info shown in the Mods screen (filled in from `gradle.properties`) |
| `tools/port_simple.py` | Script that converted the simple blocks/items from `legacy-1.12.2/` |
| `PORTING-skipped.txt` | Simple-looking items the script couldn't convert (3D-rendered or special) |
| `PORTING-skipped-recipes.txt` | Old recipes waiting for an item that isn't ported yet |

## Progress

- [x] Step 1 - Project skeleton that builds and loads
- [x] Step 2a - Simple decorative blocks (73) and simple items/foods (28)
- [x] Step 2b - Stairs (5), slabs (5), ores with special drops (silicon, monazite, cobalt)
- [x] Step 2c - Recipes: 45 crafting + 9 smelting/blasting/smoking/campfire (`tools/port_step2.py`)
- [x] Batch A - Natural blocks: dirt, grass, logs, leaves, tendons, sapling, stalagmite, wheat grass
- [x] Batch B - Decorative 3D blocks: skulls, biomasks, heads, ferns, slopes/corners/ridges/pyramids
      (+ `tools/convert_models.py`, which converts all 99 old box models)
- [x] Batch C1 - Lockers, gun locker, supply crates (64-slot menus, hopper/AE2/Create item access)
- [x] Batch C2a - Light panel, fluorescent light (CCFL), cryostasis tube, ampule; FE power + redstone
- [x] Batch C2b part 1 - Medpod (walk in, heals while closed and powered)
- [x] Batch C2b part 2 - Blast doors (4x3 and Sevastopol 2x3): power, passwords, Security Tuner
      admin screen and binding, Auto-Lock, Maintenance Jack prying; network payloads in org.avp.network
- [ ] Cryostasis tube contents (creature in stasis, cracking when unpowered), temple spawner (with creatures)
- [x] Batch D1 - Power network (first pass, plain FE): powerlines, solar panel, Universal Generator
      (burns fuel), Repulsion Generator (neodymium magnets), transformer + step-down, power cell,
      redstone sensor (powerline switch) / emitter, satellite dish, tesla coil (strikes hostiles)
- [x] Batch D2 - Assembler: 1.12.2 schematics are now data-pack recipes (`data/avp/recipe/assembly/*.json`,
      type `avp:assembly`), built from your inventory, uses FE. Terminal shows its power network.
      New parts: processor, LED display, SSD, lithium ingot (reacts with water) + lore parts:
      servo motor, motion sensor array, hypersleep coolant.
- [x] Batch D2b - Sentry turret (UA 571-C style): FE, Sentry Ammo Boxes (hopper-loadable), upgrades
      (processor = faster turning, sensor array = range, LED display = round counter), IFF target
      categories, owner/team never targeted, laser sight and tracers. Entity tags avp:xenomorphs and
      avp:predators are empty until the creatures are ported.
- [ ] Later: network rack (with the Working Joe network), stasis mechanism (with creatures),
      schematics still waiting for their items (guns, armour, Predator gear - listed by tools/port_batch_d.py)
- [~] Batch D3 - Make the power system unique and robust (see "Planned: power system" below)
  - Done (pass 1): line capacity per network (config `powerlineCapacity`); overloads spark, arc (electric damage) and can burn out a line section;
    Circuit Breaker block (trips on overload instead, use to reset, redstone holds open); terminal shows line load and overload;
    Xenomorphs tear out powerlines ("they cut the power", config `xenosCutPower`); brownout flicker on lights low on power;
    Compact Fusion Reactor (lithium fuel, 2048 FE/t, heats up when its power has nowhere to go, meltdown at 100% or self-scram via config, redstone scram, hopper-fed).
  - Done (pass 2): voltage tiers. A line fed by a step-up transformer's front is HIGH voltage: x4 capacity (`highVoltageMultiplier`), no loss,
    but only transformers and power cells can draw from it - other devices spark and refuse it (`highVoltageBurnsDevices` breaks them).
    Low-voltage lines lose 2% per 16 cables (`lowVoltageLossPer16`, max 50%). Terminal shows the tier and loss. transformerRate default 16384.
  - Done (pass 3): Atmosphere Processor (Hadley's Hope): draws 1024 FE/t (`processorPower`), may sit on high voltage, makes air breathable
    within 64 blocks (`processorRadius`); needs water touching it as coolant or it heats up and explodes at 100% (`processorMeltdown`).
    Acheron air is unbreathable (`acheronUnbreathable`): air runs out in ~15 s then drowning damage, unless sealed suit / biomask / processor.
  - Still to do: Seegson vs W-Y tiers, corporate grid lock, emergency backup cells, Tesla-powered CCFL.
- [x] Batch E - Black goo fluid (E1: bucket, mutations, phials, leaking ampules), Varda / Acheron dimensions and portals
      (E2: tools/port_dimensions.py - data-driven: overworld-shaped terrain in unistone/unidirt; Varda forest/badlands
      with unidentified trees, ferns, stalagmites, black goo lakes, yellow water, Varda wildlife; Acheron always night,
      barren, Xenomorph-infested; portals (Assembler, Engineer tech) build a return portal beside you).
      Not ported: the mist fluid (unused in 1.12.2), the Paradise dimension (never finished in 1.12.2).
- [x] Hive resin, supply crate parachute drop (with the creatures/entities)
- [x] Ore generation: bauxite, copper, silicon, monazite (overworld), lithium (oceans/beaches/rivers),
      cobalt (jungles), each with a new deepslate version. Data-driven (data/avp/worldgen +
      neoforge/biome_modifier, made by tools/port_worldgen.py), on/off per ore in avp-common.toml.
- [x] Step 3 (part 1) - Facehugger end to end (template for the rest): entity + AI (leap, wall
      climbing), face attach + embryo (data attachment, saved on the host), helmet acid, acid blood,
      medpod surgery, animated model, renderer, first-person overlay, sounds, spawn egg, loot,
      natural spawning (biome modifier + avp-common.toml), tags avp:cannot_host / avp:facehugger_proof
- [x] Step 3 (part 2) - Chestburster (bursts from the embryo, flees, eats jelly, will mature into the Drone)
      and Ovamorph (egg: opens near hosts, releases a facehugger). XenomorphEntity base class (jelly, maturing).
      Facehugger attaches with a synced "host" id instead of vanilla riding (riding didn't reach the client).
- [x] Drone: adult Xenomorph AI (hunts players/animals, spares embryo hosts, calls others when hit),
      wall climbing, acid blood (splash + weapon damage), 1.12.2 animation, natural spawning,
      "Film-Accurate Sizes" option (SCALE attribute), matures into the Warrior with royal jelly.
- [x] Xenomorph hunger meter and film-style behaviour (org.avp.entity.xenomorph.XenoBrain): senses
      (sight + hearing, sneaking, locker hiding), investigating, stalking/flanking, retreat + regeneration,
      learning turret positions, fire avoidance, lurking in the dark, smashing lights and wooden doors.
- [x] Every other creature, from a catalog (org.avp.entity.creature.Creatures: 1.12.2 stats/size/model/
      texture/scale + abilities) with one class per family and a generic name-based animator/renderer:
  - Xenomorphs: Warrior, Praetorian (guards the Queen), Queen/Matriarch (boss bar, lays eggs when fed,
    calls the hive when hurt, one per hive), Crusher (charge), Spitter (acid spit), Boiler (swells and
    bursts), Runner Drone/Warrior, Nauticomorph/Belugamorph (aquatic), Predalien (implanting bite),
    Ultramorph, Bat Xenomorph/Dracomorph (flying), Pantheramorph, Myceliomorph, Deacon -> Adult Deacon.
    Growth: Drone -> Warrior -> Praetorian -> (royal jelly) Queen; Runner Drone -> Runner Warrior -> Crusher.
  - Chestburster variants (Queen, Predalien, Runner, Beluga, Draco); host DNA decides the embryo
    (EmbryoKinds: creeper -> Boiler, llama/witch -> Spitter, cow/pig/... -> Runner, Yautja -> Predalien,
    Engineer -> Ultramorph, bat, ocelot, squid, dolphin, mooshroom, Ender Dragon...).
  - Royal Facehugger (Queen embryo), Octohugger, Trilobite (Deacon embryo); Draco and Giger eggs.
  - Yautja Warrior (honour code, cloak, plasma caster, wrist blades, retreats to heal) and Berserker.
  - Colonial Marine / Combat Synthetic (allied to players, pulse rifle bursts, fall in with players).
  - Engineer / Space Jockey (neutral until struck, hunt Xenomorphs that come close).
  - Wildlife: Goo Mutant, Babyhead, Aethon (flying boss), Scelemur, Ursuidae, Deacon Shark,
    Hammerpede (venom), Mutant Yautja, Predator Hound (hunts Xenomorphs).
- [x] Hives (org.avp.world.hive, entity/xenomorph/HiveGoals): one hive per "Hive Spacing" (256); a Royal Drone
      (hatched from a royal founding egg hidden in some villages, see villageRoyalEggChance) with no hive in range claims the spot and digs a straight vertical shaft toward deepslate,
      hollows out a chamber and founds the hive; members join the hive whose area they're in and drift
      home when idle. Drones coat the hive in resin from the core outwards (natural_resin: the block
      underneath still shows, comes back when scraped off; burns; natural ground only unless configured).
      Drones subdue animals/villagers, carry them home and cocoon them (hosts in the Queen's chamber while she
      lives, else the hatchery); the Queen lays at the rear of her egg sac, never more than 3 lying there, and only when she is her hive's Queen,
      settled in a finished Queen's chamber with the sac deployed, and the hive is under its population cap;
      worker Drones carry the eggs to cocooned hosts or set them out around her chamber; hive Drones forage
      (hunt hosts/food for the hive even when full) while it's short; debug labels show the running goal;
      cocoons turn into eggs over time (eggmorphing). A Queen's hive grows to the full radius, a queenless
      one stays a small nest. Royal succession: a queenless hive picks its biggest royal-line member as
      heir and feeds it royal jelly from every kill until it becomes a Queen. Breaking resin, hurting
      eggs or cutting a cocoon free (sneak-use, empty hand) alerts the hive.
      Players can be captured and cocooned too (held on the wall, mash sneak to struggle free, a friend can
      cut them free); the larder: non-host prey is cocooned as food and hungry members feed on it.
      Rooms (world/hive/HivePlanner): hives grow like an ant colony - when needed, a room is planned within
      reach and the Drones dig a gallery to it and hollow it out together: Queen's chamber (enlarged when a
      Queen arrives), hatchery (cocooned hosts + eggs; another when full), larder, midden (remains of meals:
      bone blocks, skulls), guard post (Warriors/Praetorians gather, towards the entrance), crawlways (1-high
      ambush tunnels), natural caves broken into are taken over. Resin columns in the chambers. Max 6 rooms
      with a Queen (2 without), a dug-block cap, never digs next to water/lava. Founding: an urge - the
      digger ignores prey and hunger; the shaft, rim and chamber are built quickly on a shared per-tick budget
      (foundingDigSpeed, default 3x); if it dies the nearest Drone takes over at once. An ordinary founder becomes the hive's first Builder; a Royal Drone founder stays a Drone and becomes the heir.
      Castes (once founded the hive keeps fixed numbers; a worker Drone changes into one when it's short):
      Builder Drone (2: stocky, slow, armoured; hivestone) and Coater Drone (2: lean, quick; climbs walls and
      ceilings spraying resin, big caves first). They don't mature further; the rest are workers. Resin creep: resin in a living
      hive slowly spreads to neighbouring surfaces. Captured caves are measured (flood fill) and claimed whole.
      Leaks: hive members watch for water/lava next to the hive's open space (and around every block dug);
      the nearest free Drone drops its job and seals it with hivestone from a safe distance: waterfalls and
      springs are filled up to their source (a hivestone pillar), lakes get a hivestone skin. Currents don't
      push Xenomorphs.
- [ ] Hive tuning (later): from play-testing (digging pace, worker count vs castes, room layouts). Hive pass 2 itself is done: see "Hive pass 2 (Codex, Nov 2026)" below.
      Fixed: a Drone carrying a captured mob stood still (the passenger was steering it, like a chicken jockey).
      Builder Drones: lay hivestone (new block) over holes in room floors, under
      galleries that cross open space, over water/lava leaking in, roof rooms open to the sky, pave floors.
      Debug: /avp hive nearest | list | found (the Drone you look at starts a hive now) | forget.
      Shaft 5 blocks square with a Hive Stone rim; founding chamber a dome 15 wide x 8 high. Founding is built in a few seconds with a shared server tick budget. A Queen only grows in the chamber
      and never spawns naturally (nor do boss forms).
- [x] Skulls and biomasks can be worn (head slot); a biomask gives night vision and stops facehuggers.
- [ ] Later: resin deterrent, Octohuggers hanging from ceilings,
      Marines/Yautja holding their weapons (once the guns are ported), Yautja trophies.
- [ ] Model continuity pass (at the very end): check every creature's hitbox vs. model size and
      centre the model on its hitbox (the Drone needed this: its head stuck out 1.3 blocks). The catalog
      renderer auto-centres on the model bounds (tail excluded) as a first pass; animations are generic.
- [x] Step 4 - Other creatures, guns, armour, tile entities
  - [x] F1 firearms (org.avp.item.firearm): 88 Mod 4 pistol, M4, AK-47, M41A pulse rifle, M56 Smartgun (aim assist),
        sniper rifle; magazines (pistol, rifle, smartgun drum, sniper); hold-use automatic fire at the 1.12.2 rate,
        recoil, sneak-use / automatic reload, hitscan rounds (shatter glass, tear resin), ammo bar + red HUD counter,
        3D models (FirearmRenderer); Assembler schematics (gun parts dropped - they never had icons); Marines carry
        the M41A, synthetics the Smartgun. tools/port_batch_f.py
  - [x] F2 Marine kit: M40 + incendiary grenades (thrown, bounce, 2.5 s fuse) and the M41A grenade launcher (G key),
        M240 incinerator + Sevastopol flamethrower (propane tanks; burn resin), M314 motion tracker (HUD sweep, ping/pong),
        armour sets: Marine (helmet lamp), Celtic (helmet = biomask), MK50 + pressure suit (sealed: water breathing),
        Xeno chitin (acid-proof). Gear keys: org.avp.client.GearKeys / GearActionPayload.
  - [x] Builders clear blocks placed inside a finished room's or gallery's space.
  - [x] F3 Yautja gear: wrist blades, plasma caster (charge and release), smart disc (returns), shuriken, combi-stick
        (melee + throw), wristbracer (C cloak: 60 s, water/hits break it, 30 s recharge; K twice: self-destruct, 10 s),
        biomask vision modes (V: normal / night / thermal - warm bodies glow, not Xenomorphs / EM - Xenomorphs glow),
        Celtic tools (Yautja alloy tier) and armour.
  - [x] F4 W-Y and other kit: stun baton (slows/weakens, electric), laser mine (wall-mounted beam tripwire), supply
        chute beacons (unbranded / USCM / Seegson: a drop drifts down and lands as a stocked supply crate,
        data/avp/loot_table/supply/*). MK50 / pressure / Xeno armour are in F2; the maintenance jack already pries
        blast doors. Left for later: spore pod (with the black goo, batch E), NBT drive (with the network rack).
- [x] Step 5 - Dimensions (Varda, Acheron) and world generation (first pass; Acheron derelicts/structures later)

Registry names changed from `shippanel.foo` style to `shippanel_foo` (modern convention).
Worlds from 1.12.2 can't be loaded in 1.21.1 anyway, so this doesn't break anything.

## If the NeoForge version can't be found

`neo_version` in `gradle.properties` is set to `21.1.77`. If Gradle says it can't find it,
or you just want the newest fixes, change it to the latest `21.1.x` listed at
https://projects.neoforged.net/neoforged/neoforge

## Planned: creature sizes

Decided for the creatures phase (1 block = 1 metre, player = 1.8 blocks):

- **Creature Size** setting with two modes:
  - *Classic* - the 1.12.2 hitboxes (e.g. Drone 1.8 tall, so it fits through 2-block doors).
  - *Film-accurate* - sizes from the films (Drone/Warrior 2.1-2.4 tall and 4.3-4.9 long with tail,
    Queen ~4.3-4.5, Facehugger ~1.05-1.2 long, Chestburster ~0.25 tall / ~1 long,
    Runner ~1.2-1.4 crouched, Neomorph 2.4-2.7, Predator 2.2-2.4, Engineer ~2.4).
  - Plus a per-creature fine-tune slider.
- Tall xenomorphs can **crouch** to get through 2-block gaps (as in the films), so film-accurate
  sizes don't break chasing indoors.
- Skull/trophy sizes get revisited together with the creatures so they match each other.

## Planned: new machines

- **Stasis harvesting (cryostasis tube):** capture a mob with a capture item, load it into a
  powered tube; it's shown frozen inside and periodically rolls the mob's loot table (no kill
  needed) into an internal inventory that hoppers / AE2 / Create can empty. Losing power cracks
  and then shatters the glass and releases the mob (the 1.12.2 behaviour, now a risk to manage).
- **Growth Acceleration Tube** (variant): holds a seed/sapling/crop, grows it and rolls its
  harvest drops on a timer.
- Config: FE per harvest, time between harvests, mob allow/deny lists (e.g. no bosses),
  whether hostile creatures can break out.

## Planned: Engineer ampule (black goo)

Currently decorative (as in 1.12.2). Planned, with the black goo fluid (batch E) and creatures:

- **Black goo source:** right-click with an empty phial to fill it; a few uses before it's empty.
- **Leaking:** breaking or cracking it spills black goo as a fluid.
- **Mutation:** black goo that touches creatures/plants mutates them, Prometheus-style
  (e.g. worms -> Hammerpedes, people -> goo mutants; both creatures exist in 1.12.2).
- **Config:** leak chance, mutation rules, or switch it back to decorative only.

## Planned: medpod surgery and ingredients

- **Ingredients:** the medpod gets a small inventory; items loaded into it are used up during a
  treatment and give effects based on the item and amount (e.g. golden apple -> full golden
  apple boost, glistering melon -> extra healing, honey bottle -> cure poison, milk -> clear
  effects, magma cream -> fire resistance, potions -> their own effects). Data-driven via a
  NeoForge data map (JSON: item -> effect, strength, duration per amount), so packs/datapacks can
  change it. Exposed to hoppers / AE2 / Create for restocking.

- With the creatures: a closed, powered medpod removes a Xenomorph embryo (chestburster) from
  whoever is inside, like the surgery pod in Prometheus; configurable cost/time/success chance.

## Planned: reinforcement (doors and walls)

- **Reinforcement item** (e.g. "Security Reinforcement Kit"): use it on *any* door - vanilla,
  other mods', trapdoors (and possibly walls/any block) - to upgrade it:
  - **Extra durability:** much harder to break; mobs can't break it down (zombies on Hard,
    and later Xenomorphs), resistant to acid and explosions; maybe a "reinforcement health"
    that gets worn down by attacks and can be repaired.
  - **Password lock:** the same terminal as blast doors (Security Tuner admin, binding).
  - **Entity detection:** the blast door sensors - Auto-Open and Threat Detection (lockdown,
    alarm, redstone signal).
  - Shown with a visible plated overlay on the upgraded block.
- **Wall reinforcement device** (earlier idea): a powered device that reinforces walls in an
  area the same way (acid/explosion/break resistant), FE + materials, configurable radius.
- Technical note: vanilla and other mods' blocks can't get our block entity, so the upgrade data
  is stored per position in a NeoForge *data attachment* on the chunk, and events (block break,
  right-click, mob griefing) apply the behaviour.

## Planned: power system (after the first pass)

The first pass (D1) is plain FE so it works with every other mod. Ideas to give it its own
character while staying FE-compatible at the edges:
- **Voltage tiers** (like 1.12.2's volts): low / medium / high lines; transformers step between them;
  machines need the right tier, the wrong one damages them or trips a breaker.
- **Line losses and overloads**: long runs lose a little power; overloaded powerlines spark, arc to
  nearby creatures (the 1.12.2 "electric arc" from bare lines) and can burn out.
- **Breakers / fuses** and a **power monitor** (terminal screen showing each network's load).
- **Grid events**: Xenomorphs cutting power, brownouts that flicker lights, emergency backup cells.
- Tesla coil wirelessly powering CCFL tubes (as in 1.12.2).
- Done already: solar panels that touch form an **array** (unwired panels feed the wired ones);
  **power cells** that touch or share a powerline form a **bank** and balance their charge.
- **Weyland-Yutani technology** to draw on (it's a far-future setting):
  - *Atmosphere processor* (Aliens, Hadley's Hope): huge multiblock fusion plant, endgame power,
    can go critical and explode if damaged or overloaded.
  - *Compact fusion reactor* / *reactor core* from W-Y starships (Nostromo, Sulaco).
  - *Synthetic "blood" / micro-cells* powering androids and Working Joes.
  - Seegson (cheap, low tier, Alien: Isolation) vs Weyland-Yutani (expensive, high tier) parts.
  - W-Y wireless power beacons, colony-wide grid status on MU/TH/UR terminals, "Special Order 937"
    style corporate overrides (admins can lock a grid).

## Specimens (Special Order 937) - started

Done: Specimen Containment Unit captures a shut Ovamorph -> Contained Ovamorph (deploy it anywhere,
e.g. as a trap) or store it in a powered cryostasis tube, where it stays dormant and gives royal
jelly over time (hoppers can collect it). Power loss -> the glass cracks, shatters, and the egg
breaks out awake. Repair with Industrial Glass.

Ideas for later uses of captured specimens:
- **Bio-research station** (W-Y lab): study specimens to unlock schematics (acid-resistant armour,
  xeno-tracking upgrades, smartgun parts), Weyland-Yutani "research points".
- **Corporate bounty / trade**: a W-Y uplink (satellite dish + terminal) that pays for delivered
  specimens with rare parts or credits.
- **Controlled hatching / incubator**: hatch a facehugger in containment on purpose - for
  research, or to breed chestbursters for jelly.
- **Other specimens**: facehuggers (dead or alive), chestbursters, Drones in stasis, black goo
  samples - each with its own harvest (jelly, acid, resin, chitin) and research.
- **Stasis mechanism** (1.12.2 block): display a frozen creature for the "museum" look.

## Working Joe robots - done (first pass)

Seegson Working Joes (org.avp.entity.joe): craft one (iron blocks, sensor array, motherboard, processor, power supply, servo),
use it on the ground - you own it and get the manual. Program it with a book and quill (JOE-SCRIPT, see JoeProgram):
goto/patrol/wait/say/report/haul/farm/maintain/lever/press/open/close/guard/follow/charge/security/alarm, labels and jumps,
if/unless conditions, and "when" event responses (night, day, alarm, hurt, lowpower, hostile, player, redstone X Y Z).
Data pack programs in data/<ns>/joe_programs/*.joe (avp: farmer, patrol, security, maintenance, courier, lights, escort);
a book whose first line is "load avp:farmer" runs one. Battery + Joe Charger on the power network; the Seegson network
shares alarms and reports to the owner; /joes list|recall|lockdown|resume|stop|clearalarm|run|example|manual.
Xenos ignore them; badly damaged Joes may malfunction (red eyes, attack people) until fitted with a processor.
Sneak-use with an empty hand packs one up (keeps program, battery, load).

Pass 2: JOE-SCRIPT v2 (variables, expressions, if/elif/else, while, repeat, for, func/call, break/continue,
$var substitution, messaging between Joes), turtle actions (dig, place, use, take, put, drop, pickup, craft, equip,
attack, scan, find, inspect, face), 8 upgrade modules (cargo, battery, drill, fabricator, sensor, plating, servos,
chunk anchor), Seegson Terminal (amber CRT GUI: status, editor, library, radar + remote drive, log), Seegson Network
Server (program library, control at any distance/dimension), Seegson Field Tablet, conveyor belts (normal, express,
sorting). Full reference: docs/JOE-SCRIPT.md.
Ideas for later: item lift (vertical conveyor), fluid tank module, Joe-to-Joe item handoff, waypoint markers,
on-screen camera feed, multiblock factory controller.

Pass 3 (logistics, replacing conveyors as the main system - conveyors stay): Weyland-Yutani ore refining (crusher x2,
hydro-washer x3, acid leaching vat x4 with Xenomorph acid, electrolytic refinery x6, Nostromo-class fusion refinery x8;
8 metals x 4 intermediates), Seegson PneuPost (glass tubes, named stations, compressors, visible canisters, breaches),
APOLLO (station-AI item manifest, data banks, tube dispatch, courier Joes, terminal tab, Special Order 937),
Seegson Flow visual block editor (terminal FLOW tab, lossless round trip with JOE-SCRIPT, live block highlight).
Later: W-Y mining rig (seismic drill multiblock), Power Loader exosuit, JEI categories for the refinery.

## Planned: Working Joe robots (original notes)

Seegson "Working Joe" androids you build and set up as a network:
- A control terminal assigns jobs (patrol, guard a door, carry items between storage, repair doors,
  farm, light-switching, alarm response); Joes report back over the network.
- Optional **programming**: a small, safe scripting language typed into a terminal (or loaded from a
  data-pack file) - e.g. `when door "Lab" opens: goto "Lab"; say "Please remain calm"`.
- They need power (charging stations on the power network) and can be "hacked" or go hostile
  (config), like in Alien: Isolation.

## Cloning (Sync) - ported, see "Shell syncing (Sync port)"; original plan below

- A **clone vat / shell constructor** grows a copy of you (costs power, materials, maybe biomass).
- A **shell storage** pod keeps clones; step into one to switch bodies (each keeps its own inventory).
- Dying sends you to your nearest stored clone instead of the respawn point (config).
- Ties in with the AvP story (Weyland-Yutani cloning, Ripley 8): imperfect clones, possible
  Xenomorph DNA mixing as an optional hard-mode twist.

## Planned: AI ideas

- **Fear system**: players (and maybe NPC marines) get a fear level from darkness, nearby
  Xenomorphs, motion tracker pings, being hunted, etc., with effects like a heartbeat sound,
  screen shake/vignette, shaky aim; hiding in a locker lowers it slowly. Configurable.
- Players hiding in a locker (riding a `LockerSeatEntity`) can't be seen by Xenomorphs/Predators;
  maybe they can still be heard/smelled at close range, or found by Predator thermal vision.

## Planned: Xenomorph combat moves

- **Tail stab**: a reach attack (2-3 blocks) through the target, short cooldown; pierces armour,
  can pin/skewer smaller mobs (the Drone/Warrior tail animation already has the "stabber" part).
- **Throw**: grab and hurl the target a few blocks (knockback + fall damage), like the Warrior
  flinging marines in Aliens; maybe slam into walls.
- Both as AI options (used when flanking/cornered) and tied into the fear system later.

## Planned: Create and Applied Energistics 2 integration

Both support NeoForge 1.21.1. Two levels:

1. **Built in from the start (Batch D machines):** machines, lockers and generators use NeoForge's
   standard item / fluid / energy (FE) capabilities instead of the old custom power system, so AE2
   buses/interfaces and Create funnels/arms can move items and power in and out with no extra code.
2. **Optional integration module** (only active when the other mod is installed, toggled in the config):
   - Create: crushing/mixing/pressing recipes for AvP ores and materials, maybe a rotation-powered
     machine, Ponder scenes.
   - AE2: inscriber/charger recipes for AvP electronics (processors, RAM, circuit boards).
   Both are declared as *optional* dependencies in `neoforge.mods.toml`.

## Using the Assembler with Applied Energistics 2

The Assembler works with AE2 through a normal **Processing Pattern** (no extra mod code needed):

1. Place an AE2 **Pattern Provider** against the Assembler (and power the Assembler).
2. In a Pattern Encoding Terminal, make a **Processing** pattern: inputs = the schematic's
   materials (as shown on the Assembler screen), output = the schematic's result.
3. Put the pattern in the provider. Open the Assembler and turn **Auto-Output ON** so results
   are pushed back into the provider (or pull them out with an Import Bus instead).
4. If two schematics use exactly the same materials (the reflective shapes), select it on the
   Assembler screen and press **Lock to this schematic** - one Assembler per locked schematic.

The same input/output buffers work with Create funnels/arms, hoppers and item pipes.
Later: a JEI/EMI plugin so patterns can be encoded straight from the schematic list.

## Settings (config)

All settings are in `src/main/java/org/avp/config/AvpConfig.java` and can be changed in game:
**Mods → AliensVsPredator → Config**.

- **Client** settings (`config/avp-client.toml`) only change what you see.
- **World** settings (`saves/<world>/serverconfig/avp-server.toml`) change gameplay; a server's
  settings are sent to everyone who joins.

Every new feature should add its options here (see the comment at the top of `AvpConfig`).

## About MDXLib

The 1.12.2 mod needed MDXLib. It is **not** included: it has no open-source license and its
author asks that it isn't packaged with other mods, and it only works on 1.12.2 anyway. Instead,
the port has its own code that does the same jobs (e.g. `tools/convert_models.py` and
`org.avp.client.render`), using MDXLib's source only as a reference for how things behaved.

## Xeno genetics, Queen containment, Bio-Reactor
- Package `org.avp.entity.xenomorph.lab`: Gene Sequencer and Incubation Tank (LabBlock/LabBlockEntity/LabMenu/LabScreen), Bio-Sampling Syringe, DNA sample, embryo template, XenoTrait, XenoBond (bonded pets: follow/stay/guard/work), XenoWorker (JOE-SCRIPT subset).
- QueenCellBlock(Entity): capture or lab-grown Queen, power plus meat, integrity and breakout, egg and royal jelly output.
- XenoReactorBlock(Entity): eggs to 8,192 FE/t, water cooling, facehugger hatch and scram.
- Player guide: docs/XENO-GENETICS.md.

## Hive pass 2 (Codex, Nov 2026) and review fixes
- **Population cap** (hivePopulationCap): members are counted per hive (eggs and facehuggers excluded). A member
  not seen loaded for 3 in-game days stops counting until it loads again, so lost entities can't fill a hive.
  A chestburster from a full hive is born wild instead of waiting forever.
- **Royal Drones and village eggs**: in the wild, new hives are founded by Royal Drones (and by a hiveless Queen
  underground); `/avp blueprint found` can send any free Drone. One hidden royal egg goes into a share of
  Overworld villages (villageRoyalEggChance), including villages generated before the setting existed.
- **Castes on duty**: Warriors and Crushers patrol their hive; Praetorians guard the Queen; the Queen calls her
  hive (32 blocks) when hurt. Without a hive (wild spawns, spawn eggs, hives off) they hunt like any Xenomorph
  and a Queen calls every unbonded, hiveless Xeno within 64 blocks (a restrained Queen in a containment cell still
  calls). All of them always fight back, chasing whoever hurt them for a few seconds even outside their patrol area,
  bonded Xenos included. Bonded Xenos and Coater Drones (like Builders) aren't held back by hive terrain protection:
  they can dig, smash lights and glass, and their acid blood can melt blocks inside a hive.
- **Hive blueprints**: PNG floor plans in `avp_blueprints/` (hiveBlueprintDirectory), one pixel per block.
  `/avp blueprint preview <name> [depth]` projects one over the surface for 20 s; `/avp blueprint found <name> [depth]`
  sends the nearest Drone to build it; `/avp blueprint clear`. Limited by hiveBlueprintMaxBlocks.
- **Basic jelly** is hive food; **acid pools** are left by acid blood and burn whatever stands in them.
- **Egg sac**: the Queen deploys her ovipositor in her chamber; Facehugger grip and attached-tail fixes.
- **Cloning** is now a port of **Sync by iChun** (see "Shell syncing (Sync port)" below); the earlier Clone Vat /
  Shell Storage Pod (org.avp.cloning) were removed.
- Glossary: `CONTEXT.md`. Agent brief: `AGENTS.md`.

## Shell syncing (Sync port) - org.avp.sync
A port of **Sync by iChun** (github.com/iChun/Sync, MC 1.12.2, LGPL-3.0) to NeoForge 1.21.1, built on the bundled
**iChunUtil 1.0.3** (ichunutil/, LGPL-3.0, jar-in-jar). Files in org.avp.sync carry the LGPL notice; the licence texts
ship in META-INF/licenses/sync/. Textures are Sync's (textures/sync/); models converted with tools/convert_models.py.
- **W-Y Shell Constructor** (2 tall): use it to give it your DNA (2 half-hearts, configurable). It prints an empty shell
  of you, powered by treadmills in the 3x3 around it or FE (max 24 FE/t, 1 FE = 2 units; 48,000 units per shell).
  Creative: use it again to finish instantly.
- **W-Y Shell Storage** (2 tall): needs a redstone signal (and power if shellStoragePowerRequirement > 0). Walk in and the
  radial sync menu opens: move the mouse to a shell, left click to sync, right click to cancel. Your current body stays
  in the storage (with its inventory), shown standing inside; the camera zooms out and into the other shell.
  Name tag: names the storage. Bed: marks it as a home shell (cyan light) - preferred when you die.
- **Death**: with shells available you don't die; the body you were in drops its inventory (unless keepInventory) and
  you wake in your nearest finished shell (home first; cross-dimension if allowed). overrideDeathIfThereAreAvailableShells:
  0 off, 1 storages only, 2 storages or finished constructors. reduceHealthOnDeathSync lowers max health each time.
- **Treadmill** (2 long): lead a pig (2) or wolf (4) on and use it, or use a pig/wolf spawn egg on it in creative. Power
  grows with run time; tamed runners give less; right-click the runner to take it off. Pushes FE into adjacent machines.
- **Synchronisation Core**: crafting part (Sync's recipe). Recipes are Sync's.
- Shells keep their chunks loaded (allowChunkLoading) so you can sync to them from anywhere. Breaking a storage with a
  stored body drops that body's gear; breaking the shell someone is syncing into kills them ("synced into a dead shell").
- /avpsync clear <player>: unstick a player left mid-sync.
- Changes from Sync: shells are keyed by UUID; death resync cancels the death instead of reviving a dead player; the
  shell list only sends visible gear to clients; the printed shell fades in (no stencil); the shatter effect samples the
  skin per pixel; Waila/TOP, Morph and hardcore recipes not ported. API: org.avp.sync.api.SyncStartEvent.
- Mid-sync save guard (Sync's canSavePlayer): for 3 s after a sync starts, world saves leave out the body just left,
  so a crash can't duplicate it. This applies to saves only; clients always see the body.
- Verified in game (2026-12-02, dev client): builds and loads with iChunUtil; syncing out of a storage leaves the old
  body visible and syncing back returns its inventory. The rest is not yet verified. Possible tuning: radial mouse
  sensitivity, zoom camera, model/skin alignment.
