/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import org.avp.AliensVsPredator;
import org.avp.registry.ModEntities;
import org.avp.sync.ShellMachineBlockEntity;
import org.avp.sync.ShellState;
import org.avp.sync.ShellStorageBlockEntity;
import org.avp.sync.Sync;
import org.avp.sync.packet.PacketSyncRequest;
import org.avp.sync.packet.PacketUpdatePlayerOnZoomFinish;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Client side of shell syncing: the shell list, the radial sync menu's input, the camera zoom out of and into
 * shells, hiding players while they sync, and skins for shells. Derived from Sync's EventHandlerClient,
 * SyncSkinManager and client packet handlers by iChun (LGPL-3.0).
 */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class SyncClient
{
    public static final List<ShellState> SHELLS = new ArrayList<>();
    /** AvP: swallow the held click that closed the radial menu until the button is released. */
    private static boolean clickGuard;
    /** Players not to draw (they're mid-sync), by remaining ticks. */
    public static final Map<UUID, Integer> REFUSE_RENDER = new HashMap<>();
    public static boolean forceRender;

    // radial menu
    public static boolean radialShow;
    public static float radialPlayerYaw, radialPlayerPitch;
    public static double radialDeltaX, radialDeltaY;
    public static int radialTime;
    @Nullable
    public static BlockPos lockedStorage;
    public static int lockTime;

    // camera zoom
    public static Direction zoomFace = Direction.UP;
    public static int zoomTimer = -10;
    public static int zoomTimeout;
    public static boolean zoom;
    public static BlockPos zoomPos = BlockPos.ZERO;
    @Nullable
    public static ResourceKey<Level> zoomDimension;
    public static boolean zoomDeath;
    private static float zoomPrevYaw, zoomPrevPitch;
    private static boolean zoomApplied, hideGuiBefore;
    private static double savedXo, savedYo, savedZo;
    private static float zoomYaw, zoomPitch;

    private static final Map<UUID, PlayerSkin> SKINS = new HashMap<>();
    private static final Map<UUID, Boolean> SKIN_REQUESTED = new HashMap<>();

    // ------------------------------------------------------------------ packets

    public static void clearShells()
    {
        SHELLS.clear();
    }

    public static void shellState(ShellState state, boolean remove)
    {
        SHELLS.removeIf(s -> s.matches(state));
        if (!remove)
        {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.player != null)
            {
                if (state.isJoe)
                {
                    // AvP: a docked Working Joe is drawn as one
                    state.playerState = ModEntities.WORKING_JOE.get().create(mc.level);
                }
                else
                {
                    RemotePlayer preview = new RemotePlayer(mc.level, mc.player.getGameProfile());
                    if (!state.isConstructor)
                    {
                        applyEquipment(preview, state.equipment.getList("Inventory", Tag.TAG_COMPOUND), mc.level);
                    }
                    state.playerState = preview;
                }
            }
            SHELLS.add(state);
        }
    }

    public static void enterStorage(BlockPos pos)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.level.getBlockEntity(pos) instanceof ShellStorageBlockEntity ss))
        {
            return;
        }
        mc.player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, ss.face().getOpposite().toYRot(), 0F);
        lockedStorage = pos;
        lockTime = 5;
        radialShow = true;
        radialTime = 3;
        radialPlayerYaw = mc.player.getYRot();
        radialPlayerPitch = mc.player.getXRot();
        radialDeltaX = radialDeltaY = 0;
    }

    public static void playerDeath(UUID player, boolean deathAnim)
    {
        REFUSE_RENDER.put(player, 120);
        Minecraft mc = Minecraft.getInstance();
        if (deathAnim && mc.level != null && mc.level.getPlayerByUUID(player) instanceof AbstractClientPlayer p)
        {
            p.deathTime = 0;
            ShellShatter.spawn(p.position(), p.yBodyRot, p.getSkin());
        }
    }

    public static void shellDeath(BlockPos pos, Direction face, @Nullable UUID owner, String ownerName)
    {
        GameProfile profile = new GameProfile(owner != null ? owner : net.minecraft.core.UUIDUtil.createOfflinePlayerUUID(ownerName), ownerName);
        ShellShatter.spawn(Vec3.atBottomCenterOf(pos), face.getOpposite().toYRot(), skin(profile));
    }

    public static void zoomCamera(BlockPos pos, ResourceKey<Level> dimension, Direction face, boolean zoomIn, boolean death)
    {
        zoomPos = pos;
        zoomDimension = dimension;
        zoomFace = face;
        zoom = zoomIn;
        zoomTimer = 60;
        zoomDeath = death;
    }

    public static void syncedPlayer()
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null)
        {
            mc.player.deathTime = 0;
            if (mc.screen instanceof DeathScreen)
            {
                mc.setScreen(null);
            }
        }
    }

    // ------------------------------------------------------------------ skins and bodies

    /** The skin for a shell's owner: from the tab list if they're online, otherwise looked up once. */
    public static PlayerSkin skin(GameProfile profile)
    {
        Minecraft mc = Minecraft.getInstance();
        if (profile.getName().isEmpty())
        {
            return DefaultPlayerSkin.get(net.minecraft.Util.NIL_UUID);
        }
        if (mc.getConnection() != null)
        {
            PlayerInfo info = mc.getConnection().getPlayerInfo(profile.getId());
            if (info != null)
            {
                return info.getSkin();
            }
        }
        PlayerSkin cached = SKINS.get(profile.getId());
        if (cached != null)
        {
            return cached;
        }
        if (SKIN_REQUESTED.putIfAbsent(profile.getId(), Boolean.TRUE) == null)
        {
            SkullBlockEntity.fetchGameProfile(profile.getId()).thenAccept(found -> found.ifPresent(full ->
                    mc.getSkinManager().getOrLoad(full).thenAccept(s -> mc.execute(() -> SKINS.put(profile.getId(), s)))));
        }
        return DefaultPlayerSkin.get(profile.getId());
    }

    /** A posable copy of the stored body in a Shell Storage, wearing its visible gear. */
    @Nullable
    public static Object storageBody(ShellStorageBlockEntity ss)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !ss.hasOwner())
        {
            return null;
        }
        ListTag gear = ss.getPlayerNBT().getList("Inventory", Tag.TAG_COMPOUND);
        String key = ss.getPlayerName() + gear.hashCode();
        if (ss.clientBody == null || !key.equals(ss.clientBodyFor))
        {
            RemotePlayer body = new BodyPlayer(mc.level, ss.profile());
            applyEquipment(body, gear, mc.level);
            body.moveTo(0, 500, 0); // Sync parks it out of the way so nothing else touches it
            ss.clientBody = body;
            ss.clientBodyFor = key;
        }
        return ss.clientBody;
    }

    /** A detached player whose skin comes from {@link #skin}. */
    static class BodyPlayer extends RemotePlayer
    {
        BodyPlayer(ClientLevel level, GameProfile profile)
        {
            super(level, profile);
        }

        @Override
        public PlayerSkin getSkin()
        {
            return skin(getGameProfile());
        }
    }

    private static void applyEquipment(Player player, ListTag gear, ClientLevel level)
    {
        for (int i = 0; i < gear.size(); i++)
        {
            CompoundTag entry = gear.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            ItemStack stack = ItemStack.parseOptional(level.registryAccess(), entry);
            if (stack.isEmpty())
            {
                continue;
            }
            if (slot < 9)
            {
                player.setItemSlot(EquipmentSlot.MAINHAND, stack);
            }
            else if (slot == 150)
            {
                player.setItemSlot(EquipmentSlot.OFFHAND, stack);
            }
            else if (slot >= 100 && slot <= 103)
            {
                player.setItemSlot(EquipmentSlot.values()[2 + (slot - 100)], stack); // FEET, LEGS, CHEST, HEAD
            }
        }
    }

    // ------------------------------------------------------------------ the radial menu's choices

    /** The shells offered in the menu, in Sync's order, minus ones you can't reach or are standing in. */
    public static List<ShellState> selectableShells()
    {
        Minecraft mc = Minecraft.getInstance();
        List<ShellState> out = new ArrayList<>(SHELLS);
        Collections.sort(out);
        int allow = Sync.allowCrossDimensional();
        ResourceKey<Level> here = mc.level.dimension();
        out.removeIf(s -> s.playerState == null
                || !s.dimension.equals(here) && (allow == 0 || allow == 1 && (s.dimension == Level.END || here == Level.END))
                || lockedStorage != null && lockedStorage.equals(s.pos) && s.dimension.equals(here));
        return out;
    }

    /** The menu angle the mouse points at (degrees clockwise from up), or -720 if it's in the middle. */
    public static double radialAngle()
    {
        double mag = Math.sqrt(radialDeltaX * radialDeltaX + radialDeltaY * radialDeltaY);
        if (mag <= 0.8D)
        {
            return -720D;
        }
        double aSin = Math.toDegrees(Math.asin(Mth.clamp(radialDeltaX / Math.max(mag, 1.0), -1, 1)));
        if (radialDeltaY >= 0 && radialDeltaX >= 0)
        {
            return aSin;
        }
        if (radialDeltaY < 0 && radialDeltaX >= 0)
        {
            return 90D + (90D - aSin);
        }
        if (radialDeltaY < 0)
        {
            return 180D - aSin;
        }
        return 270D + (90D + aSin);
    }

    @Nullable
    public static ShellState selectedShell(List<ShellState> shells)
    {
        double mag = Math.sqrt(radialDeltaX * radialDeltaX + radialDeltaY * radialDeltaY);
        double angle = radialAngle();
        for (int i = 0; i < shells.size(); i++)
        {
            float leeway = 360F / shells.size();
            if (mag > 0.6D && (i == 0 && (angle < leeway / 2 && angle >= 0F || angle > 360F - leeway / 2)
                    || i != 0 && angle < leeway * i + leeway / 2 && angle > leeway * i - leeway / 2))
            {
                return shells.get(i);
            }
        }
        return null;
    }

    private static void closeRadial()
    {
        radialShow = false;
        lockedStorage = null;
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event)
    {
        SKINS.clear();
        SKIN_REQUESTED.clear();
        closeRadial();
        zoom = false;
        lockTime = 0;
        zoomTimer = -10;
        zoomTimeout = 0;
        SHELLS.clear();
        REFUSE_RENDER.clear();
        ShellShatter.clear();
    }

    /** Left click picks the shell under the pointer, right click cancels (Sync's key handling). */
    @SubscribeEvent
    public static void onInteractKey(InputEvent.InteractionKeyMappingTriggered event)
    {
        if (!radialShow)
        {
            // AvP: the click that picked a shell is still held: don't let it hit the storage you're standing in (in
            // creative that breaks it, and the body in it, at once). The server also refuses that break mid-sync.
            if (clickGuard && event.isAttack())
            {
                event.setCanceled(true);
                event.setSwingHand(false);
            }
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        Minecraft mc = Minecraft.getInstance();
        if (event.isAttack())
        {
            ShellState selected = selectedShell(selectableShells());
            if (selected != null && selected.buildProgress >= Sync.constructionPower() && lockedStorage != null)
            {
                Sync.channel.sendToServer(new PacketSyncRequest(lockedStorage, mc.level.dimension(), selected.pos, selected.dimension));
            }
        }
        clickGuard = true;
        closeRadial();
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event)
    {
        Integer t = REFUSE_RENDER.get(event.getEntity().getUUID());
        if (t != null && !forceRender && t < 118)
        {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event)
    {
        if (radialShow && event.getName().equals(VanillaGuiLayers.CROSSHAIR))
        {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event)
    {
        if (clickGuard && !Minecraft.getInstance().options.keyAttack.isDown())
        {
            clickGuard = false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null)
        {
            return;
        }
        if (radialTime > 0)
        {
            radialTime--;
        }
        if (mc.screen != null)
        {
            closeRadial();
        }
        if (mc.isPaused())
        {
            return;
        }
        SHELLS.forEach(ShellState::tick);
        ShellShatter.tick();
        Iterator<Map.Entry<UUID, Integer>> it = REFUSE_RENDER.entrySet().iterator();
        while (it.hasNext())
        {
            var e = it.next();
            e.setValue(e.getValue() - 1);
            if (e.getValue() <= 0)
            {
                it.remove();
            }
        }
        if (lockTime > 0)
        {
            lockTime--;
            if (lockedStorage != null && mc.level.getBlockEntity(lockedStorage) instanceof ShellMachineBlockEntity ss)
            {
                mc.player.moveTo(lockedStorage.getX() + 0.5, lockedStorage.getY(), lockedStorage.getZ() + 0.5, ss.face().getOpposite().toYRot(), 0F);
            }
        }
        if (zoomDimension != null && zoomDimension.equals(mc.level.dimension()))
        {
            if (zoomTimer == 60 && mc.level.getBlockEntity(zoomPos) instanceof ShellStorageBlockEntity ss)
            {
                ss.occupied = true;
            }
            if (zoomTimer > -5 && !zoomDeath)
            {
                mc.player.moveTo(zoomPos.getX() + 0.5, zoomPos.getY(), zoomPos.getZ() + 0.5, zoomFace.getOpposite().toYRot(), 0F);
                mc.player.setDeltaMovement(Vec3.ZERO);
            }
            if (zoomTimer > -10)
            {
                zoomTimer--;
            }
            if (zoomTimer == 0)
            {
                Sync.channel.sendToServer(new PacketUpdatePlayerOnZoomFinish(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot()));
                mc.player.onUpdateAbilities();
            }
        }
        else if (zoomTimer > -10)
        {
            // waiting for the dimension change to finish
            if (zoomTimer > 60 && zoomTimer < 70)
            {
                zoomTimer = 60;
            }
            if (++zoomTimeout >= 100)
            {
                zoomTimer = -10;
                zoomTimeout = 0;
                zoom = false;
            }
        }
        if (lockedStorage != null)
        {
            if (mc.player.position().distanceTo(Vec3.atBottomCenterOf(lockedStorage)) >= 0.3D
                    || !(mc.level.getBlockEntity(lockedStorage) instanceof ShellStorageBlockEntity))
            {
                closeRadial();
            }
        }
    }

    /** Frame start: read the mouse for the radial menu, and move the camera for the zoom. */
    @SubscribeEvent
    public static void onFrameStart(RenderFrameEvent.Pre event)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null)
        {
            return;
        }
        Player player = mc.player;
        if (radialShow)
        {
            // the mouse turned the player since last frame: use that as pointer movement, then undo the turn
            double dx = Mth.wrapDegrees(player.getYRot() - radialPlayerYaw) / 15D;
            double dy = -(player.getXRot() - radialPlayerPitch) / 15D;
            if (!SHELLS.isEmpty())
            {
                radialDeltaX += dx;
                radialDeltaY += dy;
                double mag = Math.sqrt(radialDeltaX * radialDeltaX + radialDeltaY * radialDeltaY);
                if (mag > 1D)
                {
                    radialDeltaX /= mag;
                    radialDeltaY /= mag;
                }
            }
            player.setYRot(radialPlayerYaw);
            player.yRotO = radialPlayerYaw;
            player.setXRot(radialPlayerPitch);
            player.xRotO = radialPlayerPitch;
            player.yHeadRot = player.yHeadRotO = radialPlayerYaw;
        }
        applyZoom(player, event.getPartialTick().getGameTimeDeltaPartialTick(true));
    }

    @SubscribeEvent
    public static void onFrameEnd(RenderFrameEvent.Post event)
    {
        Minecraft mc = Minecraft.getInstance();
        if (zoomApplied && mc.player != null)
        {
            mc.player.xo = savedXo;
            mc.player.yo = savedYo;
            mc.player.zo = savedZo;
            mc.options.hideGui = hideGuiBefore;
            zoomApplied = false;
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event)
    {
        if (zoomApplied)
        {
            event.setYaw(zoomYaw);
            event.setPitch(zoomPitch);
        }
    }

    /** Sync's updateZoom: swing round and pull the camera back and up, out of (or into) the shell. */
    private static void applyZoom(Player ent, float pt)
    {
        if (zoom && zoomTimer <= 0 || zoomTimer <= -10)
        {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (zoomDeath && mc.screen instanceof DeathScreen)
        {
            mc.setScreen(null);
        }
        if (mc.screen != null && !(mc.screen instanceof DeathScreen || mc.screen instanceof ChatScreen))
        {
            mc.setScreen(null);
        }
        float prog = Mth.clamp((60 - zoomTimer + pt) / 60F, 0F, 1F);
        if (zoom)
        {
            prog = 1F - prog;
        }
        float rotProg = 1F - Mth.clamp((float) Math.pow(1F - Mth.clamp(prog / (zoomDeath ? 0.2F : 0.333F), 0F, 1F), 4D), 0F, 1F);
        float disProg = 1F - Mth.clamp((float) Math.pow(1F - Mth.clamp(prog / (zoomDeath ? 0.2F : 0.333F), 0F, 1F), 2D), 0F, 1F);
        float posYProg = (float) Math.pow(Mth.clamp((prog - 0.250F) / 0.750F, 0F, 1F), 2D);
        float pitchProg = (float) Math.pow(Mth.clamp((prog - 0.100F) / 0.2F, 0F, 1F), 2D);

        zoomPrevYaw = ent.getViewYRot(pt);
        zoomPrevPitch = ent.getViewXRot(pt);
        zoomYaw = zoomDeath ? zoomPrevYaw + 180F * rotProg : zoomFace.getOpposite().toYRot() + 180F * rotProg;
        zoomPitch = zoomPrevPitch + 90F * pitchProg;

        double dx = 0, dz = 0, dy = 600D * posYProg;
        switch (zoomFace)
        {
            case SOUTH -> dz = -1.5D * disProg;
            case WEST -> dx = 1.5D * disProg;
            case NORTH -> dz = 1.5D * disProg;
            case EAST -> dx = -1.5D * disProg;
            default ->
            {
            }
        }
        if (zoomDeath)
        {
            double mx = -Mth.sin(zoomPrevYaw / 180F * (float) Math.PI) * Mth.cos(zoomPrevPitch / 180F * (float) Math.PI);
            double mz = Mth.cos(zoomPrevYaw / 180F * (float) Math.PI) * Mth.cos(zoomPrevPitch / 180F * (float) Math.PI);
            dx += mx * 2D * disProg;
            dz += mz * 2D * disProg;
        }
        // shift the camera by moving only the "previous position" the camera interpolates from
        savedXo = ent.xo;
        savedYo = ent.yo;
        savedZo = ent.zo;
        float t = Math.min(pt, 0.999F);
        ent.xo = shiftedOld(ent.xo, ent.getX(), t, dx);
        ent.yo = shiftedOld(ent.yo, ent.getY(), t, dy);
        ent.zo = shiftedOld(ent.zo, ent.getZ(), t, dz);
        hideGuiBefore = mc.options.hideGui;
        mc.options.hideGui = true;
        zoomApplied = true;
    }

    /** Solves lerp(t, old', now) = lerp(t, old, now) + offset for old'. */
    private static double shiftedOld(double old, double now, float t, double offset)
    {
        double lerped = old + (now - old) * t;
        return (lerped + offset - now * t) / (1D - t);
    }

    private SyncClient()
    {
    }
}
