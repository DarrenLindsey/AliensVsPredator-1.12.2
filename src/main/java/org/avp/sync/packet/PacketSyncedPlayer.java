/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.packet;

// Derived from Sync's PacketNBT by iChun (LGPL-3.0), on iChunUtil 1.21's AbstractPacket.

import java.util.Optional;

import javax.annotation.Nullable;

import me.ichun.mods.ichunutil.common.network.AbstractPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

/**
 * Server to client: the player has just become another body. (Sync sent the whole player NBT here; in this port the
 * server resends health, inventory, experience and so on itself, so the client only has to drop the death screen.)
 */
public class PacketSyncedPlayer extends AbstractPacket
{
    @Override
    public void writeTo(FriendlyByteBuf buf)
    {
    }

    @Override
    public void readFrom(FriendlyByteBuf buf)
    {
    }

    @Override
    public Optional<Runnable> process(@Nullable Player player)
    {
        return Optional.of(() -> org.avp.sync.client.SyncClient.syncedPlayer());
    }
}
