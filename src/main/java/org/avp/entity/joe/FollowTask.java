package org.avp.entity.joe;

import net.minecraft.world.entity.player.Player;

final class FollowTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final int ticks;
    private int left;

    FollowTask(WorkingJoeEntity joe, int ticks)
    {
        this.joe = joe;
        this.ticks = ticks;
        this.left = ticks;
    }

    @Override
    public boolean tick()
    {
        Player player = joe.ownerPlayer();
        if (player == null)
        {
            return true;
        }
        double dist = joe.distanceToSqr(player);
        if (dist > 32 * 32 && player.onGround())
        {
            joe.teleportTo(player.getX(), player.getY(), player.getZ());
            joe.getNavigation().stop();
        }
        else if (dist > 9 && (joe.getNavigation().isDone() || joe.tickCount % 20 == 0))
        {
            joe.getNavigation().moveTo(player, 1.1);
        }
        else if (dist <= 9)
        {
            joe.getNavigation().stop();
            joe.getLookControl().setLookAt(player);
        }
        return ticks > 0 && --left <= 0;
    }

    @Override
    public String describe()
    {
        return "following its owner";
    }
}
