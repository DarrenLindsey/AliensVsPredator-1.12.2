package org.avp.cloning;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;

/**
 * A body held in a Shell Storage Pod: a freshly grown shell, or the body a player left behind when they
 * transferred out. Its saved form is the NBT below; nothing else reads those keys.
 */
public final class StoredBody
{
    private static final ResourceLocation CHITIN = ResourceLocation.fromNamespaceAndPath("avp", "clone_chitin");
    private final CompoundTag tag;

    private StoredBody(CompoundTag tag)
    {
        this.tag = tag;
    }

    /** A blank shell straight from the vat. */
    public static StoredBody shell(boolean chitin)
    {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Chitin", chitin);
        return new StoredBody(tag);
    }

    /** The player's current body: gear, health, hunger, experience and chitin. */
    public static StoredBody capture(ServerPlayer player)
    {
        var state = new CompoundTag();
        state.putBoolean("Chitin", player.getAttribute(Attributes.ARMOR).hasModifier(CHITIN));
        state.put("Inventory", player.getInventory().save(new ListTag()));
        state.putInt("Selected", player.getInventory().selected);
        state.putFloat("Health", player.getHealth());
        state.putInt("XpLevel", player.experienceLevel);
        state.putInt("XpTotal", player.totalExperience);
        state.putFloat("XpProgress", player.experienceProgress);
        player.getFoodData().addAdditionalSaveData(state);
        return new StoredBody(state);
    }

    public boolean chitin()
    {
        return tag.getBoolean("Chitin");
    }

    /** Puts the player into this body. */
    public void restoreInto(ServerPlayer player)
    {
        var armor = player.getAttribute(Attributes.ARMOR);
        armor.removeModifier(CHITIN);
        if (chitin())
        {
            armor.addPermanentModifier(new AttributeModifier(CHITIN, 2.0, AttributeModifier.Operation.ADD_VALUE));
        }
        player.getInventory().load(tag.getList("Inventory", Tag.TAG_COMPOUND));
        player.getInventory().selected = tag.getInt("Selected");
        player.setHealth(tag.contains("Health") ? Math.max(1, tag.getFloat("Health")) : player.getMaxHealth());
        player.experienceLevel = tag.getInt("XpLevel");
        player.totalExperience = tag.getInt("XpTotal");
        player.experienceProgress = tag.getFloat("XpProgress");
        player.connection.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));
        CompoundTag food = tag.copy();
        if (!food.contains("foodLevel"))
        {
            new FoodData().addAdditionalSaveData(food);
        }
        player.getFoodData().readAdditionalSaveData(food);
    }

    /** Drops the gear the body was carrying (when its pod is broken). */
    public void dropGear(ServerLevel level, BlockPos pos)
    {
        for (Tag entry : tag.getList("Inventory", Tag.TAG_COMPOUND))
        {
            ItemStack stack = ItemStack.parseOptional(level.registryAccess(), (CompoundTag) entry);
            if (!stack.isEmpty())
            {
                Containers.dropItemStack(level, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, stack);
            }
        }
    }

    public CompoundTag save()
    {
        return tag.copy();
    }

    public static StoredBody load(CompoundTag tag)
    {
        return new StoredBody(tag.copy());
    }
}
