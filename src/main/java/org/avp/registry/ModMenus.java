package org.avp.registry;

import org.avp.AliensVsPredator;
import org.avp.menu.StorageMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Menu types (the 1.12.2 GuiHandler ids became registered MenuTypes). */
public final class ModMenus
{
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, AliensVsPredator.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<StorageMenu>> STORAGE = MENUS.register("storage",
            () -> IMenuTypeExtension.create(StorageMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<org.avp.menu.TurretMenu>> TURRET = MENUS.register("turret",
            () -> IMenuTypeExtension.create(org.avp.menu.TurretMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<org.avp.refining.RefineryMenu>> REFINERY = MENUS.register("refinery",
            () -> IMenuTypeExtension.create(org.avp.refining.RefineryMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<org.avp.pneumatic.PneumaticStationMenu>> PNEUMATIC_STATION = MENUS.register("pneumatic_station",
            () -> IMenuTypeExtension.create(org.avp.pneumatic.PneumaticStationMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<org.avp.field.FieldProjectorMenu>> FIELD_PROJECTOR = MENUS.register("field_projector",
            () -> IMenuTypeExtension.create(org.avp.field.FieldProjectorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<org.avp.mining.SeismicDrillMenu>> SEISMIC_DRILL = MENUS.register("seismic_drill",
            () -> IMenuTypeExtension.create(org.avp.mining.SeismicDrillMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<org.avp.block.conveyor.CraftingBeltMenu>> CRAFTING_BELT = MENUS.register("crafting_belt",
            () -> IMenuTypeExtension.create(org.avp.block.conveyor.CraftingBeltMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<org.avp.entity.xenomorph.lab.LabMenu>> XENO_LAB = MENUS.register("xeno_lab",
            () -> IMenuTypeExtension.create(org.avp.entity.xenomorph.lab.LabMenu::new));

    private ModMenus()
    {
    }
}
