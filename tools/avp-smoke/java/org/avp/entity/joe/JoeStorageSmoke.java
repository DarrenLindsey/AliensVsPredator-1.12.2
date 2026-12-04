package org.avp.entity.joe;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModEntities;
import org.avp.sync.ShellHandler;
import org.avp.sync.ShellMachineBlockEntity;
import org.avp.sync.ShellStorageBlockEntity;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class JoeStorageSmoke {
    private static final BlockPos STORAGE = new BlockPos(4, 1, 4);

    /** A powered Joe Storage facing south: its door, where Joes stand to dock, is on its north side. */
    private static JoeStorageBlockEntity place(GameTestHelper test) {
        var lower = ModBlocks.JOE_STORAGE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        test.setBlock(STORAGE, lower);
        test.setBlock(STORAGE.above(), lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        test.setBlock(STORAGE.east(), Blocks.REDSTONE_BLOCK);
        return (JoeStorageBlockEntity)test.getBlockEntity(STORAGE);
    }

    /** A server-side player that isn't logged in, so no login packets go out. */
    private static ServerPlayer player(GameTestHelper test) {
        return FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "joe_tester"));
    }

    private static void joeAtDoor(GameTestHelper test, ServerPlayer owner, int charge) {
        var joe = ModEntities.WORKING_JOE.get().create(test.getLevel());
        var door = test.absolutePos(STORAGE.north());
        joe.moveTo(door.getX() + 0.5, door.getY(), door.getZ() + 0.5);
        joe.setOwner(owner.getUUID());
        joe.setCustomName(Component.literal("Joe-42"));
        var tag = joe.pack();
        tag.putInt("Charge", charge);
        joe.unpack(tag);
        test.getLevel().addFreshEntity(joe);
    }

    private static java.util.List<WorkingJoeEntity> joesNear(GameTestHelper test) {
        return test.getLevel().getEntitiesOfClass(WorkingJoeEntity.class, new AABB(test.absolutePos(STORAGE)).inflate(4));
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 200)
    public static void docksRechargesRegistersAndReleases(GameTestHelper test) {
        var storage = place(test);
        var owner = player(test);
        joeAtDoor(test, owner, 100);
        storage.use(owner);
        test.assertTrue(storage.docked() && joesNear(test).isEmpty(), "Right-clicking should take the owner's Joe off the world and dock it");
        var power = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, test.absolutePos(STORAGE), Direction.EAST);
        test.assertTrue(power != null && power.getEnergyStored() == 100, "The storage should expose the docked Joe's battery");
        power.receiveEnergy(500, false);
        test.assertTrue(power.getEnergyStored() == 600, "FE should go into the docked Joe's battery; stored=" + power.getEnergyStored());
        test.runAtTickTime(80, () -> {
            test.assertTrue(ShellHandler.isShellAlreadyRegistered(storage) && storage.matchesPlayer(owner),
                    "A powered, docked Joe should be in its owner's sync list");
            storage.use(owner);
            test.assertTrue(!storage.docked() && !ShellHandler.isShellAlreadyRegistered(storage), "Releasing should empty and unregister the storage");
            var out = joesNear(test);
            test.assertTrue(out.size() == 1 && out.get(0).isOwner(owner) && "Joe-42".equals(out.get(0).joeName())
                            && out.get(0).chargePercent() == Math.round(100F * 600 / out.get(0).maxCharge()),
                    "The released Joe should keep its owner, name and charge");
            test.succeed();
        });
    }

    /** Starting a sync out of a Joe body into another docked Joe keeps both storages standing. */
    @GameTest(template = "colony_outage_empty", timeoutTicks = 60)
    public static void syncingBetweenJoeStoragesKeepsTheBlocks(GameTestHelper test) {
        var target = place(test);
        var originLocal = STORAGE.west(2);
        var lower = ModBlocks.JOE_STORAGE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        test.setBlock(originLocal, lower);
        test.setBlock(originLocal.above(), lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        test.setBlock(originLocal.west(), Blocks.REDSTONE_BLOCK);
        var origin = (JoeStorageBlockEntity)test.getBlockEntity(originLocal);
        var player = player(test);
        joeAtDoor(test, player, 1000);
        target.use(player);
        var form = new CompoundTag();
        form.putInt("Charge", 5000);
        JoeForm.become(player, form);
        var at = test.absolutePos(originLocal);
        player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        origin.setPlayer(player);
        origin.occupied = true;
        var request = new org.avp.sync.packet.PacketSyncRequest(at, test.getLevel().dimension(), test.absolutePos(STORAGE), test.getLevel().dimension());
        request.process(player).ifPresent(Runnable::run);
        test.assertTrue(origin.syncing, "The sync request was refused");
        // the click that picked the Joe in the menu is still held: it must not break the storage being left
        var originState = test.getLevel().getBlockState(at);
        test.assertTrue(!originState.onDestroyedByPlayer(test.getLevel(), at, player, false, test.getLevel().getFluidState(at)),
                "A syncing player broke the storage they were leaving");
        test.runAtTickTime(20, () -> {
            test.assertBlockPresent(ModBlocks.JOE_STORAGE.get(), originLocal);
            test.assertBlockPresent(ModBlocks.JOE_STORAGE.get(), originLocal.above());
            test.assertBlockPresent(ModBlocks.JOE_STORAGE.get(), STORAGE);
            test.succeed();
        });
    }

    /** Castes hunt and facehuggers infect a human player, but leave a player in a Joe body alone. */
    @GameTest(template = "colony_outage_empty", timeoutTicks = 20)
    public static void castesIgnoreAPlayerInAJoeBody(GameTestHelper test) {
        var player = player(test);
        var lenient = org.avp.config.AvpConfig.server(org.avp.config.AvpConfig.SERVER.facehuggersTargetPlayers);
        test.assertTrue(org.avp.entity.xenomorph.XenomorphEntity.isPrey(player), "A human player should be prey");
        test.assertTrue(!lenient || org.avp.entity.parasite.FacehuggerEntity.isValidHost(player), "A human player should be a valid host");
        var form = new CompoundTag();
        form.putInt("Charge", 1000);
        JoeForm.become(player, form);
        test.assertTrue(!org.avp.entity.xenomorph.XenomorphEntity.isPrey(player), "Castes hunted a player in a Joe body");
        test.assertTrue(!org.avp.entity.parasite.FacehuggerEntity.isValidHost(player), "A facehugger would infect a player in a Joe body");
        test.succeed();
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 40)
    public static void breakingTheStorageReleasesTheJoe(GameTestHelper test) {
        var storage = place(test);
        var owner = player(test);
        joeAtDoor(test, owner, 1000);
        storage.use(owner);
        test.assertTrue(storage.docked(), "Joe did not dock");
        test.setBlock(STORAGE, Blocks.AIR);
        test.assertTrue(joesNear(test).size() == 1, "Breaking a Joe Storage must not lose the docked Joe");
        test.succeed();
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 40)
    public static void joeFormGivesJoeStatsAndOnlyJoeStoragesKeepIt(GameTestHelper test) {
        var storage = place(test);
        var player = player(test);
        var shellStorage = new ShellStorageBlockEntity(test.absolutePos(STORAGE.west(3)), ModBlocks.SHELL_STORAGE.get().defaultBlockState());
        test.assertTrue(!storage.acceptsBodyOf(player) && shellStorage.acceptsBodyOf(player), "A human body belongs in a W-Y storage only");
        var form = new CompoundTag();
        form.putInt("Charge", 5000);
        var upgrades = new ListTag();
        upgrades.add(StringTag.valueOf("plating"));
        form.put("Upgrades", upgrades);
        form.putFloat("Health", 55F);
        JoeForm.become(player, form);
        test.assertTrue(player.getAttributeValue(Attributes.MAX_HEALTH) == 60 && player.getAttributeValue(Attributes.ARMOR) == 16
                        && player.getHealth() == 55F, "A plated Joe body has 60 health and 16 armour; got "
                        + player.getAttributeValue(Attributes.MAX_HEALTH) + "/" + player.getAttributeValue(Attributes.ARMOR) + " at " + player.getHealth());
        test.assertTrue(storage.acceptsBodyOf(player) && !shellStorage.acceptsBodyOf(player), "A Joe body belongs in a Joe Storage only");
        player.getPersistentData().remove(ShellMachineBlockEntity.BODY_FORM);
        JoeForm.refresh(player);
        test.assertTrue(player.getAttributeValue(Attributes.MAX_HEALTH) == 20 && player.getAttributeValue(Attributes.ARMOR) == 0,
                "Leaving the Joe body must take its stats away");
        test.succeed();
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 40)
    public static void aJoeBodyLeftBehindDocksWithItsCargo(GameTestHelper test) {
        var storage = place(test);
        var player = player(test);
        var form = new CompoundTag();
        form.putInt("Charge", 777);
        var neo = new CompoundTag();
        neo.put(ShellMachineBlockEntity.BODY_FORM, form);
        var body = new CompoundTag();
        body.put("NeoForgeData", neo);
        body.putFloat("Health", 12F);
        var carried = new Inventory(player);
        carried.add(new ItemStack(Items.IRON_INGOT, 5));
        body.put("Inventory", carried.save(new ListTag()));
        storage.setPlayer(player);
        storage.occupied = true;
        storage.syncing = true;
        storage.setPlayerNBT(body);
        test.runAtTickTime(3, () -> {
            test.assertTrue(storage.docked() && !storage.getPlayerNBT().contains("Inventory"),
                    "Once no sync is running, a Joe body left in the storage should stand there as a docked Joe");
            var out = storage.release(test.getLevel());
            var cargo = new SimpleContainer(JoeForm.CARGO_SLOTS);
            cargo.fromTag(out.pack().getList("Inventory", 10), test.getLevel().registryAccess());
            test.assertTrue(cargo.countItem(Items.IRON_INGOT) == 5 && out.getHealth() == 12F
                            && out.chargePercent() == Math.round(100F * 777 / out.maxCharge()),
                    "The docked Joe should hold what the player carried, at the body's health and charge");
            test.succeed();
        });
    }
}
