# Aliens vs Predator (NeoForge 1.21.1 port)

A Minecraft mod set in the Alien and Predator universes: Xenomorph hives and life cycle, Yautja hunters, Weyland-Yutani and Seegson machines, and the colonies of Acheron and Varda. This file is the project's glossary; design detail lives in `PORTING.md` and `docs/`.

## Language

### Xenomorph life cycle

**Ovamorph**:
A Xenomorph egg that opens for a nearby host and releases a facehugger.
_Avoid_: egg block, spawner

**Contained Ovamorph**:
An Ovamorph held as an item, collected from a contained Queen and used as Bio-Reactor fuel.
_Avoid_: egg item

**Facehugger**:
The parasite that grips a host's face and implants an embryo.
_Avoid_: hugger (in docs)

**Host**:
A living creature carrying, or chosen to carry, an embryo.
_Avoid_: victim, target

**Embryo**:
The Xenomorph growing inside a host; its kind decides which chestburster comes out.

**Chestburster**:
The newborn Xenomorph that bursts out of a host and grows into an adult caste.
_Avoid_: burster, baby

**Royal Jelly**:
The substance that makes a Xenomorph mature into its next form, and heals a bonded Xeno.
_Avoid_: jelly (alone)

**Basic Jelly**:
Hive food a hungry Xenomorph eats; it does not cause maturing.
_Avoid_: food jelly

**Maturing**:
A Xenomorph turning into its next form once it has eaten enough royal jelly.
_Avoid_: evolving, upgrading

### Hives and castes

**Hive**:
A colony of Xenomorphs with a core, rooms, resin and a member list, at most one per Hive Spacing.
_Avoid_: nest (except for a queenless hive)

**Member**:
A Xenomorph counted in a hive's population. Eggs and facehuggers are not members.

**Population Cap**:
The most members a hive can have. A full hive takes no new members, its Queen stops laying, and its chestbursters are born wild.

**Founding**:
The start of a hive: a founder digs the shaft and the founding chamber.

**Royal Drone**:
The Drone that founds hives in the wild, hatched from a royal founding egg hidden in a village; once its hive exists it also works as a Worker Drone.
_Avoid_: founder drone

**Worker Drone**:
A Drone with no caste; it hunts and carries hosts and eggs, and an ordinary one can change into a caste (a Royal Drone never does).
_Avoid_: plain drone

**Weaver**:
A Builder Drone or Coater Drone: the two maintenance castes.

**Builder Drone**:
The caste that lays hivestone floors, bridges and seals.

**Coater Drone**:
The caste that climbs walls and ceilings spraying resin.

**Warrior**:
The caste that patrols and defends its own hive.

**Praetorian**:
The caste that guards the Queen.

**Queen**:
The single egg-laying Xenomorph of a hive (the Matriarch); a hive with no Queen stays a small nest.
_Avoid_: Matriarch (in prose; it is the model name)

**Heir**:
The royal-line member a queenless hive feeds royal jelly until it becomes Queen.

**Royal Line**:
Castes whose maturing ends in a Queen.

**Egg Sac**:
The Queen's extended ovipositor; she lays only with it deployed in her chamber.

**Hive Blueprint**:
A PNG floor plan that a hive is dug to, one pixel per block, anchored by its shaft pixel.

**Room**:
A planned space in a hive: Queen's chamber, hatchery, larder, midden, guard post or crawlway.

**Natural Resin**:
Resin coating over natural ground that remembers the block under it.

**Cocoon**:
A captured creature fixed to the hive wall, as a future host or as food.

**Acid Pool**:
The burning puddle a Xenomorph's acid blood leaves on the ground.

### Genetics and containment

**DNA Sample**:
A vial of Xenomorph DNA drawn with the Bio-Sampling Syringe; it records the species.

**Embryo Template**:
The Gene Sequencer's output: a species plus spliced traits, ready to incubate.

**Trait**:
A spliced enhancement (armour, vitality, strength, speed, size, acid, regeneration, obedience).

**Instability**:
The risk a spliced Xeno reverts to wild; each splice adds it, Obedience offsets it.

**Bonded Xeno**:
A lab-grown Xenomorph that belongs to a player, ignores the hive, and can follow, stay, guard or work.
_Avoid_: pet xeno, tamed xeno

**Owner**:
The player a bonded Xeno, Working Joe or shell belongs to.

**Queen Containment Cell**:
The powered, fed restraint that holds a Queen and collects her eggs.

**Integrity**:
How secure a Queen Containment Cell is; at 0% the Queen breaks out.

**Xeno Bio-Reactor**:
The generator that burns Contained Ovamorphs for power and must be water-cooled.

**Containment Crack**:
Visible damage to an occupied Cryostasis Tube as its specimen thaws; a crack is not yet a breach.

**Containment Breach**:
The loss of a tube's ability to hold its specimen.

### Shell syncing (Sync)

**Shell**:
A body of a player kept in a Shell Storage or printed by a Shell Constructor, that the player can sync into.
_Avoid_: clone body, clone

**Shell Constructor**:
The two-block machine that prints a new, empty shell of whoever gave it their DNA.
_Avoid_: clone vat

**Shell Storage**:
The two-block pod that holds a shell, and where a player stands to sync to another shell.
_Avoid_: shell storage pod

**Sync**:
Moving a player's mind from the body they're in into another shell; the old body stays behind in its storage.
_Avoid_: body transfer

**Home Shell**:
A Shell Storage marked with a bed; preferred when a player dies.

**Death Resync**:
Waking in your nearest shell instead of dying; the body you died in drops its gear.
_Avoid_: death recovery

**Treadmill**:
The two-block belt a pig or wolf runs on to power nearby shell machines.

### Working Joes and logistics

**Working Joe**:
A Seegson android that runs JOE-SCRIPT programs.
_Avoid_: robot, bot

**JOE-SCRIPT**:
The text programming language of Working Joes and working bonded Xenos.

**Seegson Terminal**:
The block (and tablet) used to write, send and monitor Joe programs.

**APOLLO**:
The central storage core; it holds the manifest and dispatches courier jobs.
_Avoid_: AE, storage system

**Courier Job**:
A request for items that a Joe collects from APOLLO and carries to the player who asked.

**Fabrication Chamber**:
The Seegson two-block machine, a Shell Constructor in Seegson colours, that prints one boxed Working Joe from a
Fabrication Kit; it holds no shell and syncs no one.
_Avoid_: Joe constructor, Joe clone

**Joe Storage**:
The Seegson Shell Storage that docks and recharges one Working Joe; its owner can sync into the docked Joe.
_Avoid_: Joe dock, Joe pod

**Joe Form**:
A player wearing a Working Joe's body after syncing into a Joe Storage: Joe stats, battery instead of hunger.
_Avoid_: Joe mode, possession

**Service Pod**:
The walk-on berth that charges one Working Joe standing on it.
_Avoid_: Joe dock, charging pad

**Spare Powerline**:
A stored replacement segment the player installs to restore a severed feeder.

**Repair Chest**:
The lab-side chest where a Working Joe leaves a spare for the player.

**PneuPost**:
The pneumatic tube network that sends capsules between stations.

**Smart Belt**:
A conveyor with a role (sorting, logic, processing, crafting, storage, extractor).

**Spline**:
A curved span (belt, cable or hose) between two anchors.

### Power

**Powerline Network**:
Connected cables, pylons and machines that share FE.

**High Voltage**:
A network carrying transformer power; it loses less but burns devices not rated for it.

**Lab Feeder**:
The branch of the colony grid that supplies containment equipment.

**Containment Field**:
A powered barrier of field blocks raised by a Field Projector; damage to it drains the projector instead of breaking it.
_Avoid_: force field, shield

**Field Projector**:
The Powerline Network machine that raises, holds and drops a Containment Field.
