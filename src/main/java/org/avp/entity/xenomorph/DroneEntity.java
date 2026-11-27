package org.avp.entity.xenomorph;

import javax.annotation.Nullable;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.registry.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Drone (1.12.2 EntityDrone): the first adult Xenomorph - what a Chestburster grows into.
 *
 * Hunts players and animals (never other Xenomorphs, and never a host carrying an embryo),
 * climbs walls, leaps, calls nearby Xenomorphs when attacked, bleeds acid on whoever hits it,
 * and eats royal jelly. Later it will build hive resin and mature into a Warrior.
 */
public class DroneEntity extends XenomorphEntity
{
    public static final ResourceLocation WARRIOR = ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "warrior");
    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WEAVER_WORKING = SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.BOOLEAN);
    private float previousCrawlBlend;
    private float crawlBlend;
    private int workPoseTicks;
    private float previousWorkBlend;
    private float workBlend;

    public DroneEntity(EntityType<? extends DroneEntity> type, Level level)
    {
        super(type, level);
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes()
    {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75)
                .add(Attributes.SAFE_FALL_DISTANCE, 64.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(CLIMBING, false);
        builder.define(WEAVER_WORKING, false);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        if (isWeaver())
        {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(1, new XenoBrain.EvadeAttackerGoal(this));
            if (AvpConfig.server(AvpConfig.SERVER.smartXenomorphs))
            {
                goalSelector.addGoal(1, new XenoBrain.AvoidTurretGoal(this));
            }
            goalSelector.addGoal(3, new HiveGoals.FeedFromLarderGoal(this));
            goalSelector.addGoal(5, new HiveGoals.ReturnToHiveGoal(this));
            goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        }
        else
        {
            goalSelector.addGoal(3, new ChaseVillagerGoal(this));
            addHunterGoals(1.0);
        }
        goalSelector.addGoal(isWeaver() ? 2 : 1, new HiveGoals.CarryHostGoal(this));
        goalSelector.addGoal(5, new HiveGoals.BurrowGoal(this));
        goalSelector.addGoal(4, new HiveGoals.AssignedWorkGoal(this));
        if (this instanceof BuilderDroneEntity)
        {
            goalSelector.addGoal(2, new HiveGoals.SealLeakGoal(this));
        }
    }

    /** A villager's panic speed is higher than a drone's ordinary melee pursuit speed. */
    private static final class ChaseVillagerGoal extends MeleeAttackGoal
    {
        private static final double SPRINT = 3.8;
        private final DroneEntity drone;

        ChaseVillagerGoal(DroneEntity drone)
        {
            super(drone, SPRINT, true);
            this.drone = drone;
        }

        @Override
        public boolean canUse()
        {
            return drone.getTarget() instanceof Villager && super.canUse();
        }

        @Override
        public boolean canContinueToUse()
        {
            return drone.getTarget() instanceof Villager && super.canContinueToUse();
        }

        @Override
        public void start()
        {
            super.start();
            drone.chasingVillager = true;
        }

        @Override
        public void stop()
        {
            drone.chasingVillager = false;
            super.stop();
        }
    }

    private boolean chasingVillager;

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (chasingVillager && getTarget() instanceof Villager villager && onGround() && !horizontalCollision
                && Math.abs(getY() - villager.getY()) <= 0.5 && getSensing().hasLineOfSight(villager))
        {
            // Steer after navigation updates its waypoint so the drone follows the moving target on clear ground.
            double speed = isWithinMeleeAttackRange(villager) ? 2.7 : ChaseVillagerGoal.SPRINT;
            getMoveControl().setWantedPosition(villager.getX(), villager.getY(), villager.getZ(), speed);
        }
    }

    @Override
    protected ResourceLocation matureInto()
    {
        if (isRoyalDrone() && (hive() == null || hive().needsStarterEgg()))
        {
            return null;
        }
        return WARRIOR;
    }

    @Override
    protected int maturityTime()
    {
        return AvpConfig.server(AvpConfig.SERVER.droneMatureTicks);
    }

    @Override
    protected int maturityJelly()
    {
        return 12_800;
    }

    @Override
    protected boolean canCrawl()
    {
        return true;
    }

    /** Film Drones stand taller than the classic ones. */
    @Override
    protected float filmScale()
    {
        return 1.25F;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!level().isClientSide && tickCount % 100 == 37 && !isBonded() && level() instanceof net.minecraft.server.level.ServerLevel server)
        {
            takeUpCaste(server);
            if (isRemoved())
            {
                return;
            }
        }
        if (!level().isClientSide)
        {
            entityData.set(CLIMBING, wantsToClimb());
            if (workPoseTicks > 0 && --workPoseTicks == 0)
            {
                entityData.set(WEAVER_WORKING, false);
            }
        }
        else
        {
            previousCrawlBlend = crawlBlend;
            crawlBlend = net.minecraft.util.Mth.approach(crawlBlend, isCrawling() ? 1.0F : 0.0F, 0.2F);
            previousWorkBlend = workBlend;
            workBlend = net.minecraft.util.Mth.approach(workBlend, entityData.get(WEAVER_WORKING) ? 1 : 0, .24F);
        }
    }

    public float crawlBlend(float partialTick)
    {
        return net.minecraft.util.Mth.lerp(partialTick, previousCrawlBlend, crawlBlend);
    }

    public void showWeaverWork()
    {
        if (!level().isClientSide && isWeaver())
        {
            workPoseTicks = 14;
            entityData.set(WEAVER_WORKING, true);
        }
    }

    public float weaverWorkBlend(float partialTick)
    {
        return net.minecraft.util.Mth.lerp(partialTick, previousWorkBlend, workBlend);
    }

    @Override
    protected PathNavigation createNavigation(Level level)
    {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean onClimbable()
    {
        return entityData.get(CLIMBING);
    }

    private boolean forceFound;

    /** The founding digger died: the nearest free Drone takes over the tunnel straight away. */
    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source)
    {
        super.die(source);
        org.avp.world.hive.Hive hive = hive();
        if (hive == null || hive.state() != org.avp.world.hive.Hive.State.FOUNDING || !getUUID().equals(hive.digger())
                || !(level() instanceof net.minecraft.server.level.ServerLevel server))
        {
            return;
        }
        DroneEntity next = server.getEntitiesOfClass(DroneEntity.class, getBoundingBox().inflate(128),
                d -> d != this && d.canFound() && (d.hiveId() == null || d.hiveId().equals(hive.id())))
                .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        hive.setDigger(null);
        if (next != null)
        {
            next.setHiveId(hive.id());
            next.setTarget(null);
            hive.setDigger(next.getUUID());
            next.setState("TAKING OVER THE DIG");
        }
        org.avp.world.hive.HiveData.get(server).changed();
    }

    /** Debug (/avp hive found): start founding a new hive right now, ignoring the hive spacing. */
    public void forceFoundHive()
    {
        forceFound = true;
        setHiveId(null);
        setTarget(null);
    }

    boolean takeForceFound()
    {
        boolean force = forceFound;
        forceFound = false;
        return force;
    }

    public boolean isRoyalDrone()
    {
        return getType() == org.avp.registry.ModEntities.ROYAL_DRONE.get();
    }

    public boolean canFound()
    {
        return isAlive() && !isBonded() && !isVehicle() && (getClass() == DroneEntity.class || this instanceof BuilderDroneEntity);
    }

    /** Converts the founder before any terrain work and hands off the same in-progress hive. */
    public void appointFoundingBuilder(net.minecraft.server.level.ServerLevel level, org.avp.world.hive.Hive hive)
    {
        if (getClass() != DroneEntity.class || !canFound() || !getUUID().equals(hive.digger()))
        {
            return;
        }
        DroneEntity builder = morphIntoCaste(level, org.avp.registry.ModEntities.BUILDER_DRONE.get());
        if (builder != null)
        {
            hive.setDigger(builder.getUUID());
            if (getUUID().equals(hive.heir()))
            {
                hive.setHeir(null);
            }
            org.avp.world.hive.HiveData.get(level).changed();
        }
    }

    /** Its job in its hive: a plain Drone is a worker; Builder and Coater Drones are their own castes. */
    public String job()
    {
        return hive() == null ? "" : "WORKER";
    }

    /**
     * A founded hive keeps a fixed number of Builder and Coater Drones. When it's short of one, a
     * plain worker Drone (not the heir) changes into it - for good.
     */
    private void takeUpCaste(net.minecraft.server.level.ServerLevel level)
    {
        org.avp.world.hive.Hive hive = hive();
        if (getClass() != DroneEntity.class || isRoyalDrone() || hive == null || hive.state() != org.avp.world.hive.Hive.State.ACTIVE
                || getUUID().equals(hive.heir()) || getTarget() != null || isVehicle() || isOnForagingTrip())
        {
            return;
        }
        java.util.List<DroneEntity> castes = level.getEntitiesOfClass(DroneEntity.class,
                new net.minecraft.world.phys.AABB(hive.core()).inflate(org.avp.world.hive.HiveData.maxRadius() + 32),
                d -> d.isAlive() && hive.id().equals(d.hiveId()));
        if (castes.stream().noneMatch(d -> d != this && d.getClass() == DroneEntity.class && !d.getUUID().equals(hive.heir())))
        {
            return; // Keep a dedicated hunter, even when the hive is short on Weavers.
        }
        long builders = castes.stream().filter(d -> d instanceof BuilderDroneEntity).count();
        long coaters = castes.stream().filter(d -> d instanceof CoaterDroneEntity).count();
        net.minecraft.world.entity.EntityType<? extends DroneEntity> next =
                builders < AvpConfig.server(AvpConfig.SERVER.hiveBuilders) ? org.avp.registry.ModEntities.BUILDER_DRONE.get()
                : coaters < AvpConfig.server(AvpConfig.SERVER.hiveCoaters) ? org.avp.registry.ModEntities.COATER_DRONE.get() : null;
        if (next == null)
        {
            return;
        }
        morphIntoCaste(level, next);
    }

    @javax.annotation.Nullable
    private DroneEntity morphIntoCaste(net.minecraft.server.level.ServerLevel level, EntityType<? extends DroneEntity> next)
    {
        DroneEntity morph = next.create(level);
        if (morph == null)
        {
            return null;
        }
        morph.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
        morph.setHiveId(hiveId());
        morph.feed(hunger() - morph.hunger());
        morph.setHealth(morph.getMaxHealth() * getHealth() / getMaxHealth());
        if (hasCustomName())
        {
            morph.setCustomName(getCustomName());
            morph.setCustomNameVisible(isCustomNameVisible());
        }
        if (isPersistenceRequired())
        {
            morph.setPersistenceRequired();
        }
        if (!level.addFreshEntity(morph))
        {
            return null;
        }
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, getX(), getY() + 1, getZ(), 30, 0.4, 0.6, 0.4, 0.05);
        level.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.SLIME_SQUISH, net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.5F);
        discard();
        return morph;
    }

    /** Builders lay hivestone floors, bridges and seals. */
    public boolean isBuilder()
    {
        return this instanceof BuilderDroneEntity && hive() != null;
    }

    /** Coaters climb the walls and ceilings and spray resin over them. */
    public boolean isCoater()
    {
        return this instanceof CoaterDroneEntity && hive() != null;
    }

    /** The two specialized maintenance castes, even before they join a hive. */
    boolean isWeaver()
    {
        return this instanceof BuilderDroneEntity || this instanceof CoaterDroneEntity;
    }

    @Override
    public boolean wantsToHunt(LivingEntity target)
    {
        return (!isWeaver() || isBonded())
                && (!isRoyalDrone() || hive() != null || !AvpConfig.server(AvpConfig.SERVER.hives) || target == getLastHurtByMob())
                && (target == getLastHurtByMob() || !isCommittedToHiveWork()) && super.wantsToHunt(target);
    }

    boolean isCommittedToHiveWork()
    {
        var home = hive();
        return home != null && home.work().job(getUUID(), level().getGameTime()) != null && !isCriticallyHungry();
    }

    @Override
    public void setTarget(@Nullable LivingEntity target)
    {
        if (target == null || (!isWeaver() || isBonded())
                && (target == getLastHurtByMob() || !isCommittedToHiveWork()))
        {
            super.setTarget(target);
        }
    }

    @Override
    public boolean isRoyalLine()
    {
        return true;
    }

    /** Set while it lets go of what it carried (so a carried player's dismount isn't blocked). */
    public boolean releasing;

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale)
    {
        if (!isWeaver() && !isCrawling() && passenger instanceof Mob && !(passenger instanceof OvamorphEntity))
        {
            // Huddle the host between the forearms. Keep the normal mount point in tight spaces.
            double height = Math.max(.4, 1.24 - passenger.getBbHeight() * .55);
            double reach = .53 + passenger.getBbWidth() * .12;
            Vec3 offset = new Vec3(0, height, reach).scale(getScale()).yRot(-getYRot() * Mth.DEG_TO_RAD);
            Vec3 feet = position().add(offset);
            if (!level().getBlockCollisions(passenger, passenger.getBoundingBox().move(feet.subtract(passenger.position())))
                    .iterator().hasNext())
            {
                return offset.add(passenger.getVehicleAttachmentPoint(this));
            }
        }
        return super.getPassengerAttachmentPoint(passenger, dimensions, scale);
    }

    /**
     * A Drone from a hive doesn't kill prey it has worn down: it subdues it and carries it home -
     * hosts to be cocooned for the eggs, and (with the larder on) other prey as food. Players too,
     * with "Cocoon Players". Hunger can turn other prey into a meal, but live hosts stay reserved.
     */
    boolean canCapture(LivingEntity prey)
    {
        org.avp.world.hive.Hive hive = hive();
        if (isWeaver() || !isPrey(prey) || hive == null || hive.state() != org.avp.world.hive.Hive.State.ACTIVE
                || isVehicle() || prey.isVehicle() || prey.isPassenger()
                || prey.getBbWidth() > 1.5F || prey.getBbHeight() > 2.3F)
        {
            return false;
        }
        boolean host = org.avp.entity.parasite.FacehuggerEntity.isValidHost(prey);
        if (prey instanceof net.minecraft.world.entity.player.Player player)
        {
            return AvpConfig.server(AvpConfig.SERVER.xenosCocoonPlayers);
        }
        return prey instanceof net.minecraft.world.entity.Mob && !prey.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD)
                && (host ? AvpConfig.server(AvpConfig.SERVER.xenosCocoonHosts)
                        : hunger() >= 20 && AvpConfig.server(AvpConfig.SERVER.hiveLarder));
    }

    private boolean trySubdue(LivingEntity prey)
    {
        if (prey.getHealth() - getAttributeValue(Attributes.ATTACK_DAMAGE) > prey.getMaxHealth() * 0.4F || !prey.startRiding(this, true))
        {
            return false;
        }
        if (prey instanceof net.minecraft.world.entity.player.Player player)
        {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.avp.captured"), true);
        }
        prey.setHealth(Math.max(1.0F, prey.getMaxHealth() * 0.2F));
        // too weak to fight back while carried
        prey.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 600, 4, false, false));
        prey.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN, 600, 4, false, false));
        playSound(ModSounds.ALIEN_ATTACK.get(), 0.8F, 0.7F);
        setTarget(null);
        return true;
    }

    @Override
    public boolean doHurtTarget(Entity target)
    {
        if (!level().isClientSide && target instanceof LivingEntity prey)
        {
            if (PreyCapture.blocksAttack(this, prey))
            {
                return false;
            }
            if (canCapture(prey))
            {
                if (getTarget() == prey)
                {
                    PreyCapture.reserve(this, prey);
                }
                if (trySubdue(prey))
                {
                    return true;
                }
            }
        }
        boolean hit = super.doHurtTarget(target);
        if (hit)
        {
            playSound(ModSounds.ALIEN_ATTACK.get(), 0.8F, 0.9F + random.nextFloat() * 0.2F);
        }
        return hit;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return ModSounds.ALIEN_LIVING.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source)
    {
        return ModSounds.ALIEN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return ModSounds.ALIEN_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state)
    {
        playSound(net.minecraft.sounds.SoundEvents.SPIDER_STEP, 0.15F, 0.7F);
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 200;
    }
}
