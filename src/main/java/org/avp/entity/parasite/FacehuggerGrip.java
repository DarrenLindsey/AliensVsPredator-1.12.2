package org.avp.entity.parasite;

import java.util.UUID;

import org.avp.AliensVsPredator;
import org.avp.registry.ModAttachments;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Tracks which Facehugger holds a mob and restores the mob's own AI setting after release. */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class FacehuggerGrip
{
    public record Hold(UUID hugger, boolean hadNoAi)
    {
        public static final Codec<Hold> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("hugger").forGetter(Hold::hugger),
                Codec.BOOL.fieldOf("had_no_ai").forGetter(Hold::hadNoAi)).apply(i, Hold::new));
    }

    private FacehuggerGrip()
    {
    }

    static void apply(LivingEntity host, UUID owner)
    {
        if (!(host instanceof Mob mob))
        {
            return;
        }
        if (!mob.hasData(ModAttachments.FACEHUGGER_GRIP))
        {
            boolean prior = mob.isNoAi() && !mob.hasData(ModAttachments.COCOONED);
            mob.setData(ModAttachments.FACEHUGGER_GRIP, new Hold(owner, prior));
            if (!mob.level().isClientSide)
            {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
        }
        if (!mob.level().isClientSide)
        {
            freeze(mob);
        }
    }

    static void release(LivingEntity host, UUID owner)
    {
        if (!(host instanceof Mob mob) || !mob.hasData(ModAttachments.FACEHUGGER_GRIP))
        {
            return;
        }
        Hold hold = mob.getData(ModAttachments.FACEHUGGER_GRIP);
        if (hold.hugger().equals(owner))
        {
            mob.removeData(ModAttachments.FACEHUGGER_GRIP);
            if (!mob.level().isClientSide)
            {
                mob.setNoAi(hold.hadNoAi() || mob.hasData(ModAttachments.COCOONED));
            }
        }
    }

    private static void freeze(Mob mob)
    {
        mob.setNoAi(true);
        mob.setDeltaMovement(new Vec3(0, Math.min(mob.getDeltaMovement().y, 0), 0));
        mob.walkAnimation.update(0, 1);
    }

    @SubscribeEvent
    public static void beforeHostTick(EntityTickEvent.Pre event)
    {
        if (!(event.getEntity() instanceof Mob mob) || !mob.hasData(ModAttachments.FACEHUGGER_GRIP))
        {
            return;
        }
        if (mob.level() instanceof ServerLevel server)
        {
            Hold hold = mob.getData(ModAttachments.FACEHUGGER_GRIP);
            if (mob.tickCount >= 40 && mob.tickCount % 20 == 0
                    && (!(server.getEntity(hold.hugger()) instanceof FacehuggerEntity hugger) || !hugger.holds(mob)))
            {
                release(mob, hold.hugger());
            }
            else
            {
                freeze(mob);
            }
        }
    }

    @SubscribeEvent
    public static void afterHostTick(EntityTickEvent.Post event)
    {
        if (event.getEntity() instanceof Mob mob && mob.level().isClientSide && mob.hasData(ModAttachments.FACEHUGGER_GRIP))
        {
            // Keep network interpolation and gravity working. Freeze only the model's age and gait inputs.
            mob.tickCount--;
            mob.walkAnimation.update(0, 1);
        }
    }

}
