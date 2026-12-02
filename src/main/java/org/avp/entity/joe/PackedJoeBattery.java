package org.avp.entity.joe;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** A packed Joe can be charged without creating a live entity or rewriting its program. */
public final class PackedJoeBattery implements IEnergyStorage {
    private final ItemStack box;

    public PackedJoeBattery(ItemStack box) {
        this.box = box;
    }

    @Override
    public int receiveEnergy(int maximum, boolean simulate) {
        if (!canReceive()) return 0;
        var data = data();
        int current = charge(data);
        int accepted = Math.clamp(maximum, 0, capacity(data) - current);
        if (!simulate && accepted != 0) {
            data.putInt("Charge", current + accepted);
            box.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        }
        return accepted;
    }

    @Override public int extractEnergy(int maximum, boolean simulate) { return 0; }
    @Override public int getEnergyStored() { return charge(data()); }
    @Override public int getMaxEnergyStored() { return capacity(data()); }
    @Override public boolean canExtract() { return false; }
    @Override public boolean canReceive() { return box.getCount() == 1; }

    private CompoundTag data() {
        return box.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    private static int capacity(CompoundTag data) {
        int batteries = 0;
        for (Tag upgrade : data.getList("Upgrades", Tag.TAG_STRING)) {
            if ("battery".equals(upgrade.getAsString())) batteries++;
        }
        return WorkingJoeEntity.batteryCapacity(batteries);
    }

    private static int charge(CompoundTag data) {
        int limit = capacity(data);
        return Math.clamp(data.contains("Charge", Tag.TAG_ANY_NUMERIC)
                ? data.getInt("Charge") : WorkingJoeEntity.capacity(), 0, limit);
    }
}

