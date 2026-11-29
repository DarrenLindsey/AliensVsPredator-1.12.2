package org.avp.cloning;

import java.util.Comparator;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import org.avp.entity.xenomorph.lab.XenoLab;
import org.avp.registry.ModTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.avp.power.MachineEnergy;
import org.avp.registry.ModAttachments;
import org.avp.registry.ModBlockEntities;
import org.avp.registry.ModBlocks;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.IEnergyStorage;

public final class CloneMachineBlockEntity extends BlockEntity
{
    private static final int GROWTH_TICKS = 600;
    private static final int ENERGY_PER_TICK = 20;
    private final MachineEnergy energy = new MachineEnergy(20_000)
    {
        @Override
        public int receiveEnergy(int amount, boolean simulate)
        {
            int received = super.receiveEnergy(amount, simulate);
            if (!simulate && received > 0)
            {
                setChanged();
            }
            return received;
        }

        @Override
        public boolean canExtract()
        {
            return false;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate)
        {
            return 0;
        }
    };
    @Nullable private UUID owner;
    @Nullable private CompoundTag body;
    @Nullable private Direction vatSide;
    private static final ResourceLocation CHITIN = ResourceLocation.fromNamespaceAndPath("avp", "clone_chitin");
    private boolean growingChitin;
    private int remaining;
    private boolean appearanceInitialized;
    private long lastPoweredGrowth = -100;

    public CloneMachineBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.CLONE_MACHINE.get(), pos, state);
    }

    @Nullable
    public IEnergyStorage energyFor()
    {
        return isVat() ? energy : null;
    }

    private boolean isVat()
    {
        return getBlockState().is(ModBlocks.CLONE_VAT.get());
    }

    @Nullable
    private static CloneMachineBlockEntity storage(ServerLevel level, BlockPos pos)
    {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof CloneMachineBlockEntity machine && !machine.isVat()
                ? machine : null;
    }

    void startGrowth(ServerPlayer player, ItemStack biomass)
    {
        boolean sample = biomass.is(XenoLab.SAMPLE.get());
        if (sample)
        {
            var species = XenoLab.species(biomass);
            if (species == null || !species.is(ModTags.XENOMORPHS))
            {
                status(player, "The vat needs an identified Xenomorph DNA sample.");
                return;
            }
        }
        if (!player.isSpectator())
        {
            for (Direction side : Direction.Plane.HORIZONTAL)
            {
                var pod = storage(player.serverLevel(), worldPosition.relative(side));
                if (pod != null && pod.owner == null)
                {
                    biomass.consume(1, player);
                    pod.owner = player.getUUID();
                    pod.vatSide = side.getOpposite();
                    pod.growingChitin = sample;
                    pod.remaining = GROWTH_TICKS;
                    pod.setChanged();
                    status(player, (sample ? "Reinforced chitin (+2 armor). " : "") + "Shell growth started. Supply the vat with 20 FE/t.");
                    return;
                }
            }
        }
        status(player, "Place a vacant Shell Storage Pod beside the vat.");
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, CloneMachineBlockEntity pod)
    {
        if (pod.isVat())
        {
            long now = level.getGameTime();
            if (now % 10 == 0)
            {
                boolean lit = now - pod.lastPoweredGrowth <= 12;
                if (lit != state.getValue(BlockStateProperties.LIT))
                {
                    level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS);
                }
            }
            return;
        }
        if (!pod.appearanceInitialized)
        {
            pod.appearanceInitialized = true;
            CloneMachineBlock.updatePodAppearance(level, pos, pod.body != null, true);
        }
        if (pod.remaining <= 0 || pod.vatSide == null || !(level instanceof ServerLevel server))
        {
            return;
        }
        BlockPos vatPos = pos.relative(pod.vatSide);
        if (!level.isLoaded(vatPos) || !(level.getBlockEntity(vatPos) instanceof CloneMachineBlockEntity vat)
                || !vat.isVat() || !vat.energy.consume(ENERGY_PER_TICK))
        {
            return;
        }
        vat.lastPoweredGrowth = level.getGameTime();
        vat.setChanged();
        if (--pod.remaining == 0)
        {
            var shell = new CompoundTag();
            shell.putBoolean("Chitin", pod.growingChitin);
            pod.growingChitin = false;
            pod.store(server, pod.owner, shell);
        }
        pod.setChanged();
    }

    void interact(ServerPlayer player)
    {
        if (isVat())
        {
            status(player, "Clone Vat: " + energy.getEnergyStored() + " FE. Use a slimeball for an ordinary shell or Xenomorph DNA for reinforced chitin (+2 armor).");
        }
        else if (owner == null)
        {
            showDestinations(player);
        }
        else if (!owner.equals(player.getUUID()))
        {
            status(player, "This pod is registered to another player.");
        }
        else if (remaining > 0)
        {
            status(player, "Growing a shell: " + (GROWTH_TICKS - remaining) * 100 / GROWTH_TICKS + "%.");
        }
        else
        {
            status(player, body != null && body.getBoolean("Chitin") ? "Shell ready: reinforced chitin (+2 armor)." : "Ordinary shell ready. Use a vacant pod to transfer.");
        }
    }

    private void showDestinations(ServerPlayer player)
    {
        var level = player.serverLevel();
        var destinations = CloneDirectory.get(level).pods(player.getUUID()).stream()
                .filter(pos -> !pos.equals(worldPosition) && storage(level, pos) != null)
                .sorted(Comparator.comparingDouble(pos -> pos.distToCenterSqr(player.position()))).limit(12).toList();
        if (destinations.isEmpty())
        {
            status(player, "No stored shells in loaded chunks. Grow a shell in another pod first.");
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

    static int switchBody(ServerPlayer player, BlockPos sourcePos, BlockPos targetPos)
    {
        ServerLevel level = player.serverLevel();
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.containerMenu != player.inventoryMenu
                || player.hasData(ModAttachments.FACEHUGGER_GRIP) || player.hasData(ModAttachments.EMBRYO)
                || player.hasData(ModAttachments.COCOONED) || sourcePos.distToCenterSqr(player.position()) > 16)
        {
            return status(player, "Stand next to your vacant pod with your inventory closed. Transfer is unavailable while restrained or infected.");
        }
        var source = storage(level, sourcePos);
        var target = storage(level, targetPos);
        if (source == null || source.owner != null || target == null || target.body == null
                || !player.getUUID().equals(target.owner))
        {
            return status(player, "The source pod must be vacant and the destination must be your loaded, ready shell.");
        }
        Vec3 exit = target.exitFor(level, player);
        if (exit == null)
        {
            return status(player, "Clear a two-block-high exit next to the destination pod.");
        }

        CompoundTag incoming = target.body;
        source.store(level, player.getUUID(), capture(player));
        target.clear(level);
        restore(player, incoming);
        player.teleportTo(exit.x, exit.y, exit.z);
        finishTransfer(player, "Body transfer complete.");
        return 1;
    }

    static boolean recoverAfterDeath(ServerPlayer player, ServerLevel level, BlockPos death)
    {
        var directory = CloneDirectory.get(level);
        var candidates = directory.pods(player.getUUID()).stream()
                .sorted(Comparator.<BlockPos>comparingDouble(death::distSqr).thenComparingLong(BlockPos::asLong)).toList();
        for (BlockPos pos : candidates)
        {
            if (!level.getWorldBorder().isWithinBounds(pos) || !level.isInWorldBounds(pos))
            {
                continue;
            }
            // Wake the nearest saved pod even when this player was the only one loading the area.
            level.getChunkAt(pos);
            var pod = storage(level, pos);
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

            CompoundTag incoming = pod.body;
            ListTag retained = player.getInventory().save(new ListTag());
            int retainedXp = experiencePoints(player);
            pod.clear(level);
            restore(player, incoming);
            // Keep vanilla keepInventory (and other mods' retained items) without overwriting the clone's gear.
            for (Tag entry : retained)
            {
                ItemStack stack = ItemStack.parseOptional(level.registryAccess(), (CompoundTag) entry);
                if (!stack.isEmpty())
                {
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
            }
            if (retainedXp > 0)
            {
                player.giveExperiencePoints(Math.min(retainedXp, Integer.MAX_VALUE - player.totalExperience));
            }
            finishTransfer(player, "Clone recovery complete. You woke in your nearest available shell.");
            return true;
        }
        return false;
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

    private static CompoundTag capture(ServerPlayer player)
    {
        var state = new CompoundTag();
        state.putBoolean("Chitin", player.getAttribute(Attributes.ARMOR).hasModifier(CHITIN));
        state.put("Inventory", player.getInventory().save(new ListTag()));
        state.putInt("Selected", player.getInventory().selected);
        state.putFloat("Health", player.getHealth());
        state.putInt("XpLevel", player.experienceLevel);
        state.putInt("XpTotal", player.totalExperience);
        state.putFloat("XpProgress", player.experienceProgress);
        player.getFoodData().addAdditionalSaveData(state);
        return state;
    }

    private static void restore(ServerPlayer player, CompoundTag state)
    {
        var armor = player.getAttribute(Attributes.ARMOR);
        armor.removeModifier(CHITIN);
        if (state.getBoolean("Chitin"))
        {
            armor.addPermanentModifier(new AttributeModifier(CHITIN, 2.0, AttributeModifier.Operation.ADD_VALUE));
        }
        player.getInventory().load(state.getList("Inventory", Tag.TAG_COMPOUND));
        player.getInventory().selected = state.getInt("Selected");
        player.setHealth(state.contains("Health") ? Math.max(1, state.getFloat("Health")) : player.getMaxHealth());
        player.experienceLevel = state.getInt("XpLevel");
        player.totalExperience = state.getInt("XpTotal");
        player.experienceProgress = state.getFloat("XpProgress");
        player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));
        if (!state.contains("foodLevel"))
        {
            new FoodData().addAdditionalSaveData(state);
        }
        player.getFoodData().readAdditionalSaveData(state);
    }

    private void store(ServerLevel level, UUID player, CompoundTag state)
    {
        owner = player;
        body = state;
        vatSide = null;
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

    void removeBody()
    {
        if (level instanceof ServerLevel server && body != null)
        {
            for (Tag entry : body.getList("Inventory", Tag.TAG_COMPOUND))
            {
                ItemStack stack = ItemStack.parseOptional(server.registryAccess(), (CompoundTag) entry);
                if (!stack.isEmpty())
                {
                    Containers.dropItemStack(server, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, stack);
                }
            }
            clear(server);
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

    private static int status(ServerPlayer player, String message)
    {
        player.displayClientMessage(Component.literal(message), true);
        return 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy.getEnergyStored());
        if (owner != null)
        {
            tag.putUUID("Owner", owner);
        }
        if (body != null)
        {
            tag.put("Body", body.copy());
        }
        if (vatSide != null)
        {
            tag.putBoolean("GrowingChitin", growingChitin);
            tag.putString("VatSide", vatSide.getName());
            tag.putInt("Remaining", remaining);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        energy.setStored(tag.getInt("Energy"));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        body = owner != null && tag.contains("Body", Tag.TAG_COMPOUND) ? tag.getCompound("Body").copy() : null;
        vatSide = owner != null && body == null ? Direction.byName(tag.getString("VatSide")) : null;
        growingChitin = vatSide != null && tag.getBoolean("GrowingChitin");
        remaining = vatSide == null ? 0 : tag.getInt("Remaining");
    }
}
