package org.avp.client.render;

import org.avp.AliensVsPredator;
import org.avp.client.model.geometry.StasisMechanismModel;
import org.avp.entity.xenomorph.lab.QueenCellBlockEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/**
 * Four of the 1.12.2 Stasis Mechanisms bolted to the corners of the cell as the Queen's restraints. Their
 * emitters glow cyan while she's held, turn red and stutter when integrity is low, and go dark when empty.
 */
public class QueenCellRenderer implements BlockEntityRenderer<QueenCellBlockEntity>
{
    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "textures/tile/stasis-mechanism.png");
    private static final ResourceLocation MASK = ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "textures/tile/stasis-mechanism-mask.png");
    private static final float SCALE = 1.25F;
    private final StasisMechanismModel model;

    public QueenCellRenderer(BlockEntityRendererProvider.Context context)
    {
        model = new StasisMechanismModel(context.bakeLayer(StasisMechanismModel.LAYER));
    }

    @Override
    public void render(QueenCellBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
    {
        long t = be.getLevel() == null ? 0 : be.getLevel().getGameTime();
        boolean held = be.clientOccupied;
        boolean failing = held && be.clientIntegrity < 25F;
        boolean glow = held && !(failing && (t / 3) % 4 == 0);
        int colour = failing ? 0xFFFF4030 : 0xFF70E0FF;
        for (int corner = 0; corner < 4; corner++)
        {
            pose.pushPose();
            double cx = corner == 0 || corner == 3 ? 0.16 : 0.84, cz = corner < 2 ? 0.16 : 0.84;
            // model y spans -1..6 px; flip so its base (y=6) sits on the cell's top face
            pose.translate(cx, 1.0 + 6F * SCALE / 16F, cz);
            pose.mulPose(Axis.YP.rotationDegrees(45F + corner * 90F));
            pose.scale(SCALE, -SCALE, SCALE);
            model.root().render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, overlay);
            if (glow)
            {
                model.root().render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(MASK)), LightTexture.FULL_BRIGHT, overlay, colour);
            }
            pose.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(QueenCellBlockEntity be)
    {
        return new AABB(be.getBlockPos()).expandTowards(0, 1, 0);
    }
}
