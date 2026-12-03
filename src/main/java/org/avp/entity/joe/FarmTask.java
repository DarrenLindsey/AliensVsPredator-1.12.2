package org.avp.entity.joe;

import java.util.List;
import javax.annotation.Nullable;
import org.avp.entity.joe.JoeProgram.Instr;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

final class FarmTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final Instr instr;
    private final Walker walker;
    @Nullable
    private BlockPos job;
    private boolean planting;
    private int done;

    FarmTask(WorkingJoeEntity joe, Instr instr)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.instr = instr;
    }

    @Override
    public boolean tick()
    {
        ServerLevel level = (ServerLevel) joe.level();
        if (job == null)
        {
            planting = false;
            job = findRipe();
            if (job == null && seedSlot() >= 0)
            {
                job = findBareFarmland();
                planting = job != null;
            }
            if (job == null)
            {
                if (instr.store != null && !joe.firstCarried().isEmpty() && (joe.count(null) > 16 || done > 0))
                {
                    if (!walker.reached(instr.store, 2.2))
                    {
                        return false;
                    }
                    IItemHandler store = joe.container(instr.store);
                    if (store != null && !joe.unload(store, null, 16))
                    {
                        joe.report("Farm: the store at " + WorkingJoeEntity.where(instr.store) + " is full.");
                    }
                }
                return true;
            }
        }
        if (!walker.reached(job, 2.5))
        {
            return false;
        }
        BlockState state = level.getBlockState(job);
        if (planting)
        {
            int slot = seedSlot();
            if (slot >= 0 && state.isAir() && level.getBlockState(job.below()).getBlock() instanceof FarmBlock)
            {
                ItemStack seed = joe.inventory.getItem(slot);
                level.setBlock(job, ((CropBlock) ((BlockItem) seed.getItem()).getBlock()).getStateForAge(0), 3);
                seed.shrink(1);
                joe.swing(InteractionHand.MAIN_HAND);
            }
        }
        else if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state))
        {
            List<ItemStack> drops = Block.getDrops(state, level, job, null, joe, ItemStack.EMPTY);
            ItemStack seedItem = crop.getCloneItemStack(level, job, state);
            boolean replanted = false;
            for (ItemStack drop : drops)
            {
                if (!replanted && ItemStack.isSameItem(drop, seedItem))
                {
                    drop.shrink(1);
                    replanted = true;
                }
                ItemStack left = joe.store(drop);
                if (!left.isEmpty())
                {
                    joe.spawnAtLocation(left);
                }
            }
            level.levelEvent(2001, job, Block.getId(state));
            level.setBlock(job, replanted ? crop.getStateForAge(0) : Blocks.AIR.defaultBlockState(), 3);
            joe.swing(InteractionHand.MAIN_HAND);
            done++;
        }
        job = null;
        return false;
    }

    private int seedSlot()
    {
        for (int i = 0; i < joe.inventory.getContainerSize(); i++)
        {
            if (joe.isSeed(joe.inventory.getItem(i)))
            {
                return i;
            }
        }
        return -1;
    }

    @Nullable
    private BlockPos findRipe()
    {
        return joe.nearestIn(instr, pos ->
        {
            BlockState s = joe.level().getBlockState(pos);
            return s.getBlock() instanceof CropBlock crop && crop.isMaxAge(s);
        });
    }

    @Nullable
    private BlockPos findBareFarmland()
    {
        return joe.nearestIn(instr, pos -> joe.level().getBlockState(pos).isAir() && joe.level().getBlockState(pos.below()).getBlock() instanceof FarmBlock);
    }

    @Override
    public String describe()
    {
        return job == null ? "tending crops" : planting ? "planting at " + WorkingJoeEntity.where(job) : "harvesting at " + WorkingJoeEntity.where(job);
    }
}
