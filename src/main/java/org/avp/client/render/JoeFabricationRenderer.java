package org.avp.client.render;

import org.avp.AliensVsPredator;
import org.avp.entity.joe.JoeFabricationBlockEntity;
import org.avp.entity.joe.WorkingJoeEntity;
import org.avp.sync.client.ShellRenderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/** Prints the Working Joe in the Seegson Fabrication Chamber with the Shell Constructor's layer-by-layer print. */
public final class JoeFabricationRenderer implements BlockEntityRenderer<JoeFabricationBlockEntity>
{
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "textures/entity/working_joe.png");
    private static final long PRINT_SEED = 712L;

    private final ShellRenderer printer;
    private final HumanoidModel<WorkingJoeEntity> joe;

    public JoeFabricationRenderer(BlockEntityRendererProvider.Context context)
    {
        printer = new ShellRenderer(context);
        joe = new HumanoidModel<>(context.bakeLayer(HumanRenderer.LAYER));
    }

    @Override
    public void render(JoeFabricationBlockEntity chamber, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
    {
        if (!chamber.showBuild() || chamber.progress() <= 0)
        {
            return;
        }
        joe.setAllVisible(true);
        joe.hat.visible = false;
        pose.pushPose();
        // the same frame a Shell Constructor prints in
        pose.translate(0.5, 0.75, 0.5);
        pose.scale(-0.5F, -0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(chamber.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        printer.renderPrintedBody(pose, buffers, light, overlay, chamber.progress(), PRINT_SEED, joe, SKIN);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(JoeFabricationBlockEntity chamber)
    {
        return new AABB(chamber.getBlockPos()).expandTowards(0, 1.5, 0);
    }
}
