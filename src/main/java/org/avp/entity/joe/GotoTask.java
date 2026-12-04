package org.avp.entity.joe;

import net.minecraft.core.BlockPos;

final class GotoTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final BlockPos to;
    private final double range;
    private final Walker walker;

    GotoTask(WorkingJoeEntity joe, BlockPos to, double range)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.to = to;
        this.range = range;
    }

    @Override
    public boolean tick()
    {
        return walker.reached(to, range);
    }

    @Override
    public String describe()
    {
        return "going to " + WorkingJoeEntity.where(to);
    }
}
