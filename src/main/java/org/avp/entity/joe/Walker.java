package org.avp.entity.joe;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Walks to within range of a spot; gives up (and reports) if it can't get there. */
final class Walker
{
    private final WorkingJoeEntity joe;

    Walker(WorkingJoeEntity joe)
    {
        this.joe = joe;
    }

    private BlockPos to = BlockPos.ZERO;
    private int tries;
    private double best;
    boolean failed;

    void target(BlockPos pos)
    {
        if (!pos.equals(to))
        {
            to = pos;
            tries = 0;
            best = Double.MAX_VALUE;
            failed = false;
        }
    }

    /** Starts the current route over (another attempt after a failure). */
    void retry()
    {
        tries = 0;
        best = Double.MAX_VALUE;
        failed = false;
        joe.getNavigation().stop();
    }

    boolean reached(BlockPos pos, double range)
    {
        double dist = joe.distanceToSqr(Vec3.atBottomCenterOf(pos));
        return walk(pos, dist, dist <= range * range);
    }

    boolean reachedBerth(BlockPos pod)
    {
        return walk(pod.above(), joe.distanceToSqr(JoeServicePodBlock.berth(pod)),
                JoeServicePodBlock.isDocked(joe, pod));
    }

    private boolean walk(BlockPos pos, double dist, boolean arrived)
    {
        target(pos);
        if (arrived)
        {
            joe.getNavigation().stop();
            return true;
        }
        if (joe.getNavigation().isDone() || joe.tickCount % 40 == 0)
        {
            if (dist < best - 1)
            {
                best = dist;
                tries = 0;
            }
            else if (++tries > 12)
            {
                failed = true;
                joe.report("Unable to reach " + WorkingJoeEntity.where(pos) + ". Route is obstructed.");
                return true;
            }
            joe.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0);
        }
        return false;
    }
}
