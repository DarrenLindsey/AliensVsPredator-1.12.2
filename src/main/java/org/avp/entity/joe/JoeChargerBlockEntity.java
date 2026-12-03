package org.avp.entity.joe;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import org.avp.config.AvpConfig;
import org.avp.power.MachineEnergy;
import org.avp.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Receives AVP power for the Service Pod berth, the Power Loader charger, or a legacy proximity pad. */
public class JoeChargerBlockEntity extends BlockEntity
{
    private static final Map<Level, Set<BlockPos>> CHARGERS = new WeakHashMap<>();
    private final MachineEnergy energy = new MachineEnergy(200_000);

    private final IEnergyStorage input = new IEnergyStorage()
    {
        @Override
        public int receiveEnergy(int amount, boolean simulate)
        {
            int accepted = Math.max(0, Math.min(amount, getMaxEnergyStored() - getEnergyStored()));
            if (!simulate && accepted > 0)
            {
                energy.fill(accepted);
                setChanged();
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) { return 0; }

        @Override
        public int getEnergyStored() { return energy.getEnergyStored(); }

        @Override
        public int getMaxEnergyStored() { return energy.getMaxEnergyStored(); }

        @Override
        public boolean canExtract() { return false; }

        @Override
        public boolean canReceive() { return true; }
    };

    public JoeChargerBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.JOE_CHARGER.get(), pos, state);
    }

    public IEnergyStorage energyFor()
    {
        return input;
    }

    public static boolean isCharger(Level level, BlockPos pos)
    {
        return level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof JoeChargerBlockEntity;
    }

    /** The nearest charger with power in it (or any charger, if none has power). */
    @Nullable
    public static BlockPos nearest(Level level, BlockPos from, int range)
    {
        Set<BlockPos> known;
        synchronized (CHARGERS)
        {
            known = new HashSet<>(CHARGERS.getOrDefault(level, Set.of()));
        }
        BlockPos best = null, bestEmpty = null;
        double bestDist = (double) range * range, bestEmptyDist = bestDist;
        for (BlockPos pos : known)
        {
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof JoeChargerBlockEntity charger))
            {
                continue;
            }
            BlockState state = charger.getBlockState();
            if (state.getBlock() instanceof JoeServicePodBlock && state.getValue(JoeServicePodBlock.OCCUPIED)
                    && !pos.equals(from))
            {
                continue;
            }
            double d = pos.distSqr(from);
            if (charger.energy.getEnergyStored() > 0 && d < bestDist)
            {
                best = pos;
                bestDist = d;
            }
            else if (d < bestEmptyDist)
            {
                bestEmpty = pos;
                bestEmptyDist = d;
            }
        }
        return best != null ? best : bestEmpty;
    }

    @Override
    public void onLoad()
    {
        super.onLoad();
        if (level != null && !level.isClientSide)
        {
            synchronized (CHARGERS)
            {
                CHARGERS.computeIfAbsent(level, l -> new HashSet<>()).add(worldPosition.immutable());
            }
        }
    }

    @Override
    public void setRemoved()
    {
        super.setRemoved();
        if (level != null)
        {
            synchronized (CHARGERS)
            {
                CHARGERS.getOrDefault(level, new HashSet<>()).remove(worldPosition);
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, JoeChargerBlockEntity charger)
    {
        if (!(level instanceof ServerLevel server) || level.getGameTime() % 5 != 0)
        {
            return;
        }
        int rate = AvpConfig.server(AvpConfig.SERVER.joeChargeRate) * 5;
        if (state.getBlock() instanceof JoeServicePodBlock)
        {
            charger.serviceBerth(server, pos, state, rate);
            return;
        }
        if (state.getBlock() instanceof org.avp.mining.PowerLoaderChargerBlock)
        {
            charger.chargeLoaders(level, pos, rate);
            return;
        }
        if (charger.stored() <= 0)
        {
            return;
        }
        for (WorkingJoeEntity joe : level.getEntitiesOfClass(WorkingJoeEntity.class, new AABB(pos).inflate(1.5, 2, 1.5)))
        {
            if (!joe.needsCharge())
            {
                continue;
            }
            charger.chargeJoe(server, joe, rate);
        }
        charger.chargeLoaders(level, pos, rate);
        charger.setChanged();
    }

    private void chargeLoaders(Level level, BlockPos pos, int rate)
    {
        for (org.avp.mining.PowerLoaderEntity loader : level.getEntitiesOfClass(org.avp.mining.PowerLoaderEntity.class, new AABB(pos).inflate(1.5, 2, 1.5)))
        {
            if (loader.needsCharge() && energy.getEnergyStored() > 0)
            {
                energy.drain(loader.addCharge(Math.min(rate, energy.getEnergyStored())));
                setChanged();
            }
        }
    }

    private void serviceBerth(ServerLevel level, BlockPos pos, BlockState state, int rate)
    {
        // Recompute physical occupancy; a saved or unloaded Joe cannot reserve the berth.
        var center = JoeServicePodBlock.berth(pos);
        var order = Comparator.comparingDouble((WorkingJoeEntity joe) -> joe.distanceToSqr(center))
                .thenComparingInt(WorkingJoeEntity::getId);
        var docked = level.getEntitiesOfClass(WorkingJoeEntity.class, new AABB(pos),
                joe -> joe.isAlive() && JoeServicePodBlock.isDocked(joe, pos)).stream().min(order);
        boolean occupied = docked.isPresent();
        if (state.getValue(JoeServicePodBlock.OCCUPIED) != occupied)
        {
            level.setBlock(pos, state.setValue(JoeServicePodBlock.OCCUPIED, occupied), Block.UPDATE_CLIENTS);
        }
        docked.filter(WorkingJoeEntity::needsCharge).ifPresent(joe -> chargeJoe(level, joe, rate));
    }

    private void chargeJoe(ServerLevel level, WorkingJoeEntity joe, int rate)
    {
        int given = joe.addCharge(Math.min(rate, stored()));
        if (given > 0)
        {
            energy.drain(given);
            setChanged();
            if (level.getGameTime() % 20 == 0)
            {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, joe.getX(), joe.getY() + 0.3, joe.getZ(), 3, 0.3, 0.2, 0.3, 0.05);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy.getEnergyStored());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        energy.setStored(tag.getInt("Energy"));
    }

    public int stored()
    {
        return energy.getEnergyStored();
    }
}
