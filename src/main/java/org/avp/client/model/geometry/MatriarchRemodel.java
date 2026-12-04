package org.avp.client.model.geometry;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Hand-authored geometry for the Matriarch, using the names and pivots of the existing rig. */
final class MatriarchRemodel
{
    private MatriarchRemodel()
    {
    }

    static void addCrest(PartDefinition root)
    {
        root.addOrReplaceChild("headBase0", CubeListBuilder.create()
                .texOffs(0, 128).addBox(-4.5F, -5F, -3F, 9F, 5F, 17F)
                .texOffs(56, 128).addBox(-3F, -7F, 0F, 6F, 2F, 19F),
                PartPose.offsetAndRotation(0, -16F, -6F, 0.17F, 0, 0));
        crestSide(root, "L", 1);
        crestSide(root, "R", -1);
        root.addOrReplaceChild("headSpinesM", CubeListBuilder.create()
                .texOffs(128, 128).addBox(-1F, -2F, 0F, 2F, 3F, 16F),
                PartPose.offsetAndRotation(0, -21F, -1F, 0.22F, 0, 0));
    }

    private static void crestSide(PartDefinition root, String side, int sign)
    {
        root.addOrReplaceChild("headFin" + side + "0", CubeListBuilder.create().mirror(sign < 0)
                .texOffs(168, 128).addBox(sign > 0 ? 0 : -6, -2F, -1F, 6F, 4F, 13F),
                PartPose.offsetAndRotation(sign * 3F, -17F, -5F, 0.17F, sign * 0.30F, sign * 0.16F));
        root.addOrReplaceChild("headFin" + side + "1", CubeListBuilder.create().mirror(sign < 0)
                .texOffs(0, 154).addBox(sign > 0 ? 0 : -7, -2F, -2F, 7F, 3F, 14F),
                PartPose.offsetAndRotation(sign * 5.5F, -17.5F, 2F, 0.16F, sign * 0.36F, sign * 0.20F));
        root.addOrReplaceChild("headFin" + side + "2", CubeListBuilder.create().mirror(sign < 0)
                .texOffs(48, 154).addBox(sign > 0 ? 0 : -5, -2F, -2F, 5F, 3F, 12F),
                PartPose.offsetAndRotation(sign * 8F, -18.5F, 9F, 0.28F, sign * 0.45F, sign * 0.22F));
        root.addOrReplaceChild("headWeb" + side, CubeListBuilder.create()
                .texOffs(90, 156).addBox(sign > 0 ? 0 : -5, 0F, 0F, 5F, 2F, 10F),
                PartPose.offsetAndRotation(sign * 3F, -15.5F, -2F, 0.17F, sign * 0.36F, sign * 0.36F));
        root.addOrReplaceChild("headSpines" + side, CubeListBuilder.create()
                .texOffs(128, 152).addBox(-1F, -1F, 0F, 2F, 2F, 12F),
                PartPose.offsetAndRotation(sign * 10F, -19F, 12F, 0.34F, sign * 0.50F, 0));
    }

    static void addRibArmor(PartDefinition torso)
    {
        for (int side : new int[] {-1, 1})
        {
            for (int i = 0; i < 4; i++)
            {
                float width = 5F - i * 0.5F;
                torso.addOrReplaceChild("rib_" + side + "_" + i,
                        CubeListBuilder.create().texOffs(170, 155)
                                .addBox(side > 0 ? 0 : -width, -1F, -2F, width, 2F, 5F),
                        PartPose.offsetAndRotation(side * 3.5F, -4F + i * 2.6F, 2F + i * 1.3F,
                                -0.24F, side * 0.30F, side * 0.42F));
            }
        }
    }

    static void addEggSac(PartDefinition root)
    {
        sacSegment(root, 0, 0, 192, 7, 7, 10, -2F, 13F, -0.28F);
        sacSegment(root, 1, 36, 192, 12, 10, 12, 1F, 20F, -0.18F);
        sacSegment(root, 2, 90, 192, 18, 14, 15, 4F, 29F, -0.12F);
        sacSegment(root, 3, 156, 192, 23, 18, 17, 7F, 41F, -0.05F);
        sacSegment(root, 4, 0, 222, 24, 18, 17, 9F, 54F, 0.02F);
        sacSegment(root, 5, 86, 222, 20, 15, 15, 11F, 67F, 0.08F);
        sacSegment(root, 6, 160, 222, 15, 12, 12, 12F, 78F, 0.11F);
        PartDefinition outlet = sacSegment(root, 7, 216, 223, 11, 9, 8, 13F, 86F, 0.15F);
        outlet.addOrReplaceChild("ovipositor", CubeListBuilder.create()
                .texOffs(184, 155).addBox(-4.5F, -4.5F, 0F, 9F, 2F, 5F)
                .texOffs(184, 155).addBox(-4.5F, 2.5F, 0F, 9F, 2F, 5F)
                .texOffs(220, 155).addBox(-4.5F, -2.5F, 0F, 2F, 5F, 5F)
                .texOffs(220, 155).addBox(2.5F, -2.5F, 0F, 2F, 5F, 5F)
                .texOffs(217, 236).addBox(-2.5F, -2.5F, 1F, 5F, 5F, 1F),
                PartPose.offset(0F, 0F, 5F));
    }

    private static PartDefinition sacSegment(PartDefinition root, int segment, int u, int v, int width, int height, int depth,
            float y, float z, float pitch)
    {
        return root.addOrReplaceChild("sack" + segment, CubeListBuilder.create()
                .texOffs(u, v).addBox(-width / 2F, -height * 0.32F, -2F, width, height * 0.64F, depth)
                .texOffs(u, v).addBox(-width * 0.37F, -height / 2F, -2F, width * 0.74F, height, depth),
                PartPose.offsetAndRotation(0, y, z, pitch, 0, 0));
    }
}
