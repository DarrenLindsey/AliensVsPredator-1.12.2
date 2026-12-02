package org.avp.entity.joe;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModEntities;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class JoeOutageSpareSmoke {
    private static final BlockPos SUPPLY = new BlockPos(1, 1, 1);
    private static final BlockPos REPAIR = new BlockPos(3, 1, 1);
    private static final BlockPos WATCH = new BlockPos(1, 1, 3);

    private static WorkingJoeEntity joe(GameTestHelper test) {
        WorkingJoeEntity joe = ModEntities.WORKING_JOE.get().create(test.getLevel());
        test.assertTrue(joe != null, "Could not create Joe");
        joe.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(2, 1, 2))));
        ItemStack older = spare(1);
        older.set(DataComponents.CUSTOM_NAME, Component.literal("Older spare"));
        joe.inventory.setItem(0, older);
        return joe;
    }

    private static ItemStack spare(int count) {
        return new ItemStack(ModBlocks.POWERLINE.get(), count);
    }

    private static ChestBlockEntity chest(GameTestHelper test, BlockPos at) {
        test.setBlock(at, Blocks.CHEST);
        var chest = (ChestBlockEntity) test.getBlockEntity(at);
        chest.clearContent();
        return chest;
    }

    private static boolean logged(WorkingJoeEntity joe, String text) {
        return joe.logLines().stream().anyMatch(line -> line.contains(text));
    }

    private static void oldSpareIntact(GameTestHelper test, WorkingJoeEntity joe) {
        ItemStack slot = joe.inventory.getItem(0);
        test.assertTrue(slot.getCount() == 1 && slot.getHoverName().getString().equals("Older spare"),
                "An existing same-type spare was moved or changed");
    }

    @GameTest(template = "smoke_empty")
    public static void outageDeliversOnlyJobSpare(GameTestHelper test) {
        WorkingJoeEntity joe = joe(test);
        ChestBlockEntity source = chest(test, SUPPLY);
        ChestBlockEntity repair = chest(test, REPAIR);
        source.setItem(0, spare(2));
        var task = joe.startOutageSpare(test.absolutePos(SUPPLY), test.absolutePos(REPAIR));
        test.assertTrue(!task.tick(), "Pickup and delivery must be distinct steps");
        test.assertTrue(source.getItem(0).getCount() == 1 && repair.isEmpty()
                && !logged(joe, "Spare delivered"), "Pickup changed destination or reported completion");
        test.assertTrue(task.tick(), "Nearby repair chest did not complete delivery");
        test.assertTrue(repair.getItem(0).getCount() == 1 && !repair.getItem(0).has(DataComponents.CUSTOM_NAME)
                && logged(joe, "Spare delivered"), "The repair chest did not receive exactly the job spare");
        oldSpareIntact(test, joe);
        test.succeed();
    }

    @GameTest(template = "smoke_empty")
    public static void outageBlockedOrReloadedSpareIsOwnerRecoverable(GameTestHelper test) {
        for (boolean reload : new boolean[]{false, true}) {
            var owner = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "SpareOwner"));
            var stranger = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "OtherPlayer"));
            WorkingJoeEntity joe = joe(test);
            joe.setOwner(owner.getUUID());
            test.setBlock(WATCH.east(), Blocks.REDSTONE_BLOCK);
            test.assertTrue(joe.loadProgram(pilot(test), null).isEmpty(), "Joe rejected the pilot program");
            ChestBlockEntity source = chest(test, SUPPLY);
            ChestBlockEntity repair = chest(test, REPAIR);
            source.setItem(0, spare(2));
            if (!reload) {
                for (int i = 0; i < repair.getContainerSize(); i++) repair.setItem(i, new ItemStack(Items.STONE, 64));
            }
            var task = joe.startOutageSpare(test.absolutePos(SUPPLY), test.absolutePos(REPAIR));
            test.assertTrue(!task.tick(), "Did not enter in-transit state");
            if (reload) {
                WorkingJoeEntity restored = joe(test);
                restored.unpack(joe.pack());
                joe = restored;
                poll(joe);
                poll(joe);
                poll(joe);
            } else {
                test.assertTrue(task.tick() && logged(joe, "Recover spare"), "Full repair chest was not reported");
            }
            test.assertTrue(joe.startOutageSpare(test.absolutePos(SUPPLY), test.absolutePos(REPAIR)) == null,
                    "Joe dispatched another pickup while holding a spare");
            stranger.setPos(joe.position());
            joe.mobInteract(stranger, InteractionHand.MAIN_HAND);
            owner.setPos(joe.position().add(8, 0, 0));
            joe.mobInteract(owner, InteractionHand.MAIN_HAND);
            test.assertTrue(owner.getInventory().isEmpty() && stranger.getInventory().isEmpty(),
                    "A distant owner or a non-owner recovered the spare");
            owner.setPos(joe.position());
            joe.mobInteract(owner, InteractionHand.MAIN_HAND);
            joe.mobInteract(owner, InteractionHand.MAIN_HAND);
            test.assertTrue(owner.getInventory().countItem(ModBlocks.POWERLINE.get().asItem()) == 1,
                    "The adjacent owner did not recover exactly one spare");
            test.assertTrue(source.getItem(0).getCount() == 1 && !logged(joe, "Spare delivered")
                    && (reload ? repair.isEmpty() : repair.getItem(0).is(Items.STONE)), "Unexpected retry or delivery");
            oldSpareIntact(test, joe);
        }
        test.succeed();
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 220)
    public static void outageProgramNeedsRedstoneAndAnEdge(GameTestHelper test) {
        String command = "repairspare 1 1 1 -> 3 1 1";
        test.assertTrue(!JoeProgram.parse(command, BlockPos.ZERO).ok(), "Accepted a repeating body command");
        test.assertTrue(!JoeProgram.parse("when night: " + command, BlockPos.ZERO).ok(), "Accepted a non-redstone trigger");
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        var source = chest(test, SUPPLY);
        var repair = chest(test, REPAIR);
        source.setItem(0, spare(2));
        test.setBlock(WATCH.east(), Blocks.REDSTONE_BLOCK);
        WorkingJoeEntity joe = joe(test);
        test.assertTrue(joe.loadProgram(pilot(test), null).isEmpty(), "Joe rejected the pilot program");
        test.assertTrue(test.getLevel().addFreshEntity(joe), "Could not spawn Joe");
        test.runAtTickTime(30, () -> {
            test.assertTrue(source.getItem(0).getCount() == 2 && repair.isEmpty(), "Startup high triggered a withdrawal");
            test.setBlock(WATCH.east(), Blocks.AIR);
        });
        test.runAtTickTime(60, () -> test.setBlock(WATCH.east(), Blocks.REDSTONE_BLOCK));
        test.runAtTickTime(130, () -> {
            test.assertTrue(source.getItem(0).getCount() == 1 && repair.getItem(0).getCount() == 1,
                    "Rising edge did not deliver exactly one spare: " + joe.logLines());
            test.assertTrue(joe.logLines().stream().filter(line -> line.contains("Spare delivered")).count() == 1,
                    "Holding the signal high produced duplicate completion");
            source.clearContent();
            test.setBlock(WATCH.east(), Blocks.AIR);
        });
        test.runAtTickTime(160, () -> test.setBlock(WATCH.east(), Blocks.REDSTONE_BLOCK));
        test.runAtTickTime(205, () -> {
            test.assertTrue(logged(joe, "No spare powerline available") && repair.getItem(0).getCount() == 1,
                    "Empty supply did not report correctly or added an extra delivery: " + joe.logLines());
            oldSpareIntact(test, joe);
            test.succeed();
        });
    }

    private static String pilot(GameTestHelper test) {
        return "when redstone " + coordinates(test.absolutePos(WATCH)) + ": repairspare "
                + coordinates(test.absolutePos(SUPPLY)) + " -> " + coordinates(test.absolutePos(REPAIR));
    }

    private static void poll(WorkingJoeEntity joe) {
        joe.setDeltaMovement(Vec3.ZERO);
        joe.tickCount += 10;
        joe.tick();
    }

    private static String coordinates(BlockPos p) {
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }
}
