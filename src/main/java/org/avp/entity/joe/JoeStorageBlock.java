package org.avp.entity.joe;

import javax.annotation.Nullable;

import org.avp.registry.ModBlockEntities;
import org.avp.sync.ShellBlock;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * The Seegson Joe Storage: a Shell Storage for a Working Joe. Right-click with an empty hand to dock one of your Joes
 * standing at the door, or to release the docked one; sync into a docked Joe from the sync menu.
 */
public final class JoeStorageBlock extends ShellBlock
{
    private static final MapCodec<JoeStorageBlock> CODEC = simpleCodec(JoeStorageBlock::new);

    public JoeStorageBlock(Properties properties)
    {
        super(properties, false);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? null : new JoeStorageBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? null
                : createTickerHelper(type, ModBlockEntities.JOE_STORAGE.get(), JoeStorageBlockEntity::tick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if (player instanceof FakePlayer || !(machine(level, pos, state) instanceof JoeStorageBlockEntity storage))
        {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server)
        {
            storage.use(server);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving)
    {
        if (!state.is(next.getBlock()) && state.getValue(HALF) == DoubleBlockHalf.LOWER && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof JoeStorageBlockEntity storage)
        {
            storage.blockRemoved(server);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
