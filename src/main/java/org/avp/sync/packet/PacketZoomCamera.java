/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.packet;

// Derived from Sync's PacketZoomCamera by iChun (LGPL-3.0), on iChunUtil 1.21's AbstractPacket.

import java.util.Optional;

import javax.annotation.Nullable;

import me.ichun.mods.ichunutil.common.network.AbstractPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Server to client: start the camera zoom out of (or into) a shell, or out of a dying body. */
public class PacketZoomCamera extends AbstractPacket
{
    public BlockPos pos;
    public ResourceKey<Level> dimension;
    public Direction face;
    public boolean zoom;
    public boolean zoomDeath;

    public PacketZoomCamera()
    {
    }

    public PacketZoomCamera(BlockPos pos, ResourceKey<Level> dimension, Direction face, boolean zoom, boolean zoomDeath)
    {
        this.pos = pos;
        this.dimension = dimension;
        this.face = face;
        this.zoom = zoom;
        this.zoomDeath = zoomDeath;
    }

    @Override
    public void writeTo(FriendlyByteBuf buf)
    {
        buf.writeBlockPos(pos);
        buf.writeResourceKey(dimension);
        buf.writeEnum(face);
        buf.writeBoolean(zoom);
        buf.writeBoolean(zoomDeath);
    }

    @Override
    public void readFrom(FriendlyByteBuf buf)
    {
        pos = buf.readBlockPos();
        dimension = buf.readResourceKey(Registries.DIMENSION);
        face = buf.readEnum(Direction.class);
        zoom = buf.readBoolean();
        zoomDeath = buf.readBoolean();
    }

    @Override
    public Optional<Runnable> process(@Nullable Player player)
    {
        return Optional.of(() -> org.avp.sync.client.SyncClient.zoomCamera(pos, dimension, face, zoom, zoomDeath));
    }
}
