package org.avp.cloning;

import org.avp.config.AvpConfig;
import org.avp.entity.xenomorph.lab.XenoLab;
import org.avp.power.MachineEnergy;
import org.avp.registry.ModBlockEntities;
import org.avp.registry.ModTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** The Clone Vat: takes biomass and power, and grows a shell into a Shell Storage Pod beside it. */
public final class CloneVatBlockEntity extends BlockEntity
{
    private final MachineEnergy energy = new MachineEnergy(20_000)
    {
        @Override
        public int receiveEnergy(int amount, boolean simulate)
        {
            int received = super.receiveEnergy(amount, simulate);
            if (!simulate && received > 0)
            {
                setChanged();
            }
            return received;
        }

        @Override
        public boolean canExtract()
        {
            return false;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate)
        {
            return 0;
        }
    };
    private long lastPoweredGrowth = -100;

    public CloneVatBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.CLONE_VAT.get(), pos, state);
    }

    public IEnergyStorage energyFor()
    {
        return energy;
    }

    static int growthTicks()
    {
        return AvpConfig.server(AvpConfig.SERVER.cloneGrowthTicks);
    }

    /** Spends this tick's power on a growing shell. */
    boolean powerGrowth(Level level)
    {
        if (!energy.consume(AvpConfig.server(AvpConfig.SERVER.clonePower)))
        {
            return false;
        }
        lastPoweredGrowth = level.getGameTime();
        setChanged();
        return true;
    }

    void startGrowth(ServerPlayer player, ItemStack biomass)
    {
        boolean sample = biomass.is(XenoLab.SAMPLE.get());
        if (sample)
        {
            var species = XenoLab.species(biomass);
            if (species == null || !species.is(ModTags.XENOMORPHS))
            {
                status(player, "The vat needs an identified Xenomorph DNA sample.");
                return;
            }
        }
        if (!player.isSpectator())
        {
            for (Direction side : Direction.Plane.HORIZONTAL)
            {
                var pod = ShellPodBlockEntity.at(player.serverLevel(), worldPosition.relative(side));
                if (pod != null && pod.isVacant())
                {
                    pod.startGrowing(player.getUUID(), side.getOpposite(), biomass.copyWithCount(1));
                    biomass.consume(1, player);
                    status(player, (sample ? "Reinforced chitin (+2 armor). " : "") + "Shell growth started. Supply the vat with "
                            + AvpConfig.server(AvpConfig.SERVER.clonePower) + " FE/t.");
                    return;
                }
            }
        }
        status(player, "Place a vacant Shell Storage Pod beside the vat.");
    }

    void interact(ServerPlayer player)
    {
        status(player, "Clone Vat: " + energy.getEnergyStored() + " FE. Use a slimeball for an ordinary shell or Xenomorph DNA for reinforced chitin (+2 armor).");
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, CloneVatBlockEntity vat)
    {
        long now = level.getGameTime();
        if (now % 10 == 0)
        {
            boolean lit = now - vat.lastPoweredGrowth <= 12;
            if (lit != state.getValue(BlockStateProperties.LIT))
            {
                level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS);
            }
        }
    }

    static int status(ServerPlayer player, String message)
    {
        player.displayClientMessage(Component.literal(message), true);
        return 0;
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
}
