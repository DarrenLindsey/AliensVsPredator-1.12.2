/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.packet;

// Derived from Sync's PacketPlayerEnterStorage by iChun (LGPL-3.0), on iChunUtil 1.21's AbstractPacket.

import java.util.Optional;

import javax.annotation.Nullable;

import me.ichun.mods.ichunutil.common.network.AbstractPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

/** Server to client: you stepped into a Shell Storage; open the sync menu. */
public class PacketPlayerEnterStorage extends AbstractPacket
{
    public BlockPos pos;

    public PacketPlayerEnterStorage()
    {
    }

    public PacketPlayerEnterStorage(BlockPos pos)
    {
        this.pos = pos;
    }

    @Override
    public void writeTo(FriendlyByteBuf buf)
    {
        buf.writeBlockPos(pos);
    }

    @Override
    public void readFrom(FriendlyByteBuf buf)
    {
        pos = buf.readBlockPos();
    }

    @Override
    public Optional<Runnable> process(@Nullable Player player)
    {
        return Optional.of(() -> org.avp.sync.client.SyncClient.enterStorage(pos));
    }
}
