package org.avp.entity.joe;

import org.avp.config.AvpConfig;
import org.avp.power.PowerNetwork;
import org.avp.registry.ModBlockEntities;
import org.avp.registry.ModItems;
import org.avp.sync.Sync;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A Shell Constructor's print cycle for a Working Joe: one physical kit in, FE credited straight to the build, one
 * boxed Working Joe out. No player shell state is involved. The cost is a player shell's, in FE, captured when the
 * kit goes in.
 */
public final class JoeFabricationBlockEntity extends BlockEntity
{
    private static final int KIT_SLOT = 0;
    private static final int BOX_SLOT = 1;
    private ItemStack kit = ItemStack.EMPTY;
    private ItemStack box = ItemStack.EMPTY;
    private int supplied;
    private int required;
    private long lastSupply = Long.MIN_VALUE;
    private float clientProgress;
    private boolean clientShowing;
    private boolean returningOutput;
    private long intakeTick = Long.MIN_VALUE;
    private int intakeThisTick;

    private final IEnergyStorage energyInput = new IEnergyStorage()
    {
        @Override
        public int receiveEnergy(int amount, boolean simulate)
        {
            int accepted = building() ? Math.clamp(Math.min(amount, intakeLeftThisTick()), 0, required - supplied) : 0;
            if (!simulate && accepted > 0)
            {
                advance(accepted);
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate)
        {
            return 0;
        }

        @Override
        public int getEnergyStored()
        {
            return supplied;
        }

        @Override
        public int getMaxEnergyStored()
        {
            return required;
        }

        @Override
        public boolean canExtract()
        {
            return false;
        }

        @Override
        public boolean canReceive()
        {
            return building();
        }
    };

    private final IItemHandler ports = new IItemHandler()
    {
        @Override
        public int getSlots()
        {
            return 2;
        }

        @Override
        public int getSlotLimit(int slot)
        {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack)
        {
            return slot == KIT_SLOT && stack.is(ModItems.JOE_FABRICATION_KIT.get());
        }

        @Override
        public ItemStack getStackInSlot(int slot)
        {
            return switch (slot)
            {
                case KIT_SLOT -> kit;
                case BOX_SLOT -> returningOutput ? ItemStack.EMPTY : box;
                default -> ItemStack.EMPTY;
            };
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
        {
            if (returningOutput || !box.isEmpty() || !kit.isEmpty() || !isItemValid(slot, stack))
            {
                return stack;
            }
            if (!simulate)
            {
                kit = stack.copyWithCount(1);
                supplied = 0;
                required = feForNewJob();
                lastSupply = Long.MIN_VALUE;
                if (level != null)
                {
                    PowerNetwork.invalidate(level);
                }
                sync();
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate)
        {
            if (slot != BOX_SLOT || amount <= 0 || returningOutput || box.isEmpty())
            {
                return ItemStack.EMPTY;
            }
            ItemStack result = box.copy();
            if (!simulate)
            {
                clearOutput();
            }
            return result;
        }
    };

    public JoeFabricationBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.JOE_FABRICATION.get(), pos, state);
    }

    /** A player shell's construction power (Sync's shellConstructionPowerRequirement), converted to FE. */
    static int feForNewJob()
    {
        return Math.max(1, (int) Math.ceil(Sync.constructionPower() / (double) Sync.energyRatio()));
    }

    public IEnergyStorage energyFor()
    {
        return energyInput;
    }

    public IItemHandler ports()
    {
        return ports;
    }

    boolean insertSample(ServerPlayer player, ItemStack stack)
    {
        if (ports.insertItem(KIT_SLOT, stack.copyWithCount(1), false).isEmpty())
        {
            tell(player, "started");
            return true;
        }
        tell(player, "busy");
        return false;
    }

    void operate(ServerPlayer player)
    {
        ItemStack result = ports.extractItem(BOX_SLOT, 1, false);
        if (!result.isEmpty())
        {
            player.getInventory().placeItemBackInInventory(result);
            tell(player, "collected");
        }
        else if (building())
        {
            boolean stalled = level == null || lastSupply == Long.MIN_VALUE || level.getGameTime() - lastSupply > 5;
            tell(player, stalled ? "paused" : "building", (int) (progress() * 100));
        }
        else
        {
            tell(player, "empty");
        }
    }

    private static void tell(ServerPlayer player, String message, Object... args)
    {
        player.displayClientMessage(Component.translatable("message.avp.joe_fabrication." + message, args), true);
    }

    ItemStack releaseContents()
    {
        ItemStack contents = box.isEmpty() ? kit : box;
        kit = ItemStack.EMPTY;
        box = ItemStack.EMPTY;
        return contents;
    }

    public boolean building()
    {
        return !kit.isEmpty();
    }

    public boolean showBuild()
    {
        return clientShowing;
    }

    public float progress()
    {
        if (level != null && level.isClientSide)
        {
            return clientProgress;
        }
        return required == 0 ? 0 : supplied / (float) required;
    }

    public int signal()
    {
        return building() || !box.isEmpty() ? Math.clamp((int) (progress() * 15), 1, 15) : 0;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, JoeFabricationBlockEntity chamber)
    {
        if (!chamber.box.isEmpty() && level.getGameTime() % 5 == 0)
        {
            chamber.returnOutput(level, pos, state);
        }
    }

    /** FE intake is capped per tick (joeFabricationRate), so a print takes time however much power is on hand. */
    private int intakeLeftThisTick()
    {
        long now = level == null ? 0 : level.getGameTime();
        if (now != intakeTick)
        {
            intakeTick = now;
            intakeThisTick = 0;
        }
        return Math.max(0, AvpConfig.server(AvpConfig.SERVER.joeFabricationRate) - intakeThisTick);
    }

    private void advance(int accepted)
    {
        intakeThisTick += accepted;
        int previousSignal = signal();
        supplied += accepted;
        if (level != null)
        {
            lastSupply = level.getGameTime();
        }
        if (supplied == required)
        {
            kit = ItemStack.EMPTY;
            box = new ItemStack(ModItems.WORKING_JOE.get());
        }
        setChanged();
        syncVisual();
        if (previousSignal != signal())
        {
            updateComparators();
        }
    }

    /** Hands the finished box to an item handler on the face the copper strip shows (an AE2 Pattern Provider, say). */
    private void returnOutput(Level level, BlockPos pos, BlockState state)
    {
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos neighbor = pos.relative(front);
        if (!level.hasChunkAt(neighbor))
        {
            return;
        }
        IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, neighbor, front.getOpposite());
        if (target == null)
        {
            return;
        }
        // block re-entrant access while the neighbour is accepting the result
        returningOutput = true;
        try
        {
            if (ItemHandlerHelper.insertItemStacked(target, box.copy(), false).isEmpty())
            {
                clearOutput();
            }
        }
        finally
        {
            returningOutput = false;
        }
    }

    private void clearOutput()
    {
        box = ItemStack.EMPTY;
        supplied = 0;
        required = 0;
        sync();
    }

    private void sync()
    {
        setChanged();
        syncVisual();
        updateComparators();
    }

    private void updateComparators()
    {
        if (level != null)
        {
            Block block = getBlockState().getBlock();
            level.updateNeighbourForOutputSignal(worldPosition, block);
            if (level.getBlockState(worldPosition.above()).is(block))
            {
                level.updateNeighbourForOutputSignal(worldPosition.above(), block);
            }
        }
    }

    private void syncVisual()
    {
        if (level != null)
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        if (!kit.isEmpty())
        {
            tag.put("Sample", kit.save(registries));
        }
        if (!box.isEmpty())
        {
            tag.put("Result", box.save(registries));
        }
        tag.putInt("Supplied", supplied);
        tag.putInt("Required", required);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        kit = ItemStack.parseOptional(registries, tag.getCompound("Sample"));
        box = ItemStack.parseOptional(registries, tag.getCompound("Result"));
        if (!kit.is(ModItems.JOE_FABRICATION_KIT.get()))
        {
            kit = ItemStack.EMPTY;
        }
        if (!box.is(ModItems.WORKING_JOE.get()))
        {
            box = ItemStack.EMPTY;
        }
        required = building() || !box.isEmpty() ? Math.max(1, tag.getInt("Required")) : 0;
        if (!box.isEmpty())
        {
            box.setCount(1);
            kit = ItemStack.EMPTY;
            supplied = required;
        }
        else if (building())
        {
            kit.setCount(1);
            supplied = Math.clamp(tag.getInt("Supplied"), 0, required - 1);
        }
        else
        {
            supplied = 0;
        }
        lastSupply = Long.MIN_VALUE;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries)
    {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Showing", building() || !box.isEmpty());
        tag.putFloat("Progress", progress());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries)
    {
        clientShowing = tag.getBoolean("Showing");
        clientProgress = Math.clamp(tag.getFloat("Progress"), 0, 1);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries)
    {
        handleUpdateTag(packet.getTag(), registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
