package org.avp.entity.parasite;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.registry.ModAttachments;
import org.avp.registry.ModDamageTypes;
import org.avp.registry.ModSounds;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Grows embryos inside their hosts (1.12.2 Organism.onTick + Embryo.grow).
 * Near the end the host feels sick; at the end the Chestburster comes out and the host dies.
 */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class EmbryoEvents
{
    /** What comes out of a "standard" embryo. Registered with the Chestburster (next creature). */
    public static final ResourceLocation CHESTBURSTER = ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "chestburster");

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event)
    {
        if (!(event.getEntity() instanceof LivingEntity host) || host.level().isClientSide || !host.hasData(ModAttachments.EMBRYO))
        {
            return;
        }
        if (host instanceof Player player && (player.isCreative() || player.isSpectator()))
        {
            return; // paused in creative
        }
        Embryo embryo = host.getData(ModAttachments.EMBRYO);
        if (embryo.age() >= embryo.gestation())
        {
            if (host.tickCount % 20 == Math.floorMod(host.getId(), 20))
            {
                burst(host);
            }
            return;
        }
        embryo = embryo.older();
        host.setData(ModAttachments.EMBRYO, embryo);

        if (embryo.isLate() && AvpConfig.server(AvpConfig.SERVER.embryoSymptoms) && host.tickCount % 40 == 0)
        {
            host.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0, false, false));
            host.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1, false, false));
            host.addEffect(new MobEffectInstance(MobEffects.HUNGER, 80, 1, false, false));
        }
    }

    /** The end: it comes out of the host's chest. */
    public static void burst(LivingEntity host)
    {
        if (!(host.level() instanceof ServerLevel level))
        {
            return;
        }
        var hive = AvpConfig.server(AvpConfig.SERVER.hives) ? org.avp.world.hive.HiveData.get(level)
                .broodHive(host.blockPosition(), level.getGameTime()).orElse(null) : null;
        if (hive != null && !hive.hasPopulationRoom(level.getGameTime()))
        {
            hive = null; // a full hive doesn't take it, but an embryo can't wait forever: it's born wild
        }
        String kind = host.hasData(ModAttachments.EMBRYO) ? host.getData(ModAttachments.EMBRYO).kind() : EmbryoKinds.STANDARD;
        // Leave gestation intact if the game cannot create or add the offspring yet.
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(EmbryoKinds.burster(kind))
                .or(() -> BuiltInRegistries.ENTITY_TYPE.getOptional(CHESTBURSTER)).orElse(null);
        if (type == null)
        {
            return;
        }
        Entity burster = type.create(level, null, host.blockPosition(), MobSpawnType.BREEDING, false, false);
        if (burster == null)
        {
            return;
        }
        burster.moveTo(host.getX(), host.getY() + host.getBbHeight() * 0.5, host.getZ(), host.getYRot(), 0);
        if (burster instanceof org.avp.entity.xenomorph.ChestbursterEntity chestburster)
        {
            if (EmbryoKinds.VILLAGE_FOUNDER.equals(kind))
            {
                chestburster.setAdult(org.avp.entity.xenomorph.ChestbursterEntity.ROYAL_DRONE);
                chestburster.setPersistenceRequired();
            }
            else
            {
                chestburster.setAdult(EmbryoKinds.adult(kind));
            }
        }
        if (hive != null && burster instanceof org.avp.entity.xenomorph.XenomorphEntity xeno)
        {
            xeno.setHiveId(hive.id());
        }
        if (!level.addFreshEntity(burster))
        {
            return;
        }
        host.removeData(ModAttachments.EMBRYO);
        level.playSound(null, host.blockPosition(), ModSounds.CHESTBURSTER_BURST.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                host.getX(), host.getY() + host.getBbHeight() * 0.6, host.getZ(), 60, 0.25, 0.25, 0.25, 0.2);
        host.hurt(ModDamageTypes.of(level, ModDamageTypes.CHESTBURSTER), Float.MAX_VALUE);
    }

    private EmbryoEvents()
    {
    }
}
