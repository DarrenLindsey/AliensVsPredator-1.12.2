package org.avp.client.render;

import org.avp.AliensVsPredator;
import org.avp.cloning.CloneMachineBlock;
import org.avp.cloning.CloneMachineBlockEntity;
import org.avp.registry.ModBlocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

/** Draws the dormant body inside the pod, followed by the tinted pane in front of it. */
public final class ClonePodRenderer implements BlockEntityRenderer<CloneMachineBlockEntity>
{
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "cloning_shell"), "main");
    private static final ResourceLocation BODY = texture("shell_body");
    private static final ResourceLocation BACK = texture("pod_cavity");
    private static final ResourceLocation GLASS = texture("pod_glass");
    private final ModelPart body;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public ClonePodRenderer(BlockEntityRendererProvider.Context context)
    {
        body = context.bakeLayer(LAYER);
        body.getChild("hat").visible = false;
        torso = body.getChild("body");
        head = body.getChild("head");
        leftArm = body.getChild("left_arm");
        rightArm = body.getChild("right_arm");
        leftLeg = body.getChild("left_leg");
        rightLeg = body.getChild("right_leg");
    }

    public static LayerDefinition createShellLayer()
    {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 64);
    }

    @Override
    public void render(CloneMachineBlockEntity pod, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
    {
        var state = pod.getBlockState();
        var level = pod.getLevel();
        if (level == null || !state.is(ModBlocks.SHELL_STORAGE_POD.get()))
        {
            return;
        }
        var above = level.getBlockState(pod.getBlockPos().above());
        boolean tall = above.is(ModBlocks.SHELL_STORAGE_POD.get())
                && above.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        pose.translate(-.5, 0, -.5);

        int chamberLight = LightTexture.pack(Math.max(10, LightTexture.block(light)), LightTexture.sky(light));
        int paneLight = LightTexture.pack(Math.max(12, LightTexture.block(light)), LightTexture.sky(light));
        pane(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(BACK)), .13F, .87F, .20F, tall ? 1.82F : 1F,
                .61F, tall ? 0 : .53F, chamberLight, overlay);
        if (tall && CloneMachineBlock.hasStoredShell(state))
        {
            float phase = ((level.getGameTime() % 1200L) + partialTick) * (Mth.TWO_PI / 1200F)
                    + (pod.getBlockPos().asLong() & 15) * .33F;
            drawBody(pose, buffers, chamberLight, overlay, phase);
        }
        pane(pose, buffers.getBuffer(RenderType.entityTranslucent(GLASS)), .20F, .80F, .265F, tall ? 1.769F : 1F,
                .056F, tall ? 0 : .5F, paneLight, overlay);
        pose.popPose();
    }

    private void drawBody(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float phase)
    {
        body.getAllParts().forEach(ModelPart::resetPose);
        float breath = Mth.sin(phase * 13);
        torso.zScale = 1 + breath * .045F;
        torso.xScale = 1 + breath * .018F;
        head.xRot = .08F + Mth.sin(phase * 5) * .045F;
        head.yRot = Mth.sin(phase * 3) * .09F;
        leftArm.zRot = -.055F - breath * .016F;
        rightArm.zRot = .055F + breath * .016F;
        leftArm.xRot = Mth.sin(phase * 5) * .035F;
        rightArm.xRot = -leftArm.xRot;
        leftLeg.xRot = Mth.sin(phase * 3) * .018F;
        rightLeg.xRot = -leftLeg.xRot;

        pose.pushPose();
        pose.translate(.5, 1.34 + breath * .012, .34);
        pose.scale(.52F, -.65F, .52F);
        body.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(BODY)), light, overlay);
        pose.popPose();
    }

    private static void pane(PoseStack pose, VertexConsumer consumer, float minX, float maxX, float minY, float maxY,
            float depth, float topV, int light, int overlay)
    {
        var matrix = pose.last();
        vertex(consumer, matrix, minX, minY, depth, 1, 1, light, overlay);
        vertex(consumer, matrix, minX, maxY, depth, 1, topV, light, overlay);
        vertex(consumer, matrix, maxX, maxY, depth, 0, topV, light, overlay);
        vertex(consumer, matrix, maxX, minY, depth, 0, 1, light, overlay);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            int light, int overlay)
    {
        consumer.addVertex(pose.pose(), x, y, z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(overlay).setLight(light).setNormal(pose, 0, 0, -1);
    }

    @Override
    public AABB getRenderBoundingBox(CloneMachineBlockEntity pod)
    {
        var pos = pod.getBlockPos();
        return new AABB(pos).expandTowards(0, 1, 0);
    }

    private static ResourceLocation texture(String name)
    {
        return ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "textures/block/cloning/" + name + ".png");
    }
}
