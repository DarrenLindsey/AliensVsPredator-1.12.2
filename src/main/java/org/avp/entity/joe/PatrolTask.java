package org.avp.entity.joe;

import java.util.List;
import net.minecraft.core.BlockPos;

final class PatrolTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final List<BlockPos> route;
    private int at;
    private final Walker walker;

    PatrolTask(WorkingJoeEntity joe, List<BlockPos> route)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.route = route;
    }

    @Override
    public boolean tick()
    {
        if (walker.reached(route.get(at), 1.5))
        {
            at++;
        }
        return at >= route.size();
    }

    @Override
    public String describe()
    {
        return "patrolling (" + (at + 1) + "/" + route.size() + ")";
    }
}
