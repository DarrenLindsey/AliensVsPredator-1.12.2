package org.avp.entity.joe;

import org.avp.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

final class OutageSpareTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final BlockPos supply;
    private final BlockPos repair;
    private final Walker walker;
    private boolean carrying;

    OutageSpareTask(WorkingJoeEntity joe, BlockPos supply, BlockPos repair)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.supply = supply;
        this.repair = repair;
    }

    @Override
    public boolean tick()
    {
        BlockPos target = carrying ? repair : supply;
        if (!walker.reached(target, 2.2))
        {
            return false;
        }
        IItemHandler chest = !walker.failed && joe.level().isLoaded(target)
                && joe.level().getBlockEntity(target) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity
                ? joe.container(target) : null;
        if (carrying)
        {
            if (chest == null || !ItemHandlerHelper.insertItemStacked(chest, joe.outageSpare.copy(), false).isEmpty())
            {
                joe.spareHeld();
                return true;
            }
            joe.outageSpare = ItemStack.EMPTY;
            joe.outageReport("Spare delivered to the repair chest at " + WorkingJoeEntity.where(repair) + ".");
            joe.swing(InteractionHand.MAIN_HAND);
            return true;
        }
        if (chest != null)
        {
            for (int slot = 0; slot < chest.getSlots(); slot++)
            {
                if (chest.getStackInSlot(slot).is(ModBlocks.POWERLINE.get().asItem()))
                {
                    ItemStack extracted = chest.extractItem(slot, 1, false);
                    if (!extracted.isEmpty())
                    {
                        joe.outageSpare = extracted;
                        carrying = true;
                        joe.swing(InteractionHand.MAIN_HAND);
                        return false;
                    }
                }
            }
        }
        joe.outageReport(chest == null ? "Supply chest unavailable; no spare was collected."
                : "No spare powerline available in the supply chest.");
        return true;
    }

    @Override
    public String describe()
    {
        return carrying ? "carrying outage spare to " + WorkingJoeEntity.where(repair) : "fetching outage spare at " + WorkingJoeEntity.where(supply);
    }
}
