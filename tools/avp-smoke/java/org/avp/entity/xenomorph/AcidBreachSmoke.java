package org.avp.entity.xenomorph;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.registry.ModEntities;

/** The acid breach: when one drone wounds a packmate for its blood, the wound leaves an acid pool. */
@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class AcidBreachSmoke {
    @GameTest(template = "colony_outage_empty", timeoutTicks = 40)
    public static void breachWoundSpillsAcid(GameTestHelper test) {
        for (int x = 0; x <= 11; x++) {
            for (int z = 0; z <= 7; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        var xeno = drone(test, new BlockPos(3, 1, 3));
        var donor = drone(test, new BlockPos(5, 1, 3));
        float health = donor.getHealth();
        test.assertTrue(XenoBrain.wound(xeno, donor), "The breach wound did not hurt the donor");
        var at = donor.position();
        var pools = test.getLevel().getEntitiesOfClass(AcidPoolEntity.class, new AABB(at, at).inflate(1.0, 0.5, 1.0));
        test.assertTrue(donor.getHealth() < health, "The donor lost no health");
        test.assertTrue(!pools.isEmpty(), "The breach wound left no acid pool under the donor");
        test.succeed();
    }

    private static XenomorphEntity drone(GameTestHelper test, BlockPos local) {
        var drone = ModEntities.DRONE.get().create(test.getLevel());
        var at = test.absolutePos(local);
        drone.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        drone.setNoAi(true);
        test.getLevel().addFreshEntity(drone);
        return drone;
    }
}
