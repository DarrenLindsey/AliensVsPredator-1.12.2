/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.packet;

// Derived from Sync's PacketShellState by iChun (LGPL-3.0), on iChunUtil 1.21's AbstractPacket.

import java.util.Optional;

import javax.annotation.Nullable;

import org.avp.sync.ShellMachineBlockEntity;
import org.avp.sync.ShellState;

import me.ichun.mods.ichunutil.common.network.AbstractPacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;

/** Server to client: one of your shells (added/updated, or removed). */
public class PacketShellState extends AbstractPacket
{
    public boolean remove;
    public ShellState state;

    public PacketShellState()
    {
    }

    public PacketShellState(ShellMachineBlockEntity shell, boolean remove)
    {
        this.remove = remove;
        this.state = new ShellState(shell.getBlockPos(), shell.getLevel().dimension());
        state.buildProgress = shell.getBuildProgress();
        state.powerReceived = shell.powerAmount();
        state.name = shell.getName();
        state.isConstructor = shell.isConstructor();
        state.isHome = shell.isHomeUnit;
        state.isJoe = shell.holdsJoe();
        state.equipment = new CompoundTag();
        state.equipment.put("Inventory", ShellMachineBlockEntity.showableEquipment(shell.getPlayerNBT()));
    }

    @Override
    public void writeTo(FriendlyByteBuf buf)
    {
        buf.writeBoolean(remove);
        buf.writeBlockPos(state.pos);
        buf.writeResourceKey(state.dimension);
        buf.writeFloat(state.buildProgress);
        buf.writeFloat(state.powerReceived);
        buf.writeUtf(state.name);
        buf.writeBoolean(state.isConstructor);
        buf.writeBoolean(state.isHome);
        buf.writeBoolean(state.isJoe);
        buf.writeNbt(state.equipment);
    }

    @Override
    public void readFrom(FriendlyByteBuf buf)
    {
        remove = buf.readBoolean();
        state = new ShellState(buf.readBlockPos(), buf.readResourceKey(Registries.DIMENSION));
        state.buildProgress = buf.readFloat();
        state.powerReceived = buf.readFloat();
        state.name = buf.readUtf();
        state.isConstructor = buf.readBoolean();
        state.isHome = buf.readBoolean();
        state.isJoe = buf.readBoolean();
        state.equipment = buf.readNbt();
    }

    @Override
    public Optional<Runnable> process(@Nullable Player player)
    {
        return Optional.of(() -> org.avp.sync.client.SyncClient.shellState(state, remove));
    }
}
