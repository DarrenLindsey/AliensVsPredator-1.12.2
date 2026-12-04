package org.avp.client.render;

import org.avp.entity.joe.JoeFabricationBlockEntity;
import org.avp.entity.joe.JoeStorageBlockEntity;
import org.avp.entity.joe.WorkingJoeEntity;
import org.avp.sync.client.ShellRenderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * The Seegson Fabrication Chamber: the Shell Constructor's frame, printer and doors in Seegson colours, printing a
 * Working Joe layer by layer. The doors stay shut while it prints.
 */
public final class JoeFabricationRenderer implements BlockEntityRenderer<JoeFabricationBlockEntity>
{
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
        boolean printing = chamber.showBuild() && chamber.progress() > 0;
        joe.setAllVisible(true);
        joe.hat.visible = false;
        pose.pushPose();
        // the frame a Shell Constructor draws in; its door opens on the chamber's front (the output face)
        pose.translate(0.5, 0.75, 0.5);
        pose.scale(-0.5F, -0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(chamber.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite().toYRot()));
        printer.renderConstructorVariant(pose, buffers, light, overlay, JoeStorageBlockEntity.SEEGSON_TINT, printing ? chamber.progress() : 0F,
                printing && chamber.progress() < 1F ? 0F : 1F, PRINT_SEED, printing ? joe : null, JoeStorageBlockEntity.JOE_SKIN);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(JoeFabricationBlockEntity chamber)
    {
        return new AABB(chamber.getBlockPos()).expandTowards(0, 1.5, 0);
    }
}
