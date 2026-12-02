/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.packet;

// Derived from Sync's PacketShellDeath by iChun (LGPL-3.0), on iChunUtil 1.21's AbstractPacket.

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import me.ichun.mods.ichunutil.common.network.AbstractPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

/** Server to nearby players: a stored or finished shell was destroyed; shatter it. */
public class PacketShellDeath extends AbstractPacket
{
    public BlockPos pos;
    public Direction face;
    @Nullable
    public UUID owner;
    public String ownerName = "";

    public PacketShellDeath()
    {
    }

    public PacketShellDeath(BlockPos pos, Direction face, @Nullable UUID owner, String ownerName)
    {
        this.pos = pos;
        this.face = face;
        this.owner = owner;
        this.ownerName = ownerName;
    }

    @Override
    public void writeTo(FriendlyByteBuf buf)
    {
        buf.writeBlockPos(pos);
        buf.writeEnum(face);
        buf.writeBoolean(owner != null);
        if (owner != null)
        {
            buf.writeUUID(owner);
        }
        buf.writeUtf(ownerName);
    }

    @Override
    public void readFrom(FriendlyByteBuf buf)
    {
        pos = buf.readBlockPos();
        face = buf.readEnum(Direction.class);
        owner = buf.readBoolean() ? buf.readUUID() : null;
        ownerName = buf.readUtf();
    }

    @Override
    public Optional<Runnable> process(@Nullable Player player)
    {
        return Optional.of(() -> org.avp.sync.client.SyncClient.shellDeath(pos, face, owner, ownerName));
    }
}
