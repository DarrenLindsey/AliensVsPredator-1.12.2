package org.avp.entity.joe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.block.entity.PowerMachineBlockEntity;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModEntities;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class JoeServicePodSmoke {
    private static final BlockPos START = new BlockPos(2, 1, 4);
    private static final BlockPos POD = new BlockPos(7, 1, 4);
    private static final BlockPos FEEDER = POD.east();
    private static final BlockPos CELL = FEEDER.east();

    @GameTest(template = "colony_outage_empty", timeoutTicks = 650)
    public static void lowBatteryJoeDocksChargesAndResumesWork(GameTestHelper test) {
        var pod = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("avp", "joe_service_pod"));
        test.assertTrue(pod.isPresent(), "A distinct Joe Service Pod is not registered");
        floor(test);
        test.setBlock(POD, pod.orElseThrow());
        test.setBlock(FEEDER, ModBlocks.POWERLINE.get());
        test.setBlock(CELL, ModBlocks.POWERCELL.get());
        var supply = ((PowerMachineBlockEntity)test.getBlockEntity(CELL)).getEnergy();
        supply.fill(300_000);
        int initialSupply = supply.getEnergyStored();
        class Observation {
            WorkingJoeEntity joe;
            int previousCharge;
            boolean walkedOn, charged, reachedTarget;
        }
        var seen = new Observation();
        var home = test.absolutePos(START);
        var target = test.absolutePos(POD);
        test.runAtTickTime(25, () -> {
            // The world-wide charger index spans parallel GameTests. Pre-feed the
            // local Pod so this Joe chooses its own powered destination at spawn.
            var berth = (JoeChargerBlockEntity)test.getBlockEntity(POD);
            test.assertTrue(berth.stored() > 0, "The local Pod did not precharge through the AVP feeder");
            seen.joe = lowBatteryJoe(test, START);
            seen.previousCharge = battery(seen.joe);
            test.assertTrue(seen.joe.loadProgram("goto " + home.getX() + " " + home.getY() + " " + home.getZ(),
                    null).isEmpty(), "Joe rejected the return-to-work program");
        });

        for (int tick = 26; tick <= 620; tick++) {
            test.runAtTickTime(tick, () -> {
                var joe = seen.joe;
                int charge = battery(joe);
                boolean onPad = joe.getY() >= target.getY() + 0.20 && joe.getY() <= target.getY() + 0.31
                        && joe.getX() > target.getX() + 0.05 && joe.getX() < target.getX() + 0.95
                        && joe.getZ() > target.getZ() + 0.05 && joe.getZ() < target.getZ() + 0.95;
                if (onPad) seen.walkedOn = true;
                if (charge > seen.previousCharge) {
                    test.assertTrue(onPad, "Joe gained charge without standing on the Service Pod: " + joe.position());
                    seen.charged = true;
                }
                seen.previousCharge = charge;
                if (charge >= joe.maxCharge() * 0.95F - 4) seen.reachedTarget = true;
                if (seen.reachedTarget && joe.distanceToSqr(Vec3.atBottomCenterOf(home)) < 2.25) {
                    test.assertTrue(seen.walkedOn && seen.charged && supply.getEnergyStored() < initialSupply,
                            "Joe did not physically dock and charge from its AVP feeder");
                    test.succeed();
                }
            });
        }
        test.runAtTickTime(625, () -> test.fail("Dock cycle unfinished: onPad=" + seen.walkedOn + ", charged="
                + seen.charged + ", battery=" + battery(seen.joe) + ", position=" + seen.joe.position()));
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 210)
    public static void podPausesDuringOutageAndIgnoresNearbyJoe(GameTestHelper test) {
        floor(test);
        test.setBlock(POD, ModBlocks.JOE_SERVICE_POD.get());
        test.setBlock(CELL, ModBlocks.POWERCELL.get());
        var supply = ((PowerMachineBlockEntity)test.getBlockEntity(CELL)).getEnergy();
        var berth = (JoeChargerBlockEntity)test.getBlockEntity(POD);
        var docked = spawnJoe(test, POD, 20);
        test.assertTrue(docked.loadProgram("wait 120", null).isEmpty(), "Joe rejected the stationary test program");
        docked.setPos(Vec3.atBottomCenterOf(test.absolutePos(POD)).add(0, 0.75, 0));
        var nearby = lowBatteryJoe(test, POD.north());
        nearby.setNoAi(true);
        int initial = battery(docked);
        int nearbyInitial = battery(nearby);
        int[] atCut = {0};

        test.runAtTickTime(35, () -> {
            test.assertTrue(occupied(test) && battery(docked) <= initial && berth.stored() == 0,
                    "Unpowered pod: occupied=" + occupied(test) + ", charge=" + battery(docked) + " (started " + initial + "), FE=" + berth.stored() + ", position=" + docked.position() + ", grounded=" + docked.onGround() + "");
            supply.fill(9_000);
            test.setBlock(FEEDER, ModBlocks.POWERLINE.get());
        });
        test.runAtTickTime(85, () -> {
            test.assertTrue(battery(docked) > initial + 5_000 && berth.stored() == 0,
                    "The first 9,000 FE did not reach the docked Joe through AVP wiring");
            atCut[0] = battery(docked);
            test.setBlock(FEEDER, Blocks.AIR);
            supply.fill(30_000);
        });
        test.runAtTickTime(125, () -> {
            test.assertTrue(occupied(test) && battery(docked) <= atCut[0] && berth.stored() == 0,
                    "Joe continued to recharge with the feeder severed and buffer empty");
            test.setBlock(FEEDER, ModBlocks.POWERLINE.get());
        });
        test.runAtTickTime(170, () -> {
            test.assertTrue(battery(docked) > atCut[0] + 20_000, "Joe did not resume from restored AVP power");
            test.assertTrue(battery(nearby) <= nearbyInitial, "A second Joe recharged without being in the berth");
            docked.discard();
        });
        test.runAtTickTime(190, () -> {
            test.assertTrue(!occupied(test), "The pod kept a stale occupant when the berth was empty");
            test.succeed();
        });
    }

    /** The Power Loader Charger (the old Joe pad) tops up a loader parked beside it, and leaves Joes alone. */
    @GameTest(template = "colony_outage_empty")
    public static void loaderChargerChargesLoadersOnly(GameTestHelper test) {
        floor(test);
        test.setBlock(POD, ModBlocks.POWER_LOADER_CHARGER.get());
        var pad = (JoeChargerBlockEntity)test.getBlockEntity(POD);
        pad.energyFor().receiveEnergy(9_000, false);
        var loader = org.avp.registry.ModEntities.POWER_LOADER.get().create(test.getLevel());
        var at = test.absolutePos(POD.south());
        loader.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        test.getLevel().addFreshEntity(loader);
        var joe = lowBatteryJoe(test, POD.north());
        joe.setNoAi(true);
        int joeBefore = battery(joe);
        test.runAtTickTime(40, () -> {
            test.assertTrue(loader.charge() > 5_000, "The loader charger did not charge a parked Power Loader; charge=" + loader.charge());
            test.assertTrue(battery(joe) <= joeBefore, "The loader charger charged a Working Joe");
            test.succeed();
        });
    }

    private static boolean occupied(GameTestHelper test) {
        return test.getBlockState(POD).getValue(JoeServicePodBlock.OCCUPIED);
    }

    private static void floor(GameTestHelper test) {
        for (int x = 0; x <= 11; x++) {
            for (int z = 0; z <= 7; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
    }

    private static WorkingJoeEntity lowBatteryJoe(GameTestHelper test, BlockPos start) {
        return spawnJoe(test, start, 14);
    }

    private static WorkingJoeEntity spawnJoe(GameTestHelper test, BlockPos start, int percent) {
        var joe = ModEntities.WORKING_JOE.get().create(test.getLevel());
        test.assertTrue(joe != null, "Could not create a Working Joe");
        joe.setPos(Vec3.atBottomCenterOf(test.absolutePos(start)));
        var save = joe.pack();
        save.putInt("Charge", joe.maxCharge() * percent / 100);
        joe.unpack(save);
        test.assertTrue(test.getLevel().addFreshEntity(joe), "Could not spawn a Working Joe");
        return joe;
    }

    private static int battery(WorkingJoeEntity joe) {
        return joe.pack().getInt("Charge");
    }
}
