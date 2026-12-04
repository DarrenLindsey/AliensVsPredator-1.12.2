/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.sync.packet.PacketClearShellList;
import org.avp.sync.packet.PacketShellState;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.SetMultimap;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;

/**
 * Every registered (usable) shell, per player, and the players mid-sync. Server side only; rebuilt as shells
 * tick after a restart (their chunks stay loaded through {@link Sync#TICKETS}). Derived from Sync's ShellHandler
 * and ChunkLoadHandler by iChun (LGPL-3.0); keyed by player UUID here instead of name.
 */
public final class ShellHandler
{
    public static final SetMultimap<UUID, ShellMachineBlockEntity> PLAYER_SHELLS = HashMultimap.create();
    public static final Map<UUID, ShellMachineBlockEntity> SYNC_IN_PROGRESS = new HashMap<>();

    public static void addShell(UUID player, ShellMachineBlockEntity shell, boolean chunkLoad)
    {
        if (player == null || PLAYER_SHELLS.containsEntry(player, shell))
        {
            return;
        }
        PLAYER_SHELLS.put(player, shell);
        if (chunkLoad && shell.getLevel() instanceof ServerLevel level && AvpConfig.server(AvpConfig.SERVER.syncAllowChunkLoading))
        {
            ChunkPos chunk = new ChunkPos(shell.getBlockPos());
            Sync.TICKETS.forceChunk(level, shell.getBlockPos(), chunk.x, chunk.z, true, true);
        }
        ServerPlayer owner = shell.getPlayerIfAvailable();
        if (owner != null)
        {
            updatePlayerOfShells(owner);
        }
    }

    public static void removeShell(@Nullable UUID player, ShellMachineBlockEntity shell)
    {
        if (player == null || shell == null || !(shell.getLevel() instanceof ServerLevel level))
        {
            if (shell != null)
            {
                shell.reset();
            }
            return;
        }
        PLAYER_SHELLS.remove(player, shell);
        ChunkPos chunk = new ChunkPos(shell.getBlockPos());
        Sync.TICKETS.forceChunk(level, shell.getBlockPos(), chunk.x, chunk.z, false, true);
        ServerPlayer owner = shell.getPlayerIfAvailable();
        if (owner != null)
        {
            Sync.channel.sendTo(new PacketShellState(shell, true), owner);
        }
        shell.reset();
        shell.syncToClients();
    }

    public static boolean isShellAlreadyRegistered(ShellMachineBlockEntity shell)
    {
        return PLAYER_SHELLS.containsValue(shell);
    }

    /** Sends the player their full shell list (and drops shells that are no longer there). */
    public static void updatePlayerOfShells(ServerPlayer player)
    {
        List<ShellMachineBlockEntity> shells = new ArrayList<>();
        List<ShellMachineBlockEntity> stale = new ArrayList<>();
        for (ShellMachineBlockEntity shell : PLAYER_SHELLS.get(player.getUUID()))
        {
            if (!shell.isRemoved() && shell.getLevel() != null && shell.getLevel().getBlockEntity(shell.getBlockPos()) == shell)
            {
                shells.add(shell);
            }
            else
            {
                stale.add(shell);
            }
        }
        Sync.channel.sendTo(new PacketClearShellList(), player);
        for (ShellMachineBlockEntity shell : shells)
        {
            Sync.channel.sendTo(new PacketShellState(shell, false), player);
        }
        stale.forEach(shell -> PLAYER_SHELLS.remove(player.getUUID(), shell));
    }

    /** Tickets are only made for registered shells and removed with them, so the saved ones are all still wanted. */
    static void validateTickets(ServerLevel level, TicketHelper helper)
    {
        if (!AvpConfig.server(AvpConfig.SERVER.syncAllowChunkLoading))
        {
            new ArrayList<>(helper.getBlockTickets().keySet()).forEach(helper::removeAllTickets);
            AliensVsPredator.LOGGER.info("Sync: chunk loading is off, released saved shell tickets");
        }
    }

    public static void clear()
    {
        PLAYER_SHELLS.clear();
        SYNC_IN_PROGRESS.clear();
    }

    private ShellHandler()
    {
    }
}
