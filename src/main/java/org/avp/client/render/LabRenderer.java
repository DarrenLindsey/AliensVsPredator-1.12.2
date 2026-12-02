package org.avp.client.render;

import java.util.HashMap;
import java.util.Map;

import org.avp.entity.xenomorph.lab.LabBlockEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * The Incubation Tank's specimen: whatever the embryo template holds, floating in the tank and growing
 * from a curled embryo to near-full size as gestation runs. (The tank itself is a translucent block model.)
 */
public class LabRenderer implements BlockEntityRenderer<LabBlockEntity>
{
    private static final Map<String, Entity> SPECIMENS = new HashMap<>();

    public LabRenderer(BlockEntityRendererProvider.Context context)
    {
    }

    private static Entity specimen(String id, Level level)
    {
        Entity cached = SPECIMENS.get(id);
        if (cached != null && cached.level() == level)
        {
            return cached;
        }
        if (cached != null)
        {
            SPECIMENS.clear(); // a different world: drop every specimen made for the old one
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(id)).orElse(null);
        Entity e = type == null ? null : type.create(level);
        if (e != null)
        {
            e.setNoGravity(true);
            SPECIMENS.put(id, e);
        }
        return e;
    }

    @Override
    public void render(LabBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
    {
        if (be.clientSpecies.isEmpty() || be.getLevel() == null)
        {
            return;
        }
        Entity e = specimen(be.clientSpecies, be.getLevel());
        if (e == null)
        {
            return;
        }
        float growth = Math.max(0F, Math.min(1F, be.clientProgress));
        float height = 0.18F + 0.55F * growth; // fits inside the 10px-high glass
        float s = height / Math.max(0.3F, e.getBbHeight());
        float t = be.getLevel().getGameTime() + partialTick;
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        pose.pushPose();
        pose.translate(0.5, 0.22 + 0.03 * Math.sin(t * 0.05) + (0.55 - height) / 2, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(t * 0.6F));
        if (growth < 0.35F)
        {
            pose.mulPose(Axis.XP.rotationDegrees(70F)); // curled embryo
            pose.translate(0, -height * 0.3, 0);
        }
        pose.scale(s, s, s);
        e.tickCount = (int) t;
        boolean shadows = Minecraft.getInstance().options.entityShadows().get();
        dispatcher.setRenderShadow(false);
        try
        {
            dispatcher.render(e, 0, 0, 0, 0F, partialTick, pose, buffers, light);
        }
        catch (RuntimeException ignored)
        {
            // a renderer that can't draw a detached entity just shows an empty tank
        }
        dispatcher.setRenderShadow(shadows);
        pose.popPose();
    }
}
