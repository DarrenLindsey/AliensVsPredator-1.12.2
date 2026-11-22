package org.avp.client.model.geometry;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Hand-authored geometry for the Matriarch, using the names and pivots of the existing rig. */
final class MatriarchRemodel
{
    private MatriarchRemodel() {}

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
        sacSegment(root, 0, 0, 192, 6, 6, 9, -3F, 14F, -0.32F);
        sacSegment(root, 1, 34, 192, 9, 8, 11, 0F, 20F, -0.16F);
        sacSegment(root, 2, 78, 192, 13, 10, 13, 2F, 28F, -0.08F);
        sacSegment(root, 3, 136, 192, 16, 12, 14, 4F, 37F, -0.04F);
        sacSegment(root, 4, 0, 222, 14, 11, 12, 6F, 47F, 0.04F);
        sacSegment(root, 5, 55, 222, 11, 8, 10, 7F, 55F, 0.10F);
        sacSegment(root, 6, 100, 222, 8, 6, 8, 7.5F, 62F, 0.16F);
        sacSegment(root, 7, 136, 222, 5, 4, 6, 8F, 67F, 0.22F);
    }

    private static void sacSegment(PartDefinition root, int segment, int u, int v, int width, int height, int depth,
            float y, float z, float pitch)
    {
        root.addOrReplaceChild("sack" + segment, CubeListBuilder.create().texOffs(u, v)
                .addBox(-width / 2F, -height / 2F, -2F, width, height, depth),
                PartPose.offsetAndRotation(0, y, z, pitch, 0, 0));
    }
}
