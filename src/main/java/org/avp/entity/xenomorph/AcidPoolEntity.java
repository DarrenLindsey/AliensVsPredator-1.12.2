package org.avp.entity.xenomorph;

import org.avp.config.AvpConfig;
import org.avp.registry.ModDamageTypes;
import org.avp.registry.ModEntities;
import org.avp.registry.ModTags;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AcidPoolEntity extends Entity
{
    private static final int LIFETIME = 100;
    private int remaining = LIFETIME;

    public AcidPoolEntity(EntityType<? extends AcidPoolEntity> type, Level level)
    {
        super(type, level);
    }

    /** A wound from something (not fire, acid, falling or drowning) leaves acid under the Xenomorph. */
    public static void bleed(LivingEntity xeno, DamageSource hit)
    {
        if (hit.is(DamageTypeTags.IS_FIRE) || hit.is(ModDamageTypes.ACID) || hit.getDirectEntity() == null && hit.getEntity() == null)
        {
            return;
        }
        spill(xeno);
    }

    /** Leaves (or refreshes) an acid pool on the floor under the Xenomorph, whatever wounded it. */
    public static void spill(LivingEntity xeno)
    {
        if (!(xeno.level() instanceof ServerLevel level))
        {
            return;
        }
        Vec3 feet = xeno.position();
        var floor = level.clip(new ClipContext(feet.add(0, 0.2, 0), feet.subtract(0, 8, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, xeno));
        if (floor.getType() == HitResult.Type.MISS || !level.getFluidState(floor.getBlockPos()).isEmpty())
        {
            return;
        }
        Vec3 at = floor.getLocation().add(0, 0.015, 0);
        for (AcidPoolEntity pool : level.getEntitiesOfClass(AcidPoolEntity.class, new AABB(at, at).inflate(0.8, 0.15, 0.8)))
        {
            pool.remaining = LIFETIME;
            return;
        }
        AcidPoolEntity pool = ModEntities.ACID_POOL.get().create(level);
        if (pool != null)
        {
            pool.setPos(at);
            level.addFreshEntity(pool);
        }
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!(level() instanceof ServerLevel level))
        {
            return;
        }
        if (--remaining <= 0)
        {
            discard();
            return;
        }
        if (tickCount % 20 != 0)
        {
            return;
        }
        level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.08, getZ(), 2, 0.4, 0.02, 0.4, 0.012);
        float damage = (float) AvpConfig.server(AvpConfig.SERVER.xenoAcidSplashDamage);
        if (damage > 0)
        {
            DamageSource acid = ModDamageTypes.of(level, ModDamageTypes.ACID);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(0, 0.25, 0),
                    entity -> entity.isAlive() && !entity.isSpectator() && !entity.getType().is(ModTags.XENOMORPHS)))
            {
                victim.hurt(acid, damage);
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag)
    {
        remaining = tag.getInt("Remaining");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag)
    {
        tag.putInt("Remaining", remaining);
    }
}
