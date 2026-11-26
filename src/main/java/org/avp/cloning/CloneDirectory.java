package org.avp.cloning;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** An index for finding stored bodies. The pod holds the actual body and inventory. */
final class CloneDirectory extends SavedData
{
    private final Map<BlockPos, UUID> owners = new HashMap<>();

    static CloneDirectory get(ServerLevel level)
    {
        return level.getDataStorage().computeIfAbsent(new Factory<>(CloneDirectory::new, CloneDirectory::load, null), "avp_clone_pods");
    }

    List<BlockPos> pods(UUID owner)
    {
        return owners.entrySet().stream().filter(entry -> owner.equals(entry.getValue())).map(Map.Entry::getKey).toList();
    }

    void add(BlockPos pos, UUID owner)
    {
        if (!owner.equals(owners.put(pos.immutable(), owner)))
        {
            setDirty();
        }
    }

    void remove(BlockPos pos)
    {
        if (owners.remove(pos) != null)
        {
            setDirty();
        }
    }

    private static CloneDirectory load(CompoundTag tag, HolderLookup.Provider registries)
    {
        var directory = new CloneDirectory();
        for (Tag entry : tag.getList("Pods", Tag.TAG_COMPOUND))
        {
            var pod = (CompoundTag) entry;
            if (pod.hasUUID("Owner"))
            {
                directory.owners.put(BlockPos.of(pod.getLong("Pos")), pod.getUUID("Owner"));
            }
        }
        return directory;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries)
    {
        var pods = new ListTag();
        owners.forEach((pos, owner) -> {
            var entry = new CompoundTag();
            entry.putLong("Pos", pos.asLong());
            entry.putUUID("Owner", owner);
            pods.add(entry);
        });
        tag.put("Pods", pods);
        return tag;
    }
}
