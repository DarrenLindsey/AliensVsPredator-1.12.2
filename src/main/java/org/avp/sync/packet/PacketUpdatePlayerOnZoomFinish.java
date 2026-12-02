/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.packet;

// Derived from Sync's PacketUpdatePlayerOnZoomFinish by iChun (LGPL-3.0), on iChunUtil 1.21's AbstractPacket.

import java.util.Optional;

import javax.annotation.Nullable;

import org.avp.sync.ShellHandler;

import me.ichun.mods.ichunutil.common.network.AbstractPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Client to server: the zoom finished; here's where my camera put me. */
public class PacketUpdatePlayerOnZoomFinish extends AbstractPacket
{
    public double x, y, z;
    public float yaw, pitch;

    public PacketUpdatePlayerOnZoomFinish()
    {
    }

    public PacketUpdatePlayerOnZoomFinish(double x, double y, double z, float yaw, float pitch)
    {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    @Override
    public void writeTo(FriendlyByteBuf buf)
    {
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
    }

    @Override
    public void readFrom(FriendlyByteBuf buf)
    {
        x = buf.readDouble();
        y = buf.readDouble();
        z = buf.readDouble();
        yaw = buf.readFloat();
        pitch = buf.readFloat();
    }

    @Override
    public Optional<Runnable> process(@Nullable Player player)
    {
        return Optional.of(() ->
        {
            if (player instanceof ServerPlayer sp && sp.position().distanceToSqr(x, y, z) < 64 * 64)
            {
                sp.moveTo(x, y, z, yaw, pitch);
                sp.inventoryMenu.sendAllDataToRemote();
                ShellHandler.updatePlayerOfShells(sp);
            }
        });
    }
}
