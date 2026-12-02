package org.avp.cloning;

import java.util.Comparator;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import org.avp.registry.ModAttachments;
import org.avp.registry.ModBlockEntities;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A Shell Storage Pod: holds one {@link StoredBody} for its owner, or grows one from a Clone Vat beside it.
 * (Saved under the block entity id "clone_machine" so pods in existing worlds keep their bodies.)
 */
public final class ShellPodBlockEntity extends BlockEntity
{
    /** Death recovery loads at most this many unloaded pod chunks, nearest first, so a respawn can't stall the server. */
    private static final int MAX_RECOVERY_CHUNK_LOADS = 3;

    @Nullable private UUID owner;
    @Nullable private StoredBody body;
    /** While growing: which side the vat is on, the biomass it used (returned if growth is abandoned), and ticks left. */
    @Nullable private Direction vatSide;
    private ItemStack biomass = ItemStack.EMPTY;
    private int remaining;
    private boolean appearanceInitialized;

    public ShellPodBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.SHELL_POD.get(), pos, state);
    }

    @Nullable
    static ShellPodBlockEntity at(ServerLevel level, BlockPos pos)
    {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ShellPodBlockEntity pod ? pod : null;
    }

    boolean isVacant()
    {
        return owner == null;
    }

    boolean isGrowing()
    {
        return vatSide != null && remaining > 0;
    }

    void startGrowing(UUID player, Direction vatSide, ItemStack biomass)
    {
        this.owner = player;
        this.vatSide = vatSide;
        this.biomass = biomass;
        this.remaining = CloneVatBlockEntity.growthTicks();
        setChanged();
    }

    private boolean chitinBiomass()
    {
        return biomass.is(org.avp.entity.xenomorph.lab.XenoLab.SAMPLE.get());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ShellPodBlockEntity pod)
    {
        if (!pod.appearanceInitialized)
        {
            pod.appearanceInitialized = true;
            CloneMachineBlock.updatePodAppearance(level, pos, pod.body != null, true);
        }
        if (!pod.isGrowing() || !(level instanceof ServerLevel server))
        {
            return;
        }
        BlockPos vatPos = pos.relative(pod.vatSide);
        if (!level.isLoaded(vatPos))
        {
            return; // wait for the vat's chunk
        }
        if (!(level.getBlockEntity(vatPos) instanceof CloneVatBlockEntity vat))
        {
            pod.abandonGrowth(server); // the vat is gone
            return;
        }
        if (!vat.powerGrowth(level))
        {
            return;
        }
        if (--pod.remaining == 0)
        {
            boolean chitin = pod.chitinBiomass();
            pod.biomass = ItemStack.EMPTY;
            pod.store(server, pod.owner, StoredBody.shell(chitin));
        }
        pod.setChanged();
    }

    /** Growth stopped for good: give the biomass back and free the pod. */
    private void abandonGrowth(ServerLevel level)
    {
        Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + 1, worldPosition.getZ() + .5, biomass);
        biomass = ItemStack.EMPTY;
        owner = null;
        vatSide = null;
        remaining = 0;
        setChanged();
    }

    void interact(ServerPlayer player)
    {
        if (owner == null)
        {
            showDestinations(player);
        }
        else if (!owner.equals(player.getUUID()))
        {
            CloneVatBlockEntity.status(player, "This pod is registered to another player.");
        }
        else if (isGrowing())
        {
            int total = Math.max(1, CloneVatBlockEntity.growthTicks());
            CloneVatBlockEntity.status(player, "Growing a shell: " + Math.max(0, total - remaining) * 100 / total + "%.");
        }
        else
        {
            CloneVatBlockEntity.status(player, body != null && body.chitin() ? "Shell ready: reinforced chitin (+2 armor)."
                    : "Ordinary shell ready. Use a vacant pod to transfer.");
        }
    }

    private void showDestinations(ServerPlayer player)
    {
        var level = player.serverLevel();
        var destinations = CloneDirectory.get(level).pods(player.getUUID()).stream()
                .filter(pos -> !pos.equals(worldPosition) && at(level, pos) != null)
                .sorted(Comparator.comparingDouble(pos -> pos.distToCenterSqr(player.position()))).limit(12).toList();
        if (destinations.isEmpty())
        {
            CloneVatBlockEntity.status(player, "No stored shells in loaded chunks. Grow a shell in another pod first.");
            return;
        }
        player.sendSystemMessage(Component.literal("Choose a shell. Your current body will stay in this pod."));
        for (BlockPos destination : destinations)
        {
            String command = "/avpclones switch " + coordinates(worldPosition) + " " + coordinates(destination);
            player.sendSystemMessage(Component.literal("Transfer to " + destination.toShortString())
                    .withStyle(style -> style.withColor(ChatFormatting.AQUA).withUnderlined(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))));
        }
    }

    private static String coordinates(BlockPos pos)
    {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    /** Takes this pod's body for the player: the pod empties and the player becomes the body. */
    private void wake(ServerLevel level, ServerPlayer player)
    {
        StoredBody incoming = body;
        clear(level);
        incoming.restoreInto(player);
    }

    static int switchBody(ServerPlayer player, BlockPos sourcePos, BlockPos targetPos)
    {
        ServerLevel level = player.serverLevel();
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.containerMenu != player.inventoryMenu
                || player.hasData(ModAttachments.FACEHUGGER_GRIP) || player.hasData(ModAttachments.EMBRYO)
                || player.hasData(ModAttachments.COCOONED) || sourcePos.distToCenterSqr(player.position()) > 16)
        {
            return CloneVatBlockEntity.status(player,
                    "Stand next to your vacant pod with your inventory closed. Transfer is unavailable while restrained or infected.");
        }
        var source = at(level, sourcePos);
        var target = at(level, targetPos);
        if (source == null || !source.isVacant() || target == null || target.body == null || !player.getUUID().equals(target.owner))
        {
            return CloneVatBlockEntity.status(player, "The source pod must be vacant and the destination must be your loaded, ready shell.");
        }
        Vec3 exit = target.exitFor(level, player);
        if (exit == null)
        {
            return CloneVatBlockEntity.status(player, "Clear a two-block-high exit next to the destination pod.");
        }
        source.store(level, player.getUUID(), StoredBody.capture(player));
        target.wake(level, player);
        player.teleportTo(exit.x, exit.y, exit.z);
        finishTransfer(player, "Body transfer complete.");
        return 1;
    }

    static boolean recoverAfterDeath(ServerPlayer player, ServerLevel level, BlockPos death)
    {
        var directory = CloneDirectory.get(level);
        var candidates = directory.pods(player.getUUID()).stream()
                .sorted(Comparator.<BlockPos>comparingDouble(death::distSqr).thenComparingLong(BlockPos::asLong)).toList();
        int chunkLoads = 0;
        for (BlockPos pos : candidates)
        {
            if (!level.getWorldBorder().isWithinBounds(pos) || !level.isInWorldBounds(pos))
            {
                continue;
            }
            if (!level.isLoaded(pos))
            {
                if (chunkLoads >= MAX_RECOVERY_CHUNK_LOADS)
                {
                    continue; // still listed; it can be used another time
                }
                chunkLoads++;
                level.getChunkAt(pos); // wake a saved pod even when this player was the only one loading the area
            }
            var pod = at(level, pos);
            if (pod == null || pod.body == null || !player.getUUID().equals(pod.owner))
            {
                directory.remove(pos);
                continue;
            }
            Vec3 exit = pod.exitFor(level, player);
            if (exit == null || !player.teleportTo(level, exit.x, exit.y, exit.z, Set.of(), player.getYRot(), 0))
            {
                continue;
            }
            ListTag retained = player.getInventory().save(new ListTag());
            int retainedXp = experiencePoints(player);
            pod.wake(level, player);
            returnRetained(player, level, retained, retainedXp);
            finishTransfer(player, "Clone recovery complete. You woke in your nearest available shell.");
            return true;
        }
        return false;
    }

    /** Keeps vanilla keepInventory (and other mods' retained items) without overwriting the clone's gear. */
    private static void returnRetained(ServerPlayer player, ServerLevel level, ListTag retained, int retainedXp)
    {
        for (Tag entry : retained)
        {
            ItemStack stack = ItemStack.parseOptional(level.registryAccess(), (CompoundTag) entry);
            if (stack.isEmpty())
            {
                continue;
            }
            int slot = ((CompoundTag) entry).getByte("Slot") & 255;
            int index = slot >= 100 && slot <= 103 ? slot - 100 + 36 : slot == 150 ? 40 : slot;
            if (index < player.getInventory().getContainerSize() && player.getInventory().getItem(index).isEmpty())
            {
                player.getInventory().setItem(index, stack);
                continue;
            }
            player.getInventory().add(stack);
            if (!stack.isEmpty())
            {
                player.drop(stack, false);
            }
        }
        if (retainedXp > 0)
        {
            player.giveExperiencePoints(Math.min(retainedXp, Integer.MAX_VALUE - player.totalExperience));
        }
    }

    private static int experiencePoints(ServerPlayer player)
    {
        // Sum the vanilla per-level costs. Total XP alone can include levels already spent enchanting.
        long level = player.experienceLevel;
        long points = level <= 16 ? level * (level + 6)
                : level <= 31 ? (5 * level * level - 81 * level + 720) / 2
                : (9 * level * level - 325 * level + 4440) / 2;
        return (int) Math.min(Integer.MAX_VALUE, points + Math.round(player.experienceProgress * player.getXpNeededForNextLevel()));
    }

    private static void finishTransfer(ServerPlayer player, String message)
    {
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.connection.send(new ClientboundSetCarriedItemPacket(player.getInventory().selected));
        player.inventoryMenu.broadcastFullState();
        player.sendSystemMessage(Component.literal(message));
    }

    @Nullable
    private Vec3 exitFor(ServerLevel level, ServerPlayer player)
    {
        for (Direction side : Direction.Plane.HORIZONTAL)
        {
            BlockPos exit = worldPosition.relative(side);
            BlockPos floor = exit.below();
            Vec3 point = Vec3.atBottomCenterOf(exit);
            if (level.isLoaded(exit) && level.getWorldBorder().isWithinBounds(exit)
                    && level.isEmptyBlock(exit) && level.isEmptyBlock(exit.above())
                    && !level.getBlockState(floor).is(Blocks.MAGMA_BLOCK)
                    && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                    && level.noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(point)))
            {
                return point;
            }
        }
        return null;
    }

    private void store(ServerLevel level, UUID player, StoredBody state)
    {
        owner = player;
        body = state;
        vatSide = null;
        remaining = 0;
        CloneDirectory.get(level).add(worldPosition, player);
        CloneMachineBlock.updatePodAppearance(level, worldPosition, true, false);
        setChanged();
    }

    private void clear(ServerLevel level)
    {
        owner = null;
        body = null;
        CloneDirectory.get(level).remove(worldPosition);
        CloneMachineBlock.updatePodAppearance(level, worldPosition, false, false);
        setChanged();
    }

    /** The pod is being broken: drop the stored body's gear, or the biomass of a shell still growing. */
    void onBroken()
    {
        if (!(level instanceof ServerLevel server))
        {
            return;
        }
        if (body != null)
        {
            body.dropGear(server, worldPosition);
            clear(server);
        }
        else if (isGrowing())
        {
            abandonGrowth(server);
        }
    }

    @Override
    public void onLoad()
    {
        super.onLoad();
        if (level instanceof ServerLevel server && body != null && owner != null)
        {
            CloneDirectory.get(server).add(worldPosition, owner);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        if (owner != null)
        {
            tag.putUUID("Owner", owner);
        }
        if (body != null)
        {
            tag.put("Body", body.save());
        }
        if (vatSide != null)
        {
            tag.putString("VatSide", vatSide.getName());
            tag.putInt("Remaining", remaining);
            if (!biomass.isEmpty())
            {
                tag.put("Biomass", biomass.save(registries));
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        body = owner != null && tag.contains("Body", Tag.TAG_COMPOUND) ? StoredBody.load(tag.getCompound("Body")) : null;
        vatSide = owner != null && body == null ? Direction.byName(tag.getString("VatSide")) : null;
        remaining = vatSide == null ? 0 : tag.getInt("Remaining");
        biomass = tag.contains("Biomass") ? ItemStack.parseOptional(registries, tag.getCompound("Biomass")) : ItemStack.EMPTY;
        if (vatSide != null && biomass.isEmpty())
        {
            // saved before biomass was kept: a DNA-sample shell was flagged GrowingChitin
            biomass = new ItemStack(tag.getBoolean("GrowingChitin") ? org.avp.entity.xenomorph.lab.XenoLab.SAMPLE.get()
                    : net.minecraft.world.item.Items.SLIME_BALL);
        }
    }
}
