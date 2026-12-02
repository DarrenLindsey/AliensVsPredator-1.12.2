/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.client;

import java.util.List;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.sync.ShellState;
import org.avp.sync.Sync;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * The radial sync menu shown inside a Shell Storage: your shells in a ring, the one you point at grows, click to
 * sync. Derived from Sync's EventHandlerClient render code by iChun (LGPL-3.0); the stencilled ring is drawn here
 * as a triangle strip.
 */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class SyncRadialMenu
{
    private static final ResourceLocation HOME = Sync.id("textures/sync/home.png");

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event)
    {
        if (!SyncClient.radialShow)
        {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        int w = g.guiWidth(), h = g.guiHeight();
        double mag = Math.sqrt(SyncClient.radialDeltaX * SyncClient.radialDeltaX + SyncClient.radialDeltaY * SyncClient.radialDeltaY);
        float prog = Mth.clamp((3F - SyncClient.radialTime + pt) / 3F, 0F, 1F);
        int radius = (int) (80 * Math.pow(prog, 0.5D));
        if (!mc.options.hideGui)
        {
            float outer = (mag > 0.8 ? 0.85F : 0.82F) * prog * 257F / 2F;
            float inner = 0.44F * prog * 257F / 2F;
            ring(g, w / 2F, h / 2F, inner, outer, mag > 0.8 ? 0.6F : 0.4F);
        }
        List<ShellState> shells = SyncClient.selectableShells();
        ShellState selected = SyncClient.selectedShell(shells);
        SyncClient.forceRender = true;
        try
        {
            for (int i = 0; i < shells.size(); i++)
            {
                double angle = Math.PI * 2 * i / shells.size() - Math.toRadians(90D);
                ShellState s = shells.get(i);
                boolean isSelected = s == selected;
                int x = w / 2 + (int) (radius * Math.cos(angle));
                int y = (h + 32) / 2 + (int) (radius * Math.sin(angle));
                drawShell(g, s, x, y, 16 * prog + (float) (isSelected ? 6 * mag : 0), isSelected);
            }
        }
        finally
        {
            SyncClient.forceRender = false;
        }
        drawSelectedText(g, mc.font, w, h, selected);
    }

    private static void ring(GuiGraphics g, float cx, float cy, float inner, float outer, float alpha)
    {
        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int steps = 100;
        for (int i = 0; i <= steps; i++)
        {
            double a = Math.PI * 2 * i / steps;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            b.addVertex(m, cx + c * outer, cy + s * outer, 0).setColor(0F, 0F, 0F, alpha);
            b.addVertex(m, cx + c * inner, cy + s * inner, 0).setColor(0F, 0F, 0F, alpha);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private static void drawShell(GuiGraphics g, ShellState state, int x, int y, float scale, boolean selected)
    {
        int info = AvpConfig.CLIENT.syncShowShellInfo.get();
        if (state.playerState instanceof LivingEntity ent)
        {
            float px = info == 2 ? x - 8 : x;
            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI).rotateX((float) Math.toRadians(15)).rotateY((float) Math.toRadians(25 + 180));
            boolean building = state.isConstructor && state.buildProgress < Sync.constructionPower();
            if (building)
            {
                // an unfinished shell: a dim silhouette (Sync drew the half-printed shell here)
                RenderSystem.setShaderColor(0.35F, 0.35F, 0.35F, 1F);
            }
            InventoryScreen.renderEntityInInventory(g, px, y, scale, new Vector3f(0, 0, 0), pose, null, ent);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        }
        Font font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(x, y, 200);
        String prefix = selected ? ChatFormatting.YELLOW.toString() : "";
        if (info > 0)
        {
            g.pose().pushPose();
            g.pose().scale(0.75F, 0.75F, 0.75F);
            if (!state.name.isEmpty())
            {
                g.drawString(font, prefix + state.name, (int) (-5 - font.width(prefix + state.name) / 2 * 0.75F), 5, 0xFFFFFF);
            }
            if (info == 2)
            {
                g.pose().scale(0.75F, 0.75F, 0.75F);
                g.drawString(font, prefix + state.pos.getX(), state.pos.getX() < 0 ? 2 : 8, -52, 0xFFFFFF);
                g.drawString(font, prefix + state.pos.getY(), state.pos.getY() < 0 ? 2 : 8, -42, 0xFFFFFF);
                g.drawString(font, prefix + state.pos.getZ(), state.pos.getZ() < 0 ? 2 : 8, -32, 0xFFFFFF);
                g.drawString(font, prefix + state.dimName(), 8, -22, 0xFFFFFF);
            }
            if (state.isHome)
            {
                g.blit(HOME, 10, -11, 12, 12, 0, 0, 16, 16, 16, 16);
            }
            g.pose().popPose();
        }
        int need = Sync.constructionPower();
        if (state.buildProgress < need)
        {
            g.pose().pushPose();
            g.pose().scale(1.5F, 1.5F, 1.5F);
            String pct = ChatFormatting.RED.toString() + (int) Math.floor(state.buildProgress / need * 100) + "%";
            g.drawString(font, pct, (int) (6 - font.width(pct) / 2 * 1.5F), -14, 0xFFFFFF);
            g.pose().popPose();
        }
        else if (state.isConstructor)
        {
            g.pose().pushPose();
            g.pose().scale(0.75F, 0.75F, 0.75F);
            String done = Component.translatable("gui.done").getString();
            g.drawString(font, done, (int) (-3 - font.width(done) / 2 * 0.75F), -14, 0xFFC800);
            g.pose().popPose();
        }
        g.pose().popPose();
    }

    private static void drawSelectedText(GuiGraphics g, Font font, int w, int h, ShellState state)
    {
        g.pose().pushPose();
        g.pose().translate(w / 2F, (h - 20) / 2F, 300);
        if (state != null)
        {
            String y = ChatFormatting.YELLOW.toString();
            if (state.name.isEmpty())
            {
                centred(g, font, y + state.pos.toShortString(), 5);
                centred(g, font, y + state.dimName(), 15);
            }
            else
            {
                centred(g, font, y + state.pos.toShortString(), 0);
                centred(g, font, y + state.name, 10);
                centred(g, font, y + state.dimName(), 20);
            }
        }
        else
        {
            centred(g, font, Component.translatable("gui.cancel").getString(), 10);
        }
        g.pose().popPose();
    }

    private static void centred(GuiGraphics g, Font font, String text, int y)
    {
        g.drawString(font, text, -font.width(text) / 2, y, 0xFFFFFF);
    }

    private SyncRadialMenu()
    {
    }
}
