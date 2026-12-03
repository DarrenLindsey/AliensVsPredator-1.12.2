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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Draws players who wear a Working Joe's body (synced from a Seegson Joe Storage) as a Working Joe. */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class JoeFormClient
{
    private static final Set<UUID> JOES = new HashSet<>();
    private static HumanoidModel<LivingEntity> model;
    /** The local player's battery, in tenths of a percent, while they are a Joe. */
    private static int ownBattery;

    /** A Joe has no hunger: its battery takes the food bar's place. */
    @SubscribeEvent
    public static void hud(RenderGuiLayerEvent.Pre event)
    {
        Minecraft mc = Minecraft.getInstance();
        if (!event.getName().equals(VanillaGuiLayers.FOOD_LEVEL) || mc.player == null || !isJoe(mc.player) || mc.options.hideGui
                || !mc.gameMode.canHurtPlayer())
        {
            return;
        }
        event.setCanceled(true);
        GuiGraphics g = event.getGuiGraphics();
        int right = g.guiWidth() / 2 + 91;
        int top = g.guiHeight() - mc.gui.rightHeight;
        mc.gui.rightHeight += 10;
        int width = 81, height = 9;
        int left = right - width;
        int colour = ownBattery > 500 ? 0xFF3FCF5A : ownBattery > 250 ? 0xFFE0C030 : 0xFFD03030;
        // casing and terminal nub, a smooth fill to the charge, then cell dividers over it
        g.fill(left, top, right - 3, top + height, 0xFF202020);
        g.fill(right - 3, top + 2, right, top + height - 2, 0xFF202020);
        g.fill(left + 1, top + 1, right - 4, top + height - 1, 0xFF2A2A2A);
        int inner = width - 5;
        g.fill(left + 1, top + 1, left + 1 + Math.round(inner * ownBattery / 1000F), top + height - 1, colour);
        for (int i = 1; i < 10; i++)
        {
            int x = left + 1 + inner * i / 10;
            g.fill(x, top + 1, x + 1, top + height - 1, 0x60000000);
        }
        if (ownBattery <= 250 && ownBattery > 0 && mc.player.tickCount / 10 % 2 == 0)
        {
            g.fill(left + 1, top + 1, right - 4, top + height - 1, 0x40FF0000);
        }
        String label = (ownBattery / 10) + "." + (ownBattery % 10) + "%";
        g.drawString(mc.font, label, left + 1 + (inner - mc.font.width(label)) / 2, top + 1, 0xFFFFFFFF, true);
    }

    private JoeFormClient()
    {
    }

    public static void set(UUID player, boolean joe, int battery)
    {
        Player self = Minecraft.getInstance().player;
        if (self != null && self.getUUID().equals(player) && joe)
        {
            ownBattery = battery;
        }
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

    private static HumanoidModel<LivingEntity> model()
    {
        if (model == null)
        {
            model = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(HumanRenderer.LAYER));
        }
        return model;
    }

    /** First person: a Joe's arm, not the player's skin. */
    @SubscribeEvent
    public static void renderArm(RenderArmEvent event)
    {
        Player player = event.getPlayer();
        if (!isJoe(player))
        {
            return;
        }
        event.setCanceled(true);
        HumanoidModel<LivingEntity> joe = model();
        joe.attackTime = 0F;
        joe.crouching = false;
        joe.swimAmount = 0F;
        joe.setupAnim(player, 0F, 0F, 0F, 0F, 0F);
        ModelPart arm = event.getArm() == HumanoidArm.RIGHT ? joe.rightArm : joe.leftArm;
        arm.xRot = 0F;
        arm.render(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(JoeStorageBlockEntity.JOE_SKIN)),
                event.getPackedLight(), OverlayTexture.NO_OVERLAY);
    }

    @SubscribeEvent
    public static void render(RenderPlayerEvent.Pre event)
    {
        Player player = event.getEntity();
        // only the player in the world: stored bodies and sync-menu previews share their UUID but stay human
        if (!isJoe(player) || player.level().getEntity(player.getId()) != player)
        {
            return;
        }
        event.setCanceled(true);
        HumanoidModel<LivingEntity> model = model();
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
