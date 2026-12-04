/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import org.avp.client.render.HumanRenderer;
import org.avp.sync.ShellConstructorBlockEntity;
import org.avp.sync.ShellMachineBlockEntity;
import org.avp.sync.ShellStorageBlockEntity;
import org.avp.sync.Sync;
import org.avp.sync.client.model.ShellConstructorModel;
import org.avp.sync.client.model.ShellStorageModel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * Draws Shell Constructors (doors, printer heads, the shell being printed layer by layer) and Shell Storages
 * (doors, brackets, indicator, the stored body). Derived from Sync's TileRendererDualVertical, ModelShellConstructor
 * and ModelShellStorage by iChun (LGPL-3.0). The final "reveal" of a printed shell fades in instead of using a
 * stencil wipe.
 */
public class ShellRenderer implements BlockEntityRenderer<ShellMachineBlockEntity>
{
    public static final ResourceLocation TX_CONSTRUCTOR = Sync.id("textures/sync/shell_constructor.png");
    public static final ResourceLocation TX_STORAGE = Sync.id("textures/sync/shell_storage.png");
    public static final ResourceLocation TX_CONSTRUCTOR_ALPHA = Sync.id("textures/sync/shell_constructor_alpha.png");
    public static final ResourceLocation TX_STORAGE_ALPHA = Sync.id("textures/sync/shell_storage_alpha.png");
    public static final ResourceLocation TX_WHITE = Sync.id("textures/sync/white.png");

    private static final List<int[]> BODY_PIXELS = new ArrayList<>(), ARM_PIXELS = new ArrayList<>(), HEAD_PIXELS = new ArrayList<>();

    static
    {
        for (int x = -7; x <= 7; x += 2)
        {
            for (int z = -3; z <= 3; z += 2)
            {
                BODY_PIXELS.add(new int[] { x, z });
            }
        }
        for (int x = 9; x <= 15; x += 2)
        {
            for (int z = -3; z <= 3; z += 2)
            {
                ARM_PIXELS.add(new int[] { x, z });
            }
        }
        for (int x = -7; x <= 7; x += 2)
        {
            for (int z = -7; z <= 7; z += 2)
            {
                HEAD_PIXELS.add(new int[] { x, z });
            }
        }
    }

    private final ShellConstructorModel constructor;
    private final ShellStorageModel storage;
    private final PlayerModel<Player> wide, slim;
    private final Font font;
    private final Random rand = new Random();
    /** The Working Joe model, for a Joe Storage's occupant; null when built without a renderer context. */
    @Nullable
    private final HumanoidModel<?> joe;
    /** Colour multiplied into the machine's frame and parts (AvP's Seegson variants are tinted). */
    private int tint = -1;

    public ShellRenderer(BlockEntityRendererProvider.Context ctx)
    {
        constructor = new ShellConstructorModel(ctx.bakeLayer(ShellConstructorModel.LAYER));
        storage = new ShellStorageModel(ctx.bakeLayer(ShellStorageModel.LAYER));
        wide = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        font = ctx.getFont();
        joe = new HumanoidModel<>(ctx.bakeLayer(HumanRenderer.LAYER));
    }

    public ShellRenderer(ShellConstructorModel constructor, ShellStorageModel storage, PlayerModel<Player> wide, PlayerModel<Player> slim, Font font)
    {
        this.constructor = constructor;
        this.storage = storage;
        this.wide = wide;
        this.slim = slim;
        this.font = font;
        this.joe = null;
    }

    @Override
    public void render(ShellMachineBlockEntity dv, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
    {
        pose.pushPose();
        pose.translate(0.5, 0.75, 0.5);
        pose.scale(-0.5F, -0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(dv.face().toYRot()));
        tint = dv.frameTint();
        if (dv instanceof ShellConstructorBlockEntity sc)
        {
            float doorProg = Mth.clamp(Sync.ANIMATION_TIME - sc.doorTime + (sc.doorOpen && sc.doorTime < Sync.ANIMATION_TIME ? -pt : !sc.doorOpen && sc.doorTime > 0 ? pt : 0F),
                    0F, Sync.ANIMATION_TIME) / Sync.ANIMATION_TIME;
            int need = Sync.constructionPower();
            float prog = need > 0 ? Mth.clamp(sc.constructionProgress + (sc.isPowered() ? pt * sc.powerAmount() : 0), 0F, need) / need : 1F;
            rand.setSeed(sc.getPlayerName().hashCode());
            renderConstruction(pose, buffers, light, overlay, prog, true, sc.hasOwner(), SyncClient.skin(sc.profile()));
            renderConstructorFrame(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TX_CONSTRUCTOR)), light, overlay, doorProg, false);
            renderConstructorFrame(pose, buffers.getBuffer(RenderType.entityTranslucent(TX_CONSTRUCTOR_ALPHA)), light, overlay, doorProg, true);
        }
        else if (dv instanceof ShellStorageBlockEntity ss)
        {
            float prog = Mth.clamp(Sync.ANIMATION_TIME - ss.occupationTime + (ss.syncing ? pt : 0F), 0F, Sync.ANIMATION_TIME) / Sync.ANIMATION_TIME;
            if (!ss.syncing && !ss.vacating)
            {
                prog = 0F;
            }
            if (ss.vacating)
            {
                prog = 1F - prog;
            }
            ResourceLocation joeSkin = ss.joeBodyTexture();
            if (ss.syncing && joeSkin != null)
            {
                renderJoeBody(pose, buffers, light, joeSkin);
            }
            else if (ss.syncing && SyncClient.storageBody(ss) instanceof AbstractClientPlayer body)
            {
                renderStoredBody(ss, body, prog, pt, pose, buffers, light);
            }
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TX_STORAGE));
            renderStorageInternals(pose, vc, light, overlay, prog, ss.isPowered(), ss.isHomeUnit);
            renderStorageFrame(pose, vc, light, overlay, prog, false);
            renderStorageFrame(pose, buffers.getBuffer(RenderType.entityTranslucent(TX_STORAGE_ALPHA)), light, overlay, prog, true);
            if (!ss.getName().isEmpty())
            {
                renderName(ss.getName(), pose, buffers, light);
            }
        }
        pose.popPose();
        tint = -1;
    }

    /** A Working Joe standing docked in a Joe Storage. */
    private void renderJoeBody(PoseStack pose, MultiBufferSource buffers, int light, ResourceLocation skin)
    {
        if (joe == null)
        {
            return;
        }
        joe.setAllVisible(true);
        joe.hat.visible = false;
        joe.young = false;
        joe.crouching = false;
        joe.riding = false;
        pose.pushPose();
        pose.scale(2F, 2F, 2F);
        pose.translate(0D, -0.72D, 0D);
        joe.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), light, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
    }

    /**
     * The Shell Constructor's frame, printer and doors around another humanoid: AvP's Seegson Fabrication Chamber.
     * The caller sets up the pose as {@link #render} does and the model's part visibility.
     */
    public void renderConstructorVariant(PoseStack pose, MultiBufferSource buffers, int light, int overlay, int frameTint, float prog, float doorProg,
            long seed, @Nullable HumanoidModel<?> figure, ResourceLocation texture)
    {
        tint = frameTint;
        rand.setSeed(seed);
        renderConstruction(pose, buffers, light, overlay, prog, true, figure != null && prog > 0F, figure == null ? joe : figure, texture);
        renderConstructorFrame(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TX_CONSTRUCTOR)), light, overlay, doorProg, false);
        renderConstructorFrame(pose, buffers.getBuffer(RenderType.entityTranslucent(TX_CONSTRUCTOR_ALPHA)), light, overlay, doorProg, true);
        tint = -1;
    }

    private void renderStoredBody(ShellStorageBlockEntity ss, AbstractClientPlayer body, float prog, float pt, PoseStack pose, MultiBufferSource buffers, int light)
    {
        pose.pushPose();
        pose.scale(-2F, -2F, 2F);
        pose.mulPose(Axis.YP.rotationDegrees(180F));
        body.tickCount = 35;
        body.setYRot(0F);
        body.yRotO = 0F;
        body.yBodyRot = body.yBodyRotO = 0F;
        body.yHeadRot = body.yHeadRotO = 0F;
        float pitch = Mth.clamp((float) Math.pow(prog, 2D) * 3.1F, 0F, 1F) * (body.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty() ? 15F : 5F);
        body.setXRot(pitch);
        body.xRotO = pitch;
        SyncClient.forceRender = true;
        try
        {
            Minecraft.getInstance().getEntityRenderDispatcher().render(body, 0D, -0.72D, 0D, 0F, 1F, pose, buffers, light);
        }
        finally
        {
            SyncClient.forceRender = false;
        }
        pose.popPose();
    }

    private void renderName(String name, PoseStack pose, MultiBufferSource buffers, int light)
    {
        float s = 0.016666668F * 1.6F;
        pose.pushPose();
        pose.translate(0F, -2.475F, -1.01F);
        pose.scale(s, s, s);
        int w = font.width(name) / 2;
        font.drawInBatch(name, -w, 0, 0xFFFFFFFF, false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0x40000000, light);
        pose.popPose();
    }

    // ------------------------------------------------------------------ Shell Constructor

    void renderConstructorFrame(PoseStack pose, VertexConsumer vc, int light, int overlay, float doorProg, boolean alpha)
    {
        ShellConstructorModel m = constructor;
        if (!alpha)
        {
            for (var p : new net.minecraft.client.model.geom.ModelPart[] { m.base, m.ceiling, m.baseSkirtBack, m.baseSkirtLeft, m.baseSkirtRight,
                    m.baseSkirtFront, m.ceilingSkirtBack, m.ceilingSkirtLeft, m.ceilingSkirtRight, m.ceilingSkirtFront, m.backPillarRight,
                    m.backPillarLeft, m.frontPillarRight, m.frontPillarLeft })
            {
                p.render(pose, vc, light, overlay, tint);
            }
        }
        m.backWall.render(pose, vc, light, overlay, tint);
        m.sideWallLeft.render(pose, vc, light, overlay, tint);
        m.sideWallRight.render(pose, vc, light, overlay, tint);
        doors(m.doorLeft, m.doorRight, doorProg);
        m.doorRight.render(pose, vc, light, overlay, tint);
        m.doorLeft.render(pose, vc, light, overlay, tint);
    }

    private static void doors(net.minecraft.client.model.geom.ModelPart left, net.minecraft.client.model.geom.ModelPart right, float prog)
    {
        float retract = Mth.clamp(prog / 0.4F, 0F, 1F);
        float swing = Mth.clamp((prog - 0.3F) / 0.4F, 0F, 1F);
        left.yRot = (float) Math.toRadians(-90F) - (float) Math.toRadians(-90F) * swing;
        right.yRot = (float) Math.toRadians(90F) - (float) Math.toRadians(90F) * swing;
        left.z = right.z = -1 + (-14 * retract);
    }

    /** Sync's renderConstructionProgress: printer heads, sprayers, and the shell printed in grey layers. */
    void renderConstruction(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float prog, boolean machineParts, boolean renderPlayer,
            PlayerSkin skin)
    {
        PlayerModel<Player> model = skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
        model.setAllVisible(true);
        resetPose(model);
        renderConstruction(pose, buffers, light, overlay, prog, machineParts, renderPlayer, model, skin.texture());
    }

    private void renderConstruction(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float prog, boolean machineParts,
            boolean renderPlayer, HumanoidModel<?> figure, ResourceLocation texture)
    {
        ShellConstructorModel m = constructor;
        float printProg = -54F;
        if (machineParts)
        {
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TX_CONSTRUCTOR));
            boolean sprayStand;
            if (prog <= 0.95F)
            {
                sprayStand = prog >= 0.940F && 22F + (-55F * Mth.clamp((float) Math.pow((prog - 0.940F) / 0.005F, 0.5D), 0F, 1F)) < -8F;
            }
            else
            {
                sprayStand = 22F + (-55F * (1F - prog) / 0.05F) < -8F;
            }
            if (sprayStand)
            {
                m.sprayRStand.y = m.sprayGStand.y = m.sprayBStand.y = -8F;
                m.sprayGStand.render(pose, vc, light, overlay, tint);
                m.sprayRStand.render(pose, vc, light, overlay, tint);
                m.sprayBStand.render(pose, vc, light, overlay, tint);
            }
            if (prog <= 0.95F)
            {
                if (prog >= 0.75F)
                {
                    m.printerL.y = m.printerR.y = 21F + (printProg * prog / 0.95F) - (printProg * ((prog - 0.75F) / 0.3F));
                    m.printerR.render(pose, vc, light, overlay, tint);
                    m.printerL.render(pose, vc, light, overlay, tint);
                }
                m.printerL.y = m.printerR.y = 21F + (printProg * prog / 0.95F);
                if (prog >= 0.940F)
                {
                    float k = Mth.clamp((float) Math.pow((prog - 0.940F) / 0.005F, 0.5D), 0F, 1F);
                    m.sprayRStand.y = m.sprayGStand.y = m.sprayBStand.y = 22F + (-58F * k);
                    m.sprayerR.y = m.sprayerG.y = m.sprayerB.y = 21F + (-58F * k);
                }
                else
                {
                    m.sprayRStand.y = m.sprayGStand.y = m.sprayBStand.y = 22F;
                    m.sprayerR.y = m.sprayerG.y = m.sprayerB.y = 21F;
                }
            }
            else
            {
                m.printerL.y = m.printerR.y = 21F + ((printProg + 36F) * (1F - prog) / 0.05F);
                m.printerR.render(pose, vc, light, overlay, tint);
                m.printerL.render(pose, vc, light, overlay, tint);
                m.printerL.y = m.printerR.y = 21F + (printProg * (1F - prog) / 0.05F);
                m.sprayRStand.y = m.sprayGStand.y = m.sprayBStand.y = 22F + (-58F * (1F - prog) / 0.05F);
                m.sprayerR.y = m.sprayerG.y = m.sprayerB.y = 21F + (-58F * (1F - prog) / 0.05F);
            }
            m.printerR.render(pose, vc, light, overlay, tint);
            m.printerL.render(pose, vc, light, overlay, tint);
            m.sprayGStand.render(pose, vc, light, overlay, tint);
            m.sprayRStand.render(pose, vc, light, overlay, tint);
            m.sprayBStand.render(pose, vc, light, overlay, tint);
            m.sprayerG.render(pose, vc, light, overlay, tint);
            m.sprayerR.render(pose, vc, light, overlay, tint);
            m.sprayerB.render(pose, vc, light, overlay, tint);
        }
        if (!renderPlayer)
        {
            return;
        }
        if (prog < 0.95F)
        {
            pose.pushPose();
            pose.scale(0.9375F, 0.9375F, 0.9375F);
            VertexConsumer grey = buffers.getBuffer(RenderType.entityCutoutNoCull(TX_WHITE));
            int colour = FastColor.ARGB32.colorFromFloat(1F, 0.7F, 0.7F, 0.7F);
            m.bodyLayer.x = m.armLayer.x = m.headLayer.x = 0F;
            if (prog < 0.75F)
            {
                List<int[]> body = new ArrayList<>(BODY_PIXELS);
                float perLayer = 0.75F * (1F / 24F);
                float pixProg = prog % perLayer;
                int level = 0;
                for (float f = perLayer; f < prog; f += perLayer)
                {
                    rand.nextInt();
                    level++;
                }
                int count = 0;
                for (float f = 0; f < pixProg; f += perLayer / 32F)
                {
                    count++;
                }
                while (body.size() > count)
                {
                    body.remove(rand.nextInt(body.size()));
                }
                for (int[] c : body)
                {
                    m.bodyPixel.x = c[0];
                    m.bodyPixel.z = c[1];
                    m.bodyPixel.y = 24F + (-2 * level);
                    m.bodyPixel.render(pose, grey, light, overlay, colour);
                }
            }
            else
            {
                List<int[]> arms = new ArrayList<>(ARM_PIXELS);
                float perArm = 0.20F * (1F / 12F);
                float pixArm = (prog - 0.75F) % perArm;
                int armCount = 0;
                for (float f = 0; f < pixArm; f += perArm / 16F)
                {
                    armCount++;
                }
                int armLevel = 0;
                for (float f = 0.75F + perArm; f < prog; f += perArm)
                {
                    rand.nextInt();
                    armLevel++;
                }
                while (arms.size() > armCount)
                {
                    arms.remove(armLevel == 0 ? arms.size() - 1 : rand.nextInt(arms.size()));
                }
                for (int[] c : arms)
                {
                    m.bodyPixel.x = c[0];
                    m.bodyPixel.z = c[1];
                    m.bodyPixel.y = -22F + (2 * armLevel);
                    m.bodyPixel.render(pose, grey, light, overlay, colour);
                    m.bodyPixel.x = -c[0];
                    m.bodyPixel.z = -c[1];
                    m.bodyPixel.render(pose, grey, light, overlay, colour);
                }
                rand.setSeed("headConstructor".hashCode());
                List<int[]> head = new ArrayList<>(HEAD_PIXELS);
                float perHead = 0.20F * (1F / 8F);
                float pixHead = (prog - 0.75F) % perHead;
                int headCount = 0;
                for (float f = 0; f < pixHead; f += perHead / 64F)
                {
                    headCount++;
                }
                int headLevel = 0;
                for (float f = 0.75F + perHead; f < prog; f += perHead)
                {
                    headLevel++;
                }
                while (head.size() > headCount)
                {
                    head.remove(headLevel == 0 ? head.size() - 1 : rand.nextInt(head.size()));
                }
                for (int[] c : head)
                {
                    m.bodyPixel.x = c[0];
                    m.bodyPixel.z = c[1];
                    m.bodyPixel.y = -24F + (-2 * headLevel);
                    m.bodyPixel.render(pose, grey, light, overlay, colour);
                }
            }
            for (float f = 1F / 24F * 0.75F; f < prog && f <= 0.75F; f += 1F / 24F * 0.75F)
            {
                m.bodyLayer.y = 26F + (-2 * f / (1F / 24F * 0.75F));
                m.bodyLayer.render(pose, grey, light, overlay, colour);
            }
            for (float f = 0.75F + 1F / 8F * 0.20F; f < prog && f <= 0.95F; f += 1F / 8F * 0.20F)
            {
                m.headLayer.y = 38F + (-2 * f / (1F / 8F * 0.20F));
                m.headLayer.render(pose, grey, light, overlay, colour);
            }
            for (float f = 0.75F + 1F / 12F * 0.20F; f < prog && f <= 0.95F; f += 1F / 12F * 0.20F)
            {
                m.armLayer.x = 12F;
                m.armLayer.y = -24F + (2 * (f - 0.75F) / (1F / 12F * 0.20F));
                m.armLayer.render(pose, grey, light, overlay, colour);
                m.armLayer.x = -12F;
                m.armLayer.render(pose, grey, light, overlay, colour);
            }
            pose.popPose();
        }
        else
        {
            // the printed shell takes on its skin (Sync wiped it in top-down with a stencil; here it fades in)
            pose.pushPose();
            pose.scale(2F, 2F, 2F);
            pose.translate(0D, -0.72D, 0D);
            figure.young = false;
            figure.crouching = false;
            figure.riding = false;
            float a = prog >= 1F ? 1F : Mth.clamp((prog - 0.95F) / 0.05F, 0F, 1F);
            int colour = FastColor.ARGB32.colorFromFloat(a, 1F, 1F, 1F);
            VertexConsumer vc = buffers.getBuffer(a >= 1F ? RenderType.entityCutoutNoCull(texture) : RenderType.entityTranslucent(texture));
            figure.renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, colour);
            pose.popPose();
        }
    }

    /**
     * Prints a non-player humanoid the same way, for AvP machines that build one (the Seegson fabrication chamber's
     * Working Joe). The caller sets up the pose as {@link #render} does and the model's part visibility.
     */
    public void renderPrintedBody(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float prog, long seed,
            HumanoidModel<?> figure, ResourceLocation texture)
    {
        rand.setSeed(seed);
        renderConstruction(pose, buffers, light, overlay, prog, false, true, figure, texture);
    }

    private static void resetPose(PlayerModel<Player> model)
    {
        for (var p : new net.minecraft.client.model.geom.ModelPart[] { model.head, model.hat, model.body, model.rightArm, model.leftArm, model.rightLeg,
                model.leftLeg, model.jacket, model.leftSleeve, model.rightSleeve, model.leftPants, model.rightPants })
        {
            p.resetPose();
        }
    }

    // ------------------------------------------------------------------ Shell Storage

    void renderStorageInternals(PoseStack pose, VertexConsumer vc, int light, int overlay, float prog, boolean powered, boolean home)
    {
        ShellStorageModel m = storage;
        pose.pushPose();
        float legs = Mth.clamp(prog / 0.6F, 0F, 1F);
        pose.scale(0.9375F, 0.9375F, 0.9375F);
        m.bracketFeetFront.y = m.bracketFeetBack.y = m.bracketFeetRight.y = m.bracketFeetLeft.y = m.bracketFeetSupportRight.y = m.bracketFeetSupportLeft.y = 6F - (6F * legs);
        m.bracketFeetFront.render(pose, vc, light, overlay, tint);
        m.bracketFeetBack.render(pose, vc, light, overlay, tint);
        m.bracketFeetRight.render(pose, vc, light, overlay, tint);
        m.bracketFeetLeft.render(pose, vc, light, overlay, tint);
        m.bracketFeetSupportRight.render(pose, vc, light, overlay, tint);
        m.bracketFeetSupportLeft.render(pose, vc, light, overlay, tint);
        pose.popPose();
        float arms = Mth.clamp(prog / 0.4F, 0F, 1F);
        m.bracketShoulderSupportL.xRot = m.bracketShoulderSupportL2.xRot = (float) Math.toRadians(90F) - (float) Math.toRadians(90F) * arms;
        m.bracketShoulderSupportR.xRot = m.bracketShoulderSupportR2.xRot = (float) Math.toRadians(90F) - (float) Math.toRadians(90F) * arms;
        m.bracketShoulderSupportL.yRot = m.bracketShoulderSupportL2.yRot = (float) Math.toRadians(-2F) * arms;
        m.bracketShoulderSupportR.yRot = m.bracketShoulderSupportR2.yRot = (float) Math.toRadians(2F) * arms;
        m.bracketShoulderSupportL.render(pose, vc, light, overlay, tint);
        m.bracketShoulderSupportL2.render(pose, vc, light, overlay, tint);
        m.bracketShoulderSupportR.render(pose, vc, light, overlay, tint);
        m.bracketShoulderSupportR2.render(pose, vc, light, overlay, tint);
        float head = Mth.clamp((prog - 0.5F) / 0.3F, 0F, 1F);
        m.headJackLeft.xRot = m.headJackTop.xRot = m.headJackBottom.xRot = m.headJackRight.xRot = m.headJackCore.xRot = (float) Math.toRadians(90F) - (float) Math.toRadians(90F) * head;
        float jack = Mth.clamp((prog - 0.8F) / 0.2F, 0F, 1F);
        m.headJackCore.z = 14F + -5F * jack;
        m.headJackLeft.render(pose, vc, light, overlay, tint);
        m.headJackTop.render(pose, vc, light, overlay, tint);
        m.headJackBottom.render(pose, vc, light, overlay, tint);
        m.headJackRight.render(pose, vc, light, overlay, tint);
        m.headJackCore.render(pose, vc, light, overlay, tint);
        m.indicatorBottom.render(pose, vc, light, overlay, tint);
        m.indicatorTop.render(pose, vc, light, overlay, tint);
        m.indicatorRight.render(pose, vc, light, overlay, tint);
        m.indicatorLeft.render(pose, vc, light, overlay, tint);
        int colour = !powered ? 0xFFFF0000 : home ? 0xFF00FFFF : 0xFF00FF00;
        m.indicator2.render(pose, vc, light, overlay, colour);
    }

    void renderStorageFrame(PoseStack pose, VertexConsumer vc, int light, int overlay, float prog, boolean alpha)
    {
        ShellStorageModel m = storage;
        if (!alpha)
        {
            for (var p : new net.minecraft.client.model.geom.ModelPart[] { m.base, m.ceiling, m.baseSkirtBack, m.ceilingSkirtBack, m.baseSkirtLeft,
                    m.baseSkirtRight, m.ceilingSkirtRight, m.ceilingSkirtLeft, m.backSupport1, m.backSupport2, m.backSupport3, m.backSupport4,
                    m.backPillarRight, m.backPillarLeft, m.baseSkirtFront, m.ceilingSkirtFront, m.frontPillarRight, m.frontPillarLeft })
            {
                p.render(pose, vc, light, overlay, tint);
            }
        }
        m.backWall.render(pose, vc, light, overlay, tint);
        m.sideWallLeft.render(pose, vc, light, overlay, tint);
        m.sideWallRight.render(pose, vc, light, overlay, tint);
        doors(m.doorLeft, m.doorRight, prog);
        m.doorRight.render(pose, vc, light, overlay, tint);
        m.doorLeft.render(pose, vc, light, overlay, tint);
    }

    @Override
    public AABB getRenderBoundingBox(ShellMachineBlockEntity be)
    {
        return be.renderBox();
    }

    @Override
    public int getViewDistance()
    {
        return SyncClient.zoomTimer > 0 ? 128 : 96; // seen from the zoomed-out camera too
    }
}
