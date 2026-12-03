/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * A player's view of one of their shells, for the sync menu. Derived from Sync's ShellState by iChun (LGPL-3.0).
 */
public class ShellState implements Comparable<ShellState>
{
    public final BlockPos pos;
    public final ResourceKey<Level> dimension;
    public String name = "";
    public float buildProgress;
    public float powerReceived;
    public boolean isConstructor;
    public boolean isHome;
    /** AvP: the body here is a Working Joe (a Seegson Joe Storage), so the menu draws a Joe. */
    public boolean isJoe;
    /** The stored body's visible gear ("Inventory" list). */
    public CompoundTag equipment = new CompoundTag();
    /** Client only: a RemotePlayer wearing that gear (kept as Object so servers never load client classes). */
    @Nullable
    public Object playerState;

    public ShellState(BlockPos pos, ResourceKey<Level> dimension)
    {
        this.pos = pos;
        this.dimension = dimension;
    }

    public String dimName()
    {
        return dimension.location().toString();
    }

    /** Client prediction between updates: constructors keep building. */
    public void tick()
    {
        int need = Sync.constructionPower();
        if (buildProgress < need)
        {
            buildProgress = Math.min(need, buildProgress + powerReceived);
        }
    }

    public boolean matches(ShellState other)
    {
        return other.pos.equals(pos) && other.dimension.equals(dimension);
    }

    /** By dimension name, constructors first (Sync's ordering). */
    @Override
    public int compareTo(ShellState other)
    {
        int dim = dimName().compareTo(other.dimName());
        if (dim >= 0 && isConstructor && !other.isConstructor)
        {
            return -1;
        }
        return dim;
    }
}
