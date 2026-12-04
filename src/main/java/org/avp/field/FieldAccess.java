package org.avp.field;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import org.avp.entity.joe.WorkingJoeEntity;
import org.avp.entity.xenomorph.XenomorphEntity;
import org.avp.registry.ModArmor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Who may pass through a Containment Field. In order: spectators and creative players; the projector's owner and
 * trusted players (a Joe-form player passes as themselves); Working Joes and bonded Xenos whose owner passes. Anything
 * else is blocked, items and projectiles included.
 */
public final class FieldAccess
{
    /** Projectors loaded in each level, so the client (which has no ownership map) can find the one a block belongs to. */
    private static final Map<Level, Set<FieldProjectorBlockEntity>> LOADED = new WeakHashMap<>();

    static void loaded(FieldProjectorBlockEntity projector)
    {
        synchronized (LOADED)
        {
            LOADED.computeIfAbsent(projector.getLevel(), l -> Collections.newSetFromMap(new WeakHashMap<>())).add(projector);
        }
    }

    static void unloaded(FieldProjectorBlockEntity projector)
    {
        synchronized (LOADED)
        {
            Set<FieldProjectorBlockEntity> set = LOADED.get(projector.getLevel());
            if (set != null)
            {
                set.remove(projector);
            }
        }
    }

    /** The projector a field block belongs to: exact on the server, by shape bounds on the client. */
    @Nullable
    public static FieldProjectorBlockEntity projectorFor(Level level, BlockPos field)
    {
        if (level instanceof ServerLevel server)
        {
            BlockPos owner = FieldOwnership.get(server).owner(field);
            if (owner == null || !level.isLoaded(owner))
            {
                return null;
            }
            BlockEntity be = level.getBlockEntity(owner);
            return be instanceof FieldProjectorBlockEntity projector ? projector : null;
        }
        synchronized (LOADED)
        {
            Set<FieldProjectorBlockEntity> set = LOADED.get(level);
            if (set != null)
            {
                for (FieldProjectorBlockEntity projector : set)
                {
                    if (!projector.isRemoved() && projector.isUp() && projector.bounds().contains(field.getCenter()))
                    {
                        return projector;
                    }
                }
            }
        }
        return null;
    }

    public static boolean allows(Level level, BlockPos field, @Nullable Entity entity)
    {
        if (entity == null)
        {
            return false;
        }
        if (entity instanceof Player player && (player.isSpectator() || player.isCreative()))
        {
            return true;
        }
        FieldProjectorBlockEntity projector = projectorFor(level, field);
        return projector != null && allows(projector, entity);
    }

    public static boolean allows(FieldProjectorBlockEntity projector, Entity entity)
    {
        if (entity instanceof Player player)
        {
            return player.isSpectator() || player.isCreative() || projector.trusts(player.getUUID());
        }
        if (entity instanceof WorkingJoeEntity joe)
        {
            return trusts(projector, joe.owner());
        }
        if (entity instanceof XenomorphEntity xeno && xeno.bond() != null)
        {
            return trusts(projector, xeno.bond().owner);
        }
        return false;
    }

    /** Field boots on the feet: a wearer with access can stand on the field. */
    public static boolean wearsFieldBoots(Entity entity)
    {
        return entity instanceof LivingEntity living && living.getItemBySlot(EquipmentSlot.FEET).is(ModArmor.FIELD_BOOTS.get());
    }

    private static boolean trusts(FieldProjectorBlockEntity projector, @Nullable UUID id)
    {
        return id != null && projector.trusts(id);
    }

    private FieldAccess()
    {
    }
}
