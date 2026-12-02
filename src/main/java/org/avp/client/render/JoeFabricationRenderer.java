package org.avp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import java.util.Random;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import org.avp.entity.joe.JoeFabricationBlockEntity;
import org.avp.entity.joe.WorkingJoeEntity;

/** Single optional NeoSync integration point; no shell state or server-side NeoSync classes. */
public final class JoeFabricationRenderer implements BlockEntityRenderer<JoeFabricationBlockEntity> {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath("avp", "textures/entity/working_joe.png");
    private Effect effect;

    private record Effect(Model model, Method progress, Method layer) {
        private static Effect load(HumanoidModel<WorkingJoeEntity> joe) throws ReflectiveOperationException {
            var type = Class.forName("com.breakinblocks.neosync.client.model.ShellModel");
            var instance = type.getConstructor(AgeableListModel.class, Random.class).newInstance(joe, new Random(712L));
            return new Effect((Model)instance, type.getMethod("setBuildProgress", float.class),
                    type.getMethod("getLayer", ResourceLocation.class));
        }

        void render(float progressValue, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
                throws ReflectiveOperationException {
            progress.invoke(model, progressValue);
            var renderType = (RenderType)layer.invoke(model, SKIN);
            model.renderToBuffer(pose, buffers.getBuffer(renderType), light, overlay, -1);
        }
    }

    public JoeFabricationRenderer(BlockEntityRendererProvider.Context context) {
        var joe = new HumanoidModel<WorkingJoeEntity>(context.bakeLayer(HumanRenderer.LAYER));
        joe.hat.visible = false;
        try {
            effect = Effect.load(joe);
            LogUtils.getLogger().info("Seegson fabrication: NeoSync body printer renderer loaded");
        } catch (ReflectiveOperationException | LinkageError | ClassCastException failure) {
            LogUtils.getLogger().warn("NeoSync body printer renderer unavailable; chamber progress remains on the status and comparator", failure);
        }
    }

    @Override
    public void render(JoeFabricationBlockEntity chamber, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        if (effect == null || !chamber.showBuild() || chamber.progress() <= 0) return;
        pose.pushPose();
        try {
            pose.translate(.5, 2.00, .5);
            pose.mulPose(Axis.YP.rotationDegrees(chamber.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
            pose.scale(-1, -1, 1);
            effect.render(chamber.progress(), pose, buffers, light, overlay);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException failure) {
            effect = null;
            LogUtils.getLogger().warn("NeoSync body printer renderer stopped; chamber status still available", failure);
        } finally {
            pose.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(JoeFabricationBlockEntity chamber) {
        return new AABB(chamber.getBlockPos()).expandTowards(0, 1.5, 0);
    }
}

