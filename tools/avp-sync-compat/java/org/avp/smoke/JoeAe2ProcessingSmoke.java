package org.avp.smoke;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.block.entity.PowerMachineBlockEntity;
import org.avp.entity.joe.JoeFabricationBlockEntity;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModEntities;
import org.avp.registry.ModItems;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class JoeAe2ProcessingSmoke {
    @GameTest(template = "colony_outage_empty", timeoutTicks = 760)
    public static void ae2PatternProducesOneBoxedWorkingJoe(GameTestHelper test) {
        var p = new BlockPos(2, 1, 3);
        var providerPos = p.east(5);
        var machine = providerPos.south();
        for (int x = 1; x <= 10; x++) {
            for (int z = 2; z <= 7; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        test.setBlock(p, ModBlocks.POWERCELL.get());
        test.setBlock(p.east(), ModBlocks.POWERLINE.get());
        String[] machines = {"energy_acceptor", "energy_cell", "drive", "pattern_provider", "1k_crafting_storage"};
        for (int i = 0; i < machines.length; i++) {
            test.setBlock(p.east(i + 2), BuiltInRegistries.BLOCK.getOptional(ae(machines[i])).orElseThrow());
        }
        test.setBlock(machine, ModBlocks.JOE_FABRICATION.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        test.setBlock(machine.above(), test.getBlockState(machine).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        test.setBlock(machine.south(), ModBlocks.POWERLINE.get());
        test.setBlock(machine.south(2), ModBlocks.POWERCELL.get());
        var drive = (DriveBlockEntity)test.getBlockEntity(p.east(4));
        var provider = (PatternProviderBlockEntity)test.getBlockEntity(providerPos);
        drive.getInternalInventory().setItemDirect(0,
                new ItemStack(BuiltInRegistries.ITEM.getOptional(ae("item_storage_cell_1k")).orElseThrow()));
        ((PowerMachineBlockEntity)test.getBlockEntity(p)).getEnergy().fill(150_000);
        var joePower = ((PowerMachineBlockEntity)test.getBlockEntity(machine.south(2))).getEnergy();
        joePower.fill(102_400);
        var in = AEItemKey.of(ModItems.JOE_FABRICATION_KIT.get());
        var out = AEItemKey.of(ModItems.WORKING_JOE.get());
        var player = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "SeegsonME"));
        var action = IActionSource.ofPlayer(player, provider);

        class Job {
            Future<ICraftingPlan> plan;
            ICraftingCPU cpu;
            boolean started;
            boolean sawPrinter;
        }
        var job = new Job();
        test.runAtTickTime(55, () -> {
            var grid = provider.getMainNode().getGrid();
            test.assertTrue(grid != null && grid.getEnergyService().isNetworkPowered(), "ME grid did not power up");
            var storage = grid.getStorageService().getInventory();
            test.assertTrue(storage.getAvailableStacks().get(out) == 0L, "ME already had a boxed Joe");
            test.assertTrue(storage.insert(in, 1, Actionable.MODULATE, action) == 1, "ME did not receive exactly one sample");
            var pattern = PatternDetailsHelper.encodeProcessingPattern(
                    List.of(new GenericStack(in, 1)), List.of(new GenericStack(out, 1)));
            test.assertTrue(!pattern.isEmpty(), "AE2 could not encode the Joe processing pattern");
            provider.getLogic().getPatternInv().setItemDirect(0, pattern);
        });
        test.runAtTickTime(90, () -> {
            var service = provider.getMainNode().getGrid().getCraftingService();
            test.assertTrue(!service.getCraftingFor(out).isEmpty(), "ME did not advertise boxed Joe autocrafting");
            job.plan = service.beginCraftingCalculation(test.getLevel(), new ICraftingSimulationRequester() {
                @Override public IActionSource getActionSource() { return action; }
                @Override public IGridNode getGridNode() { return provider.getMainNode().getNode(); }
            }, out, 1, CalculationStrategy.REPORT_MISSING_ITEMS);
        });
        for (int tick = 100; tick <= 700; tick += 5) {
            test.runAtTickTime(tick, () -> {
                if (job.plan == null || !job.plan.isDone()) return;
                var grid = provider.getMainNode().getGrid();
                if (!job.started) {
                    try {
                        var plan = job.plan.get();
                        test.assertTrue(!plan.simulation(), "ME could not plan a real Joe job");
                        var service = grid.getCraftingService();
                        job.cpu = service.getCpus().stream().findFirst().orElseThrow();
                        var submitted = service.submitJob(plan, null, job.cpu, true, action);
                        test.assertTrue(submitted.successful(), "ME rejected Joe crafting: " + submitted.errorCode());
                        job.started = true;
                    } catch (InterruptedException failure) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(failure);
                    } catch (ExecutionException failure) {
                        throw new IllegalStateException(failure);
                    }
                    return;
                }
                var constructor = (JoeFabricationBlockEntity)test.getBlockEntity(machine);
                if (constructor.progress() > 0 || joePower.getEnergyStored() < 102_400) job.sawPrinter = true;
                if (job.cpu.isBusy()) return;
                var actual = grid.getStorageService().getInventory().getAvailableStacks();
                test.assertTrue(job.sawPrinter && joePower.getEnergyStored() == 0, "AE2 bypassed the powered constructor");
                test.assertTrue(actual.get(out) == 1L && actual.get(in) == 0L && constructor.signal() == 0,
                        "ME did not consume one kit and receive one clean boxed Joe");
                test.assertTrue(test.getEntities(ModEntities.WORKING_JOE.get(), machine, 4).isEmpty(),
                        "AE2 processing spawned an NPC outside the inventory");
                com.mojang.logging.LogUtils.getLogger().info("JOE_AE2: real processing pattern returned one boxed Joe from one kit and 102400 FE");
                player.discard();
                test.succeed();
            });
        }
    }

    private static ResourceLocation ae(String name) { return ResourceLocation.fromNamespaceAndPath("ae2", name); }
}

