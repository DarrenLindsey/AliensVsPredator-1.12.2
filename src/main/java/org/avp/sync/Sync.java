/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import java.util.HashMap;
import java.util.Map;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.sync.packet.PacketClearShellList;
import org.avp.sync.packet.PacketPlayerDeath;
import org.avp.sync.packet.PacketPlayerEnterStorage;
import org.avp.sync.packet.PacketShellDeath;
import org.avp.sync.packet.PacketShellState;
import org.avp.sync.packet.PacketSyncRequest;
import org.avp.sync.packet.PacketSyncedPlayer;
import org.avp.sync.packet.PacketUpdatePlayerOnZoomFinish;
import org.avp.sync.packet.PacketZoomCamera;

import me.ichun.mods.ichunutil.common.network.PacketChannel;
import me.ichun.mods.ichunutil.loader.neoforge.PacketChannelNeoForge;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Central bits of the Sync port: settings shortcuts, the packet channel, chunk tickets and treadmill runners. */
public final class Sync
{
    /** How long the door/bracket animations take (ticks). */
    public static final int ANIMATION_TIME = 40;

    /** Mobs that can run a treadmill, and how much power they make (Sync: wolf 4, pig 2). */
    public static final Map<EntityType<?>, Integer> TREADMILL_RUNNERS = new HashMap<>();

    /** Keeps the chunks of registered shells loaded (Sync's ForgeChunkManager tickets). */
    public static final TicketController TICKETS = new TicketController(id("sync_shells"), ShellHandler::validateTickets);

    public static PacketChannel channel;

    public static void init(IEventBus modBus)
    {
        modBus.addListener((RegisterTicketControllersEvent e) -> e.register(TICKETS));
        modBus.addListener(Sync::registerPackets);
        TREADMILL_RUNNERS.put(EntityType.WOLF, 4);
        TREADMILL_RUNNERS.put(EntityType.PIG, 2);
    }

    @SuppressWarnings("unchecked")
    private static void registerPackets(RegisterPayloadHandlersEvent event)
    {
        channel = new PacketChannelNeoForge(event, id("sync"), 1, PacketClearShellList.class, PacketSyncedPlayer.class,
                PacketPlayerDeath.class, PacketPlayerEnterStorage.class, PacketShellDeath.class, PacketShellState.class, PacketSyncRequest.class,
                PacketUpdatePlayerOnZoomFinish.class, PacketZoomCamera.class);
    }

    public static ResourceLocation id(String path)
    {
        return ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, path);
    }

    public static int constructionPower()
    {
        return AvpConfig.server(AvpConfig.SERVER.syncShellConstructionPower);
    }

    public static int storagePower()
    {
        return AvpConfig.server(AvpConfig.SERVER.syncShellStoragePower);
    }

    public static int energyRatio()
    {
        return AvpConfig.server(AvpConfig.SERVER.syncEnergyRatio);
    }

    public static float damageOnConstruction()
    {
        return AvpConfig.server(AvpConfig.SERVER.syncDamageOnShellConstruction);
    }

    public static int allowCrossDimensional()
    {
        return AvpConfig.server(AvpConfig.SERVER.syncAllowCrossDimensional);
    }

    private Sync()
    {
    }
}
