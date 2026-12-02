package org.avp.entity.joe;

import javax.annotation.Nullable;

import org.avp.power.PowerNetwork;
import org.avp.registry.ModBlockEntities;
import org.avp.registry.ModItems;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Seegson Fabrication Chamber: a two-block constructor that prints a Working Joe the way a Shell Constructor
 * prints a shell. One kit, power and result live in the lower half's block entity.
 */
public final class JoeFabricationBlock extends BaseEntityBlock
{
    private static final MapCodec<JoeFabricationBlock> CODEC = simpleCodec(JoeFabricationBlock::new);
    private static final VoxelShape FRAME = Shapes.or(Block.box(1, 0, 1, 4, 16, 4), Block.box(12, 0, 1, 15, 16, 4),
            Block.box(1, 0, 12, 4, 16, 15), Block.box(12, 0, 12, 15, 16, 15));
    private static final VoxelShape LOWER_SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 7, 16), FRAME);
    private static final VoxelShape UPPER_SHAPE = Shapes.or(Block.box(0, 11, 0, 16, 16, 16), FRAME);

    public JoeFabricationBlock(Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
    }

    private static boolean upper(BlockState state)
    {
        return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
    }

    /** The chamber's block entity, from either half, or null if the pair is incomplete. */
    @Nullable
    public static JoeFabricationBlockEntity chamberAt(Level level, BlockPos pos, BlockState state)
    {
        BlockPos bottom = upper(state) ? pos.below() : pos;
        if (!level.hasChunkAt(bottom) || !level.getBlockState(bottom).is(state.getBlock()) || upper(level.getBlockState(bottom)))
        {
            return null;
        }
        BlockState cap = level.getBlockState(bottom.above());
        if (!cap.is(state.getBlock()) || !upper(cap))
        {
            return null;
        }
        return level.getBlockEntity(bottom) instanceof JoeFabricationBlockEntity chamber ? chamber : null;
    }

    @Override
    protected MapCodec<JoeFabricationBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return upper(state) ? UPPER_SHAPE : LOWER_SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.DOUBLE_BLOCK_HALF);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        BlockPos pos = context.getClickedPos();
        if (pos.getY() >= context.getLevel().getMaxBuildHeight() - 1 || !context.getLevel().getBlockState(pos.above()).canBeReplaced(context))
        {
            return null;
        }
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity entity, ItemStack stack)
    {
        level.setBlock(pos.above(), state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return upper(state) ? null : new JoeFabricationBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        return level.isClientSide || upper(state) ? null
                : createTickerHelper(type, ModBlockEntities.JOE_FABRICATION.get(), JoeFabricationBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit)
    {
        if (!stack.is(ModItems.JOE_FABRICATION_KIT.get()))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer server)
        {
            JoeFabricationBlockEntity chamber = chamberAt(level, pos, state);
            if (chamber != null && chamber.insertSample(server, stack))
            {
                stack.shrink(1);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if (!player.getMainHandItem().isEmpty())
        {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server)
        {
            JoeFabricationBlockEntity chamber = chamberAt(level, pos, state);
            if (chamber != null)
            {
                chamber.operate(server);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state)
    {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos)
    {
        JoeFabricationBlockEntity chamber = chamberAt(level, pos, state);
        return chamber == null ? 0 : chamber.signal();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving)
    {
        if (!old.is(this))
        {
            PowerNetwork.invalidate(level);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player)
    {
        if (!level.isClientSide && player.isCreative() && upper(state))
        {
            BlockState lower = level.getBlockState(pos.below());
            if (lower.is(this) && !upper(lower))
            {
                level.removeBlock(pos.below(), false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving)
    {
        if (!next.is(this))
        {
            if (!level.isClientSide)
            {
                if (upper(state))
                {
                    BlockState lower = level.getBlockState(pos.below());
                    if (lower.is(this) && !upper(lower))
                    {
                        level.destroyBlock(pos.below(), true);
                    }
                }
                else
                {
                    if (level.getBlockEntity(pos) instanceof JoeFabricationBlockEntity chamber)
                    {
                        popResource(level, pos, chamber.releaseContents());
                    }
                    BlockState cap = level.getBlockState(pos.above());
                    if (cap.is(this) && upper(cap))
                    {
                        level.removeBlock(pos.above(), false);
                    }
                }
            }
            level.updateNeighbourForOutputSignal(pos, this);
            PowerNetwork.invalidate(level);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
