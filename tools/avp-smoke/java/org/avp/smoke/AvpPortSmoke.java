package org.avp.smoke;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.block.CryostasisTubeBlock;
import org.avp.block.PoweredBlock;
import org.avp.block.entity.PoweredBlockEntity;
import org.avp.config.AvpConfig;
import org.avp.entity.joe.JoeProgram;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModItems;
import org.avp.sync.ShellConstructorBlockEntity;
import org.avp.sync.ShellStorageBlockEntity;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class AvpPortSmoke {
    @GameTest(template = "smoke_empty")
    public static void shellMachinesPlaceBlockEntities(GameTestHelper test) {
        BlockPos constructor = new BlockPos(1, 1, 1);
        BlockPos storage = new BlockPos(3, 1, 1);
        test.setBlock(constructor, ModBlocks.SHELL_CONSTRUCTOR.get());
        test.setBlock(storage, ModBlocks.SHELL_STORAGE.get());
        test.assertTrue(test.getBlockEntity(constructor) instanceof ShellConstructorBlockEntity,
                "Shell Constructor did not create its registered block entity");
        test.assertTrue(test.getBlockEntity(storage) instanceof ShellStorageBlockEntity,
                "Shell Storage did not create its registered block entity");
        test.succeed();
    }

    @GameTest(template = "smoke_empty")
    public static void cryostasisDamageSignal(GameTestHelper test) {
        var level = test.getLevel();
        var localPos = new BlockPos(1, 1, 1);
        var pos = test.absolutePos(localPos);
        var block = (CryostasisTubeBlock) ModBlocks.CRYOSTASISTUBE.get();
        var intact = block.defaultBlockState().setValue(PoweredBlock.LIT, false);
        test.setBlock(localPos, intact);
        var comparatorPos = localPos.east();
        test.setBlock(comparatorPos.below(), Blocks.STONE);
        test.setBlock(comparatorPos, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
        test.assertTrue(intact.hasAnalogOutputSignal() && intact.getAnalogOutputSignal(level, pos) == 0,
                "Intact cryostasis tube must expose a zero output");

        var tube = (PoweredBlockEntity) test.getBlockEntity(localPos);
        int crackTick = AvpConfig.server(AvpConfig.SERVER.cryotubeThawTicks) / 2;
        tube.setThawTicks(crackTick - 1);
        block.poweredTick(level, pos, intact, tube);
        test.assertTrue(level.getBlockState(pos).getAnalogOutputSignal(level, pos) == 0,
                "An empty tube must not raise a thaw alarm");
        tube.setContents(new ItemStack(ModItems.CONTAINED_OVAMORPH.get()));
        tube.setThawTicks(crackTick - 1);
        block.poweredTick(level, pos, intact, tube);
        var cracked = level.getBlockState(pos);
        test.assertTrue(cracked.getAnalogOutputSignal(level, pos) == 7,
                "An occupied tube crossing the thaw threshold should signal a crack");
        test.assertTrue(cracked.setValue(PoweredBlock.LIT, true).getAnalogOutputSignal(level, pos) == 7,
                "Restoring power should not clear the damage alarm");
        test.assertTrue(cracked.setValue(PoweredBlock.DAMAGE, 2).getAnalogOutputSignal(level, pos) == 15,
                "A breached tube should expose its maximum damage signal");
        test.succeedWhen(() -> test.assertTrue(test.getBlockEntity(comparatorPos) instanceof ComparatorBlockEntity comparator
                        && comparator.getOutputSignal() == 7,
                "The adjacent comparator did not pick up the crack"));
    }


    @GameTest(template = "smoke_empty")
    public static void joeInteractParser(GameTestHelper test) {
        JoeProgram commands = JoeProgram.parse("interact animal\ninteract minecraft:cow minecraft:wheat 4", BlockPos.ZERO);
        test.assertTrue(commands.ok() && commands.body.size() == 2, "INTERACT did not parse: " + commands.errors);
        var defaults = commands.body.get(0);
        var explicit = commands.body.get(1);
        test.assertTrue(defaults.op == JoeProgram.Op.INTERACT && defaults.item == null && defaults.n == 8,
                "INTERACT default syntax changed");
        test.assertTrue(explicit.op == JoeProgram.Op.INTERACT && explicit.text.equals("minecraft:cow")
                        && explicit.item == Items.WHEAT && explicit.n == 4,
                "INTERACT did not bind entity, item and range");
        test.assertTrue(!JoeProgram.parse("interact", BlockPos.ZERO).ok(), "INTERACT accepted a missing target");
        test.succeed();
    }
}
