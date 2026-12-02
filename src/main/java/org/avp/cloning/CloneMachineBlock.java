package org.avp.cloning;

import javax.annotation.Nullable;

import org.avp.registry.ModBlockEntities;
import org.avp.registry.ModBlocks;
import org.avp.power.PowerNetwork;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

public final class CloneMachineBlock extends BaseEntityBlock
{
    private static final MapCodec<CloneMachineBlock> CODEC = simpleCodec(CloneMachineBlock::new);
    private static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    public CloneMachineBlock(Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)
                .setValue(BlockStateProperties.LIT, false).setValue(OCCUPIED, false));
    }

    @Override
    protected MapCodec<CloneMachineBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.DOUBLE_BLOCK_HALF, BlockStateProperties.LIT, OCCUPIED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        var pos = context.getClickedPos();
        var level = context.getLevel();
        if (isPod(defaultBlockState()) && (!level.isInWorldBounds(pos.above())
                || !level.getBlockState(pos.above()).canBeReplaced(context)))
        {
            return null;
        }
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
    {
        if (isPod(state))
        {
            level.setBlock(pos.above(), state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        }
    }

    static void updatePodAppearance(Level level, BlockPos pos, boolean occupied, boolean extendExistingPod)
    {
        BlockState state = level.getBlockState(pos);
        if (!isPod(state) || isUpper(state))
        {
            return;
        }
        state = state.setValue(OCCUPIED, occupied);
        if (level.getBlockState(pos) != state)
        {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
        BlockState above = level.getBlockState(pos.above());
        if (isUpper(above) || extendExistingPod && above.isAir() && level.isInWorldBounds(pos.above()))
        {
            BlockState upper = state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
            if (above != upper)
            {
                level.setBlock(pos.above(), upper, Block.UPDATE_ALL);
            }
        }
    }

    private static boolean isPod(BlockState state)
    {
        return state.is(ModBlocks.SHELL_STORAGE_POD.get());
    }

    private static boolean isUpper(BlockState state)
    {
        return isPod(state) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
    }

    public static boolean hasStoredShell(BlockState state)
    {
        return isPod(state) && state.getValue(OCCUPIED);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation)
    {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror)
    {
        return rotate(state, mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.MODEL;
    }

    /** Shows a cloning message over the hotbar. Returns 0 so commands can report failure with it. */
    static int status(ServerPlayer player, String message)
    {
        player.displayClientMessage(Component.literal(message), true);
        return 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        if (isUpper(state))
        {
            return null;
        }
        return state.is(ModBlocks.CLONE_VAT.get()) ? new CloneVatBlockEntity(pos, state) : new ShellPodBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        if (level.isClientSide || isUpper(state))
        {
            return null;
        }
        return state.is(ModBlocks.CLONE_VAT.get()) ? createTickerHelper(type, ModBlockEntities.CLONE_VAT.get(), CloneVatBlockEntity::serverTick)
                : createTickerHelper(type, ModBlockEntities.SHELL_POD.get(), ShellPodBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit)
    {
        if (!state.is(ModBlocks.CLONE_VAT.get()) || !(stack.is(Items.SLIME_BALL) || stack.is(org.avp.entity.xenomorph.lab.XenoLab.SAMPLE.get())))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof CloneVatBlockEntity vat)
        {
            vat.startGrowth(serverPlayer, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        BlockPos controller = isUpper(state) ? pos.below() : pos;
        if (player instanceof ServerPlayer serverPlayer)
        {
            if (level.getBlockEntity(controller) instanceof ShellPodBlockEntity pod)
            {
                pod.interact(serverPlayer);
            }
            else if (level.getBlockEntity(controller) instanceof CloneVatBlockEntity vat)
            {
                vat.interact(serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving)
    {
        super.onPlace(state, level, pos, old, moving);
        if (state.is(ModBlocks.CLONE_VAT.get()) && !state.is(old.getBlock()))
        {
            PowerNetwork.invalidate(level);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving)
    {
        if (!state.is(next.getBlock()))
        {
            if (level.getBlockEntity(pos) instanceof ShellPodBlockEntity pod)
            {
                pod.onBroken();
            }
            if (state.is(ModBlocks.CLONE_VAT.get()))
            {
                PowerNetwork.invalidate(level);
            }
            if (isPod(state) && !level.isClientSide)
            {
                boolean upper = isUpper(state);
                BlockPos otherPos = upper ? pos.below() : pos.above();
                BlockState other = level.getBlockState(otherPos);
                if (isPod(other) && isUpper(other) != upper)
                {
                    level.setBlock(otherPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
