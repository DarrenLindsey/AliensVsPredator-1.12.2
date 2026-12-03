/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.packet;

// Derived from Sync's PacketSyncRequest by iChun (LGPL-3.0), on iChunUtil 1.21's AbstractPacket.

import java.util.Optional;

import javax.annotation.Nullable;

import org.avp.AliensVsPredator;
import org.avp.sync.ShellConstructorBlockEntity;
import org.avp.sync.ShellHandler;
import org.avp.sync.ShellMachineBlockEntity;
import org.avp.sync.ShellStorageBlockEntity;
import org.avp.sync.Sync;
import org.avp.sync.api.SyncStartEvent;

import me.ichun.mods.ichunutil.common.network.AbstractPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

/** Client to server: from the storage I'm standing in, sync me into that shell. */
public class PacketSyncRequest extends AbstractPacket
{
    public BlockPos pos;
    public ResourceKey<Level> dimension;
    public BlockPos shellPos;
    public ResourceKey<Level> shellDimension;

    public PacketSyncRequest()
    {
    }

    public PacketSyncRequest(BlockPos pos, ResourceKey<Level> dimension, BlockPos shellPos, ResourceKey<Level> shellDimension)
    {
        this.pos = pos;
        this.dimension = dimension;
        this.shellPos = shellPos;
        this.shellDimension = shellDimension;
    }

    @Override
    public void writeTo(FriendlyByteBuf buf)
    {
        buf.writeBlockPos(pos);
        buf.writeResourceKey(dimension);
        buf.writeBlockPos(shellPos);
        buf.writeResourceKey(shellDimension);
    }

    @Override
    public void readFrom(FriendlyByteBuf buf)
    {
        pos = buf.readBlockPos();
        dimension = buf.readResourceKey(Registries.DIMENSION);
        shellPos = buf.readBlockPos();
        shellDimension = buf.readResourceKey(Registries.DIMENSION);
    }

    @Override
    public Optional<Runnable> process(@Nullable Player sender)
    {
        return Optional.of(() ->
        {
            if (sender instanceof ServerPlayer player && !handle(player))
            {
                AliensVsPredator.LOGGER.warn("Sync: invalid sync request from {}", player.getGameProfile().getName());
                ShellHandler.updatePlayerOfShells(player);
            }
        });
    }

    private boolean handle(ServerPlayer player)
    {
        ServerLevel originLevel = player.server.getLevel(dimension);
        ServerLevel targetLevel = player.server.getLevel(shellDimension);
        if (originLevel == null || targetLevel == null || !player.isAlive() || ShellHandler.SYNC_IN_PROGRESS.containsKey(player.getUUID()))
        {
            return false;
        }
        if (!(originLevel.getBlockEntity(pos) instanceof ShellStorageBlockEntity origin)
                || !(targetLevel.getBlockEntity(shellPos) instanceof ShellMachineBlockEntity target) || origin == target)
        {
            return false;
        }
        // you must be standing in the storage, and both must be yours
        if (player.level() != originLevel || player.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos)) > 1.0
                || !origin.matchesPlayer(player) || !target.matchesPlayer(player) || !crossDimensionAllowed(originLevel, targetLevel))
        {
            return false;
        }
        if (!origin.acceptsBodyOf(player))
        {
            // AvP: a Working Joe body goes back into a Joe Storage, and a human body never does
            player.displayClientMessage(Component.translatable("avp.sync.wrongStorage"), true);
            return false;
        }
        if (target instanceof ShellConstructorBlockEntity sc && !sc.isComplete())
        {
            return false;
        }
        if (target instanceof ShellStorageBlockEntity ss && !ss.syncing)
        {
            return false;
        }
        AliensVsPredator.LOGGER.info("Sync: {} syncs from {} to {}", player.getGameProfile().getName(), pos, shellPos);
        // leave this body behind in the storage
        origin.setPlayer(player);
        origin.occupied = true;
        origin.occupationTime = Sync.ANIMATION_TIME;
        origin.syncing = true;
        player.clearFire(); // so you aren't on fire when you come back to it
        CompoundTag tag = new CompoundTag();
        player.saveWithoutId(tag);
        tag.putInt("sync_playerGameMode", player.gameMode.getGameModeForPlayer().getId());
        origin.setPlayerNBT(tag);
        origin.syncToClients();

        Sync.channel.sendTo(new PacketZoomCamera(pos, dimension, origin.face(), false, false), player);
        target.resyncPlayer = 120;
        origin.canSavePlayer = -1;
        target.resyncOrigin = origin;
        ShellHandler.SYNC_IN_PROGRESS.put(player.getUUID(), target);
        NeoForge.EVENT_BUS.post(new SyncStartEvent(player, origin.getPlayerNBT(), target.getPlayerNBT(), target.getBlockPos()));
        Sync.channel.sendToAll(new PacketPlayerDeath(player.getUUID(), false));
        return true;
    }

    /** allowCrossDimensional: 0 = never, 1 = not into or out of The End, 2 = anywhere. */
    public static boolean crossDimensionAllowed(Level from, Level to)
    {
        if (from.dimension().equals(to.dimension()))
        {
            return true;
        }
        int allow = Sync.allowCrossDimensional();
        return allow == 2 || allow == 1 && from.dimension() != Level.END && to.dimension() != Level.END;
    }
}
