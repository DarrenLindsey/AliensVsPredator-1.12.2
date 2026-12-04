package org.avp.field;

import java.util.Optional;

import javax.annotation.Nullable;

import org.avp.power.PowerNetwork;
import org.avp.registry.ModBlockEntities;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The Field Projector block: faces the way it was placed, and raises its field in front of it. */
public class FieldProjectorBlock extends BaseEntityBlock
{
    public static final MapCodec<FieldProjectorBlock> CODEC = simpleCodec(FieldProjectorBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public FieldProjectorBlock(Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context)
    {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new FieldProjectorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.FIELD_PROJECTOR.get(), FieldProjectorBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
    {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player && level.getBlockEntity(pos) instanceof FieldProjectorBlockEntity be)
        {
            be.setOwner(player.getUUID());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FieldProjectorBlockEntity be)
        {
            player.openMenu(be, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Shift-use a named name tag: the owner adds (or removes) that player from the trusted list. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit)
    {
        if (!stack.is(Items.NAME_TAG) || !player.isShiftKeyDown() || !stack.has(DataComponents.CUSTOM_NAME))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server && server.getBlockEntity(pos) instanceof FieldProjectorBlockEntity be)
        {
            if (be.owner() != null && !player.getUUID().equals(be.owner()))
            {
                player.displayClientMessage(Component.translatable("message.avp.field_not_owner"), true);
                return ItemInteractionResult.CONSUME;
            }
            String name = stack.getHoverName().getString().trim();
            Optional<GameProfile> profile = server.getServer().getProfileCache() == null ? Optional.empty()
                    : server.getServer().getProfileCache().get(name);
            if (profile.isEmpty())
            {
                player.displayClientMessage(Component.translatable("message.avp.field_unknown_player", name), true);
                return ItemInteractionResult.CONSUME;
            }
            boolean now = be.toggleTrusted(profile.get().getId(), profile.get().getName());
            player.displayClientMessage(Component.translatable(now ? "message.avp.field_trusted" : "message.avp.field_untrusted",
                    profile.get().getName()), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state)
    {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos)
    {
        return level.getBlockEntity(pos) instanceof FieldProjectorBlockEntity be ? be.comparatorLevel() : 0;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving)
    {
        PowerNetwork.invalidate(level);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving)
    {
        if (!state.is(next.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof FieldProjectorBlockEntity be)
        {
            be.lower(server);
        }
        super.onRemove(state, level, pos, next, moving);
        PowerNetwork.invalidate(level);
    }
}
