package org.avp.entity.joe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import org.avp.entity.joe.JoeProgram.Instr;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class MaintainTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final Instr instr;
    private final Walker walker;
    @Nullable
    private BlockPos job;
    private boolean fetched;
    private int fixed;
    private final List<String> missing = new ArrayList<>();

    MaintainTask(WorkingJoeEntity joe, Instr instr)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.instr = instr;
        if (!joe.snapshots.containsKey(instr.line))
        {
            Map<BlockPos, BlockState> snap = new HashMap<>();
            for (BlockPos pos : BlockPos.betweenClosed(instr.a, instr.b))
            {
                BlockState state = joe.level().getBlockState(pos);
                if (joe.maintained(state) && snap.size() < 512)
                {
                    snap.put(pos.immutable(), state);
                }
            }
            joe.snapshots.put(instr.line, snap);
            joe.report("Maintenance survey: watching " + snap.size() + " fittings.");
        }
    }

    private Map<BlockPos, BlockState> snap()
    {
        return joe.snapshots.getOrDefault(instr.line, Map.of());
    }

    @Nullable
    private BlockPos nextBroken()
    {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (Map.Entry<BlockPos, BlockState> e : snap().entrySet())
        {
            BlockState now = joe.level().getBlockState(e.getKey());
            if (now.getBlock() != e.getValue().getBlock() && now.canBeReplaced() && joe.count(e.getValue().getBlock().asItem()) > 0)
            {
                double d = joe.distanceToSqr(Vec3.atCenterOf(e.getKey()));
                if (d < bestDist)
                {
                    best = e.getKey();
                    bestDist = d;
                }
            }
        }
        return best;
    }

    /** Parts needed for everything that's broken, by item. */
    private Map<Item, Integer> needed()
    {
        Map<Item, Integer> need = new HashMap<>();
        for (Map.Entry<BlockPos, BlockState> e : snap().entrySet())
        {
            BlockState now = joe.level().getBlockState(e.getKey());
            if (now.getBlock() != e.getValue().getBlock() && now.canBeReplaced())
            {
                need.merge(e.getValue().getBlock().asItem(), 1, Integer::sum);
            }
        }
        return need;
    }

    @Override
    public boolean tick()
    {
        if (!fetched)
        {
            fetched = true;
            Map<Item, Integer> need = needed();
            need.replaceAll((item, n) -> Math.max(0, n - joe.count(item)));
            need.values().removeIf(n -> n <= 0);
            if (!need.isEmpty() && instr.store != null)
            {
                joe.runner.task = new FetchThenTask(joe, instr.store, need, this);
                return false;
            }
        }
        if (job == null)
        {
            job = nextBroken();
            if (job == null)
            {
                Map<Item, Integer> need = needed();
                if (!need.isEmpty())
                {
                    need.forEach((item, n) -> missing.add(n + "x " + item.getDescription().getString()));
                    joe.report("Maintenance: unable to repair - need " + String.join(", ", missing) + ".");
                }
                else if (fixed > 0)
                {
                    joe.report("Maintenance complete: repaired " + fixed + " fittings.");
                }
                return true;
            }
        }
        if (!walker.reached(job, 3.0))
        {
            return false;
        }
        BlockState want = snap().get(job);
        BlockState now = joe.level().getBlockState(job);
        Item part = want == null ? Items.AIR : want.getBlock().asItem();
        if (want != null && now.canBeReplaced() && now.getBlock() != want.getBlock() && joe.take(part))
        {
            BlockState placed = Block.updateFromNeighbourShapes(want, joe.level(), job);
            if (placed.canSurvive(joe.level(), job))
            {
                joe.level().setBlock(job, placed, 3);
                joe.playSound(SoundEvents.METAL_PLACE, 1F, 1F);
                fixed++;
            }
            else
            {
                joe.store(new ItemStack(part));
                joe.snapshots.get(instr.line).remove(job);
            }
            joe.swing(InteractionHand.MAIN_HAND);
        }
        job = null;
        return false;
    }

    @Override
    public String describe()
    {
        return job == null ? "inspecting fittings" : "repairing at " + WorkingJoeEntity.where(job);
    }
}
