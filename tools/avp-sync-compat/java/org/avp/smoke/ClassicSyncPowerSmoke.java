package org.avp.smoke;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.block.entity.PowerMachineBlockEntity;
import org.avp.registry.ModBlocks;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class ClassicSyncPowerSmoke {
    @GameTest(template = "colony_outage_empty", timeoutTicks = 420)
    public static void avpLowVoltageFeedsClassicSyncAndAe2(GameTestHelper test) {
        BlockPos source = new BlockPos(5, 1, 3);
        BlockPos constructor = source.west(2);
        BlockPos acceptor = source.east(2);
        BlockPos aeCell = acceptor.east();
        BlockPos aeSource = acceptor.south(2);
        var level = test.getLevel();
        for (int x = 2; x <= 9; x++) {
            test.setBlock(new BlockPos(x, 0, 3), Blocks.STONE);
        }
        var constructorState = block("neosync", "shell_constructor").defaultBlockState();
        test.setBlock(constructor, constructorState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
        test.setBlock(constructor.above(), constructorState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        test.setBlock(acceptor, block("ae2", "energy_acceptor"));
        test.setBlock(aeCell, block("ae2", "energy_cell"));
        test.setBlock(aeSource, ModBlocks.POWERCELL.get());
        test.setBlock(aeSource.north(), ModBlocks.POWERLINE.get());
        test.setBlock(source, ModBlocks.POWERCELL.get());
        test.setBlock(source.west(), ModBlocks.POWERLINE.get());

        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "SyncEngineer"));
        player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(40.0);
        player.setHealth(40.0F);
        BlockPos absolute = test.absolutePos(constructor);
        player.setPos(Vec3.atBottomCenterOf(test.absolutePos(constructor.north())));
        level.getBlockState(absolute).useWithoutItem(level, player,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false));
        var sink = level.getCapability(Capabilities.EnergyStorage.BLOCK, absolute, Direction.EAST);
        test.assertTrue(sink != null && sink.receiveEnergy(1, true) == 1,
                "NeoSync constructor did not accept a simulated FE input after starting a shell");
        test.runAtTickTime(40, () -> {
            test.assertTrue(sink.getEnergyStored() == 0 && aePower(test, aeCell) == 0.0,
                    "Unpowered control already shows stored energy");
            var aeInput = level.getCapability(Capabilities.EnergyStorage.BLOCK, test.absolutePos(acceptor), Direction.SOUTH);
            test.assertTrue(aeInput != null && aeInput.receiveEnergy(32, true) > 0,
                    "ME acceptor has no FE demand even with an Energy Cell attached");
            ((PowerMachineBlockEntity) test.getBlockEntity(source)).getEnergy().fill(160_000);
            ((PowerMachineBlockEntity) test.getBlockEntity(aeSource)).getEnergy().fill(25_000);
        });
        test.runAtTickTime(360, () -> {
            int syncFe = sink.getEnergyStored();
            double ae = aePower(test, aeCell);
            test.assertTrue(syncFe == 102_400 && sink.receiveEnergy(1, true) == 0 && ae > 0.0, "Expected completed shell at 102,400 FE and charged AE2 cell; Sync FE=" + syncFe + ", AE2 AE=" + ae);
            com.mojang.logging.LogUtils.getLogger().info("Classic Sync power evidence: constructor={} FE; AE2 cell={} AE", syncFe, ae);
            player.discard();
            test.succeed();
        });
    }

    private static double aePower(GameTestHelper test, BlockPos pos) {
        return test.getBlockEntity(pos).saveWithoutMetadata(test.getLevel().registryAccess()).getDouble("internalCurrentPower");
    }

    private static net.minecraft.world.level.block.Block block(String mod, String name) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(mod, name)).orElseThrow();
    }
}
