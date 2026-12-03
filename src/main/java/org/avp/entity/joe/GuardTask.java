package org.avp.entity.joe;

import org.avp.entity.joe.JoeProgram.Instr;

final class GuardTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final Instr instr;
    private final Walker walker;
    private int left;

    GuardTask(WorkingJoeEntity joe, Instr instr)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.instr = instr;
        this.left = instr.m;
    }

    @Override
    public boolean tick()
    {
        joe.guardCenter = instr.a;
        joe.guardRadius = instr.n;
        if (!joe.blockPosition().closerThan(instr.a, 2.5))
        {
            walker.reached(instr.a, 1.5);
        }
        else if (joe.tickCount % 60 == 0)
        {
            joe.getLookControl().setLookAt(joe.getX() + joe.getRandom().nextInt(9) - 4, joe.getEyeY(), joe.getZ() + joe.getRandom().nextInt(9) - 4);
        }
        if (instr.m > 0 && --left <= 0)
        {
            joe.guardCenter = null;
            return true;
        }
        return false;
    }

    @Override
    public String describe()
    {
        return "guarding " + WorkingJoeEntity.where(instr.a) + (instr.m > 0 ? " (" + left / 20 + "s)" : "");
    }
}
