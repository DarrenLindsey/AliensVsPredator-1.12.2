package org.avp.client.render;

import org.avp.AliensVsPredator;
import org.avp.client.model.FacehuggerEntityModel;
import org.avp.client.model.geometry.FacehuggerModel;
import org.avp.client.model.geometry.RoyalFacehuggerModel;
import org.avp.entity.parasite.FacehuggerEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the Facehugger (1.12.2 RenderFacehuggers): 0.9 scale; tilted back mid-leap;
 * flipped on its back once spent; and standing up flat against the host's face while
 * attached (hidden from the host's own first-person view - they get the overlay instead).
 */
public class FacehuggerRenderer extends MobRenderer<FacehuggerEntity, FacehuggerEntityModel>
{
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "textures/entity/facehugger.png");

    private static final ResourceLocation ROYAL_TEXTURE = ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "textures/entity/royalfacehugger.png");
    private final boolean royal;

    public FacehuggerRenderer(EntityRendererProvider.Context context)
    {
        this(context, false);
    }

    public FacehuggerRenderer(EntityRendererProvider.Context context, boolean royal)
    {
        super(context, new FacehuggerEntityModel(context.bakeLayer(royal ? RoyalFacehuggerModel.LAYER : FacehuggerModel.LAYER), royal), 0.3F);
        this.royal = royal;
    }

    @Override
    public ResourceLocation getTextureLocation(FacehuggerEntity hugger)
    {
        return royal ? ROYAL_TEXTURE : TEXTURE;
    }

    @Override
    public Vec3 getRenderOffset(FacehuggerEntity hugger, float partialTick)
    {
        var host = hugger.host();
        return host == null ? super.getRenderOffset(hugger, partialTick)
                : FacehuggerEntity.faceAnchor(host, partialTick).subtract(hugger.getPosition(partialTick));
    }

    @Override
    public boolean shouldRender(FacehuggerEntity hugger, Frustum frustum, double x, double y, double z)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() != null && hugger.host() == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson())
        {
            return false;
        }
        return super.shouldRender(hugger, frustum, x, y, z);
    }

    @Override
    protected void setupRotations(FacehuggerEntity hugger, PoseStack poseStack, float bob, float yaw, float partialTick, float scale)
    {
        var host = hugger.host();
        if (host != null)
        {
            float headYaw = Mth.rotLerp(partialTick, host.yHeadRotO, host.getYHeadRot());
            poseStack.mulPose(Axis.YP.rotationDegrees(-headYaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(90F + host.getViewXRot(partialTick)));
            float modelScale = royal ? 1F : 0.9F;
            poseStack.translate(0, -(1.501F - 21.2F / 16F) * modelScale * scale,
                    -(royal ? 1.0F : 0.4F) / 16F * modelScale * scale);
            return;
        }
        super.setupRotations(hugger, poseStack, bob, yaw, partialTick, scale);
        if (!hugger.isFertile())
        {
            // spent: on its back
            poseStack.translate(0F, 0.3F, 0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180F));
        }
        else if (!hugger.onGround() && !hugger.onClimbable())
        {
            poseStack.mulPose(Axis.XP.rotationDegrees(-30F)); // mid-leap
        }
    }

    @Override
    protected void scale(FacehuggerEntity hugger, PoseStack poseStack, float partialTick)
    {
        float modelScale = royal ? 1F : 0.9F;
        poseStack.scale(modelScale, modelScale, modelScale);
    }
}
