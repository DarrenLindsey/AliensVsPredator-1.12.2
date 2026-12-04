package org.avp.client.render;

import org.avp.entity.xenomorph.AcidPoolEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class AcidPoolRenderer extends EntityRenderer<AcidPoolEntity>
{
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("avp", "textures/misc/acidpool.png");

    public AcidPoolRenderer(EntityRendererProvider.Context context)
    {
        super(context);
    }

    @Override
    public void render(AcidPoolEntity pool, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light)
    {
        float radius = pool.getBbWidth() / 2;
        VertexConsumer surface = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        PoseStack.Pose transform = pose.last();
        vertex(surface, transform, -radius, -radius, 0, 0, light);
        vertex(surface, transform, -radius, radius, 0, 1, light);
        vertex(surface, transform, radius, radius, 1, 1, light);
        vertex(surface, transform, radius, -radius, 1, 0, light);
        super.render(pool, yaw, partialTick, pose, buffers, light);
    }

    private static void vertex(VertexConsumer surface, PoseStack.Pose pose, float x, float z, float u, float v, int light)
    {
        surface.addVertex(pose.pose(), x, 0, z).setColor(255, 255, 255, 220).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(AcidPoolEntity pool)
    {
        return TEXTURE;
    }
}
