package org.avp.entity.joe;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Collects parts from a store, then goes back to the task it was fetching for. */
final class FetchThenTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final BlockPos store;
    private final Map<Item, Integer> need;
    private final JoeTask then;
    private final Walker walker;

    FetchThenTask(WorkingJoeEntity joe, BlockPos store, Map<Item, Integer> need, JoeTask then)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.store = store;
        this.need = need;
        this.then = then;
    }

    @Override
    public boolean tick()
    {
        if (!walker.reached(store, 2.2))
        {
            return false;
        }
        IItemHandler from = joe.container(store);
        if (from != null)
        {
            for (int slot = 0; slot < from.getSlots(); slot++)
            {
                ItemStack in = from.getStackInSlot(slot);
                int want = in.isEmpty() ? 0 : need.getOrDefault(in.getItem(), 0);
                if (want > 0)
                {
                    ItemStack got = from.extractItem(slot, want, false);
                    ItemStack left = joe.store(got);
                    if (!left.isEmpty())
                    {
                        from.insertItem(slot, left, false);
                    }
                    need.merge(in.getItem(), -(got.getCount() - left.getCount()), Integer::sum);
                }
            }
        }
        joe.runner.task = then;
        return false;
    }

    @Override
    public String describe()
    {
        return "collecting parts from " + WorkingJoeEntity.where(store);
    }
}
