package org.avp.field;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import org.avp.config.AvpConfig;
import org.avp.power.MachineEnergy;
import org.avp.registry.ModBlockEntities;
import org.avp.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * The Field Projector: takes FE from the Powerline Network and raises a Containment Field in front of it. It places
 * a few blocks per tick, pays upkeep once a second for the blocks it holds, and drops the whole field the moment its
 * buffer runs dry. It switches up or down at most once every 2 seconds, so a flickering feeder can't strobe it.
 */
public class FieldProjectorBlockEntity extends BlockEntity implements MenuProvider
{
    public static final int MODE_OFF = 0, MODE_ON = 1, MODE_REDSTONE = 2;
    public static final int MIN_SIZE = 1, MAX_OFFSET = 16;
    private static final int SWITCH_DELAY = 40;

    private final MachineEnergy energy = new MachineEnergy(200_000);
    @Nullable
    private UUID owner;
    private final Map<UUID, String> trusted = new LinkedHashMap<>();
    private FieldShape shape = FieldShape.WALL;
    private int width = 9, height = 5, depth = 9, offset = 1, mode = MODE_OFF;
    private boolean shock = true, up, solidToTrusted;
    /** Doorways punched open by someone with access: position -> game time it closes. */
    private final Map<BlockPos, Long> holes = new java.util.HashMap<>();
    /** Punches toward a doorway: player -> {count, game time of the last punch}. */
    private final Map<UUID, long[]> punches = new java.util.HashMap<>();
    public static final int HOLE_TICKS = 40, PUNCHES = 3;
    private long lastChange = -SWITCH_DELAY;
    /** Positions still to place (not saved: a loaded projector that is up works them out again). */
    private final Deque<BlockPos> pending = new ArrayDeque<>();
    private final List<BlockPos> retry = new ArrayList<>();
    private boolean rebuild = true;
    private int placed, total;

    public final ContainerData data = new ContainerData()
    {
        @Override
        public int get(int i)
        {
            return switch (i)
            {
                case 0 -> (int) (1000L * energy.getEnergyStored() / Math.max(1, energy.getMaxEnergyStored()));
                case 1 -> shape.ordinal();
                case 2 -> width;
                case 3 -> height;
                case 4 -> depth;
                case 5 -> offset;
                case 6 -> shock ? 1 : 0;
                case 7 -> mode;
                case 8 -> up ? 1 : 0;
                case 9 -> Math.min(placed, 32_000);
                case 10 -> Math.min(total, 32_000);
                case 11 -> Math.min(upkeepPerSecond(), 32_000);
                case 12 -> solidToTrusted ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int value)
        {
        }

        @Override
        public int getCount()
        {
            return 13;
        }
    };

    public FieldProjectorBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.FIELD_PROJECTOR.get(), pos, state);
    }

    // ------------------------------------------------------------------ queries

    public IEnergyStorage energyFor()
    {
        return energy.view(true, false, AvpConfig.server(AvpConfig.SERVER.fieldProjectorInput));
    }

    public int stored()
    {
        return energy.getEnergyStored();
    }

    public boolean isUp()
    {
        return up;
    }

    public int placed()
    {
        return placed;
    }

    public int total()
    {
        return total;
    }

    public FieldShape shape()
    {
        return shape;
    }

    public int mode()
    {
        return mode;
    }

    @Nullable
    public UUID owner()
    {
        return owner;
    }

    public Map<UUID, String> trusted()
    {
        return trusted;
    }

    public boolean trusts(UUID id)
    {
        return id.equals(owner) || trusted.containsKey(id);
    }

    /** On: the field is solid to its owner and trusted players too (field boots, or three punches, get them through). */
    public boolean solidToTrusted()
    {
        return solidToTrusted;
    }

    public boolean isHole(BlockPos pos)
    {
        return holes.containsKey(pos);
    }

    public int upkeepPerSecond()
    {
        return placed * AvpConfig.server(AvpConfig.SERVER.fieldBlockCost);
    }

    public int comparatorLevel()
    {
        return up ? Math.round(15F * energy.getEnergyStored() / Math.max(1, energy.getMaxEnergyStored())) : 0;
    }

    private Direction facing()
    {
        BlockState state = getBlockState();
        return state.hasProperty(FieldProjectorBlock.FACING) ? state.getValue(FieldProjectorBlock.FACING) : Direction.NORTH;
    }

    public AABB bounds()
    {
        return FieldShape.bounds(worldPosition, facing(), width, height, depth, offset, shape);
    }

    public Set<BlockPos> shapePositions()
    {
        return shape.positions(worldPosition, facing(), width, height, depth, offset);
    }

    // ------------------------------------------------------------------ changes

    public void setOwner(@Nullable UUID owner)
    {
        this.owner = owner;
        changed(false);
    }

    /** Adds or removes a trusted player. True if they're now trusted. */
    public boolean toggleTrusted(UUID id, String name)
    {
        boolean now;
        if (trusted.remove(id) != null)
        {
            now = false;
        }
        else
        {
            trusted.put(id, name);
            now = true;
        }
        changed(false);
        return now;
    }

    /** Takes FE for a hit, a shock or acid. An empty buffer drops the field at once. */
    public void drain(int amount)
    {
        if (amount <= 0)
        {
            return;
        }
        if (!energy.consume(amount))
        {
            energy.setStored(0);
        }
        setChanged();
    }

    /** A field block went missing: put it back next tick, paying the raising cost if charged. */
    public void replace(BlockPos pos, boolean charged)
    {
        if (!up)
        {
            return;
        }
        if (charged)
        {
            drain(AvpConfig.server(AvpConfig.SERVER.fieldBlockCost) * AvpConfig.server(AvpConfig.SERVER.fieldRaiseMultiplier));
        }
        pending.addFirst(pos.immutable());
    }

    /** A screen button (owner only; every value clamped). */
    public void button(Player player, int id)
    {
        if (owner != null && !player.getUUID().equals(owner) && !player.isCreative())
        {
            player.displayClientMessage(Component.translatable("message.avp.field_not_owner"), true);
            return;
        }
        int max = AvpConfig.server(AvpConfig.SERVER.fieldMaxSize);
        switch (id)
        {
            case 0, 1, 2 -> shape = FieldShape.byIndex(id);
            case 3 -> width = clamp(width - 1, max);
            case 4 -> width = clamp(width + 1, max);
            case 5 -> height = clamp(height - 1, max);
            case 6 -> height = clamp(height + 1, max);
            case 7 -> depth = clamp(depth - 1, max);
            case 8 -> depth = clamp(depth + 1, max);
            case 9 -> offset = Math.max(0, offset - 1);
            case 10 -> offset = Math.min(MAX_OFFSET, offset + 1);
            case 11 -> shock = !shock;
            case 12 -> mode = (mode + 1) % 3;
            case 13 -> solidToTrusted = !solidToTrusted;
            default ->
            {
                return;
            }
        }
        changed(id != 12 && id != 13);
    }

    /**
     * A punch on the field by someone with access. The third within 2 seconds opens a 2 x 2 doorway (the block hit,
     * one beside it and the two above or below) for {@link #HOLE_TICKS} ticks, free of charge.
     */
    public void punch(Player player, BlockPos hit)
    {
        if (!(level instanceof ServerLevel server) || !up)
        {
            return;
        }
        long now = server.getGameTime();
        long[] p = punches.computeIfAbsent(player.getUUID(), k -> new long[2]);
        if (now - p[1] > HOLE_TICKS)
        {
            p[0] = 0;
        }
        p[0]++;
        p[1] = now;
        if (p[0] < PUNCHES)
        {
            server.playSound(null, hit, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_HIT, net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.6F);
            return;
        }
        p[0] = 0;
        openHole(server, hit, player);
    }

    private void openHole(ServerLevel server, BlockPos hit, Player player)
    {
        FieldOwnership ownership = FieldOwnership.get(server);
        Direction look = player.getDirection();
        boolean fromAbove = player.getY() >= hit.getY() + 0.5;
        Direction[] firsts = fromAbove ? new Direction[] { look, look.getOpposite() } : new Direction[] { Direction.UP, Direction.DOWN };
        Direction[] seconds = { look.getClockWise(), look.getCounterClockWise() };
        List<BlockPos> best = List.of(hit);
        for (Direction a : firsts)
        {
            for (Direction b : seconds)
            {
                List<BlockPos> square = List.of(hit, hit.relative(a), hit.relative(b), hit.relative(a).relative(b));
                List<BlockPos> mine = new ArrayList<>();
                for (BlockPos q : square)
                {
                    if (worldPosition.equals(ownership.owner(q)) && server.getBlockState(q).is(ModBlocks.CONTAINMENT_FIELD.get()))
                    {
                        mine.add(q);
                    }
                }
                if (mine.size() > best.size())
                {
                    best = mine;
                }
            }
        }
        long closes = server.getGameTime() + HOLE_TICKS;
        for (BlockPos q : best)
        {
            holes.put(q.immutable(), closes);
            server.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        server.playSound(null, hit, net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 1.8F);
    }

    /**
     * A JOE-SCRIPT "field" statement from a Joe whose owner is {@code by}: a mode word (on, off, redstone) or a shape
     * with its size. Returns a fault, or null if it worked.
     */
    @Nullable
    public String scriptCommand(@Nullable UUID by, String word, int w, int h, int d)
    {
        if (by == null || !trusts(by))
        {
            return "not allowed to run that projector";
        }
        int max = AvpConfig.server(AvpConfig.SERVER.fieldMaxSize);
        switch (word)
        {
            case "on" -> mode = MODE_ON;
            case "off" -> mode = MODE_OFF;
            case "redstone" -> mode = MODE_REDSTONE;
            case "wall", "box", "dome" ->
            {
                shape = FieldShape.valueOf(word.toUpperCase(java.util.Locale.ROOT));
                width = clamp(w, max);
                height = clamp(h, max);
                depth = clamp(d <= 0 ? w : d, max);
                changed(true);
                return null;
            }
            default ->
            {
                return "unknown field setting '" + word + "'";
            }
        }
        changed(false);
        return null;
    }

    private static int clamp(int v, int max)
    {
        return Math.max(MIN_SIZE, Math.min(max, v));
    }

    /** Something changed: save, tell clients, and if the shape changed while up, take the field down to raise it again. */
    private void changed(boolean reshape)
    {
        if (reshape && up && level instanceof ServerLevel server)
        {
            lower(server);
        }
        setChanged();
        if (level != null && !level.isClientSide)
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, FieldProjectorBlockEntity be)
    {
        if (level instanceof ServerLevel server)
        {
            be.tick(server);
        }
    }

    private void tick(ServerLevel server)
    {
        energy.setCapacity(AvpConfig.server(AvpConfig.SERVER.fieldProjectorBuffer));
        long now = server.getGameTime();
        boolean wants = AvpConfig.server(AvpConfig.SERVER.containmentFields)
                && (mode == MODE_ON || mode == MODE_REDSTONE && server.hasNeighborSignal(worldPosition));
        boolean canSwitch = now - lastChange >= SWITCH_DELAY;
        FieldOwnership ownership = FieldOwnership.get(server);

        if (up && energy.getEnergyStored() <= 0)
        {
            lower(server);
        }
        else if (up && !wants && canSwitch)
        {
            lower(server);
        }
        else if (!up && wants && canSwitch)
        {
            raise(server, ownership);
        }
        if (!up)
        {
            return;
        }
        if (rebuild)
        {
            // loaded (or reloaded) while up: queue whatever is missing
            rebuild = false;
            Set<BlockPos> shell = shapePositions();
            total = shell.size();
            for (BlockPos p : shell)
            {
                BlockPos other = ownership.owner(p);
                if ((other == null || other.equals(worldPosition)) && !server.getBlockState(p).is(ModBlocks.CONTAINMENT_FIELD.get()))
                {
                    pending.add(p);
                }
            }
        }
        if (!holes.isEmpty())
        {
            holes.entrySet().removeIf(e ->
            {
                if (e.getValue() <= now)
                {
                    pending.addFirst(e.getKey()); // waits for anyone still standing in the gap
                    return true;
                }
                return false;
            });
        }
        place(server, ownership);
        if (now % 20 == 0)
        {
            upkeep(server, ownership);
        }
    }

    private void raise(ServerLevel server, FieldOwnership ownership)
    {
        Set<BlockPos> shell = shapePositions();
        int cost = shell.size() * AvpConfig.server(AvpConfig.SERVER.fieldBlockCost) * AvpConfig.server(AvpConfig.SERVER.fieldRaiseMultiplier);
        if (shell.isEmpty() || energy.getEnergyStored() < Math.max(1, cost))
        {
            return;
        }
        energy.consume(cost);
        up = true;
        rebuild = false;
        lastChange = server.getGameTime();
        total = shell.size();
        pending.clear();
        retry.clear();
        for (BlockPos p : shell)
        {
            BlockPos other = ownership.owner(p);
            if (other == null || other.equals(worldPosition))
            {
                pending.add(p);
            }
        }
        changed(false);
    }

    /** Takes the field down: every block it owns goes back to air and its claims are released. */
    public void lower(ServerLevel server)
    {
        for (BlockPos p : FieldOwnership.get(server).releaseAll(worldPosition))
        {
            if (server.isLoaded(p) && server.getBlockState(p).is(ModBlocks.CONTAINMENT_FIELD.get()))
            {
                server.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        boolean was = up;
        up = false;
        holes.clear();
        placed = 0;
        pending.clear();
        retry.clear();
        lastChange = server.getGameTime();
        if (was)
        {
            changed(false);
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void place(ServerLevel server, FieldOwnership ownership)
    {
        int budget = AvpConfig.server(AvpConfig.SERVER.fieldBlocksPerTick);
        BlockState field = ModBlocks.CONTAINMENT_FIELD.get().defaultBlockState().setValue(ContainmentFieldBlock.SHOCK, shock);
        while (budget > 0 && !pending.isEmpty())
        {
            BlockPos p = pending.poll();
            if (holes.containsKey(p))
            {
                continue;
            }
            if (!server.isLoaded(p))
            {
                retry.add(p);
                continue;
            }
            BlockState there = server.getBlockState(p);
            if (there.is(ModBlocks.CONTAINMENT_FIELD.get()))
            {
                ownership.claim(p, worldPosition);
                continue;
            }
            boolean open = there.isAir() || there.getBlock() instanceof LiquidBlock;
            if (!open)
            {
                continue; // something solid is in the way; this position stays empty
            }
            if (!server.getEntitiesOfClass(Entity.class, new AABB(p), e -> !e.isSpectator()).isEmpty())
            {
                retry.add(p);
                continue;
            }
            if (!ownership.claim(p, worldPosition))
            {
                continue;
            }
            server.setBlock(p, field, Block.UPDATE_ALL);
            budget--;
        }
        if (!retry.isEmpty() && server.getGameTime() % 20 == 10)
        {
            pending.addAll(retry);
            retry.clear();
        }
        placed = ownership.count(worldPosition);
    }

    private void upkeep(ServerLevel server, FieldOwnership ownership)
    {
        for (BlockPos p : ownership.owned(worldPosition))
        {
            if (!server.isLoaded(p) || holes.containsKey(p) || pending.contains(p))
            {
                continue;
            }
            BlockState there = server.getBlockState(p);
            if (!there.is(ModBlocks.CONTAINMENT_FIELD.get()))
            {
                if (there.isAir() || there.getBlock() instanceof LiquidBlock)
                {
                    replace(p, true); // removed some other way: put it back, at the raising cost
                }
                else
                {
                    ownership.release(p);
                }
            }
        }
        placed = ownership.count(worldPosition);
        int cost = placed * AvpConfig.server(AvpConfig.SERVER.fieldBlockCost);
        if (!energy.consume(cost))
        {
            energy.setStored(0);
        }
        if (energy.getEnergyStored() <= 0)
        {
            lower(server);
        }
        setChanged();
        server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    // ------------------------------------------------------------------ lifecycle and saving

    @Override
    public void onLoad()
    {
        super.onLoad();
        rebuild = true;
        FieldAccess.loaded(this);
    }

    @Override
    public void setRemoved()
    {
        FieldAccess.unloaded(this);
        super.setRemoved();
    }

    @Override
    public Component getDisplayName()
    {
        return Component.translatable("block.avp.field_projector");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player)
    {
        return new FieldProjectorMenu(id, inv, this);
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
        ListTag list = new ListTag();
        for (Map.Entry<UUID, String> e : trusted.entrySet())
        {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", e.getKey());
            t.putString("Name", e.getValue());
            list.add(t);
        }
        tag.put("Trusted", list);
        tag.putString("Shape", shape.name());
        tag.putInt("Width", width);
        tag.putInt("Height", height);
        tag.putInt("Depth", depth);
        tag.putInt("Offset", offset);
        tag.putBoolean("Shock", shock);
        tag.putBoolean("SolidToTrusted", solidToTrusted);
        tag.putString("Mode", mode == MODE_ON ? "ON" : mode == MODE_REDSTONE ? "REDSTONE" : "OFF");
        tag.putBoolean("Up", up);
        tag.putInt("Placed", placed);
        tag.putInt("Total", total);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        energy.setStored(tag.getInt("Energy"));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        trusted.clear();
        for (Tag t : tag.getList("Trusted", Tag.TAG_COMPOUND))
        {
            CompoundTag c = (CompoundTag) t;
            if (c.hasUUID("Id"))
            {
                trusted.put(c.getUUID("Id"), c.getString("Name"));
            }
        }
        try
        {
            shape = FieldShape.valueOf(tag.getString("Shape"));
        }
        catch (IllegalArgumentException e)
        {
            shape = FieldShape.WALL;
        }
        width = tag.contains("Width") ? tag.getInt("Width") : 9;
        height = tag.contains("Height") ? tag.getInt("Height") : 5;
        depth = tag.contains("Depth") ? tag.getInt("Depth") : 9;
        offset = tag.getInt("Offset");
        shock = !tag.contains("Shock") || tag.getBoolean("Shock");
        solidToTrusted = tag.getBoolean("SolidToTrusted");
        mode = switch (tag.getString("Mode"))
        {
            case "ON" -> MODE_ON;
            case "REDSTONE" -> MODE_REDSTONE;
            default -> MODE_OFF;
        };
        up = tag.getBoolean("Up");
        placed = tag.getInt("Placed");
        total = tag.getInt("Total");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries)
    {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
