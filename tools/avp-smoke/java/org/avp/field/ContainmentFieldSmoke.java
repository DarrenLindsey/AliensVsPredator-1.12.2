package org.avp.field;

import java.util.Set;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.block.entity.PowerMachineBlockEntity;
import org.avp.config.AvpConfig;
import org.avp.entity.xenomorph.XenoBrain;
import org.avp.registry.ModArmor;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModEntities;

/**
 * The Containment Field (ADR 0012, docs/specs/CONTAINMENT-FIELD-V1.md): it rises only with power, costs power to
 * keep up and to hit, drops when its feeder is cut, lets its owner's people through, and cleans up after itself.
 */
@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class ContainmentFieldSmoke {
    /** The projector faces north; a 5 x 3 wall with offset 1 stands 2 blocks north of it (z = 4), x 3..7, y 1..3. */
    private static final BlockPos PROJECTOR = new BlockPos(5, 1, 6);
    private static final BlockPos FEEDER = PROJECTOR.east();
    private static final BlockPos CELL = FEEDER.east();
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-00000000f1e1");

    private static void floor(GameTestHelper test) {
        for (int x = 0; x <= 11; x++) {
            for (int z = 0; z <= 7; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
    }

    private static FieldProjectorBlockEntity projector(GameTestHelper test) {
        floor(test);
        test.setBlock(PROJECTOR, ModBlocks.FIELD_PROJECTOR.get().defaultBlockState().setValue(FieldProjectorBlock.FACING, test.getTestRotation().rotate(Direction.NORTH)));
        var be = (FieldProjectorBlockEntity) test.getBlockEntity(PROJECTOR);
        be.setOwner(OWNER);
        test.assertTrue(be.scriptCommand(OWNER, "wall", 5, 3, 1) == null, "The owner could not set the wall");
        return be;
    }

    private static void charge(FieldProjectorBlockEntity be, int fe) {
        var in = be.energyFor();
        while (fe > 0) {
            int got = in.receiveEnergy(fe, false);
            if (got <= 0) break;
            fe -= got;
        }
    }

    private static void on(GameTestHelper test, FieldProjectorBlockEntity be) {
        test.assertTrue(be.scriptCommand(OWNER, "on", 0, 0, 0) == null, "The owner could not switch the projector on");
    }

    /** The wall's world positions (GameTestHelper.relativePos is unreliable here, so these stay absolute). */
    private static Set<BlockPos> wall(GameTestHelper test, FieldProjectorBlockEntity be) {
        return be.shapePositions();
    }

    private static int fieldBlocks(GameTestHelper test, Set<BlockPos> positions) {
        int n = 0;
        for (BlockPos p : positions) if (test.getLevel().getBlockState(p).is(ModBlocks.CONTAINMENT_FIELD.get())) n++;
        return n;
    }

    private static FieldProjectorBlockEntity raised(GameTestHelper test) {
        var be = projector(test);
        charge(be, 150_000);
        on(test, be);
        return be;
    }

    // ------------------------------------------------------------------ power

    @GameTest(template = "colony_outage_empty", timeoutTicks = 100)
    public static void noPowerNoField(GameTestHelper test) {
        var be = projector(test);
        on(test, be);
        var wall = wall(test, be);
        test.runAtTickTime(80, () -> {
            test.assertTrue(!be.isUp() && fieldBlocks(test, wall) == 0, "An unpowered projector raised a field");
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 100)
    public static void poweredWallRises(GameTestHelper test) {
        var be = raised(test);
        var wall = wall(test, be);
        test.assertTrue(wall.size() == 15, "A 5 x 3 wall should be 15 blocks, was " + wall.size());
        test.assertTrue(wall.contains(test.absolutePos(new BlockPos(3, 1, 4))) && wall.contains(test.absolutePos(new BlockPos(7, 3, 4))), "The wall is not where expected: " + wall);
        int before = be.stored();
        // ceil(15 / fieldBlocksPerTick) + 41 ticks at most
        int deadline = (int) Math.ceil(15.0 / AvpConfig.server(AvpConfig.SERVER.fieldBlocksPerTick)) + 41;
        test.runAtTickTime(deadline, () -> {
            test.assertTrue(be.isUp() && fieldBlocks(test, wall) == 15, "The wall did not fully rise in " + deadline + " ticks: "
                    + fieldBlocks(test, wall) + "/15");
            test.assertTrue(be.stored() < before, "Raising the wall cost no power");
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 260)
    public static void upkeepDrainsAndCutDropsField(GameTestHelper test) {
        var be = projector(test);
        test.setBlock(FEEDER, ModBlocks.POWERLINE.get());
        test.setBlock(CELL, ModBlocks.POWERCELL.get());
        ((PowerMachineBlockEntity) test.getBlockEntity(CELL)).getEnergy().fill(300_000);
        on(test, be);
        var wall = wall(test, be);
        test.runAtTickTime(80, () -> {
            test.assertTrue(be.isUp() && fieldBlocks(test, wall) == 15, "The fed projector did not raise its wall");
            test.setBlock(FEEDER, Blocks.AIR);
            // leave a little in the buffer: 15 blocks of upkeep run it out within a few seconds
            be.drain(be.stored() - 3 * 15 * AvpConfig.server(AvpConfig.SERVER.fieldBlockCost));
        });
        test.runAtTickTime(200, () -> {
            test.assertTrue(!be.isUp() && be.stored() == 0, "The cut-off projector kept its field: up=" + be.isUp() + ", FE=" + be.stored());
            test.assertTrue(fieldBlocks(test, wall) == 0, "Field blocks were left behind: " + fieldBlocks(test, wall));
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 200)
    public static void restoredFeederRaisesAgain(GameTestHelper test) {
        var be = projector(test);
        test.setBlock(CELL, ModBlocks.POWERCELL.get());
        ((PowerMachineBlockEntity) test.getBlockEntity(CELL)).getEnergy().fill(300_000);
        on(test, be);
        var wall = wall(test, be);
        test.runAtTickTime(50, () -> {
            test.assertTrue(!be.isUp(), "The field rose with no feeder");
            test.setBlock(FEEDER, ModBlocks.POWERLINE.get());
        });
        test.runAtTickTime(170, () -> {
            test.assertTrue(be.isUp() && fieldBlocks(test, wall) == 15, "Restoring the feeder did not raise the field: "
                    + fieldBlocks(test, wall) + "/15, FE=" + be.stored());
            test.succeed();
        });
    }

    // ------------------------------------------------------------------ damage costs power

    @GameTest(template = "colony_outage_empty", timeoutTicks = 160)
    public static void brokenBlockReturnsAndCostsPower(GameTestHelper test) {
        var be = raised(test);
        var wall = wall(test, be);
        var hole = new BlockPos(5, 2, 4);
        int[] before = {0};
        test.runAtTickTime(60, () -> {
            test.assertTrue(fieldBlocks(test, wall) == 15, "The wall was not up");
            before[0] = be.stored();
            test.setBlock(hole, Blocks.AIR);
        });
        test.runAtTickTime(110, () -> {
            test.assertTrue(test.getBlockState(hole).is(ModBlocks.CONTAINMENT_FIELD.get()), "The removed field block did not come back");
            int cost = AvpConfig.server(AvpConfig.SERVER.fieldBlockCost) * AvpConfig.server(AvpConfig.SERVER.fieldRaiseMultiplier);
            test.assertTrue(be.stored() <= before[0] - cost, "Putting the block back cost nothing: " + before[0] + " -> " + be.stored());
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 120)
    public static void explosionCostsPowerNotBlocks(GameTestHelper test) {
        var be = raised(test);
        var wall = wall(test, be);
        test.runAtTickTime(60, () -> {
            test.assertTrue(fieldBlocks(test, wall) == 15, "The wall was not up");
            int before = be.stored();
            // on the far side of the wall, away from the projector
            var at = test.absolutePos(new BlockPos(5, 2, 2));
            test.getLevel().explode(null, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 3.0F, Level.ExplosionInteraction.TNT);
            test.assertTrue(fieldBlocks(test, wall) == 15, "The explosion broke field blocks: " + fieldBlocks(test, wall) + "/15");
            test.assertTrue(be.stored() <= before - AvpConfig.server(AvpConfig.SERVER.fieldExplosionCost),
                    "The explosion cost no power: " + before + " -> " + be.stored());
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 120)
    public static void acidDrainsProjector(GameTestHelper test) {
        var be = raised(test);
        var target = new BlockPos(5, 1, 4);
        var xeno = ModEntities.BUILDER_DRONE.get().create(test.getLevel());
        var at = test.absolutePos(new BlockPos(5, 1, 2));
        xeno.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        xeno.setNoAi(true);
        test.getLevel().addFreshEntity(xeno);
        test.runAtTickTime(60, () -> {
            int before = be.stored();
            XenoBrain.melt(test.getLevel(), test.absolutePos(target), 3.0F, xeno);
            test.assertTrue(test.getBlockState(target).is(ModBlocks.CONTAINMENT_FIELD.get()), "Acid melted the field block");
            test.assertTrue(be.stored() <= before - 3 * AvpConfig.server(AvpConfig.SERVER.fieldAcidCost),
                    "Acid did not drain the projector: " + before + " -> " + be.stored());
            test.succeed();
        });
    }

    // ------------------------------------------------------------------ access and clean-up

    @GameTest(template = "colony_outage_empty", timeoutTicks = 120)
    public static void ownerJoePassesStrangerBlocked(GameTestHelper test) {
        var be = raised(test);
        var block = new BlockPos(5, 1, 4);
        var joe = ModEntities.WORKING_JOE.get().create(test.getLevel());
        joe.setOwner(OWNER);
        var jp = test.absolutePos(new BlockPos(5, 1, 5));
        joe.moveTo(jp.getX() + 0.5, jp.getY(), jp.getZ() + 0.5);
        joe.setNoAi(true);
        test.getLevel().addFreshEntity(joe);
        var stranger = FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "field_stranger"));
        var zombie = EntityType.ZOMBIE.create(test.getLevel());
        var zp = test.absolutePos(new BlockPos(5, 1, 3));
        zombie.moveTo(zp.getX() + 0.5, zp.getY(), zp.getZ() + 0.5);
        zombie.setNoAi(true);
        test.getLevel().addFreshEntity(zombie);
        test.runAtTickTime(60, () -> {
            var level = test.getLevel();
            var pos = test.absolutePos(block);
            var state = level.getBlockState(pos);
            test.assertTrue(state.is(ModBlocks.CONTAINMENT_FIELD.get()), "The wall was not up");
            test.assertTrue(state.getCollisionShape(level, pos, CollisionContext.of(joe)).isEmpty(), "The owner's Joe was blocked");
            test.assertTrue(!state.getCollisionShape(level, pos, CollisionContext.of(stranger)).isEmpty(), "A stranger could walk through");
            test.assertTrue(!state.getCollisionShape(level, pos, CollisionContext.of(zombie)).isEmpty(), "A zombie could walk through");
            float health = zombie.getHealth();
            int before = be.stored();
            state.entityInside(level, pos, zombie);
            state.entityInside(level, pos, joe);
            test.assertTrue(zombie.getHealth() < health, "The shock field did not hurt a zombie");
            test.assertTrue(be.stored() < before, "Shocking cost no power");
            test.assertTrue(joe.getHealth() == joe.getMaxHealth(), "The shock field hurt the owner's Joe");
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 40)
    public static void orphanFieldClearsAfterReload(GameTestHelper test) {
        floor(test);
        // a field block with no claim, as if its projector's data were lost
        var orphan = new BlockPos(4, 1, 4);
        test.setBlock(orphan, ModBlocks.CONTAINMENT_FIELD.get());
        var pos = test.absolutePos(orphan);
        var state = test.getLevel().getBlockState(pos);
        state.randomTick(test.getLevel(), pos, test.getLevel().getRandom());
        test.assertTrue(test.getBlockState(orphan).isAir(), "An orphaned field block did not remove itself");
        test.succeed();
    }

    // ------------------------------------------------------------------ solid to the owner, boots, doorways

    private static net.minecraft.server.level.ServerPlayer owner(GameTestHelper test, BlockPos local, float yaw) {
        var player = FakePlayerFactory.get(test.getLevel(), new GameProfile(OWNER, "field_owner"));
        var at = test.absolutePos(local);
        player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        return player;
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 100)
    public static void solidToOwnerSettingBlocksTheOwner(GameTestHelper test) {
        var be = raised(test);
        test.runAtTickTime(60, () -> {
            // the fake owner is shared between parallel tests, so place it just before use
            var player = owner(test, new BlockPos(5, 1, 5), 180);
            var level = test.getLevel();
            var pos = test.absolutePos(new BlockPos(5, 1, 4));
            var state = level.getBlockState(pos);
            test.assertTrue(state.getCollisionShape(level, pos, CollisionContext.of(player)).isEmpty(), "The owner was blocked with the setting off");
            be.button(player, 13);
            test.assertTrue(be.solidToTrusted(), "The SOLID button did not switch the setting on");
            test.assertTrue(!state.getCollisionShape(level, pos, CollisionContext.of(player)).isEmpty(), "The owner walked through a solid-to-owner field");
            test.assertTrue(be.isUp() && fieldBlocks(test, wall(test, be)) == 15, "Switching SOLID took the field down");
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 100)
    public static void fieldBootsStandOnTop(GameTestHelper test) {
        var be = raised(test);
        // standing on top of the wall (y = 4 is the top of the 3-high wall's last row at y = 3)
        test.runAtTickTime(60, () -> {
            var player = owner(test, new BlockPos(5, 4, 4), 180);
            var level = test.getLevel();
            var pos = test.absolutePos(new BlockPos(5, 3, 4));
            var state = level.getBlockState(pos);
            test.assertTrue(state.getCollisionShape(level, pos, CollisionContext.of(player)).isEmpty(), "The owner stood on the field without boots");
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModArmor.FIELD_BOOTS.get()));
            test.assertTrue(!state.getCollisionShape(level, pos, CollisionContext.of(player)).isEmpty(), "Field boots did not hold the owner up");
            var below = owner(test, new BlockPos(5, 1, 5), 180); // the same fake player, moved below
            below.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModArmor.FIELD_BOOTS.get()));
            var side = test.absolutePos(new BlockPos(5, 1, 4));
            test.assertTrue(level.getBlockState(side).getCollisionShape(level, side, CollisionContext.of(below)).isEmpty(),
                    "Field boots blocked the owner walking into the side of the field");
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 160)
    public static void threePunchesOpenADoorwayForTwoSeconds(GameTestHelper test) {
        var be = raised(test);
        var hit = test.absolutePos(new BlockPos(5, 1, 4));
        test.runAtTickTime(60, () -> {
            var player = owner(test, new BlockPos(5, 1, 5), 180);
            be.button(player, 13); // solid to the owner
            var level = test.getLevel();
            var state = level.getBlockState(hit);
            state.attack(level, hit, player);
            state.attack(level, hit, player);
            test.assertTrue(level.getBlockState(hit).is(ModBlocks.CONTAINMENT_FIELD.get()), "Two punches opened the field");
            int before = be.stored();
            state.attack(level, hit, player);
            int open = 0;
            for (BlockPos p : wall(test, be)) if (be.isHole(p) && level.getBlockState(p).isAir()) open++;
            test.assertTrue(open == 4 && level.getBlockState(hit).isAir(), "Three punches should open a 2 x 2 doorway; open=" + open);
            test.assertTrue(be.stored() == before, "Opening the doorway cost power");
        });
        test.runAtTickTime(90, () -> test.assertTrue(test.getLevel().getBlockState(hit).isAir(), "The doorway closed too soon"));
        test.runAtTickTime(130, () -> {
            test.assertTrue(fieldBlocks(test, wall(test, be)) == 15, "The doorway did not close after 2 seconds: "
                    + fieldBlocks(test, wall(test, be)) + "/15");
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 100)
    public static void strangersPunchesOpenNothing(GameTestHelper test) {
        var be = raised(test);
        var stranger = FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "field_puncher"));
        var hit = test.absolutePos(new BlockPos(5, 1, 4));
        test.runAtTickTime(60, () -> {
            var level = test.getLevel();
            for (int i = 0; i < 5; i++) level.getBlockState(hit).attack(level, hit, stranger);
            test.assertTrue(fieldBlocks(test, wall(test, be)) == 15, "A stranger punched a hole in the field");
            test.succeed();
        });
    }
}
