package org.avp.entity.joe;

import org.avp.entity.joe.JoeProgram.Instr;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

final class HaulTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final Instr instr;
    private final Walker walker;
    private boolean loaded;

    HaulTask(WorkingJoeEntity joe, Instr instr)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.instr = instr;
    }

    @Override
    public boolean tick()
    {
        if (!loaded)
        {
            if (!walker.reached(instr.a, 2.2))
            {
                return false;
            }
            if (walker.failed)
            {
                return true;
            }
            IItemHandler from = joe.container(instr.a);
            if (from == null)
            {
                joe.report("Haul: there is no container at " + WorkingJoeEntity.where(instr.a) + ".");
                return true;
            }
            int wanted = instr.n;
            for (int slot = 0; slot < from.getSlots() && wanted > 0; slot++)
            {
                ItemStack in = from.getStackInSlot(slot);
                if (in.isEmpty() || instr.item != null && !in.is(instr.item))
                {
                    continue;
                }
                ItemStack taken = from.extractItem(slot, Math.min(wanted, in.getMaxStackSize()), true);
                ItemStack left = joe.store(taken.copy());
                int moved = taken.getCount() - left.getCount();
                if (moved > 0)
                {
                    from.extractItem(slot, moved, false);
                    wanted -= moved;
                }
            }
            joe.swing(InteractionHand.MAIN_HAND);
            loaded = true;
            if (wanted == instr.n)
            {
                return true; // nothing to carry
            }
        }
        if (!walker.reached(instr.b, 2.2))
        {
            return false;
        }
        IItemHandler to = joe.container(instr.b);
        if (to == null)
        {
            joe.report("Haul: there is no container at " + WorkingJoeEntity.where(instr.b) + ".");
            return true;
        }
        if (!joe.unload(to, instr.item, 0))
        {
            joe.report("Haul: the container at " + WorkingJoeEntity.where(instr.b) + " is full.");
        }
        joe.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    @Override
    public String describe()
    {
        return loaded ? "delivering to " + WorkingJoeEntity.where(instr.b) : "collecting from " + WorkingJoeEntity.where(instr.a);
    }
}
