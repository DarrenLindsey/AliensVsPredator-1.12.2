package org.avp.entity.joe;

import java.util.UUID;

import javax.annotation.Nullable;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.registry.ModBlockEntities;
import org.avp.registry.ModEntities;
import org.avp.sync.ShellHandler;
import org.avp.sync.ShellStorageBlockEntity;
import org.avp.sync.Sync;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * The Seegson Joe Storage: a Shell Storage that holds a Working Joe instead of a human body. A docked Joe recharges
 * from FE and shows up in its owner's sync menu; syncing into it makes the player that Joe (see {@link JoeForm}), and
 * syncing out of it again leaves the Joe docked here as an NPC with its program, charge, upgrades and cargo.
 */
public final class JoeStorageBlockEntity extends ShellStorageBlockEntity
{
    public static final ResourceLocation JOE_SKIN = ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "textures/entity/working_joe.png");
    /** Seegson's cream plastics, multiplied into the W-Y storage model. */
    public static final int SEEGSON_TINT = 0xFFE8DCB8;
    private static final String NAME_KEY = "JoeName";

    /** The docked Joe, as {@link WorkingJoeEntity#pack()} wrote it; empty when no Joe is docked here. */
    private CompoundTag joe = new CompoundTag();
    private int chargedThisTick;
    private boolean clientJoe;

    /** FE goes to the docked Joe's battery (or a Joe standing here) first, then to the storage itself. */
    public final IEnergyStorage joeEnergy = new IEnergyStorage()
    {
        @Override
        public int receiveEnergy(int amount, boolean simulate)
        {
            int toJoe = Math.max(0, Math.min(amount, AvpConfig.server(AvpConfig.SERVER.joeChargeRate) - chargedThisTick));
            CompoundTag battery = battery();
            if (battery != null)
            {
                toJoe = Math.min(toJoe, JoeForm.maxCharge(battery) - battery.getInt("Charge"));
            }
            else
            {
                toJoe = 0;
            }
            if (!simulate && toJoe > 0)
            {
                battery.putInt("Charge", battery.getInt("Charge") + toJoe);
                chargedThisTick += toJoe;
                setChanged();
            }
            return toJoe + energy.receiveEnergy(amount - toJoe, simulate);
        }

        @Override
        public int extractEnergy(int amount, boolean simulate)
        {
            return 0;
        }

        @Override
        public int getEnergyStored()
        {
            CompoundTag battery = battery();
            return battery == null ? 0 : battery.getInt("Charge");
        }

        @Override
        public int getMaxEnergyStored()
        {
            CompoundTag battery = battery();
            return battery == null ? 0 : JoeForm.maxCharge(battery);
        }

        @Override
        public boolean canExtract()
        {
            return false;
        }

        @Override
        public boolean canReceive()
        {
            return true;
        }
    };

    public JoeStorageBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.JOE_STORAGE.get(), pos, state);
    }

    public boolean docked()
    {
        return !joe.isEmpty();
    }

    /** The battery to charge: the docked Joe's, or that of a player in Joe form standing in the storage. */
    @Nullable
    private CompoundTag battery()
    {
        if (docked())
        {
            return joe;
        }
        if (occupied && !syncing && getPlayerIfAvailable() instanceof ServerPlayer player)
        {
            return JoeForm.form(player);
        }
        return null;
    }

    /** The stored body is a player in Joe form who synced away from here. */
    private boolean bodyIsJoe()
    {
        return playerNBT.getCompound("NeoForgeData").contains(BODY_FORM);
    }

    /** No sync is running through this storage or for its owner. */
    private boolean idle()
    {
        return resyncPlayer <= -10 && !vacating && (playerUUID == null || !ShellHandler.SYNC_IN_PROGRESS.containsKey(playerUUID));
    }

    public static void tick(Level level, BlockPos pos, BlockState state, JoeStorageBlockEntity js)
    {
        ShellStorageBlockEntity.tick(level, pos, state, js);
        js.chargedThisTick = 0;
        if (!(level instanceof ServerLevel server))
        {
            return;
        }
        if (js.syncing && js.bodyIsJoe() && js.idle())
        {
            js.dockStoredBody(server);
        }
        if (js.docked() && js.isPowered() && js.hasOwner() && js.idle() && !ShellHandler.isShellAlreadyRegistered(js))
        {
            ShellHandler.addShell(js.playerUUID, js, true);
            js.syncToClients();
            AliensVsPredator.LOGGER.info("Joe Storage at {}: in {}'s sync menu", pos, js.getPlayerName());
        }
    }

    // ------------------------------------------------------------------ docking and releasing an NPC Joe

    /** Right-click with an empty hand: release the docked Joe, or dock one of yours standing in front of the storage. */
    void use(ServerPlayer player)
    {
        if (docked())
        {
            if (!matchesPlayer(player))
            {
                tell(player, "not_yours");
            }
            else if (!idle())
            {
                tell(player, "busy");
            }
            else
            {
                WorkingJoeEntity released = release((ServerLevel) level);
                tell(player, released == null ? "busy" : "released", released == null ? "" : released.joeName());
            }
            return;
        }
        if (occupied || syncing || !idle())
        {
            tell(player, "busy");
            return;
        }
        Vec3 door = Vec3.atBottomCenterOf(worldPosition.relative(face().getOpposite()));
        WorkingJoeEntity nearest = null;
        for (WorkingJoeEntity candidate : level.getEntitiesOfClass(WorkingJoeEntity.class, new AABB(worldPosition).inflate(4)))
        {
            if (candidate.isAlive() && candidate.isOwner(player) && !candidate.isRogue()
                    && (nearest == null || candidate.distanceToSqr(door) < nearest.distanceToSqr(door)))
            {
                nearest = candidate;
            }
        }
        if (nearest == null)
        {
            tell(player, "none");
            return;
        }
        dock(nearest, player);
        tell(player, isPowered() ? "docked" : "docked_unpowered", nearest.joeName());
    }

    /** Takes a Working Joe off the world and stands it in the storage, registered to its owner. */
    public void dock(WorkingJoeEntity entity, Player owner)
    {
        CompoundTag packed = entity.pack();
        if (entity.hasCustomName())
        {
            packed.putString(NAME_KEY, entity.getCustomName().getString());
        }
        entity.discard();
        AliensVsPredator.LOGGER.info("Joe Storage at {}: docked {} for {}", worldPosition, entity.joeName(), owner.getGameProfile().getName());
        joe = packed;
        setPlayer(owner);
        occupied = true;
        syncing = true;
        occupationTime = Sync.ANIMATION_TIME;
        syncToClients();
    }

    /** Puts the docked Joe back in the world, just outside the door. */
    @Nullable
    public WorkingJoeEntity release(ServerLevel server)
    {
        WorkingJoeEntity entity = ModEntities.WORKING_JOE.get().create(server);
        if (entity == null)
        {
            return null;
        }
        BlockPos out = worldPosition.relative(face().getOpposite());
        entity.moveTo(out.getX() + 0.5, out.getY(), out.getZ() + 0.5, face().getOpposite().toYRot(), 0F);
        entity.unpack(joe);
        if (joe.contains(NAME_KEY))
        {
            entity.setCustomName(Component.literal(joe.getString(NAME_KEY)));
        }
        server.addFreshEntity(entity);
        joe = new CompoundTag();
        UUID owner = playerUUID;
        ShellHandler.removeShell(owner, this);
        if (owner == null)
        {
            reset();
            syncToClients();
        }
        return entity;
    }

    /**
     * The player synced away from their Joe body: it stands here as an NPC again. The items they carried go into
     * its cargo; what doesn't fit drops at the door.
     */
    private void dockStoredBody(ServerLevel server)
    {
        HolderLookup.Provider registries = server.registryAccess();
        CompoundTag form = playerNBT.getCompound("NeoForgeData").getCompound(BODY_FORM).copy();
        form.putFloat("Health", Math.max(1F, playerNBT.getFloat("Health")));
        SimpleContainer cargo = new SimpleContainer(JoeForm.CARGO_SLOTS);
        cargo.fromTag(form.getList("Inventory", Tag.TAG_COMPOUND), registries);
        Inventory carried = new Inventory(new FakePlayer(server, profileOrAnon()));
        carried.load(playerNBT.getList("Inventory", Tag.TAG_COMPOUND));
        BlockPos door = worldPosition.relative(face().getOpposite());
        for (int i = 0; i < carried.getContainerSize(); i++)
        {
            ItemStack left = cargo.addItem(carried.getItem(i));
            if (!left.isEmpty())
            {
                Containers.dropItemStack(server, door.getX() + 0.5, door.getY() + 0.5, door.getZ() + 0.5, left);
            }
        }
        form.put("Inventory", cargo.createTag(registries));
        joe = form;
        playerNBT = new CompoundTag();
        occupationTime = 0;
        syncToClients();
        ServerPlayer owner = getPlayerIfAvailable();
        if (owner != null)
        {
            ShellHandler.updatePlayerOfShells(owner);
        }
    }

    private GameProfile profileOrAnon()
    {
        return hasOwner() ? profile() : new GameProfile(UUID.nameUUIDFromBytes("avp_joe_storage".getBytes()), "[Joe Storage]");
    }

    // ------------------------------------------------------------------ syncing in and out

    /** Syncing into a docked Joe: the player becomes it and takes its cargo in hand. */
    @Override
    protected void bodyLoaded(ServerPlayer player)
    {
        if (!docked())
        {
            // back into a Joe body that synced away from here before it was docked again: it keeps its form
            return;
        }
        CompoundTag form = joe;
        joe = new CompoundTag();
        SimpleContainer cargo = new SimpleContainer(JoeForm.CARGO_SLOTS);
        cargo.fromTag(form.getList("Inventory", Tag.TAG_COMPOUND), player.registryAccess());
        form.put("Inventory", new ListTag());
        JoeForm.become(player, form);
        for (ItemStack stack : cargo.removeAllItems())
        {
            player.getInventory().placeItemBackInInventory(stack);
        }
        setChanged();
    }

    /** Only a player in Joe form may leave their body here, and not while another Joe is docked. */
    @Override
    public boolean acceptsBodyOf(Player player)
    {
        return !docked() && player.getPersistentData().contains(BODY_FORM);
    }

    @Override
    public boolean holdsJoe()
    {
        return docked() || bodyIsJoe();
    }

    /** Unnamed storages show the docked Joe's name (over the door and in the sync menu). */
    @Override
    public String getName()
    {
        String own = super.getName();
        return own.isEmpty() && docked() ? joe.getString(NAME_KEY) : own;
    }

    @Override
    public int frameTint()
    {
        return SEEGSON_TINT;
    }

    @Nullable
    @Override
    public ResourceLocation joeBodyTexture()
    {
        return clientJoe ? JOE_SKIN : null;
    }

    @Override
    public void reset()
    {
        super.reset();
        joe = new CompoundTag();
    }

    /** The block is going: a docked Joe walks out rather than being lost. */
    void blockRemoved(ServerLevel server)
    {
        if (docked())
        {
            release(server);
        }
    }

    private static void tell(ServerPlayer player, String key, Object... args)
    {
        player.displayClientMessage(Component.translatable("message.avp.joe_storage." + key, args), false);
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void writeShared(CompoundTag tag, boolean toDisk)
    {
        super.writeShared(tag, toDisk);
        tag.putBoolean("joe", docked() || bodyIsJoe());
    }

    @Override
    protected void readShared(CompoundTag tag)
    {
        super.readShared(tag);
        clientJoe = tag.getBoolean("joe");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        if (docked())
        {
            tag.put("DockedJoe", joe.copy());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        joe = tag.getCompound("DockedJoe");
    }
}
