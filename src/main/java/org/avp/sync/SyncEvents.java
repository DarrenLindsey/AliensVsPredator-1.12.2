/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.sync.packet.PacketPlayerDeath;
import org.avp.sync.packet.PacketSyncRequest;
import org.avp.sync.packet.PacketZoomCamera;

import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Server-side hooks: death resync, damage immunity and item locks while syncing, logging in or out mid-sync,
 * unhooking treadmill runners, and /avpsync. Derived from Sync's EventHandlerServer and CommandSync by iChun
 * (LGPL-3.0).
 */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class SyncEvents
{
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player))
        {
            return;
        }
        ShellHandler.updatePlayerOfShells(player);
        if (player.getPersistentData().getBoolean(ShellMachineBlockEntity.DEATH_SYNCING))
        {
            // they logged out halfway through a death resync
            ShellMachineBlockEntity target = closestRespawnShell(player);
            if (target != null)
            {
                startDeathSync(player, target);
            }
            else
            {
                player.getPersistentData().putBoolean(ShellMachineBlockEntity.DEATH_SYNCING, false);
                ShellHandler.SYNC_IN_PROGRESS.remove(player.getUUID());
                player.kill();
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event)
    {
        ShellMachineBlockEntity shell = ShellHandler.SYNC_IN_PROGRESS.remove(event.getEntity().getUUID());
        if (shell != null)
        {
            AliensVsPredator.LOGGER.info("Sync: {} logged out mid-sync at {}", event.getEntity().getGameProfile().getName(), shell.resyncPlayer);
            if (shell.resyncPlayer > 60)
            {
                // still zooming away: undo the whole thing
                shell.resyncPlayer = -10;
                if (shell.resyncOrigin != null)
                {
                    shell.resyncOrigin.reset();
                    shell.resyncOrigin.syncToClients();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event)
    {
        ShellHandler.clear();
    }

    /** Sync: instead of dying, your mind jumps to your nearest shell; the body you were in is lost. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event)
    {
        if (event.isCanceled() || AvpConfig.server(AvpConfig.SERVER.syncOverrideDeath) <= 0
                || !(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer
                || ShellHandler.SYNC_IN_PROGRESS.containsKey(player.getUUID()))
        {
            return;
        }
        ShellMachineBlockEntity target = closestRespawnShell(player);
        if (target == null)
        {
            return;
        }
        event.setCanceled(true);
        AliensVsPredator.LOGGER.info("Sync: {} died ({}), death resync to {}", player.getGameProfile().getName(),
                event.getSource().getMsgId(), target.getBlockPos());
        // the dying body: its message, and its inventory falls where it lay
        if (player.serverLevel().getGameRules().getBoolean(GameRules.RULE_SHOWDEATHMESSAGES))
        {
            player.server.getPlayerList().broadcastSystemMessage(player.getCombatTracker().getDeathMessage(), false);
        }
        if (!player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY))
        {
            player.getInventory().dropAll();
        }
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.clearFire();
        target.wasDead = true;
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putInt(ShellMachineBlockEntity.HEALTH_REDUCTION, persisted.getInt(ShellMachineBlockEntity.HEALTH_REDUCTION)
                + AvpConfig.server(AvpConfig.SERVER.syncReduceHealthOnDeathSync));
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        startDeathSync(player, target);
    }

    private static void startDeathSync(ServerPlayer player, ShellMachineBlockEntity target)
    {
        Sync.channel.sendTo(new PacketZoomCamera(player.blockPosition(), player.level().dimension(), Direction.UP, false, true), player);
        target.resyncPlayer = 120;
        Sync.channel.sendToAll(new PacketPlayerDeath(player.getUUID(), true));
        player.setHealth(player.getMaxHealth());
        player.getPersistentData().putBoolean(ShellMachineBlockEntity.DEATH_SYNCING, true);
        ShellHandler.SYNC_IN_PROGRESS.putIfAbsent(player.getUUID(), target);
    }

    /** No damage while syncing (except falling out of the world). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event)
    {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD))
        {
            return;
        }
        if (ShellHandler.SYNC_IN_PROGRESS.containsKey(player.getUUID()) || player.getPersistentData().getBoolean(ShellMachineBlockEntity.DEATH_SYNCING))
        {
            if (!event.getSource().is(org.avp.registry.ModDamageTypes.SYNC_FAIL))
            {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event)
    {
        if (ShellHandler.SYNC_IN_PROGRESS.containsKey(event.getPlayer().getUUID()))
        {
            event.setCanPickup(TriState.FALSE);
        }
    }

    /** No dropping items mid-sync (Sync: dupe protection); the item goes back into the inventory. */
    @SubscribeEvent
    public static void onToss(ItemTossEvent event)
    {
        if (ShellHandler.SYNC_IN_PROGRESS.containsKey(event.getPlayer().getUUID()))
        {
            event.setCanceled(true);
            event.getPlayer().getInventory().add(event.getEntity().getItem());
        }
    }

    /** Right-click the runner to take it off the treadmill (it jumps off the end). */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event)
    {
        if (!TreadmillBlockEntity.isEntityValidForTreadmill(event.getTarget()))
        {
            return;
        }
        var level = event.getTarget().level();
        for (var pos : new net.minecraft.core.BlockPos[] { event.getTarget().blockPosition(), event.getTarget().blockPosition().below() })
        {
            for (Direction d : new Direction[] { null, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST })
            {
                var at = d == null ? pos : pos.relative(d);
                if (level.getBlockEntity(at) instanceof TreadmillBlockEntity tm && tm.latchedEnt == event.getTarget())
                {
                    if (!level.isClientSide)
                    {
                        tm.fling(tm.latchedEnt, 1.3);
                        tm.unlatch();
                    }
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }

    /** The shell a dying player resyncs into (Sync's getClosestRespawnShell), or null. */
    @Nullable
    public static ShellMachineBlockEntity closestRespawnShell(ServerPlayer player)
    {
        int override = AvpConfig.server(AvpConfig.SERVER.syncOverrideDeath);
        boolean crossDim = AvpConfig.server(AvpConfig.SERVER.syncCrossDimensionalOnDeath);
        List<ShellMachineBlockEntity> shells = new ArrayList<>();
        for (ShellMachineBlockEntity shell : ShellHandler.PLAYER_SHELLS.get(player.getUUID()))
        {
            if (!shell.isRemoved() && shell.getLevel() != null && shell.getLevel().getBlockEntity(shell.getBlockPos()) == shell)
            {
                shells.add(shell);
            }
        }
        ShellMachineBlockEntity nearestHome = null, nearest = null, nearestCrossHome = null, nearestCross = null;
        double homeDist = -1, dist = -1, crossHomeDist = -1, crossDist = -1;
        for (ShellMachineBlockEntity shell : shells)
        {
            if (shell instanceof ShellConstructorBlockEntity sc && (override == 1 || !sc.isComplete()))
            {
                continue;
            }
            if (shell instanceof ShellStorageBlockEntity ss && !ss.syncing)
            {
                continue; // nothing stored in it
            }
            double d = player.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(shell.getBlockPos()));
            if (shell.getLevel() == player.level())
            {
                if (shell.isHomeUnit && (homeDist < 0 || d < homeDist))
                {
                    nearestHome = shell;
                    homeDist = d;
                }
                if (dist < 0 || d < dist)
                {
                    nearest = shell;
                    dist = d;
                }
            }
            else if (crossDim && PacketSyncRequest.crossDimensionAllowed(player.level(), shell.getLevel()))
            {
                if (shell.isHomeUnit && (crossHomeDist < 0 || d < crossHomeDist))
                {
                    nearestCrossHome = shell;
                    crossHomeDist = d;
                }
                if (crossDist < 0 || d < crossDist)
                {
                    nearestCross = shell;
                    crossDist = d;
                }
            }
        }
        if (AvpConfig.server(AvpConfig.SERVER.syncPrioritizeHomeShell))
        {
            if (nearestHome != null)
            {
                return nearestHome;
            }
            if (nearestCrossHome != null)
            {
                return nearestCrossHome;
            }
        }
        return nearest != null ? nearest : nearestCross;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event)
    {
        event.getDispatcher().register(Commands.literal("avpsync").requires(s -> s.hasPermission(2))
                .then(Commands.literal("clear").then(Commands.argument("player", EntityArgument.player()).executes(c ->
                {
                    ServerPlayer player = EntityArgument.getPlayer(c, "player");
                    ShellHandler.SYNC_IN_PROGRESS.remove(player.getUUID());
                    player.getPersistentData().putBoolean(ShellMachineBlockEntity.DEATH_SYNCING, false);
                    c.getSource().sendSuccess(() -> Component.translatable("avp.sync.command.clear.success",
                            c.getSource().getDisplayName(), player.getDisplayName()), true);
                    return 1;
                }))));
    }

    private SyncEvents()
    {
    }
}
