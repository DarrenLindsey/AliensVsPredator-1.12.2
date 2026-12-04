package org.avp.entity.joe;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.field.FieldProjectorBlock;
import org.avp.field.FieldProjectorBlockEntity;
import org.avp.field.FieldShape;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModEntities;

/** The JOE-SCRIPT "field" statements and the field() and fieldpower() built-ins (docs/specs/CONTAINMENT-FIELD-V1.md). */
@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class JoeFieldScriptSmoke {
    private static final BlockPos PROJECTOR = new BlockPos(5, 1, 6);
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-00000000f1e2");

    @GameTest(template = "colony_outage_empty", timeoutTicks = 200)
    public static void fieldScriptStatements(GameTestHelper test) {
        for (int x = 0; x <= 11; x++) {
            for (int z = 0; z <= 7; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        test.setBlock(PROJECTOR, ModBlocks.FIELD_PROJECTOR.get().defaultBlockState().setValue(FieldProjectorBlock.FACING, test.getTestRotation().rotate(Direction.NORTH)));
        var be = (FieldProjectorBlockEntity) test.getBlockEntity(PROJECTOR);
        be.setOwner(OWNER);
        var in = be.energyFor();
        for (int i = 0; i < 100 && in.receiveEnergy(150_000, false) > 0; i++) {
        }
        var p = test.absolutePos(PROJECTOR);
        String at = p.getX() + " " + p.getY() + " " + p.getZ();
        String args = p.getX() + "," + p.getY() + "," + p.getZ();
        WorkingJoeEntity joe = ModEntities.WORKING_JOE.get().create(test.getLevel());
        joe.setOwner(OWNER);
        var jp = test.absolutePos(PROJECTOR.south());
        joe.moveTo(jp.getX() + 0.5, jp.getY(), jp.getZ() + 0.5);
        test.getLevel().addFreshEntity(joe);
        var errors = joe.loadProgram(String.join("\n",
                "field " + at + " shape wall 3 2",
                "field " + at + " on",
                "wait 4",
                "set up = field(" + args + ")",
                "set power = fieldpower(" + args + ")",
                "stop"), null);
        test.assertTrue(errors.isEmpty(), "The field statements were rejected: " + errors);
        test.succeedWhen(() -> {
            test.assertTrue("program finished".equals(joe.currentActivity()), "The program did not finish: " + joe.currentActivity());
            test.assertTrue(joe.vars.get("up") instanceof Number n && n.doubleValue() == 1, "field(...) did not report the field up: " + joe.vars);
            test.assertTrue(joe.vars.get("power") instanceof Number n && n.doubleValue() > 0, "fieldpower(...) gave nothing: " + joe.vars);
            int up = 0;
            for (BlockPos f : be.shapePositions()) if (test.getLevel().getBlockState(f).is(ModBlocks.CONTAINMENT_FIELD.get())) up++;
            test.assertTrue(be.shape() == FieldShape.WALL && be.total() == 6 && up == 6, "The scripted 3 x 2 wall did not rise: total="
                    + be.total() + ", placed=" + up);
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 60)
    public static void strangersJoeCannotRunTheProjector(GameTestHelper test) {
        test.setBlock(PROJECTOR, ModBlocks.FIELD_PROJECTOR.get().defaultBlockState().setValue(FieldProjectorBlock.FACING, test.getTestRotation().rotate(Direction.NORTH)));
        var be = (FieldProjectorBlockEntity) test.getBlockEntity(PROJECTOR);
        be.setOwner(OWNER);
        test.assertTrue(be.scriptCommand(UUID.randomUUID(), "on", 0, 0, 0) != null, "A stranger's Joe switched the projector on");
        test.assertTrue(be.mode() == FieldProjectorBlockEntity.MODE_OFF, "The projector changed mode for a stranger");
        test.succeed();
    }
}
