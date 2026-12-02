package org.avp.cloning;

import com.mojang.authlib.GameProfile;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.entity.xenomorph.lab.XenoLab;
import org.avp.registry.ModBlocks;
import org.avp.registry.ModEntities;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class CloneRecoverySmoke {
    private static final BlockPos NEAR = new BlockPos(3, 1, 3);
    private static final BlockPos FAR = new BlockPos(9, 1, 3);
    private static final BlockPos GROWTH = new BlockPos(9, 1, 5);
    private static final BlockPos DEATH = NEAR.north(2);
    private static final BlockPos NORMAL_SPAWN = new BlockPos(1, 1, 1);

    @GameTest(template = "colony_outage_empty", timeoutTicks = 680)
    public static void cloneRecoveryWithoutKeepInventory(GameTestHelper test) {
        checkRecovery(test, false);
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 680)
    public static void cloneRecoveryWithKeepInventory(GameTestHelper test) {
        checkRecovery(test, true);
    }

    private static void checkRecovery(GameTestHelper test, boolean keepInventory) {
        var level = test.getLevel();
        for (int x = 0; x < 13; x++) {
            for (int z = 0; z < 7; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        test.setBlock(NEAR, ModBlocks.SHELL_STORAGE_POD.get());
        var profile = new GameProfile(UUID.randomUUID(), "RecoveryEngineer");
        var oldPlayer = new RecoveryPlayer(level, profile);
        oldPlayer.setPos(Vec3.atBottomCenterOf(test.absolutePos(NEAR.north())));
        grow(test, oldPlayer, FAR, XenoLab.sample(ModEntities.DRONE.get()));
        grow(test, oldPlayer, GROWTH, new ItemStack(Items.SLIME_BALL));

        test.runAtTickTime(630, () -> {
            oldPlayer.getInventory().setItem(4, new ItemStack(Items.GOLD_INGOT, 5));
            oldPlayer.getInventory().selected = 4;
            oldPlayer.giveExperiencePoints(12);
            var nearLoadout = oldPlayer.getInventory().save(new ListTag());
            switchBody(test, oldPlayer, NEAR, FAR);
            test.assertTrue(oldPlayer.getAttributeValue(Attributes.ARMOR) == 2.0,
                    "A DNA-grown shell did not grant its two armor points");
            oldPlayer.setPos(Vec3.atBottomCenterOf(test.absolutePos(FAR.north())));
            for (int slot = 0; slot < 36; slot++) {
                oldPlayer.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            oldPlayer.getInventory().setItem(6, new ItemStack(Items.IRON_INGOT, 63));
            oldPlayer.getInventory().selected = 2;
            oldPlayer.giveExperiencePoints(23);
            switchBody(test, oldPlayer, FAR, GROWTH);
            test.assertTrue(oldPlayer.getAttributeValue(Attributes.ARMOR) == 0.0,
                    "A chitin bonus leaked from the reinforced shell into an ordinary body");

            oldPlayer.getInventory().setItem(6, new ItemStack(Items.IRON_INGOT, 4));
            oldPlayer.getInventory().setItem(40, new ItemStack(Items.SHIELD));
            oldPlayer.giveExperiencePoints(37);
            var respawned = new RecoveryPlayer(level, profile);
            Vec3 normalSpawn = Vec3.atBottomCenterOf(test.absolutePos(NORMAL_SPAWN));
            respawned.setPos(normalSpawn);
            var rule = level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
            boolean previous = rule.get();
            try {
                rule.set(keepInventory, level.getServer());
                // Invoke vanilla's player replacement step; not a connected client's death/respawn event.
                respawned.restoreFrom(oldPlayer, false);
            } finally {
                rule.set(previous, level.getServer());
            }
            test.assertTrue(keepInventory
                            ? respawned.getInventory().getItem(6).getCount() == 4 && respawned.totalExperience == 37
                            : respawned.getInventory().isEmpty() && respawned.totalExperience == 0,
                    "Vanilla post-death inventory/XP did not match keepInventory");

            seal(test, NEAR);
            seal(test, FAR);
            var nearBefore = pod(test, NEAR).saveWithoutMetadata(level.registryAccess());
            var farBefore = pod(test, FAR).saveWithoutMetadata(level.registryAccess());
            var respawnBefore = respawned.getInventory().save(new ListTag());
            int xpBefore = respawned.totalExperience;
            test.assertTrue(!recover(test, respawned) && respawned.position().equals(normalSpawn)
                            && respawned.getInventory().save(new ListTag()).equals(respawnBefore)
                            && respawned.totalExperience == xpBefore
                            && pod(test, NEAR).saveWithoutMetadata(level.registryAccess()).equals(nearBefore)
                            && pod(test, FAR).saveWithoutMetadata(level.registryAccess()).equals(farBefore),
                    "With no eligible shell, normal respawn and stored bodies must remain unchanged");

            test.setBlock(FAR.north(), Blocks.AIR);
            BlockPos chosen = FAR;
            if (!keepInventory) {
                test.setBlock(NEAR.north(), Blocks.AIR);
                chosen = NEAR;
            }
            test.assertTrue(recover(test, respawned)
                            && respawned.blockPosition().equals(test.absolutePos(chosen.north())),
                    "Recovery did not use the nearest shell with a safe exit");
            var directory = CloneDirectory.get(level).pods(profile.getId());
            test.assertTrue(!pod(test, chosen).saveWithoutMetadata(level.registryAccess()).contains("Body")
                            && !directory.contains(test.absolutePos(chosen)) && directory.size() == 1,
                    "The recovered body was not removed from both the pod and index exactly once");
            var drops = level.getEntitiesOfClass(ItemEntity.class, respawned.getBoundingBox().inflate(2));
            if (keepInventory) {
                test.assertTrue(pod(test, NEAR).saveWithoutMetadata(level.registryAccess()).equals(nearBefore),
                        "Recovery changed the blocked closer shell");
                for (int slot = 0; slot < 36; slot++) {
                    ItemStack stack = respawned.getInventory().getItem(slot);
                    test.assertTrue(stack.is(slot == 6 ? Items.IRON_INGOT : Items.COBBLESTONE) && stack.getCount() == 64,
                            "Retained items overwrote shell gear or failed to complete the partial stack");
                }
                test.assertTrue(respawned.getInventory().getItem(40).is(Items.SHIELD)
                                && respawned.getInventory().selected == 2 && respawned.totalExperience == 60
                                && respawned.getAttributeValue(Attributes.ARMOR) == 2.0,
                        "Recovery did not preserve the retained offhand/XP and the shell's selected slot/chitin");
                test.assertTrue(drops.size() == 1 && drops.getFirst().getItem().is(Items.IRON_INGOT)
                                && drops.getFirst().getItem().getCount() == 3,
                        "Overflow was lost, duplicated, or dropped away from the recovery exit");
            } else {
                test.assertTrue(pod(test, FAR).saveWithoutMetadata(level.registryAccess()).equals(farBefore),
                        "Picking the closest shell changed the farther one");
                test.assertTrue(respawned.getInventory().save(new ListTag()).equals(nearLoadout)
                                && respawned.getInventory().selected == 4 && respawned.totalExperience == 12
                                && respawned.getAttributeValue(Attributes.ARMOR) == 0.0 && drops.isEmpty(),
                        "Recovery did not restore only the shell's original gear/XP with keepInventory off");
            }
            oldPlayer.discard();
            respawned.discard();
            test.succeed();
        });
    }

    private static void grow(GameTestHelper test, RecoveryPlayer owner, BlockPos pos, ItemStack material) {
        test.setBlock(pos, ModBlocks.SHELL_STORAGE_POD.get());
        test.setBlock(pos.west(), ModBlocks.CLONE_VAT.get());
        var vat = pod(test, pos.west());
        vat.startGrowth(owner, material);
        test.assertTrue(material.isEmpty(), "Shell growth did not consume its material");
        test.assertTrue(vat.energyFor().receiveEnergy(12_000, false) == 12_000, "Vat did not accept FE");
    }

    private static void seal(GameTestHelper test, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            // Leave the far pod's own vat in place; it already blocks that exit.
            if (!pos.equals(FAR) || direction != Direction.WEST) {
                test.setBlock(pos.relative(direction), Blocks.STONE);
            }
        }
    }

    private static CloneMachineBlockEntity pod(GameTestHelper test, BlockPos pos) {
        return (CloneMachineBlockEntity) test.getBlockEntity(pos);
    }

    private static void switchBody(GameTestHelper test, RecoveryPlayer player, BlockPos from, BlockPos to) {
        test.assertTrue(CloneMachineBlockEntity.switchBody(player, test.absolutePos(from), test.absolutePos(to)) == 1,
                "Could not stage a stored body with the live transfer path");
    }

    private static boolean recover(GameTestHelper test, RecoveryPlayer player) {
        return CloneMachineBlockEntity.recoverAfterDeath(player, test.getLevel(), test.absolutePos(DEATH));
    }

    private static final class RecoveryPlayer extends FakePlayer {
        private RecoveryPlayer(ServerLevel level, GameProfile profile) {
            super(level, profile);
        }

        @Override
        public void teleportTo(double x, double y, double z) {
            setPos(x, y, z);
        }

        @Override
        public boolean teleportTo(ServerLevel level, double x, double y, double z,
                                  Set<RelativeMovement> relative, float yRot, float xRot) {
            // Same-level server positioning only. No real teleport packet exchange.
            if (level != serverLevel()) return false;
            teleportTo(x, y, z);
            return true;
        }
    }
}
