package org.avp.client.model.geometry;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Blender-authored armor, grip and tool geometry. Dimensions use model pixels. */
public final class CasteDetails
{
    private CasteDetails()
    {
    }

    public static void drone(PartDefinition body, PartDefinition left, PartDefinition right)
    {
        add(body, "left_rib_0", 216, 100, -5.55F, -0.6F, 1.2F, 1.35F, 4.4F, 1.3F);
        add(body, "left_rib_1", 216, 100, -5.55F, -0.28F, 3.35F, 1.35F, 3.95F, 1.3F);
        add(body, "left_rib_2", 216, 100, -5.55F, 0.04F, 5.5F, 1.35F, 3.5F, 1.3F);
        add(body, "right_rib_0", 216, 100, 4.2F, -0.6F, 1.2F, 1.35F, 4.4F, 1.3F);
        add(body, "right_rib_1", 216, 100, 4.2F, -0.28F, 3.35F, 1.35F, 3.95F, 1.3F);
        add(body, "right_rib_2", 216, 100, 4.2F, 0.04F, 5.5F, 1.35F, 3.5F, 1.3F);
        add(left, "grip_shell", 216, 113, -0.83F, 9.8F, -9.8F, 1.66F, 1.2F, 5.3F);
        add(right, "grip_shell", 216, 113, -0.83F, 9.8F, -9.8F, 1.66F, 1.2F, 5.3F);
    }

    public static void warrior(PartDefinition chest, PartDefinition left, PartDefinition right)
    {
        add(chest, "sternum_shield", 216, 100, -2.2F, -2.75F, -0.48F, 4.4F, 5.2F, 1.14F);
        add(chest, "left_chest_scute", 216, 100, -4.9F, -2.6F, 0.6F, 3F, 3.35F, 6.5F);
        add(chest, "right_chest_scute", 216, 100, 1.9F, -2.6F, 0.6F, 3F, 3.35F, 6.5F);
        add(left, "shoulder_shield_0", 216, 100, -2.15F, -2.15F, -2.35F, 4.3F, 2.15F, 4.7F);
        add(left, "shoulder_shield_1", 216, 100, -1.84F, -0.3F, -2.14F, 3.68F, 2.15F, 4.28F);
        add(left, "shoulder_shield_2", 216, 100, -1.53F, 1.55F, -1.93F, 3.06F, 2.15F, 3.86F);
        add(right, "shoulder_shield_0", 216, 100, -2.15F, -2.15F, -2.35F, 4.3F, 2.15F, 4.7F);
        add(right, "shoulder_shield_1", 216, 100, -1.84F, -0.3F, -2.14F, 3.68F, 2.15F, 4.28F);
        add(right, "shoulder_shield_2", 216, 100, -1.53F, 1.55F, -1.93F, 3.06F, 2.15F, 3.86F);
    }

    public static void builderTool(PartDefinition hand)
    {
        add(hand, "chisel_spine", 0, 144, -1.82F, 0.1F, -2.33F, 3.64F, 5.1F, 0.95F);
        add(hand, "chisel_blade", 32, 144, -1.7F, 4.8F, -2.18F, 3.4F, 3.4F, 1.27F);
        add(hand, "chisel_bevel", 32, 144, -1.35F, 7.7F, -2.02F, 2.7F, 1.12F, 0.82F);
    }

    public static void coaterTool(PartDefinition hand)
    {
        add(hand, "applicator_ridge", 0, 144, -1.4F, 2.8F, -2.55F, 2.8F, 4.1F, 0.61F);
        add(hand, "resin_nozzle", 32, 144, -1.2F, 5.8F, -2.48F, 2.4F, 2.24F, 1.24F);
    }

    public static void coaterSac(PartDefinition sac)
    {
        add(sac, "resin_duct_0", 32, 144, -0.88F, -2.18F, -0.1F, 1.76F, 1.22F, 1F);
        add(sac, "resin_duct_1", 32, 144, -0.88F, -1.95F, 1.48F, 1.76F, 1.22F, 1F);
        add(sac, "resin_duct_2", 32, 144, -0.88F, -1.72F, 3.06F, 1.76F, 1.22F, 1F);
        add(sac, "resin_duct_3", 32, 144, -0.88F, -1.49F, 4.64F, 1.76F, 1.22F, 1F);
    }

    private static void add(PartDefinition parent, String name, int u, int v,
            float x, float y, float z, float width, float height, float depth)
    {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, width, height, depth),
                PartPose.ZERO);
    }
}
