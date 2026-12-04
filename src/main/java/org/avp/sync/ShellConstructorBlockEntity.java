/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import org.avp.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * The W-Y Shell Constructor: given a player's DNA it prints a new, empty shell of them, powered by treadmills
 * or FE. Derived from Sync's TileEntityShellConstructor by iChun (LGPL-3.0).
 */
public class ShellConstructorBlockEntity extends ShellMachineBlockEntity
{
    public float constructionProgress;
    public int doorTime;
    public boolean doorOpen;
    private float prevPower;
    private int rfBuffer;

    public final IEnergyStorage energy = new IEnergyStorage()
    {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate)
        {
            int needed = Math.max((int) Math.ceil(Sync.constructionPower() - constructionProgress), 0);
            if (needed == 0 || !hasOwner())
            {
                return 0;
            }
            int pow = Math.min(Math.min(maxReceive, 24), needed);
            if (!simulate)
            {
                powReceived += pow * Sync.energyRatio();
            }
            return pow;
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
            return false;
        }

        @Override
        public boolean canReceive()
        {
            return (int) Math.ceil(Sync.constructionPower() - constructionProgress) > 0;
        }
    };

    public ShellConstructorBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.SHELL_CONSTRUCTOR.get(), pos, state);
    }

    @Override
    public boolean isConstructor()
    {
        return true;
    }

    public boolean isPowered()
    {
        return hasOwner();
    }

    public boolean isComplete()
    {
        return constructionProgress >= Sync.constructionPower();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ShellConstructorBlockEntity sc)
    {
        if (sc.isPowered())
        {
            float power = sc.powerAmount();
            if (!level.isClientSide && level.getGameTime() % 200L == 0 && sc.prevPower != power)
            {
                sc.prevPower = power;
                ServerPlayer player = sc.getPlayerIfAvailable();
                if (player != null)
                {
                    ShellHandler.updatePlayerOfShells(player);
                }
            }
            sc.constructionProgress = Math.min(sc.constructionProgress + power, Sync.constructionPower());
            if (!level.isClientSide && level.getGameTime() % 40L == 0)
            {
                level.updateNeighbourForOutputSignal(pos, state.getBlock()); // comparators
            }
        }
        if (sc.doorOpen)
        {
            if (sc.doorTime < Sync.ANIMATION_TIME)
            {
                sc.doorTime++;
            }
            if (!level.isClientSide && sc.doorTime == Sync.ANIMATION_TIME
                    && level.getEntities(null, new AABB(pos).expandTowards(0, 1, 0)).isEmpty())
            {
                sc.doorOpen = false;
                sc.syncToClients();
            }
        }
        else if (sc.doorTime > 0)
        {
            sc.doorTime--;
        }
        if (level instanceof ServerLevel server)
        {
            if (sc.hasOwner() && !ShellHandler.isShellAlreadyRegistered(sc))
            {
                ShellHandler.addShell(sc.playerUUID, sc, true);
            }
            sc.serverTick(server);
            // tell clients the FE intake when it changes much, so they can animate between updates
            sc.rfBuffer += Math.abs(sc.powReceived - sc.rfIntake);
            if ((float) sc.rfBuffer / Math.max(1, Sync.constructionPower()) > 0.05F
                    || sc.powReceived != 0 && Math.abs((float) (sc.powReceived - sc.rfIntake) / sc.powReceived) > 0.1F
                    || sc.powReceived == 0 && sc.rfIntake != 0)
            {
                sc.rfIntake = sc.powReceived;
                sc.rfBuffer = 0;
                sc.syncToClients();
            }
            sc.powReceived = 0;
        }
    }

    @Override
    protected void openForExit()
    {
        doorOpen = true;
    }

    @Override
    public float getBuildProgress()
    {
        return constructionProgress;
    }

    @Override
    public void reset()
    {
        super.reset();
        constructionProgress = 0F;
    }

    @Override
    protected void writeShared(CompoundTag tag, boolean toDisk)
    {
        super.writeShared(tag, toDisk);
        tag.putFloat("constructionProgress", constructionProgress);
        tag.putBoolean("doorOpen", doorOpen);
    }

    @Override
    protected void readShared(CompoundTag tag)
    {
        super.readShared(tag);
        constructionProgress = tag.getFloat("constructionProgress");
        doorOpen = tag.getBoolean("doorOpen");
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
    }
}
