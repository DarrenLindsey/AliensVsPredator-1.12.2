/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import java.util.List;

import javax.annotation.Nullable;

import org.avp.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * A treadmill: lead a pig or wolf onto it and it runs, powering Shell Constructors/Storages around it and
 * pushing FE into neighbouring machines. Only the front block has a block entity. Derived from Sync's
 * TileEntityTreadmill by iChun (LGPL-3.0).
 */
public class TreadmillBlockEntity extends BlockEntity
{
    public static final int MAX_RUN = 12000;

    @Nullable
    public Mob latchedEnt;
    public int latchedEntId = -1;
    public float latchedHealth;
    public int timeRunning;

    /** It only gives power out; machines that ask it for energy get nothing. */
    public final IEnergyStorage energy = new IEnergyStorage()
    {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate)
        {
            return 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate)
        {
            return 0;
        }

        @Override
        public int getEnergyStored()
        {
            return 0;
        }

        @Override
        public int getMaxEnergyStored()
        {
            return 0;
        }

        @Override
        public boolean canExtract()
        {
            return true;
        }

        @Override
        public boolean canReceive()
        {
            return false;
        }
    };

    public TreadmillBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.TREADMILL.get(), pos, state);
    }

    /** The way the runner faces is the opposite of this. */
    public Direction face()
    {
        BlockState state = getBlockState();
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.SOUTH;
    }

    /** The middle of the two-block track, where the runner stands. */
    public Vec3 mid()
    {
        Direction f = face();
        return new Vec3(worldPosition.getX() + 0.5 + f.getStepX() * 0.5, worldPosition.getY() + 0.175, worldPosition.getZ() + 0.5 + f.getStepZ() * 0.5);
    }

    public static boolean isEntityValidForTreadmill(Entity entity)
    {
        return entity instanceof Mob mob && Sync.TREADMILL_RUNNERS.containsKey(entity.getType()) && !mob.isBaby()
                && !(entity instanceof TamableAnimal tame && tame.isOrderedToSit());
    }

    public void latch(Mob mob)
    {
        latchedEnt = mob;
        latchedHealth = mob.getHealth();
        timeRunning = 0;
        place(mob);
        sync();
    }

    private void place(Mob mob)
    {
        Vec3 m = mid();
        mob.moveTo(m.x, m.y, m.z, face().getOpposite().toYRot(), 0F);
        mob.setDeltaMovement(Vec3.ZERO);
    }

    /** Throws the runner off the end of the track. */
    public void fling(Entity ent, double speed)
    {
        Direction f = face();
        ent.setDeltaMovement(f.getStepX() * speed, ent.getDeltaMovement().y, f.getStepZ() * speed);
        ent.hurtMarked = true;
    }

    public void unlatch()
    {
        latchedEnt = null;
        timeRunning = 0;
        sync();
    }

    public float powerOutput()
    {
        if (latchedEnt == null)
        {
            return 0F;
        }
        float power = Sync.TREADMILL_RUNNERS.getOrDefault(latchedEnt.getType(), 0);
        if (latchedEnt instanceof TamableAnimal tame && tame.isTame())
        {
            power = power / 2 + power / 4; // tamed ones don't run as hard
        }
        return power + Mth.clamp((float) timeRunning / MAX_RUN, 0F, 1F) * 2F;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TreadmillBlockEntity tm)
    {
        if (level.isClientSide)
        {
            tm.clientTick(level);
        }
        else
        {
            tm.serverTick(level);
        }
    }

    private void clientTick(Level level)
    {
        if ((latchedEnt == null || !latchedEnt.isAlive()) && latchedEntId != -1 && level.getGameTime() % 27L == 0L)
        {
            if (level.getEntity(latchedEntId) instanceof Mob mob && mob.position().distanceTo(mid()) < 7D)
            {
                latchedEnt = mob;
                latchedHealth = mob.getHealth();
            }
        }
        if (latchedEntId == -1)
        {
            latchedEnt = null;
        }
        if (latchedEnt != null)
        {
            place(latchedEnt);
            timeRunning = Math.min(MAX_RUN, timeRunning + 1);
            // legs going faster the longer it runs (Sync: limbSwingAmount 1.5 to 5)
            latchedEnt.walkAnimation.update(1.5F + 3.5F * Mth.clamp((float) timeRunning / MAX_RUN, 0F, 1F), 0.4F);
            if (0.3F + Mth.clamp((float) timeRunning / MAX_RUN, 0F, 1F) * 0.7F > level.random.nextFloat())
            {
                spawnParticles(level);
            }
        }
    }

    private void spawnParticles(Level level)
    {
        Direction f = face();
        double xv = -f.getStepX() * 3.0, zv = -f.getStepZ() * 3.0;
        BlockPos at = level.random.nextBoolean() ? worldPosition : worldPosition.relative(f);
        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, getBlockState()), at.getX() + level.random.nextDouble(), at.getY() + 0.4,
                at.getZ() + level.random.nextDouble(), xv, 0, zv);
        if (timeRunning == MAX_RUN && level.random.nextFloat() < 0.2F)
        {
            level.addParticle(ParticleTypes.LARGE_SMOKE, at.getX() + level.random.nextDouble(), at.getY() + 0.4, at.getZ() + level.random.nextDouble(),
                    xv * 0.01, 0, zv * 0.01);
        }
    }

    private void serverTick(Level level)
    {
        Vec3 m = mid();
        if (latchedEnt != null && (!latchedEnt.isAlive() || latchedEnt.isRemoved()))
        {
            unlatch();
        }
        if (latchedEnt == null && latchedEntId != -1)
        {
            // after loading: pick the runner back up if it's still standing on the belt
            latchedEntId = -1;
            AABB aabb = new AABB(m, m).inflate(0.4);
            for (Entity ent : level.getEntities((Entity) null, aabb, TreadmillBlockEntity::isEntityValidForTreadmill))
            {
                latch((Mob) ent);
                break;
            }
            sync();
        }
        AABB box = latchedEnt != null ? latchedEnt.getBoundingBox().deflate(0.1) : new AABB(m, m).inflate(0.15, 0.005, 0.15);
        List<Entity> list = level.getEntities((Entity) null, box);
        if (latchedEnt != null)
        {
            boolean remove = false;
            sendEnergyToNearbyDevices(level);
            if (latchedEnt instanceof TamableAnimal tame)
            {
                if (tame.isOrderedToSit())
                {
                    remove = true;
                }
                if (!tame.isTame())
                {
                    tame.setPersistenceRequired(); // stops it despawning
                }
            }
            else
            {
                latchedEnt.setPersistenceRequired();
            }
            for (Entity ent : list)
            {
                if (ent != latchedEnt && ent instanceof LivingEntity && !(ent instanceof Player))
                {
                    fling(ent, 0.9); // anything else on the belt gets thrown off, and so does the runner
                    remove = true;
                }
            }
            if (!list.contains(latchedEnt) || remove || latchedHealth > latchedEnt.getHealth())
            {
                if (latchedHealth <= latchedEnt.getHealth())
                {
                    fling(latchedEnt, 1.3);
                }
                unlatch();
            }
            else
            {
                latchedHealth = latchedEnt.getHealth();
                place(latchedEnt);
                latchedEnt.getNavigation().stop();
                if (timeRunning < MAX_RUN)
                {
                    timeRunning++;
                }
            }
        }
        else
        {
            for (Entity ent : list)
            {
                if (isEntityValidForTreadmill(ent))
                {
                    latch((Mob) ent);
                    break;
                }
            }
        }
    }

    /** Shares the output (FE = power / energyRatio) between neighbours that take FE, except shell machines. */
    private void sendEnergyToNearbyDevices(Level level)
    {
        float power = powerOutput() / (float) Sync.energyRatio();
        IEnergyStorage[] handlers = new IEnergyStorage[Direction.values().length];
        int count = 0;
        for (Direction dir : Direction.values())
        {
            if (dir == Direction.UP)
            {
                continue;
            }
            BlockPos at = worldPosition.relative(dir);
            if (level.getBlockEntity(at) instanceof ShellMachineBlockEntity || level.getBlockEntity(at) instanceof TreadmillBlockEntity)
            {
                continue;
            }
            IEnergyStorage energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, at, dir.getOpposite());
            if (energy != null)
            {
                count++;
                if (energy.receiveEnergy((int) power, true) > 0)
                {
                    handlers[dir.ordinal()] = energy;
                }
            }
        }
        for (IEnergyStorage handler : handlers)
        {
            if (handler != null)
            {
                handler.receiveEnergy(Math.max(Math.round(power / count), 1), false);
            }
        }
    }

    public void sync()
    {
        if (level != null && !level.isClientSide)
        {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        tag.putInt("latchedID", latchedEnt != null ? latchedEnt.getId() : -1);
        tag.putInt("timeRunning", timeRunning);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        latchedEntId = tag.getInt("latchedID");
        timeRunning = tag.getInt("timeRunning");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries)
    {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public AABB renderBox()
    {
        return new AABB(worldPosition).inflate(1, 0, 1);
    }
}
