package org.avp.entity.joe;

import net.minecraft.core.BlockPos;

final class ChargeTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final BlockPos charger;
    private final Walker walker;

    ChargeTask(WorkingJoeEntity joe, BlockPos charger)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.charger = charger;
    }

    @Override
    public boolean tick()
    {
        if (!joe.needsCharge() || !JoeChargerBlockEntity.isCharger(joe.level(), charger))
        {
            return true;
        }
        if (joe.level().getBlockState(charger).getBlock() instanceof JoeServicePodBlock)
        {
            walker.reachedBerth(charger);
        }
        else
        {
            walker.reached(charger.above(), 1.8);
        }
        return walker.failed;
    }

    @Override
    public String describe()
    {
        return "recharging (" + joe.chargePercent() + "%)";
    }
}
