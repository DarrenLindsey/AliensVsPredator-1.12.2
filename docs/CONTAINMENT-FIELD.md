# Containment Field

A **Field Projector** turns power from the Powerline Network into a **Containment Field**: a wall, box or dome of
glowing blocks that nothing can mine, blow up or walk through, except the people you let through.
Decision: [ADR 0012](adr/0012-containment-field.md). Full detail: [spec](specs/CONTAINMENT-FIELD-V1.md).

## Building one

**Recipe** (shaped):
```
I P I
S C S
I X I
```
I = iron ingot, P = processor, S = sensor array, C = power supply, X = block of redstone.

1. **Place it** facing where you want the field. The field forms in front of it, and whoever places it is the owner.
2. **Power it:** run a Powerline to any side. On the Lab Feeder, the field goes down in a colony outage.
3. **Set it up:** right-click to open the panel:
   - **WALL**, **BOX** or **DOME**
   - **W**, **H**, **D**: width, height and depth, 1 to 32 each
   - **OFS**: how far in front of the projector the field starts
   - **SHOCK**: whether the field hurts whatever touches it without access (on by default)
   - **MODE**: OFF, ON, or REDSTONE (up while the projector has a redstone signal)
   - **SOLID**: off (the default), you and your people walk through; on, the field is solid to you too
4. **Raise it:** set MODE to ON. Raising costs a one-off charge, then the field builds a few blocks per tick.

Only the owner can change the settings. Changing the shape or size while the field is up takes it down, and it comes
back up 2 seconds later.

## Power

- **Upkeep:** 2 FE per block per second by default. A 9×5 wall (45 blocks) costs 900 FE to raise and 90 FE/s to
  hold. The panel shows the upkeep.
- **Damage costs power, not blocks:**

  | What hits it | Default cost |
  |---|---|
  | A player hitting it | 200 FE |
  | An explosion | 2,000 FE per field block caught |
  | Xenomorph acid | 500 FE per unit |
  | A shock | 100 FE |
  | A block removed any other way | it's put back for 20 FE |

- **When the buffer empties, the whole field drops at once.** Cutting the feeder or waiting out an outage does it
  too, once the buffer runs dry.
- **Comparator:** reads the buffer level (0 to 15), or 0 while the field is down.

## Who gets through

- spectators and creative players
- the owner, and players they trust
- Working Joes owned by the owner or a trusted player, and Joe-form players who are trusted
- bonded Xenos owned by the owner or a trusted player

Everything else is stopped, items and arrows included. With shock on, a stranger touching the field takes 4 damage.

**Getting past a solid field, or standing on any field:**
- **Field Boots** (craft: `I I` / `ISI`, with I = iron ingot and S = sensor array). Wear them and anyone with access
  can stand on top of the field, so a box or dome roof works as a floor. Sneak to drop through when SOLID is off.
  They don't hold you up on a field you have no access to.
- **Punch your way out:** someone with access punches the field three times within 2 seconds. That opens a 2×2
  doorway (the block hit, one beside it, and the two above or below) for 2 seconds. It's free, and it closes once
  the gap is clear. Strangers' punches only drain the projector and shock them.

**Trusting a player:** rename a name tag to their name on an anvil, then shift-right-click the projector with it.
Do it again to remove them. The panel lists who is trusted.

## Xenomorphs

Xenos can't dig or smash through a field. When it's in their way, they bleed acid on it, which drains the projector.
Once the buffer is empty the field falls and they walk in. To hold a hive raid off, keep the projector fed.

## Working Joes

A Joe within 4 blocks of the projector can run it. Its owner must be the projector's owner or trusted:
```
field 120 64 -40 shape dome 15 8 15
field 120 64 -40 on
when redstone 118 64 -40: field 120 64 -40 off
if fieldpower(120,64,-40) < 20
  report "Lab field below 20%"
end
```
See [JOE-SCRIPT](JOE-SCRIPT.md).

## Settings

The server settings (`fieldProjectorBuffer`, `fieldBlockCost`, `fieldBlocksPerTick`, `fieldMaxSize`, and so on) are
in the AvP server config under **Containment Fields**. `containmentFields = false` stops every projector from
raising a field.

## Known limits

- Field blocks in chunks that aren't loaded are placed when the chunk loads.
- If a projector's chunk unloads, its field blocks vanish on their next random tick and come back when it reloads,
  at the cost of putting them back.
- The projector's status isn't on Seegson terminals yet; use its panel or a comparator.
