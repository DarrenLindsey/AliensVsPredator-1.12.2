/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.api;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Posted on the NeoForge event bus when a player starts syncing into another shell (Sync's SyncStartEvent API).
 * <ul>
 * <li>prevPlayerTag: the player's data as saved into the shell they're leaving. Changing the player afterwards
 * does not change this tag.</li>
 * <li>nextPlayerTag: the data the player will become when the sync finishes (inventory, experience, game mode...).</li>
 * <li>pos: the shell they're syncing to.</li>
 * </ul>
 * Derived from Sync by iChun (LGPL-3.0).
 */
public class SyncStartEvent extends PlayerEvent
{
    private final CompoundTag prevPlayerTag;
    private final CompoundTag nextPlayerTag;
    private final BlockPos pos;

    public SyncStartEvent(Player player, CompoundTag prevTag, CompoundTag nextTag, BlockPos pos)
    {
        super(player);
        this.prevPlayerTag = prevTag;
        this.nextPlayerTag = nextTag;
        this.pos = pos;
    }

    public CompoundTag getPrevPlayerTag()
    {
        return prevPlayerTag;
    }

    public CompoundTag getNextPlayerTag()
    {
        return nextPlayerTag;
    }

    public BlockPos getPos()
    {
        return pos;
    }
}
