/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.packet;

// Derived from Sync's PacketPlayerDeath by iChun (LGPL-3.0), on iChunUtil 1.21's AbstractPacket.

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import me.ichun.mods.ichunutil.common.network.AbstractPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

/** Server to all: hide this player while they sync, and (on death) shatter the body they left. */
public class PacketPlayerDeath extends AbstractPacket
{
    public UUID player;
    public boolean doDeathAnim;

    public PacketPlayerDeath()
    {
    }

    public PacketPlayerDeath(UUID player, boolean doDeathAnim)
    {
        this.player = player;
        this.doDeathAnim = doDeathAnim;
    }

    @Override
    public void writeTo(FriendlyByteBuf buf)
    {
        buf.writeUUID(player);
        buf.writeBoolean(doDeathAnim);
    }

    @Override
    public void readFrom(FriendlyByteBuf buf)
    {
        player = buf.readUUID();
        doDeathAnim = buf.readBoolean();
    }

    @Override
    public Optional<Runnable> process(@Nullable Player receiver)
    {
        return Optional.of(() -> org.avp.sync.client.SyncClient.playerDeath(player, doDeathAnim));
    }
}
