package org.avp.entity.joe;

final class WaitTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private int left;

    WaitTask(WorkingJoeEntity joe, int ticks)
    {
        this.joe = joe;
        left = ticks;
    }

    @Override
    public boolean tick()
    {
        return --left <= 0;
    }

    @Override
    public String describe()
    {
        return "waiting (" + left / 20 + "s)";
    }
}
