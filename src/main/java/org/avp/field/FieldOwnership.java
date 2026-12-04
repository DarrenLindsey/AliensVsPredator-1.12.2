package org.avp.field;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Which Field Projector owns each Containment Field block in a level. Saved with the level, so a field survives a
 * reload; a field block with no entry here is an orphan and removes itself. One owner per position.
 */
public final class FieldOwnership extends SavedData
{
    private static final String NAME = "avp_field_ownership";

    private final Map<Long, Long> owners = new HashMap<>();
    private final Map<Long, Set<Long>> byProjector = new HashMap<>();

    public static FieldOwnership get(ServerLevel level)
    {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(FieldOwnership::new, FieldOwnership::load, null), NAME);
    }

    @Nullable
    public BlockPos owner(BlockPos field)
    {
        Long p = owners.get(field.asLong());
        return p == null ? null : BlockPos.of(p);
    }

    /** Claims a position for a projector. False if another projector already owns it. */
    public boolean claim(BlockPos field, BlockPos projector)
    {
        long f = field.asLong(), p = projector.asLong();
        Long current = owners.get(f);
        if (current != null)
        {
            return current == p;
        }
        owners.put(f, p);
        byProjector.computeIfAbsent(p, k -> new HashSet<>()).add(f);
        setDirty();
        return true;
    }

    public void release(BlockPos field)
    {
        Long p = owners.remove(field.asLong());
        if (p != null)
        {
            Set<Long> set = byProjector.get(p);
            if (set != null)
            {
                set.remove(field.asLong());
                if (set.isEmpty())
                {
                    byProjector.remove(p);
                }
            }
            setDirty();
        }
    }

    /** Drops every claim a projector holds and returns the positions, so it can clear its blocks. */
    public Set<BlockPos> releaseAll(BlockPos projector)
    {
        Set<Long> set = byProjector.remove(projector.asLong());
        if (set == null)
        {
            return Collections.emptySet();
        }
        Set<BlockPos> out = new HashSet<>();
        for (long f : set)
        {
            owners.remove(f);
            out.add(BlockPos.of(f));
        }
        setDirty();
        return out;
    }

    /** The positions a projector owns (a copy). */
    public Set<BlockPos> owned(BlockPos projector)
    {
        Set<Long> set = byProjector.get(projector.asLong());
        if (set == null)
        {
            return Collections.emptySet();
        }
        Set<BlockPos> out = new HashSet<>();
        for (long f : set)
        {
            out.add(BlockPos.of(f));
        }
        return out;
    }

    public int count(BlockPos projector)
    {
        Set<Long> set = byProjector.get(projector.asLong());
        return set == null ? 0 : set.size();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries)
    {
        long[] pairs = new long[owners.size() * 2];
        int i = 0;
        for (Map.Entry<Long, Long> e : owners.entrySet())
        {
            pairs[i++] = e.getKey();
            pairs[i++] = e.getValue();
        }
        tag.putLongArray("Pairs", pairs);
        return tag;
    }

    private static FieldOwnership load(CompoundTag tag, HolderLookup.Provider registries)
    {
        FieldOwnership data = new FieldOwnership();
        long[] pairs = tag.getLongArray("Pairs");
        for (int i = 0; i + 1 < pairs.length; i += 2)
        {
            data.owners.put(pairs[i], pairs[i + 1]);
            data.byProjector.computeIfAbsent(pairs[i + 1], k -> new HashSet<>()).add(pairs[i]);
        }
        return data;
    }
}
