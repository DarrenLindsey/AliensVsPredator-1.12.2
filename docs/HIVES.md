# Xenomorph hives

How hives are founded, laid out and run. Settings are in `avp-server.toml` (`AvpConfig.SERVER`).
Hive tuning from play-testing is still open.

## Founding, rooms and castes

Hives (org.avp.world.hive, entity/xenomorph/HiveGoals): one hive per "Hive Spacing" (256); a Royal Drone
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

## Population, royal eggs, duty and blueprints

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
