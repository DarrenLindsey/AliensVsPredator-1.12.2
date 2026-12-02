package org.avp.entity.joe;

import javax.annotation.Nullable;

import org.avp.apollo.ApolloCoreBlockEntity;
import org.avp.entity.joe.WorkingJoeEntity.Task;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * "courier": takes one delivery job from its owner's APOLLO core, collects the items there and walks
 * them to the player who asked. "store": takes everything it carries to APOLLO.
 */
final class Courier implements Task
{
    private final WorkingJoeEntity joe;
    private final ApolloCoreBlockEntity core;
    private final ApolloCoreBlockEntity.Job job;
    private final WorkingJoeEntity.Walker walker;
    private int collected;
    private int timeout = 20 * 60 * 5;
    /** Path failures tolerated (the walker retries) before the delivery is abandoned. */
    private int pathRetries = 5;

    private Courier(WorkingJoeEntity joe, ApolloCoreBlockEntity core, ApolloCoreBlockEntity.Job job)
    {
        this.joe = joe;
        this.core = core;
        this.job = job;
        this.walker = joe.new Walker();
    }

    @Nullable
    private static ApolloCoreBlockEntity core(WorkingJoeEntity joe)
    {
        if (joe.owner() == null || !(joe.level() instanceof ServerLevel level))
        {
            return null;
        }
        ApolloCoreBlockEntity core = ApolloCoreBlockEntity.of(level.getServer(), joe.owner());
        return core != null && core.getLevel() == joe.level() && core.getBlockPos().closerThan(joe.blockPosition(), 256) ? core : null;
    }

    @Nullable
    static Task start(WorkingJoeEntity joe)
    {
        ApolloCoreBlockEntity core = core(joe);
        if (core == null)
        {
            joe.log("Courier: no APOLLO core in reach.");
            return joe.new WaitTask(100);
        }
        if (!core.online())
        {
            return joe.new WaitTask(40);
        }
        ApolloCoreBlockEntity.Job job = core.nextJob();
        if (job == null)
        {
            return joe.new WaitTask(40); // nothing to do: check again shortly
        }
        joe.log("Courier: " + job.count() + " x " + job.item().getHoverName().getString());
        return new Courier(joe, core, job);
    }

    @Nullable
    static Task storeAll(WorkingJoeEntity joe)
    {
        ApolloCoreBlockEntity core = core(joe);
        if (core == null)
        {
            joe.log("Store: no APOLLO core in reach.");
            return null;
        }
        WorkingJoeEntity.Walker walker = joe.new Walker();
        return new Task()
        {
            @Override
            public boolean tick()
            {
                if (!walker.reached(core.getBlockPos(), 2.5))
                {
                    return false;
                }
                if (walker.failed || core.isRemoved())
                {
                    return true;
                }
                for (int i = 0; i < joe.inventory.getContainerSize(); i++)
                {
                    ItemStack s = joe.inventory.getItem(i);
                    if (!s.isEmpty())
                    {
                        joe.inventory.setItem(i, core.store(s, false));
                    }
                }
                joe.swing(InteractionHand.MAIN_HAND);
                return true;
            }

            @Override
            public String describe()
            {
                return "storing at APOLLO";
            }
        };
    }

    @Override
    public boolean tick()
    {
        if (--timeout <= 0)
        {
            return abandon(collected == 0 ? "timed out collecting from APOLLO" : "recipient unreachable");
        }
        if (collected == 0)
        {
            if (!walker.reached(core.getBlockPos(), 2.5))
            {
                return false;
            }
            if (core.isRemoved())
            {
                return true;
            }
            if (walker.failed)
            {
                return retryPath("APOLLO core unreachable");
            }
            int left = job.count();
            while (left > 0)
            {
                ItemStack got = core.take(job.item(), left, false);
                if (got.isEmpty())
                {
                    break;
                }
                int withdrawn = got.getCount();
                ItemStack over = joe.store(got);
                int accepted = withdrawn - over.getCount();
                collected += accepted;
                left -= accepted;
                if (!over.isEmpty())
                {
                    core.store(over, false);
                    break;
                }
            }

            joe.swing(InteractionHand.MAIN_HAND);
            if (collected == 0)
            {
                joe.log("Courier: no cargo collected.");
                return true;
            }
            if (collected < job.count())
            {
                joe.report("APOLLO stock short: delivering " + collected + " of " + job.count() + " " + job.item().getHoverName().getString() + ".");
            }
        }
        Player player = joe.level().getPlayerByUUID(job.player());
        if (player == null)
        {
            return false; // wait for them to come back (or the timeout)
        }
        BlockPos at = player.blockPosition();
        if (!walker.reached(at, 2.5))
        {
            return false;
        }
        if (walker.failed)
        {
            return retryPath("recipient unreachable");
        }
        int count = collected;
        for (int i = 0; i < joe.inventory.getContainerSize() && count > 0; i++)
        {
            ItemStack s = joe.inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(s, job.item()))
            {
                int n = Math.min(count, s.getCount());
                ItemStack give = s.split(n);
                count -= n;
                player.getInventory().add(give);
                if (!give.isEmpty())
                {
                    player.drop(give, false);
                }
            }
        }
        joe.swing(InteractionHand.MAIN_HAND);
        joe.say("Your delivery, " + player.getName().getString() + ".");
        return true;
    }

    private boolean retryPath(String why)
    {
        if (--pathRetries > 0)
        {
            walker.retry(); // fresh attempt: the walker only gives up after making no progress for a while
            return false;
        }
        return abandon(why);
    }

    /** Gives up: the cargo it collected (and only that) goes back to APOLLO if the core is still there. */
    private boolean abandon(String why)
    {
        joe.report("Delivery abandoned: " + why + ".");
        int left = collected;
        for (int i = 0; i < joe.inventory.getContainerSize() && left > 0 && !core.isRemoved(); i++)
        {
            ItemStack s = joe.inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(s, job.item()))
            {
                ItemStack cargo = s.split(Math.min(left, s.getCount()));
                left -= cargo.getCount();
                ItemStack rejected = core.store(cargo, false);
                if (!rejected.isEmpty())
                {
                    s.grow(rejected.getCount()); // APOLLO is full: it stays with the Joe
                    left += rejected.getCount();
                    break;
                }
            }
        }
        if (left > 0)
        {
            joe.log("Courier: " + left + " undelivered item(s) kept for the next store command.");
        }
        return true;
    }

    @Override
    public String describe()
    {
        return collected > 0 ? "delivering " + job.item().getHoverName().getString() : "collecting from APOLLO";
    }
}
