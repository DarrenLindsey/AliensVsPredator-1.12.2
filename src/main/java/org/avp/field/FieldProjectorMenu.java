package org.avp.field;

import javax.annotation.Nullable;

import org.avp.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** The Field Projector's control panel. No slots: buttons change the settings, the server checks who pressed them. */
public class FieldProjectorMenu extends AbstractContainerMenu
{
    public final ContainerData data;
    public final BlockPos pos;
    private final ContainerLevelAccess access;
    @Nullable
    private final FieldProjectorBlockEntity projector;

    public FieldProjectorMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf)
    {
        this(id, inv, new SimpleContainerData(13), buf.readBlockPos(), null);
    }

    public FieldProjectorMenu(int id, Inventory inv, FieldProjectorBlockEntity be)
    {
        this(id, inv, be.data, be.getBlockPos(), be);
    }

    private FieldProjectorMenu(int id, Inventory inv, ContainerData data, BlockPos pos, @Nullable FieldProjectorBlockEntity be)
    {
        super(ModMenus.FIELD_PROJECTOR.get(), id);
        this.data = data;
        this.pos = pos;
        this.projector = be;
        this.access = ContainerLevelAccess.create(inv.player.level(), pos);
        addDataSlots(data);
    }

    @Override
    public boolean clickMenuButton(Player player, int id)
    {
        if (projector != null)
        {
            projector.button(player, id);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player)
    {
        return access.evaluate((level, p) -> level.getBlockEntity(p) instanceof FieldProjectorBlockEntity && player.distanceToSqr(p.getCenter()) < 64, true);
    }
}
