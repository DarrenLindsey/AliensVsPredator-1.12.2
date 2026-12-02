package org.avp.entity.joe;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.registry.ModEntities;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class JoeInteractionInventorySmoke {
    @GameTest(template = "smoke_empty")
    public static void returnsInteractionInventoryOnce(GameTestHelper test) {
        WorkingJoeEntity joe = ModEntities.WORKING_JOE.get().create(test.getLevel());
        test.assertTrue(joe != null, "Could not create a Working Joe");
        BlockPos pos = test.absolutePos(new BlockPos(1, 1, 1));
        joe.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        var actor = JoeActions.hands(joe, new ItemStack(Items.STICK, 7));
        actor.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.PAPER, 3));
        actor.getInventory().setItem(9, new ItemStack(Items.BOWL, 2));
        JoeActions.finishInteraction(joe, actor);
        JoeActions.finishInteraction(joe, actor);
        test.assertTrue(joe.count(Items.STICK) == 7, "Main hand was not returned exactly once");
        test.assertTrue(joe.count(Items.PAPER) == 3, "Offhand was not returned exactly once");
        test.assertTrue(joe.count(Items.BOWL) == 2, "Other output was not returned exactly once");
        test.assertTrue(actor.getInventory().isEmpty(), "Temporary actor retained items");
        test.succeed();
    }
}
