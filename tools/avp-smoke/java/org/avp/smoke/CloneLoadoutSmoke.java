package org.avp.cloning;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.registry.ModBlocks;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class CloneLoadoutSmoke {
    private static final BlockPos A = new BlockPos(3, 1, 3);
    private static final BlockPos VAT = new BlockPos(8, 1, 3);
    private static final BlockPos B = VAT.east();

    @GameTest(template = "colony_outage_empty", timeoutTicks = 750)
    public static void poweredGrowthAndIndependentLiveLoadouts(GameTestHelper test) {
        var level = test.getLevel();
        for (int x = 0; x < 13; x++) {
            for (int z = 0; z < 7; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        test.setBlock(A, ModBlocks.SHELL_STORAGE_POD.get());
        test.setBlock(B, ModBlocks.SHELL_STORAGE_POD.get());
        test.setBlock(VAT, ModBlocks.CLONE_VAT.get());
        var vat = (CloneMachineBlockEntity) test.getBlockEntity(VAT);
        var podA = (CloneMachineBlockEntity) test.getBlockEntity(A);
        var podB = (CloneMachineBlockEntity) test.getBlockEntity(B);
        // Exercise server inventory and pod behavior without a modded client handshake.
        // NeoForge's FakePlayer drops teleport packets, so apply only the server position.
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "CloneEngineer")) {
            @Override
            public void teleportTo(double x, double y, double z) {
                setPos(x, y, z);
            }
        };
        player.setPos(Vec3.atBottomCenterOf(test.absolutePos(A.north())));
        player.getInventory().setItem(4, marked("Original", 7));
        player.getInventory().setItem(40, new ItemStack(Items.SHIELD));
        player.getInventory().selected = 4;
        var original = player.getInventory().save(new net.minecraft.nbt.ListTag());
        ItemStack biomass = new ItemStack(Items.SLIME_BALL);
        vat.startGrowth(player, biomass);
        test.assertTrue(biomass.isEmpty(), "Starting a shell should consume one biomass");

        test.runAtTickTime(30, () -> {
            var stalled = podB.saveWithoutMetadata(level.registryAccess());
            test.assertTrue(stalled.getInt("Remaining") == 600 && !stalled.contains("Body"),
                    "Unpowered growth progressed");
            test.assertTrue(vat.energyFor().receiveEnergy(12_000, false) == 12_000, "Vat did not accept FE");
        });
        test.runAtTickTime(640, () -> {
            test.assertTrue(vat.energyFor().getEnergyStored() == 0 && podB.saveWithoutMetadata(level.registryAccess()).contains("Body"),
                    "Shell did not finish on 600 powered ticks");
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos side = B.relative(direction);
                if (!side.equals(VAT)) test.setBlock(side, Blocks.STONE);
            }
            var beforeA = podA.saveWithoutMetadata(level.registryAccess());
            var beforeB = podB.saveWithoutMetadata(level.registryAccess());
            Vec3 previousPosition = player.position();
            int blocked = CloneMachineBlockEntity.switchBody(player, test.absolutePos(A), test.absolutePos(B));
            test.assertTrue(blocked == 0 && player.position().equals(previousPosition)
                            && player.getInventory().save(new net.minecraft.nbt.ListTag()).equals(original)
                            && podA.saveWithoutMetadata(level.registryAccess()).equals(beforeA)
                            && podB.saveWithoutMetadata(level.registryAccess()).equals(beforeB),
                    "A blocked transfer changed pod or player state");

            test.setBlock(B.north(), Blocks.AIR);
            move(test, player, A, B);
            test.assertTrue(player.getInventory().isEmpty(), "The newly grown shell inherited the original inventory");
            player.getInventory().setItem(4, marked("Shell", 3));
            player.getInventory().setItem(40, new ItemStack(Items.TORCH, 6));
            player.getInventory().selected = 2;
            var shell = player.getInventory().save(new net.minecraft.nbt.ListTag());

            move(test, player, B, A);
            test.assertTrue(player.getInventory().selected == 4
                            && player.getInventory().save(new net.minecraft.nbt.ListTag()).equals(original),
                    "Original body did not restore exact named stacks, slots and loadout");
            move(test, player, A, B);
            test.assertTrue(player.getInventory().selected == 2
                            && player.getInventory().save(new net.minecraft.nbt.ListTag()).equals(shell),
                    "Shell lost its own loadout or mixed it with the original");
            test.assertTrue(!podB.saveWithoutMetadata(level.registryAccess()).contains("Body"),
                    "The occupied player body also remained duplicated in the destination pod");
            player.discard();
            test.succeed();
        });
    }

    private static ItemStack marked(String name, int count) {
        ItemStack item = new ItemStack(Items.IRON_INGOT, count);
        item.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return item;
    }

    private static void move(GameTestHelper test, ServerPlayer player, BlockPos from, BlockPos to) {
        test.assertTrue(CloneMachineBlockEntity.switchBody(player, test.absolutePos(from), test.absolutePos(to)) == 1,
                "Could not transfer from " + from + " to " + to);
        test.assertTrue(player.blockPosition().distManhattan(test.absolutePos(to)) == 1,
                "Player did not arrive at the target pod");
    }
}
