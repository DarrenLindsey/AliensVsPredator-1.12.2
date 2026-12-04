/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import java.util.UUID;

import javax.annotation.Nullable;

import org.avp.registry.ModBlockEntities;
import org.avp.registry.ModDamageTypes;
import org.avp.sync.packet.PacketPlayerEnterStorage;
import org.avp.sync.packet.PacketShellDeath;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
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
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * The two-block-tall W-Y Shell Constructor and Shell Storage. Derived from Sync's BlockDualVertical and
 * ItemShellBase by iChun (LGPL-3.0): placement, using a constructor (give it your DNA), name tags and beds on
 * storages, walking into a storage, the open-door collision, and what happens when one is broken.
 */
public class ShellBlock extends BaseEntityBlock
{
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final VoxelShape TOP_CAP = Block.box(0, 15.6, 0, 16, 16, 16);
    private static final VoxelShape WALL_NORTH = Block.box(0, 0, 0, 16, 16, 0.8);
    private static final VoxelShape WALL_SOUTH = Block.box(0, 0, 15.2, 16, 16, 16);
    private static final VoxelShape WALL_WEST = Block.box(0, 0, 0, 0.8, 16, 16);
    private static final VoxelShape WALL_EAST = Block.box(15.2, 0, 0, 16, 16, 16);

    private final boolean constructor;

    public ShellBlock(Properties properties, boolean constructor)
    {
        super(properties);
        this.constructor = constructor;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return constructor ? CONSTRUCTOR_CODEC : STORAGE_CODEC;
    }

    private static final MapCodec<ShellBlock> CONSTRUCTOR_CODEC = simpleCodec(p -> new ShellBlock(p, true));
    private static final MapCodec<ShellBlock> STORAGE_CODEC = simpleCodec(p -> new ShellBlock(p, false));

    public boolean isConstructor()
    {
        return constructor;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(FACING, HALF);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    // ------------------------------------------------------------------ placement

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx)
    {
        BlockPos pos = ctx.getClickedPos();
        Level level = ctx.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(ctx)
                || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP))
        {
            return null;
        }
        // Sync faces the machine the way the player looks, so its door opens towards them
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
    {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos)
    {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER)
        {
            BlockState below = level.getBlockState(pos.below());
            return below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER;
        }
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos)
    {
        DoubleBlockHalf half = state.getValue(HALF);
        if (dir.getAxis() == Direction.Axis.Y && half == DoubleBlockHalf.LOWER == (dir == Direction.UP))
        {
            return neighbour.is(this) && neighbour.getValue(HALF) != half ? state : Blocks.AIR.defaultBlockState();
        }
        return half == DoubleBlockHalf.LOWER && dir == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    // ------------------------------------------------------------------ block entity

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
    {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER)
        {
            return null;
        }
        return constructor ? new ShellConstructorBlockEntity(pos, state) : new ShellStorageBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER)
        {
            return null;
        }
        return constructor ? createTickerHelper(type, ModBlockEntities.SHELL_CONSTRUCTOR.get(), ShellConstructorBlockEntity::tick)
                : createTickerHelper(type, ModBlockEntities.SHELL_STORAGE.get(), ShellStorageBlockEntity::tick);
    }

    @Nullable
    public static ShellMachineBlockEntity machine(BlockGetter level, BlockPos pos, BlockState state)
    {
        BlockPos lower = state.hasProperty(HALF) && state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        return level.getBlockEntity(lower) instanceof ShellMachineBlockEntity m ? m : null;
    }

    // ------------------------------------------------------------------ using it

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit)
    {
        if (constructor || player instanceof FakePlayer || !(machine(level, pos, state) instanceof ShellStorageBlockEntity storage))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Items.NAME_TAG))
        {
            // name the storage (shown over its door and in the sync menu)
            Component custom = stack.get(DataComponents.CUSTOM_NAME);
            String newName = custom == null ? "" : custom.getString();
            if (newName.equals(storage.getName()))
            {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide)
            {
                storage.setName(newName);
                stack.consume(1, player);
                storage.syncToClients();
                ServerPlayer owner = storage.getPlayerIfAvailable();
                if (owner != null)
                {
                    ShellHandler.updatePlayerOfShells(owner);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof BedItem)
        {
            // mark (or unmark) it as a home shell: preferred when you die
            if (!level.isClientSide)
            {
                storage.isHomeUnit = !storage.isHomeUnit;
                storage.syncToClients();
                ServerPlayer owner = storage.getPlayerIfAvailable();
                if (owner != null)
                {
                    ShellHandler.updatePlayerOfShells(owner);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if (!constructor || player instanceof FakePlayer || !(machine(level, pos, state) instanceof ShellConstructorBlockEntity sc))
        {
            return InteractionResult.PASS;
        }
        if (!sc.hasOwner())
        {
            // give it your DNA: it costs a little blood
            if (!level.isClientSide)
            {
                sc.setPlayer(player);
                if (!player.isCreative())
                {
                    player.hurt(ModDamageTypes.of(level, ModDamageTypes.SHELL_CONSTRUCT), Sync.damageOnConstruction());
                }
                sc.syncToClients();
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (sc.matchesPlayer(player) && player.isCreative())
        {
            if (!level.isClientSide)
            {
                sc.constructionProgress = Sync.constructionPower();
                sc.syncToClients();
                ShellHandler.updatePlayerOfShells((ServerPlayer) player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    // ------------------------------------------------------------------ walking into a storage

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity)
    {
        if (level.isClientSide || constructor || !(entity instanceof ServerPlayer player) || entity instanceof FakePlayer
                || !(machine(level, pos, state) instanceof ShellStorageBlockEntity ss))
        {
            return;
        }
        BlockPos lower = ss.getBlockPos();
        if (!ss.occupied && !ss.syncing && ss.resyncPlayer <= -10 && ss.isPowered()
                && player.position().distanceTo(Vec3.atBottomCenterOf(lower)) < 0.3)
        {
            Sync.channel.sendTo(new PacketPlayerEnterStorage(lower), player);
            player.teleportTo(lower.getX() + 0.5, lower.getY(), lower.getZ() + 0.5);
            player.setYRot(ss.face().getOpposite().toYRot());
            ss.setPlayer(player);
            ss.occupied = true;
            ss.syncToClients();
        }
    }

    // ------------------------------------------------------------------ shape

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx)
    {
        ShellMachineBlockEntity machine = machine(level, pos, state);
        boolean open = false;
        if (machine instanceof ShellStorageBlockEntity ss)
        {
            boolean isOccupant = ctx instanceof EntityCollisionContext ecc && ecc.getEntity() instanceof Player p && p.getUUID().equals(ss.getPlayerUUID());
            open = (!ss.occupied || isOccupant) && !ss.syncing;
        }
        else if (machine instanceof ShellConstructorBlockEntity sc)
        {
            open = sc.doorOpen;
        }
        if (!open)
        {
            return Shapes.block();
        }
        Direction door = state.getValue(FACING).getOpposite();
        VoxelShape shape = Shapes.empty();
        if (door != Direction.WEST)
        {
            shape = Shapes.or(shape, WALL_WEST);
        }
        if (door != Direction.NORTH)
        {
            shape = Shapes.or(shape, WALL_NORTH);
        }
        if (door != Direction.EAST)
        {
            shape = Shapes.or(shape, WALL_EAST);
        }
        if (door != Direction.SOUTH)
        {
            shape = Shapes.or(shape, WALL_SOUTH);
        }
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER)
        {
            shape = Shapes.or(shape, TOP_CAP);
        }
        return shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx)
    {
        return Shapes.block();
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state)
    {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos)
    {
        ShellMachineBlockEntity m = machine(level, pos, state);
        int need = Sync.constructionPower();
        return m == null || need <= 0 ? 0 : (int) Math.floor(m.getBuildProgress() / (need / 15F));
    }

    // ------------------------------------------------------------------ breaking

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player)
    {
        if (!level.isClientSide)
        {
            ShellMachineBlockEntity m = machine(level, pos, state);
            if (m != null && m.hasOwner() && !m.matchesPlayer(player))
            {
                level.getServer().getPlayerList().broadcastSystemMessage(
                        Component.translatable("avp.sync.breakShellUnit", player.getDisplayName(), m.getPlayerName()), false);
            }
            if (state.getValue(HALF) == DoubleBlockHalf.UPPER && player.isCreative())
            {
                // don't let the lower half drop an item in creative
                BlockPos below = pos.below();
                level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, below, Block.getId(level.getBlockState(below)));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** AvP: a player can't break the machine they're standing in or syncing through (a held click from the menu). */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid)
    {
        ShellMachineBlockEntity m = machine(level, pos, state);
        if (m != null && (ShellHandler.SYNC_IN_PROGRESS.containsKey(player.getUUID()) || m.resyncPlayer > -10
                || m instanceof ShellStorageBlockEntity ss && ss.occupied && !ss.syncing && ss.matchesPlayer(player)))
        {
            return false;
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving)
    {
        if (!state.is(next.getBlock()) && state.getValue(HALF) == DoubleBlockHalf.LOWER && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof ShellMachineBlockEntity m)
        {
            shellDestroyed(server, pos, m);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    /** Sync's breakBlock: a stored body drops its gear and shatters; a syncing player dies. */
    private static void shellDestroyed(ServerLevel level, BlockPos pos, ShellMachineBlockEntity m)
    {
        org.avp.AliensVsPredator.LOGGER.info("Sync: shell machine at {} removed (owner {}, countdown {})", pos, m.getPlayerName(), m.resyncPlayer);
        if (m instanceof ShellStorageBlockEntity ss && ss.resyncPlayer <= -10 && ss.syncing && ss.getPlayerNBT().contains("Inventory"))
        {
            FakePlayer fake = new FakePlayer(level, m.profile());
            Inventory inv = new Inventory(fake);
            inv.load(m.getPlayerNBT().getList("Inventory", Tag.TAG_COMPOUND));
            for (int i = 0; i < inv.getContainerSize(); i++)
            {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, inv.getItem(i));
            }
            Sync.channel.sendToAround(new PacketShellDeath(pos, m.face(), m.getPlayerUUID(), m.getPlayerName()), level, pos.getX(), pos.getY(), pos.getZ(), 64D);
        }
        else if (m instanceof ShellConstructorBlockEntity sc && sc.hasOwner() && sc.isComplete())
        {
            Sync.channel.sendToAround(new PacketShellDeath(pos, m.face(), m.getPlayerUUID(), m.getPlayerName()), level, pos.getX(), pos.getY(), pos.getZ(), 64D);
        }
        UUID owner = m.getPlayerUUID();
        int countdown = m.resyncPlayer;
        ServerPlayer syncing = m.getPlayerIfAvailable();
        ShellHandler.removeShell(owner, m);
        if (countdown > 25 && countdown < 120 && owner != null)
        {
            // the shell they were syncing into is gone
            ShellHandler.SYNC_IN_PROGRESS.remove(owner);
            if (syncing != null)
            {
                syncing.getPersistentData().putBoolean(ShellMachineBlockEntity.DEATH_SYNCING, false);
                syncing.hurt(ModDamageTypes.of(level, ModDamageTypes.SYNC_FAIL), Float.MAX_VALUE);
            }
        }
    }
}
