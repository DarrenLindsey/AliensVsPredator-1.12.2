package org.avp.smoke;

import com.mojang.authlib.GameProfile;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.block.PoweredBlock;
import org.avp.block.entity.PoweredBlockEntity;
import org.avp.block.entity.PowerMachineBlockEntity;
import org.avp.entity.xenomorph.OvamorphEntity;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModEntities;
import org.avp.registry.ModItems;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class ColonyOutageSmoke {
    private static final BlockPos CELL = new BlockPos(4, 1, 3);
    private static final BlockPos FEEDER = CELL.east();
    private static final BlockPos TUBE = FEEDER.east();
    private static final BlockPos CONTROL_TUBE = CELL.west(2);
    private static final BlockPos COMPARATOR = TUBE.east();
    private static final BlockPos WATCH = COMPARATOR.east();
    private static final BlockPos SUPPLY = new BlockPos(3, 1, 6);
    private static final BlockPos REPAIR = new BlockPos(10, 1, 6);

    @GameTest(template = "colony_outage_empty", timeoutTicks = 1850)
    public static void feederCutTriggersJoeAndSeparateGlassRepair(GameTestHelper test) {
        exerciseOutage(test, Outage.CONTROLLED_CUT);
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 3850)
    public static void droneSabotageTriggersJoeAndSeparateGlassRepair(GameTestHelper test) {
        exerciseOutage(test, Outage.DRONE_CUT);
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 2200)
    public static void breachReleasesOneSpecimenWithoutRedispatchOrRecapture(GameTestHelper test) {
        exerciseOutage(test, Outage.THROUGH_BREACH);
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 220)
    public static void sealedBreachWaitsForExitEvenAfterPowerRestoration(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos local = new BlockPos(5, 1, 4);
        BlockPos comparatorPos = local.east();
        BlockPos exit = local.north();
        BlockPos pos = test.absolutePos(local);
        for (Direction direction : Direction.values()) {
            test.setBlock(local.relative(direction), Blocks.STONE);
        }
        test.setBlock(exit.below(), Blocks.STONE);
        // The low comparator physically obstructs this exit while reading the tube.
        test.setBlock(comparatorPos.below(), Blocks.STONE);
        test.setBlock(comparatorPos, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
        test.setBlock(local, ModBlocks.CRYOSTASISTUBE.get().defaultBlockState().setValue(PoweredBlock.DAMAGE, 1));
        var tube = (PoweredBlockEntity) test.getBlockEntity(local);
        tube.setContents(new ItemStack(ModItems.CONTAINED_OVAMORPH.get()));
        tube.setThawTicks(org.avp.config.AvpConfig.server(org.avp.config.AvpConfig.SERVER.cryotubeThawTicks) - 2);
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "SealedTubeEngineer"));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        var glass = new ItemStack(ModBlocks.INDUSTRIALGLASS.get());
        Set<UUID> eggs = new HashSet<>();
        var area = new AABB(pos).inflate(2);

        test.runAtTickTime(30, () -> {
            var state = test.getBlockState(local);
            var comparator = (ComparatorBlockEntity) test.getBlockEntity(comparatorPos);
            test.assertTrue(state.getValue(PoweredBlock.DAMAGE) == 2 && comparator.getOutputSignal() == 15,
                    "Sealed breach must raise the full alarm");
            test.assertTrue(tube.contents().getCount() == 1 && level.getEntitiesOfClass(OvamorphEntity.class, area).isEmpty(),
                    "Blocked breach must keep one specimen pending instead of spawning it");
            // Round-trip the block entity data. Damage is the persisted block state.
            var loaded = new PoweredBlockEntity(pos, state);
            loaded.loadWithComponents(tube.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
            test.assertTrue(loaded.contents().getCount() == 1, "Saved tube lost its pending specimen");
            tube.getEnergy().receiveEnergy(5_000, false);
        });
        test.runAtTickTime(75, () -> {
            var state = test.getBlockState(local);
            var comparator = (ComparatorBlockEntity) test.getBlockEntity(comparatorPos);
            test.assertTrue(state.getValue(PoweredBlock.LIT) && state.getValue(PoweredBlock.DAMAGE) == 2
                            && comparator.getOutputSignal() == 15 && tube.contents().getCount() == 1
                            && level.getEntitiesOfClass(OvamorphEntity.class, area).isEmpty(),
                    "Restored power must not cancel or release the pending breach");
            state.useItemOn(glass, level, player, InteractionHand.MAIN_HAND, hit);
            test.assertTrue(glass.getCount() == 1 && test.getBlockState(local).getValue(PoweredBlock.DAMAGE) == 2,
                    "Glass was used or alarm cleared before escape");
            test.setBlock(exit, Blocks.AIR);
        });
        test.runAtTickTime(110, () -> {
            var released = level.getEntitiesOfClass(OvamorphEntity.class, area);
            test.assertTrue(released.size() == 1 && !released.getFirst().isInWall() && tube.contents().isEmpty(),
                    "Opening the exit must release one specimen into clear space");
            eggs.add(released.getFirst().getUUID());
            var state = test.getBlockState(local);
            test.assertTrue(state.getValue(PoweredBlock.DAMAGE) == 2, "Specimen release must not repair the glass");
            state.useItemOn(glass, level, player, InteractionHand.MAIN_HAND, hit);
            test.assertTrue(glass.isEmpty(), "Glass repair was not accepted after release");
        });
        test.runAtTickTime(165, () -> {
            var comparator = (ComparatorBlockEntity) test.getBlockEntity(comparatorPos);
            for (var egg : level.getEntitiesOfClass(OvamorphEntity.class, area)) eggs.add(egg.getUUID());
            test.assertTrue(eggs.size() == 1 && level.getEntity(eggs.iterator().next()) instanceof OvamorphEntity
                            && tube.contents().isEmpty() && test.getBlockState(local).getValue(PoweredBlock.DAMAGE) == 0
                            && comparator.getOutputSignal() == 0,
                    "Repair should clear only the alarm, without recapture or duplicate release");
            test.succeed();
        });
    }


    private enum Outage { CONTROLLED_CUT, DRONE_CUT, THROUGH_BREACH }

    private static void exerciseOutage(GameTestHelper test, Outage scenario) {
        var level = test.getLevel();
        boolean sabotage = scenario == Outage.DRONE_CUT;
        boolean throughBreach = scenario == Outage.THROUGH_BREACH;
        BlockPos tubePos = test.absolutePos(TUBE);
        Set<UUID> escaped = new HashSet<>();
        boolean[] trappedOnRelease = {false};
        boolean[] deliveredBeforeBreach = {false};
        boolean[] breachSignalDropped = {false};
        long[] breachedAt = {-1L};
        long[] glassRepairedAt = {-1L};
        // Keep an unaffected control load without creating a second target.
        BlockPos control = sabotage ? CELL.west() : CONTROL_TUBE;
        for (int x = 0; x < 13; x++) {
            for (int z = 0; z < 9; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }

        test.setBlock(CELL, ModBlocks.POWERCELL.get());
        ((PowerMachineBlockEntity) test.getBlockEntity(CELL)).getEnergy().fill(250_000);
        test.setBlock(FEEDER, ModBlocks.POWERLINE.get());
        if (!sabotage) test.setBlock(CELL.west(), ModBlocks.POWERLINE.get());
        test.setBlock(TUBE, ModBlocks.CRYOSTASISTUBE.get());
        if (sabotage) {
            for (int x = 3; x <= 8; x++) {
                for (int z = 0; z <= 4; z++) {
                    if (x == 3 || x == 8 || z == 0 || z == 4) {
                        for (int y = 1; y <= 3; y++) test.setBlock(new BlockPos(x, y, z), Blocks.OBSIDIAN);
                    }
                    test.setBlock(new BlockPos(x, 3, z), Blocks.OBSIDIAN);
                }
            }
        }
        test.setBlock(control, ModBlocks.CRYOSTASISTUBE.get());
        test.setBlock(COMPARATOR, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
        test.setBlock(WATCH, Blocks.GLASS);
        var tube = (PoweredBlockEntity) test.getBlockEntity(TUBE);
        tube.setContents(new ItemStack(ModItems.CONTAINED_OVAMORPH.get()));

        test.setBlock(SUPPLY, Blocks.CHEST);
        test.setBlock(REPAIR, Blocks.CHEST);
        var source = (ChestBlockEntity) test.getBlockEntity(SUPPLY);
        var repair = (ChestBlockEntity) test.getBlockEntity(REPAIR);
        source.setItem(0, new ItemStack(ModBlocks.POWERLINE.get(), 2));

        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "ColonyEngineer"));
        var joe = ModEntities.WORKING_JOE.get().create(level);
        test.assertTrue(joe != null, "Could not create the Working Joe");
        joe.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(1, 1, 6))));
        joe.setOwner(player.getUUID());
        String program = "when redstone " + coords(test.absolutePos(WATCH)) + ": repairspare "
                + coords(test.absolutePos(SUPPLY)) + " -> " + coords(test.absolutePos(REPAIR));
        test.assertTrue(joe.loadProgram(program, null).isEmpty(), "Could not load the Joe program");
        test.assertTrue(level.addFreshEntity(joe), "Could not spawn the Working Joe");

        test.runAtTickTime(30, () -> {
            test.assertTrue(lit(test, TUBE) && lit(test, control), "Both branches must be powered before the cut");
            test.assertTrue(signal(test) == 0, "The intact tube already signals damage");
            test.setBlock(FEEDER, Blocks.AIR);
        });
        test.runAtTickTime(50, () -> {
            test.assertTrue(signal(test) == 0 && repair.isEmpty() && source.getItem(0).getCount() == 2,
                    "A brief feeder interruption dispatched Joe or signalled damage");
            test.setBlock(FEEDER, ModBlocks.POWERLINE.get());
        });

        boolean[] sawIsolatedCut = {false};
        boolean[] sawCrack = {false};
        boolean[] earlyDispatch = {false};
        boolean[] controlLostPower = {false};
        boolean[] cut = {false};
        boolean[] rewired = {false};
        boolean[] repaired = {false};
        boolean[] droneSpawned = {false};
        var drone = sabotage ? ModEntities.DRONE.get().create(level) : null;
        test.runAtTickTime(90, () -> {
            test.assertTrue(lit(test, TUBE) && lit(test, control), "Feeder did not recover after the brief interruption");
            if (sabotage) {
                test.assertTrue(drone != null, "Could not create the sabotage drone");
                drone.setPersistenceRequired();
                drone.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(5, 1, 1))));
                test.assertTrue(level.addFreshEntity(drone), "Could not spawn the sabotage drone");
                droneSpawned[0] = true;
            } else {
                test.setBlock(FEEDER, Blocks.AIR);
                cut[0] = true;
            }
        });
        test.succeedWhen(() -> {
            if (sabotage && !cut[0]) {
                test.assertTrue(droneSpawned[0], "Waiting for sabotage phase");
                test.assertTrue(test.getBlockState(FEEDER).isAir(),
                        "Waiting for the drone AI to cut the feeder; drone="
                                + (drone == null ? "absent" : drone.position() + ", target=" + drone.getTarget()));
                test.assertTrue(drone != null && drone.isAlive(), "Feeder disappeared without a live sabotage drone");
                cut[0] = true;
                // Remove the saboteur after observing the cut; test one incident.
                drone.discard();
            }
            test.assertTrue(cut[0], "Waiting for sustained cut");
            controlLostPower[0] |= !lit(test, control);
            test.assertTrue(!controlLostPower[0], "The unaffected branch lost power");

            if (throughBreach) {
                for (var egg : level.getEntitiesOfClass(OvamorphEntity.class, new AABB(tubePos).inflate(2))) {
                    if (escaped.add(egg.getUUID())) {
                        trappedOnRelease[0] |= egg.isInWall();
                    }
                }
                test.assertTrue(!trappedOnRelease[0], "The released Ovamorph spawned inside a solid block");
                test.assertTrue(escaped.size() <= 1, "The tube released more than one Ovamorph");
            }

            if (!rewired[0]) {
                breachSignalDropped[0] |= throughBreach && sawCrack[0] && signal(test) == 0;
                test.assertTrue(!breachSignalDropped[0], "The alarm dropped before the glass was repaired");
                if (!lit(test, TUBE) && signal(test) == 0) sawIsolatedCut[0] = true;
                if (signal(test) == 7) sawCrack[0] = true;
                earlyDispatch[0] |= !sawCrack[0] && (source.getItem(0).getCount() != 2 || !repair.isEmpty());
                test.assertTrue(!earlyDispatch[0], "Joe moved cargo before the comparator saw the crack");
                test.assertTrue(!repair.isEmpty(), "No delivery: tube lit=" + lit(test, TUBE)
                        + ", comparator=" + signal(test) + ", Joe=" + joe.currentActivity() + " " + joe.logLines());
                test.assertTrue(sawIsolatedCut[0] && sawCrack[0] && !lit(test, TUBE)
                                && (signal(test) == 7 || throughBreach && signal(test) == 15),
                        "Delivery did not follow isolated power loss and the real comparator crack signal");
                test.assertTrue(source.getItem(0).getCount() == 1 && repair.getItem(0).getCount() == 1
                        && joe.logLines().stream().filter(line -> line.contains("Spare delivered")).count() == 1,
                        "Expected one withdrawal, one delivered spare and one completion");
                test.assertTrue(joe.distanceToSqr(Vec3.atBottomCenterOf(test.absolutePos(REPAIR))) <= 2.2 * 2.2,
                        "Joe did not walk to the repair chest");
                if (throughBreach) {
                    if (signal(test) == 7) {
                        deliveredBeforeBreach[0] = true;
                        test.assertTrue(!tube.contents().isEmpty() && escaped.isEmpty(),
                                "Containment released a specimen at the crack stage");
                        test.assertTrue(false, "Waiting for the unrepaired tube to breach");
                    }
                    test.assertTrue(deliveredBeforeBreach[0] && signal(test) == 15 && tube.contents().isEmpty() && escaped.size() == 1,
                            "Breach must empty the tube and release exactly one Ovamorph");
                    if (breachedAt[0] < 0L) breachedAt[0] = level.getGameTime();
                    test.assertTrue(level.getGameTime() - breachedAt[0] >= 80,
                            "Holding the breach signal to check for a second dispatch");
                } else {
                    test.assertTrue(!tube.contents().isEmpty(), "The specimen escaped before the spare arrived");
                }

                BlockPos floor = test.absolutePos(FEEDER.below());
                player.setPos(Vec3.atBottomCenterOf(floor.above().south()));
                player.setItemInHand(InteractionHand.MAIN_HAND, repair.removeItem(0, 1));
                var use = new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
                player.getMainHandItem().useOn(use);
                test.assertTrue(level.getBlockState(floor.above()).is(ModBlocks.POWERLINE.get())
                        && player.getMainHandItem().isEmpty(), "Installing Joe's spare did not rebuild the feeder");
                rewired[0] = true;
                test.assertTrue(false, "Waiting for restored FE");
            }
            if (!repaired[0]) {
                test.assertTrue(lit(test, TUBE) && (throughBreach || tube.thawTicks() == 0),
                        "Restored feeder did not power the tube or stop active thawing");
                int expectedDamage = throughBreach ? 2 : 1;
                int expectedSignal = throughBreach ? 15 : 7;
                test.assertTrue(tube.contents().isEmpty() == throughBreach && signal(test) == expectedSignal
                                && test.getBlockState(TUBE).getValue(PoweredBlock.DAMAGE) == expectedDamage,
                        "Power restoration alone changed glass damage or specimen custody");
                BlockPos pos = test.absolutePos(TUBE);
                player.setPos(Vec3.atBottomCenterOf(pos.south()));
                ItemStack glass = new ItemStack(ModBlocks.INDUSTRIALGLASS.get());
                player.setItemInHand(InteractionHand.MAIN_HAND, glass);
                level.getBlockState(pos).useItemOn(glass, level, player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
                test.assertTrue(glass.isEmpty() && test.getBlockState(TUBE).getValue(PoweredBlock.DAMAGE) == 0,
                        "Industrial Glass did not repair the tube separately");
                repaired[0] = true;
                glassRepairedAt[0] = level.getGameTime();
            }
            if (throughBreach) {
                test.assertTrue(level.getGameTime() - glassRepairedAt[0] >= 40, "Observing the repaired tube");
                test.assertTrue(escaped.size() == 1 && level.getEntity(escaped.iterator().next()) instanceof OvamorphEntity,
                        "The released Ovamorph disappeared or was duplicated on repair");
                test.assertTrue(joe.logLines().stream().filter(line -> line.contains("Containment crack alarm")).count() == 1
                                && joe.logLines().stream().filter(line -> line.contains("Spare delivered")).count() == 1,
                        "The crack-to-breach rise or repair dispatched Joe again");
            }
            test.assertTrue(signal(test) == 0 && tube.contents().isEmpty() == throughBreach && lit(test, TUBE)
                    && source.getItem(0).getCount() == 1 && repair.isEmpty(), "Repair did not clear the alarm cleanly");
        });
    }

    private static boolean lit(GameTestHelper test, BlockPos at) {
        return test.getBlockState(at).getValue(PoweredBlock.LIT);
    }

    private static int signal(GameTestHelper test) {
        return ((ComparatorBlockEntity) test.getBlockEntity(COMPARATOR)).getOutputSignal();
    }

    private static String coords(BlockPos p) {
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }
}
