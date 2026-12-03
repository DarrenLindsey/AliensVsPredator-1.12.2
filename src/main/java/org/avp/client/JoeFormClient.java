package org.avp.client;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.avp.AliensVsPredator;
import org.avp.client.render.HumanRenderer;
import org.avp.entity.joe.JoeStorageBlockEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Draws players who wear a Working Joe's body (synced from a Seegson Joe Storage) as a Working Joe. */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class JoeFormClient
{
    private static final Set<UUID> JOES = new HashSet<>();
    private static HumanoidModel<LivingEntity> model;

    private JoeFormClient()
    {
    }

    public static void set(UUID player, boolean joe)
    {
        if (joe)
        {
            JOES.add(player);
        }
        else
        {
            JOES.remove(player);
        }
    }

    public static boolean isJoe(Player player)
    {
        return JOES.contains(player.getUUID());
    }

    @SubscribeEvent
    public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event)
    {
        JOES.clear();
        model = null;
    }

    @SubscribeEvent
    public static void render(RenderPlayerEvent.Pre event)
    {
        Player player = event.getEntity();
        if (!isJoe(player))
        {
            return;
        }
        event.setCanceled(true);
        if (model == null)
        {
            model = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(HumanRenderer.LAYER));
        }
        float pt = event.getPartialTick();
        float bodyYaw = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
        float headYaw = Mth.rotLerp(pt, player.yHeadRotO, player.yHeadRot);
        float limbPos = player.walkAnimation.position(pt);
        float limbSpeed = Math.min(1F, player.walkAnimation.speed(pt));
        model.setAllVisible(true);
        model.hat.visible = false;
        model.young = false;
        model.crouching = player.isCrouching();
        model.riding = player.isPassenger();
        model.attackTime = player.getAttackAnim(pt);
        model.prepareMobModel(player, limbPos, limbSpeed, pt);
        model.setupAnim(player, limbPos, limbSpeed, player.tickCount + pt, headYaw - bodyYaw, Mth.lerp(pt, player.xRotO, player.getXRot()));
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180F - bodyYaw));
        pose.scale(-1F, -1F, 1F);
        pose.translate(0F, -1.501F, 0F);
        model.renderToBuffer(pose, event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(JoeStorageBlockEntity.JOE_SKIN)),
                event.getPackedLight(), LivingEntityRenderer.getOverlayCoords(player, 0F), -1);
        pose.popPose();
    }
}
