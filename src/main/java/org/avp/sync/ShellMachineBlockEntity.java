/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.sync.packet.PacketSyncedPlayer;
import org.avp.sync.packet.PacketZoomCamera;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The lower block of a Shell Constructor or Shell Storage: who the shell belongs to, the body stored in it,
 * and the sync countdown that moves a player into it. Derived from Sync's TileEntityDualVertical by iChun
 * (LGPL-3.0). In this port only the lower block has a block entity; the upper block defers to it.
 */
public abstract class ShellMachineBlockEntity extends BlockEntity
{
    public static final String DEATH_SYNCING = "isDeathSyncing";
    public static final String HEALTH_REDUCTION = "Sync_HealthReduction";
    /**
     * AvP: set (in the player's NeoForge data, so it travels with the body) when a player wears a body that isn't
     * human, such as a Working Joe. Only a machine built for that body may store it.
     */
    public static final String BODY_FORM = "avp_body_form";

    public boolean vacating;
    public boolean isHomeUnit;
    protected String playerName = "";
    @Nullable
    protected UUID playerUUID;
    protected String name = "";
    /** Server only: the shell the syncing player is leaving. */
    @Nullable
    public ShellMachineBlockEntity resyncOrigin;
    protected CompoundTag playerNBT = new CompoundTag();
    /** Countdown that moves a player in: 120 at the start, events at 60, 40, 30, 25 and 0, idle at -10. */
    public int resyncPlayer = -10;
    public int canSavePlayer;
    public boolean wasDead;
    /** Power received this tick (server) / last reported intake (client), in shell power units. */
    protected int powReceived;
    protected int rfIntake;

    protected ShellMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state)
    {
        super(type, pos, state);
    }

    /** The way the machine was placed (the occupant faces the opposite way, out of the door). */
    public Direction face()
    {
        BlockState state = getBlockState();
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.SOUTH;
    }

    public abstract boolean isConstructor();

    // ------------------------------------------------------------------ ticking

    protected void serverTick(ServerLevel level)
    {
        if (resyncPlayer > -10)
        {
            resyncPlayer--;
            if (resyncPlayer == 60)
            {
                beginArrival(level);
            }
            if (resyncPlayer == 40)
            {
                vacating = true;
                openForExit();
                syncToClients();
            }
            if (resyncPlayer == 30)
            {
                transferPlayer(level);
            }
            if (resyncPlayer == 25)
            {
                if (playerUUID != null)
                {
                    ShellHandler.SYNC_IN_PROGRESS.remove(playerUUID);
                }
            }
            if (resyncPlayer == 0)
            {
                ShellHandler.removeShell(playerUUID, this);
                afterArrival();
            }
            if (resyncPlayer == -10)
            {
                afterArrival();
            }
        }
        if (canSavePlayer > 0)
        {
            canSavePlayer--;
        }
        if (canSavePlayer < 0)
        {
            canSavePlayer = 60;
        }
    }

    /** Sync: the player is brought to the shell and the camera starts zooming in. */
    private void beginArrival(ServerLevel level)
    {
        afterArrival();
        ServerPlayer player = getPlayerIfAvailable();
        if (player == null)
        {
            return;
        }
        if (!player.isAlive())
        {
            player.setHealth(player.getMaxHealth());
        }
        player.clearFire();
        float yaw = face().getOpposite().toYRot();
        player.teleportTo(level, worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, yaw, 0F);
        player.fallDistance = 0F;
        Sync.channel.sendTo(new PacketZoomCamera(worldPosition, level.dimension(), face(), true, false), player);
    }

    /** Hook for the storage to mark itself occupied while the player arrives / steps out. */
    protected void afterArrival()
    {
    }

    /** Hook: open the door (constructor) or start the exit animation (storage). */
    protected abstract void openForExit();

    /** Sync's point of no return: the player becomes the body stored here. */
    private void transferPlayer(ServerLevel level)
    {
        ServerPlayer player = getPlayerIfAvailable();
        if (player == null || !player.isAlive())
        {
            return;
        }
        player.removeAllEffects();
        HolderLookup.Provider registries = level.registryAccess();
        boolean hasBody = getPlayerNBT().contains("Inventory");
        AliensVsPredator.LOGGER.info("Sync: {} arrives at {} ({}), stored body: {}, from {}", player.getGameProfile().getName(), worldPosition,
                getClass().getSimpleName(), hasBody, resyncOrigin == null ? "death" : resyncOrigin.getBlockPos());
        if (AvpConfig.server(AvpConfig.SERVER.syncTransferPersistentItems))
        {
            if (wasDead && hasBody)
            {
                // items other mods hand back on death (grave keys...) go into the stored body
                mergeStoredInv(setupDummy(player).getInventory(), registries);
            }
            CompoundTag tag = new CompoundTag();
            ServerPlayer dummy = setupDummy(player);
            dummy.saveWithoutId(tag);
            if (resyncOrigin != null)
            {
                // items the dummy kept (soulbound and so on) leave the body that stays behind
                deleteItemsFrom(player.getInventory().items, dummy.getInventory().items);
                deleteItemsFrom(player.getInventory().armor, dummy.getInventory().armor);
                deleteItemsFrom(player.getInventory().offhand, dummy.getInventory().offhand);
                resyncOrigin.getPlayerNBT().put("Inventory", player.getInventory().save(new ListTag()));
                resyncOrigin.setChanged();
                if (hasBody)
                {
                    mergeStoredInv(dummy.getInventory(), registries);
                }
            }
            else
            {
                dummy.getInventory().clearContent();
            }
            if (!hasBody)
            {
                tag.putInt("sync_playerGameMode", player.gameMode.getGameModeForPlayer().getId());
                setPlayerNBT(tag);
            }
        }
        else if (!hasBody)
        {
            CompoundTag tag = new CompoundTag();
            ServerPlayer dummy = setupDummy(player);
            dummy.getInventory().clearContent();
            dummy.saveWithoutId(tag);
            tag.putInt("sync_playerGameMode", player.gameMode.getGameModeForPlayer().getId());
            setPlayerNBT(tag);
        }
        wasDead = false;

        // NeoForge's persisted player data carries over, like on death
        CompoundTag neoData = playerNBT.getCompound("NeoForgeData");
        neoData.put(Player.PERSISTED_NBT_TAG, player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).copy());
        neoData.putBoolean(DEATH_SYNCING, false);
        player.getPersistentData().putBoolean(DEATH_SYNCING, false);
        playerNBT.put("NeoForgeData", neoData);
        int healthReduction = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(HEALTH_REDUCTION);

        // the ender chest belongs to the player, not the body
        playerNBT.put("EnderItems", player.getEnderChestInventory().createTag(registries));

        player.load(playerNBT);
        player.moveTo(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, face().getOpposite().toYRot(), 0F);
        if (healthReduction > 0)
        {
            var maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
            double reduced = Math.max(1D, maxHealth.getBaseValue() - healthReduction);
            if (reduced != maxHealth.getBaseValue())
            {
                maxHealth.setBaseValue(reduced);
            }
        }
        player.setGameMode(GameType.byId(playerNBT.getInt("sync_playerGameMode")));
        bodyLoaded(player);
        resendPlayer(player);
    }

    /**
     * AvP: the player has just become the body stored here. Ordinary shells are human, so any other body form is
     * dropped; machines for other bodies override this.
     */
    protected void bodyLoaded(ServerPlayer player)
    {
        player.getPersistentData().remove(BODY_FORM);
    }

    /** AvP: the body kept here is a Working Joe, not a human. */
    public boolean holdsJoe()
    {
        return false;
    }

    /** AvP: colour multiplied into the machine's model (white for W-Y machines). */
    public int frameTint()
    {
        return 0xFFFFFFFF;
    }

    /** After loading a body server side, bring the client's copy of the player up to date. */
    static void resendPlayer(ServerPlayer player)
    {
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        player.connection.send(new ClientboundSetHealthPacket(player.getHealth(), player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()));
        player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));
        player.connection.send(new ClientboundSetCarriedItemPacket(player.getInventory().selected));
        for (MobEffectInstance effect : player.getActiveEffects())
        {
            player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), effect, false));
        }
        player.onUpdateAbilities();
        player.inventoryMenu.sendAllDataToRemote();
        player.getServer().getPlayerList().sendAllPlayerInfo(player);
        Sync.channel.sendTo(new PacketSyncedPlayer(), player);
    }

    /**
     * A copy of the player as if they had just died and respawned (no inventory unless other mods keep items),
     * standing in this shell. Sync's setupDummy.
     */
    private ServerPlayer setupDummy(ServerPlayer player)
    {
        MinecraftServer server = player.getServer();
        GameRules.BooleanValue keepInventory = player.serverLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean keep = keepInventory.get();
        keepInventory.set(false, server);
        ServerPlayer dummy = new ServerPlayer(server, player.serverLevel(), player.getGameProfile(), player.clientInformation());
        player.getAdvancements().setPlayer(player); // making the dummy rebinds the advancement tracker to it; bind it back
        dummy.restoreFrom(player, false);
        NeoForge.EVENT_BUS.post(new PlayerEvent.Clone(dummy, player, true));
        dummy.moveTo(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, face().getOpposite().toYRot(), 0F);
        dummy.fallDistance = 0F;
        keepInventory.set(keep, server);
        return dummy;
    }

    private static void deleteItemsFrom(List<ItemStack> inv, List<ItemStack> toDelete)
    {
        for (ItemStack stack : toDelete)
        {
            if (stack.isEmpty())
            {
                continue;
            }
            for (int i = 0; i < inv.size(); i++)
            {
                if (inv.get(i) == stack) // the same instance: ignores items both bodies happen to have
                {
                    inv.set(i, ItemStack.EMPTY);
                    break;
                }
            }
        }
    }

    private void mergeStoredInv(Inventory toMerge, HolderLookup.Provider registries)
    {
        Inventory stored = new Inventory(toMerge.player);
        stored.load(getPlayerNBT().getList("Inventory", Tag.TAG_COMPOUND));
        mergeInvOrDrop(stored.items, toMerge.items);
        mergeInvOrDrop(stored.armor, toMerge.armor);
        mergeInvOrDrop(stored.offhand, toMerge.offhand);
        getPlayerNBT().put("Inventory", stored.save(new ListTag()));
    }

    private void mergeInvOrDrop(List<ItemStack> into, List<ItemStack> from)
    {
        for (ItemStack toInsert : from)
        {
            if (toInsert.isEmpty())
            {
                continue;
            }
            boolean inserted = false;
            for (int i = 0; i < into.size(); i++)
            {
                if (into.get(i).isEmpty())
                {
                    into.set(i, toInsert);
                    inserted = true;
                    break;
                }
            }
            if (!inserted && level != null)
            {
                BlockPos drop = worldPosition.relative(face()).above();
                ItemEntity item = new ItemEntity(level, drop.getX(), drop.getY(), drop.getZ(), toInsert);
                item.setPickUpDelay(60);
                level.addFreshEntity(item);
            }
        }
    }

    // ------------------------------------------------------------------ power

    /** Power reaching this machine per tick: running treadmills in the 3x3 around it, plus FE received. */
    public float powerAmount()
    {
        float power = 0F;
        if (level != null)
        {
            for (int i = -1; i <= 1; i++)
            {
                for (int k = -1; k <= 1; k++)
                {
                    if ((i != 0 || k != 0) && level.getBlockEntity(worldPosition.offset(i, 0, k)) instanceof TreadmillBlockEntity treadmill)
                    {
                        power += treadmill.powerOutput();
                    }
                }
            }
        }
        return power + (level != null && level.isClientSide ? rfIntake : powReceived);
    }

    /** Used for the comparator and the sync menu. */
    public float getBuildProgress()
    {
        return playerName.isEmpty() ? 0 : Sync.constructionPower();
    }

    // ------------------------------------------------------------------ the shell list entry (PacketShellState)

    /** The stored body's visible gear only: held item, armour and offhand (Sync's generateShowableEquipTags). */
    public static ListTag showableEquipment(CompoundTag playerTag)
    {
        ListTag out = new ListTag();
        ListTag inventory = playerTag.getList("Inventory", Tag.TAG_COMPOUND);
        int selected = playerTag.getInt("SelectedItemSlot");
        for (int i = 0; i < inventory.size(); i++)
        {
            CompoundTag entry = inventory.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot == selected || slot >= 100 && slot <= 103 || slot == 150)
            {
                out.add(entry.copy());
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ owner

    public boolean matchesPlayer(Player player)
    {
        if (playerUUID != null)
        {
            if (playerUUID.equals(player.getUUID()))
            {
                if (!player.level().isClientSide && !player.getGameProfile().getName().equals(playerName))
                {
                    playerName = player.getGameProfile().getName(); // players can rename
                    setChanged();
                    syncToClients();
                }
                return true;
            }
            return false;
        }
        return !playerName.isEmpty() && playerName.equals(player.getGameProfile().getName());
    }

    @Nullable
    public ServerPlayer getPlayerIfAvailable()
    {
        if (level == null || level.getServer() == null)
        {
            return null;
        }
        var players = level.getServer().getPlayerList();
        return playerUUID != null ? players.getPlayer(playerUUID) : playerName.isEmpty() ? null : players.getPlayerByName(playerName);
    }

    public void setPlayer(@Nullable Player player)
    {
        if (player == null)
        {
            playerName = "";
            playerUUID = null;
            return;
        }
        playerName = player.getGameProfile().getName();
        playerUUID = player.getUUID();
    }

    @Nullable
    public UUID getPlayerUUID()
    {
        return playerUUID;
    }

    public String getPlayerName()
    {
        return playerName;
    }

    public boolean hasOwner()
    {
        return !playerName.isEmpty();
    }

    /** For the renderer: who to draw. */
    public GameProfile profile()
    {
        return new GameProfile(playerUUID != null ? playerUUID : UUIDUtil.createOfflinePlayerUUID(playerName), playerName);
    }

    public void setPlayerNBT(@Nullable CompoundTag tag)
    {
        playerNBT = tag == null ? new CompoundTag() : tag;
    }

    public CompoundTag getPlayerNBT()
    {
        return playerNBT;
    }

    public void setName(@Nullable String name)
    {
        this.name = name == null ? "" : name;
    }

    public String getName()
    {
        return name;
    }

    public void reset()
    {
        setPlayer(null);
        setPlayerNBT(new CompoundTag());
        resyncOrigin = null;
        setChanged();
    }

    // ------------------------------------------------------------------ saving and client sync

    public void syncToClients()
    {
        if (level != null && !level.isClientSide)
        {
            setChanged();
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
            level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        writeShared(tag, true);
        tag.put("playerNBT", holdBackFromSave() ? new CompoundTag() : playerNBT.copy());
    }

    /**
     * For a few seconds after a sync starts, a world save leaves out the body just left here, so a crash
     * mid-sync can't duplicate it (Sync's canSavePlayer). Clients must still be told about it, or the body
     * goes invisible: the storage's last client update lands inside this window.
     */
    protected boolean holdBackFromSave()
    {
        return canSavePlayer > 0;
    }

    /** What both the save ({@code toDisk}) and the client need. */
    protected void writeShared(CompoundTag tag, boolean toDisk)
    {
        tag.putBoolean("vacating", vacating);
        tag.putBoolean("isHomeUnit", isHomeUnit);
        tag.putString("playerName", toDisk && holdBackFromSave() ? "" : playerName);
        if (playerUUID != null)
        {
            tag.putUUID("playerUUID", playerUUID);
        }
        tag.putString("name", name);
        tag.putInt("rfIntake", rfIntake);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        readShared(tag);
        if (tag.contains("playerNBT"))
        {
            playerNBT = tag.getCompound("playerNBT");
        }
    }

    protected void readShared(CompoundTag tag)
    {
        vacating = tag.getBoolean("vacating");
        isHomeUnit = tag.getBoolean("isHomeUnit");
        playerName = tag.getString("playerName");
        playerUUID = tag.hasUUID("playerUUID") ? tag.getUUID("playerUUID") : null;
        name = tag.getString("name");
        rfIntake = tag.getInt("rfIntake");
    }

    /** Clients get the shared fields plus only the stored body's visible gear, never its whole inventory. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries)
    {
        CompoundTag tag = new CompoundTag();
        writeShared(tag, false);
        CompoundTag body = new CompoundTag();
        body.put("Inventory", showableEquipment(playerNBT));
        tag.put("playerNBT", body);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public AABB renderBox()
    {
        return new AABB(worldPosition).expandTowards(0, 1, 0);
    }
}
