/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import javax.annotation.Nullable;

import org.avp.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * The W-Y Shell Storage: step in (with a redstone signal and, if configured, power) and you can sync out to
 * another shell, leaving this body behind to come back to. Derived from Sync's TileEntityShellStorage by iChun
 * (LGPL-3.0).
 */
public class ShellStorageBlockEntity extends ShellMachineBlockEntity
{
    public boolean occupied;
    /** A body is stored here (the player synced away from it). */
    public boolean syncing;
    public boolean hasPower = true;
    public int occupationTime;
    /** Client only: the body to draw (a RemotePlayer, kept as Object so this class loads on servers). */
    @Nullable
    public Object clientBody;
    public String clientBodyFor = "";

    public final IEnergyStorage energy = new IEnergyStorage()
    {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate)
        {
            int need = Sync.storagePower();
            if (need == 0)
            {
                return 0;
            }
            int pow = Math.min(maxReceive, need);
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
            return Sync.storagePower() != 0;
        }
    };

    public ShellStorageBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.SHELL_STORAGE.get(), pos, state);
    }

    /** AvP: for storage variants with their own block entity type. */
    protected ShellStorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state)
    {
        super(type, pos, state);
    }

    /** AvP: whether the player's current body may be left here. A W-Y storage only keeps human bodies. */
    public boolean acceptsBodyOf(Player player)
    {
        return !player.getPersistentData().contains(BODY_FORM);
    }

    /** AvP, client: the skin of a Working Joe standing in this storage, or null to draw the stored player. */
    @Nullable
    public ResourceLocation joeBodyTexture()
    {
        return null;
    }

    @Override
    public boolean isConstructor()
    {
        return false;
    }

    /** A redstone signal on either block, and enough power if the config asks for it. */
    public boolean isPowered()
    {
        return level != null && (level.hasNeighborSignal(worldPosition) || level.hasNeighborSignal(worldPosition.above())) && hasPower;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ShellStorageBlockEntity ss)
    {
        if (!level.isClientSide && ss.occupied && !ss.syncing)
        {
            // the occupant walked out (or left)
            Player player = ss.getPlayerIfAvailable();
            if (player == null || player.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos)) > 0.75)
            {
                ss.occupied = false;
                ss.playerName = "";
                ss.playerUUID = null;
                ss.syncToClients();
            }
        }
        if (ss.syncing && ss.occupationTime > 0)
        {
            ss.occupationTime--;
            if (ss.occupationTime == 0)
            {
                if (ss.vacating)
                {
                    if (!level.isClientSide)
                    {
                        ShellHandler.removeShell(ss.playerUUID, ss);
                    }
                    ss.vacating = false;
                    ss.occupied = false;
                    ss.syncing = false;
                    ss.playerName = "";
                    ss.playerUUID = null;
                    ss.playerNBT = new CompoundTag();
                    if (!level.isClientSide)
                    {
                        ss.syncToClients();
                    }
                }
                else if (!level.isClientSide && ss.occupied && ss.isPowered() && ss.hasOwner() && !ShellHandler.isShellAlreadyRegistered(ss))
                {
                    ShellHandler.addShell(ss.playerUUID, ss, true);
                    ss.syncToClients();
                }
            }
        }
        if (level instanceof ServerLevel server)
        {
            ss.serverTick(server);
            if (!ss.isPowered() && ShellHandler.isShellAlreadyRegistered(ss))
            {
                // unregister but keep the body: it comes back when powered again
                ShellHandler.PLAYER_SHELLS.remove(ss.playerUUID, ss);
                var owner = ss.getPlayerIfAvailable();
                if (owner != null)
                {
                    ShellHandler.updatePlayerOfShells(owner);
                }
                ss.syncToClients();
            }
            else if (ss.playerNBT.contains("Inventory") && ss.isPowered() && ss.hasOwner() && !ShellHandler.isShellAlreadyRegistered(ss))
            {
                ShellHandler.addShell(ss.playerUUID, ss, true);
                ss.syncToClients();
            }
            int need = Sync.storagePower();
            float power = ss.powerAmount();
            if (power >= need && !ss.hasPower)
            {
                ss.hasPower = true;
                ss.syncToClients();
            }
            else if (power < need && ss.hasPower)
            {
                ss.hasPower = false;
                ss.syncToClients();
            }
            ss.powReceived = 0;
        }
    }

    @Override
    protected void afterArrival()
    {
        occupied = true;
    }

    @Override
    protected void openForExit()
    {
        occupied = true;
        occupationTime = Sync.ANIMATION_TIME;
    }

    @Override
    public void reset()
    {
        super.reset();
        syncing = false;
        clientBody = null;
        clientBodyFor = "";
        vacating = false;
        occupied = false;
        occupationTime = 0;
    }

    @Override
    protected void writeShared(CompoundTag tag, boolean toDisk)
    {
        super.writeShared(tag, toDisk);
        tag.putBoolean("occupied", occupied);
        tag.putBoolean("syncing", !(toDisk && holdBackFromSave()) && syncing);
        tag.putBoolean("hasPower", hasPower);
        tag.putInt("occupationTime", occupationTime);
    }

    @Override
    protected void readShared(CompoundTag tag)
    {
        super.readShared(tag);
        occupied = tag.getBoolean("occupied");
        syncing = tag.getBoolean("syncing");
        hasPower = tag.getBoolean("hasPower");
        occupationTime = tag.getInt("occupationTime");
    }
}
