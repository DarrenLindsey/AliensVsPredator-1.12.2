package org.avp.cloning;

import org.avp.registry.ModBlockEntities;
import org.avp.registry.ModBlocks;
import org.avp.power.PowerNetwork;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class CloneMachineBlock extends BaseEntityBlock
{
    public CloneMachineBlock(Properties properties)
    {
        super(properties);
    }

    @Override
    protected MapCodec<CloneMachineBlock> codec()
    {
        return simpleCodec(CloneMachineBlock::new);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return new CloneMachineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        return level.isClientSide || state.is(ModBlocks.CLONE_VAT.get()) ? null
                : createTickerHelper(type, ModBlockEntities.CLONE_MACHINE.get(), CloneMachineBlockEntity::grow);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit)
    {
        if (!state.is(ModBlocks.CLONE_VAT.get()) || !stack.is(Items.SLIME_BALL))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof CloneMachineBlockEntity vat)
        {
            vat.startGrowth(serverPlayer, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof CloneMachineBlockEntity machine)
        {
            machine.interact(serverPlayer);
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
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof CloneMachineBlockEntity machine)
        {
            machine.removeBody();
            if (state.is(ModBlocks.CLONE_VAT.get()))
            {
                PowerNetwork.invalidate(level);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
