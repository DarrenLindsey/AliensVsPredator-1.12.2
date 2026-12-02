/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import javax.annotation.Nullable;

import org.avp.registry.ModBlockEntities;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.InteractionResult;

/**
 * The two-block treadmill. The front block (where you clicked) holds the block entity; the back block lies in
 * the direction the player faced. Derived from Sync's BlockDualVertical (treadmill parts) and ItemTreadmill by
 * iChun (LGPL-3.0).
 */
public class TreadmillBlock extends BaseEntityBlock
{
    public enum Part implements StringRepresentable
    {
        FRONT, BACK;

        @Override
        public String getSerializedName()
        {
            return name().toLowerCase();
        }
    }

    public static final MapCodec<TreadmillBlock> CODEC = simpleCodec(TreadmillBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 6.4, 16);

    public TreadmillBlock(Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(PART, Part.FRONT));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(FACING, PART);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx)
    {
        return SHAPE;
    }

    private static BlockPos other(BlockState state, BlockPos pos)
    {
        Direction f = state.getValue(FACING);
        return state.getValue(PART) == Part.FRONT ? pos.relative(f) : pos.relative(f.getOpposite());
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx)
    {
        Direction face = ctx.getHorizontalDirection();
        BlockPos back = ctx.getClickedPos().relative(face);
        Level level = ctx.getLevel();
        return level.getBlockState(back).canBeReplaced(ctx) && level.getWorldBorder().isWithinBounds(back)
                ? defaultBlockState().setValue(FACING, face) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
    {
        level.setBlock(other(state, pos), state.setValue(PART, Part.BACK), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos)
    {
        if (neighbourPos.equals(other(state, pos)) && !(neighbour.is(this) && neighbour.getValue(PART) != state.getValue(PART)))
        {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        return state.getValue(PART) == Part.FRONT ? new TreadmillBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        return state.getValue(PART) == Part.FRONT ? createTickerHelper(type, ModBlockEntities.TREADMILL.get(), TreadmillBlockEntity::tick) : null;
    }

    @Nullable
    private static TreadmillBlockEntity front(Level level, BlockPos pos, BlockState state)
    {
        BlockPos front = state.getValue(PART) == Part.FRONT ? pos : other(state, pos);
        return level.getBlockEntity(front) instanceof TreadmillBlockEntity tm ? tm : null;
    }

    /** Sync: right-click with a mob on a lead to put it on the treadmill. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        TreadmillBlockEntity tm = front(level, pos, state);
        if (tm == null || tm.latchedEnt != null)
        {
            return InteractionResult.PASS;
        }
        double r = 7D;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(r)))
        {
            if (mob.isLeashed() && mob.getLeashHolder() == player && TreadmillBlockEntity.isEntityValidForTreadmill(mob))
            {
                if (!level.isClientSide)
                {
                    tm.latch(mob);
                    mob.dropLeash(true, !player.isCreative());
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    /** Sync's creative shortcut: a pig or wolf spawn egg spawns the runner straight onto the belt. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit)
    {
        TreadmillBlockEntity tm = front(level, pos, state);
        if (tm != null && tm.latchedEnt == null && stack.getItem() instanceof SpawnEggItem egg)
        {
            EntityType<?> type = egg.getType(stack);
            if (type == EntityType.PIG || type == EntityType.WOLF)
            {
                if (level instanceof ServerLevel server)
                {
                    Vec3 m = tm.mid();
                    var entity = type.spawn(server, stack, player, BlockPos.containing(m), MobSpawnType.SPAWN_EGG, false, false);
                    if (entity instanceof Mob mob && TreadmillBlockEntity.isEntityValidForTreadmill(mob))
                    {
                        tm.latch(mob);
                        stack.consume(1, player);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player)
    {
        if (!level.isClientSide && player.isCreative() && state.getValue(PART) == Part.BACK)
        {
            // keep the front from dropping its item in creative
            BlockPos front = other(state, pos);
            level.setBlock(front, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
