package org.avp.entity.joe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.block.entity.PowerMachineBlockEntity;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModCreativeTabs;
import org.avp.registry.ModEntities;
import org.avp.registry.ModItems;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class JoeFabricationSmoke {
    @GameTest(template = "colony_outage_empty", timeoutTicks = 750)
    public static void constructorPrintsOneBoxAcrossPowerCut(GameTestHelper test) {
        var level = test.getLevel();
        var local = new BlockPos(4, 1, 4);
        var wire = local.east();
        var cell = wire.east();
        var pos = test.absolutePos(local);
        var lower = ModBlocks.JOE_FABRICATION.get().defaultBlockState();
        test.setBlock(local, lower);
        test.setBlock(local.above(), lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        test.setBlock(cell, ModBlocks.POWERCELL.get());
        var chamber = (JoeFabricationBlockEntity)test.getBlockEntity(local);
        var ports = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.WEST);
        var power = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, Direction.EAST);
        // a player shell's cost in FE (AvP Sync settings); the checks below need it to split into eighths
        int cost = JoeFabricationBlockEntity.feForNewJob();
        int eighth = cost / 8;
        test.assertTrue(cost % 8 == 0, "This test needs a shell cost divisible by 8 FE; got " + cost);
        test.assertTrue(ports != null && power != null, "Expected standard item and FE capabilities");
        test.assertTrue(level.getCapability(Capabilities.ItemHandler.BLOCK, pos.above(), Direction.WEST) == ports
                && level.getCapability(Capabilities.EnergyStorage.BLOCK, pos.above(), Direction.EAST) == power,
                "Both halves must share the same inventory and FE state");
        test.assertTrue(power.receiveEnergy(256, true) == 0, "An idle constructor accepted FE without a sample");
        var kit = new ItemStack(ModItems.JOE_FABRICATION_KIT.get(), 2);
        test.assertTrue(ports.insertItem(0, new ItemStack(Items.DIRT), false).is(Items.DIRT), "Constructor accepted a non-kit");
        test.assertTrue(ports.insertItem(0, kit, true).getCount() == 1 && !chamber.building(), "Simulation started a build");
        test.assertTrue(ports.insertItem(0, kit, false).getCount() == 1 && ports.extractItem(0, 1, false).isEmpty(),
                "Automation should stage exactly one sample and cannot take it out as a finished result");
        test.assertTrue(chamber.building(), "Inserting a kit must start construction without a manual click");
        test.assertTrue(ports.insertItem(0, kit, false).getCount() == 2 && ports.extractItem(1, 1, false).isEmpty(),
                "Constructor accepted another sample or provided an early result");
        var supply = ((PowerMachineBlockEntity)test.getBlockEntity(cell)).getEnergy();
        var restored = new JoeFabricationBlockEntity[1];
        test.runAtTickTime(25, () -> {
            test.assertTrue(chamber.progress() == 0, "Unpowered constructor advanced");
            supply.fill(eighth);
            test.setBlock(wire, ModBlocks.POWERLINE.get());
        });
        test.runAtTickTime(130, () -> {
            test.assertTrue(chamber.progress() == 0.125F && power.getEnergyStored() == eighth && power.getMaxEnergyStored() == cost,
                    "One eighth of the shell cost should be one eighth of the build; progress=" + chamber.progress());
            test.setBlock(wire, Blocks.AIR);
            supply.fill(cost - eighth);
        });
        test.runAtTickTime(170, () -> {
            test.assertTrue(chamber.progress() == 0.125F, "Blocked powerline advanced the build");
            restored[0] = roundTrip(test, pos, chamber);
            test.assertTrue(restored[0].building() && restored[0].progress() == 0.125F,
                    "Loading a fresh block entity did not recover the reserved sample and progress");
            test.setBlock(wire, ModBlocks.POWERLINE.get());
        });
        test.runAtTickTime(605, () -> {
            test.assertTrue(!restored[0].building() && restored[0].progress() == 1 && restored[0].signal() == 15,
                    "Finished Joe should remain in the constructor until collected");
            test.assertTrue(test.getEntities(ModEntities.WORKING_JOE.get(), local, 4).isEmpty(),
                    "Processing should not spawn a live NPC");
            restored[0] = roundTrip(test, pos, restored[0]);
            var restoredPorts = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.WEST);
            test.assertTrue(restoredPorts.getStackInSlot(0).isEmpty() && restoredPorts.insertItem(0, kit, true).getCount() == 2,
                    "A finished output did not lock the constructor");
            test.assertTrue(ItemStack.matches(restoredPorts.extractItem(1, 2, true), new ItemStack(ModItems.WORKING_JOE.get()))
                    && ItemStack.matches(restoredPorts.extractItem(1, 2, false), new ItemStack(ModItems.WORKING_JOE.get())),
                    "Expected exactly one standard boxed Joe after output reload");
            test.assertTrue(restoredPorts.extractItem(1, 1, false).isEmpty() && restored[0].signal() == 0,
                    "Taking the result twice duplicated it or left stale progress");
            test.assertTrue(restoredPorts.insertItem(0, kit, false).getCount() == 1, "Constructor did not reset");
            level.destroyBlock(pos.above(), true);
            test.assertTrue(level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir(),
                    "Breaking the upper half left an orphan constructor");
            test.assertItemEntityCountIs(ModBlocks.JOE_FABRICATION_ITEM.get(), local, 3, 1);
            test.assertItemEntityCountIs(ModItems.JOE_FABRICATION_KIT.get(), local, 3, 1);
            com.mojang.logging.LogUtils.getLogger().info("JOE_FABRICATION: one kit, {} FE, outage pause, sample and result reload, one boxed Joe", cost);
            test.succeed();
        });
    }

    private static JoeFabricationBlockEntity roundTrip(GameTestHelper test, BlockPos pos, JoeFabricationBlockEntity old) {
        var level = test.getLevel();
        var tag = old.saveWithFullMetadata(level.registryAccess());
        var restored = (JoeFabricationBlockEntity)BlockEntity.loadStatic(pos, level.getBlockState(pos), tag, level.registryAccess());
        test.assertTrue(restored != null, "Saved constructor did not deserialize");
        level.removeBlockEntity(pos);
        level.setBlockEntity(restored);
        return restored;
    }

    @GameTest(template = "smoke_empty")
    public static void chamberIsCraftableAndListed(GameTestHelper test) {
        var id = ResourceLocation.fromNamespaceAndPath("avp", "seegson_fabrication_chamber");
        test.assertTrue(BuiltInRegistries.BLOCK.getOptional(id).isPresent(), "Seegson fabrication chamber is missing");
        test.assertTrue(test.getLevel().getRecipeManager().byKey(id).isPresent(), "The chamber recipe is missing");
        test.assertTrue(test.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("avp", "joe_fabrication_kit")).isPresent(),
                "The fabrication kit recipe is missing");
        CreativeModeTabs.tryRebuildTabContents(test.getLevel().enabledFeatures(), true, test.getLevel().registryAccess());
        test.assertTrue(ModCreativeTabs.MAIN.get().contains(ModBlocks.JOE_FABRICATION_ITEM.get().getDefaultInstance()),
                "The chamber is missing from the creative tab");
        test.succeed();
    }
}

