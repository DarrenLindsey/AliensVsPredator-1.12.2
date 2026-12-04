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
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import org.avp.AliensVsPredator;
import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * A body falling apart into skin-coloured pixels: a dying player's old body, or a stored/finished shell that was
 * destroyed. Re-implements Sync's EntityShellDestruction/ModelPixel effect by iChun (LGPL-3.0): instead of re-stitching
 * the skin into textures, each pixel samples its own texel of the skin.
 */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class ShellShatter
{
    private static final int LIFE = 110;
    private static final List<Effect> EFFECTS = new ArrayList<>();

    /** One surface voxel of the body: position (blocks, body-local), velocity, and the skin texel it shows. */
    private record Pixel(float[] p, float[] v, float u, float vv)
    {
    }

    private static final class Effect
    {
        final Vec3 origin;
        final float yaw;
        final PlayerSkin skin;
        final List<Pixel> pixels = new ArrayList<>();
        int age;

        Effect(Vec3 origin, float yaw, PlayerSkin skin)
        {
            this.origin = origin;
            this.yaw = yaw;
            this.skin = skin;
        }
    }

    public static void spawn(Vec3 origin, float yaw, PlayerSkin skin)
    {
        Effect e = new Effect(origin, yaw, skin);
        Random rand = new Random();
        boolean slim = skin.model() == PlayerSkin.Model.SLIM;
        // part: model x0, y0 (pixels, y down from the top of the head), z0, size w h d, skin u v
        part(e, rand, -4, 0, -4, 8, 8, 8, 0, 0);        // head
        part(e, rand, -4, 8, -2, 8, 12, 4, 16, 16);     // body
        part(e, rand, slim ? -7 : -8, 8, -2, slim ? 3 : 4, 12, 4, 40, 16); // right arm
        part(e, rand, 4, 8, -2, slim ? 3 : 4, 12, 4, 32, 48);              // left arm
        part(e, rand, -4, 20, -2, 4, 12, 4, 0, 16);     // right leg
        part(e, rand, 0, 20, -2, 4, 12, 4, 16, 48);     // left leg
        EFFECTS.add(e);
    }

    private static void part(Effect e, Random rand, int x0, int y0, int z0, int w, int h, int d, int u0, int v0)
    {
        for (int x = 0; x < w; x++)
        {
            for (int y = 0; y < h; y++)
            {
                for (int z = 0; z < d; z++)
                {
                    boolean surface = x == 0 || x == w - 1 || y == 0 || y == h - 1 || z == 0 || z == d - 1;
                    if (!surface)
                    {
                        continue;
                    }
                    int tu, tv;
                    if (z == 0)
                    {
                        tu = u0 + d + x;
                        tv = v0 + d + y;
                    }
                    else if (z == d - 1)
                    {
                        tu = u0 + 2 * d + w + (w - 1 - x);
                        tv = v0 + d + y;
                    }
                    else if (x == 0)
                    {
                        tu = u0 + (d - 1 - z);
                        tv = v0 + d + y;
                    }
                    else if (x == w - 1)
                    {
                        tu = u0 + d + w + z;
                        tv = v0 + d + y;
                    }
                    else if (y == 0)
                    {
                        tu = u0 + d + x;
                        tv = v0 + z;
                    }
                    else
                    {
                        tu = u0 + d + w + x;
                        tv = v0 + z;
                    }
                    // body-local position in blocks: +x to the body's left, y up from the feet, +z forward
                    float px = -(x0 + x + 0.5F) / 16F;
                    float py = (32F - (y0 + y + 0.5F)) / 16F;
                    float pz = -(z0 + z + 0.5F) / 16F;
                    float[] v = { (rand.nextFloat() - 0.5F) * 0.12F + px * 0.08F, rand.nextFloat() * 0.18F, (rand.nextFloat() - 0.5F) * 0.12F + pz * 0.08F };
                    e.pixels.add(new Pixel(new float[] { px, py, pz }, v, (tu + 0.5F) / 64F, (tv + 0.5F) / 64F));
                }
            }
        }
    }

    public static void tick()
    {
        Iterator<Effect> it = EFFECTS.iterator();
        while (it.hasNext())
        {
            Effect e = it.next();
            if (++e.age > LIFE)
            {
                it.remove();
                continue;
            }
            if (e.age < 8)
            {
                continue; // it stands for a moment before it falls apart
            }
            for (Pixel p : e.pixels)
            {
                p.p()[0] += p.v()[0];
                p.p()[1] += p.v()[1];
                p.p()[2] += p.v()[2];
                p.v()[1] -= 0.04F;
                if (p.p()[1] < 0.03F)
                {
                    p.p()[1] = 0.03F;
                    p.v()[0] *= 0.6F;
                    p.v()[2] *= 0.6F;
                    p.v()[1] = 0F;
                }
            }
        }
    }

    public static void clear()
    {
        EFFECTS.clear();
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event)
    {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || EFFECTS.isEmpty())
        {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float s = 1F / 32F;
        for (Effect e : EFFECTS)
        {
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(e.origin.add(0, 0.5, 0)));
            float fade = e.age > LIFE - 20 ? (LIFE - e.age) / 20F : 1F;
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(e.skin.texture()));
            pose.pushPose();
            pose.translate(e.origin.x - cam.x, e.origin.y - cam.y, e.origin.z - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(-e.yaw));
            Matrix4f m = pose.last().pose();
            for (Pixel p : e.pixels)
            {
                cube(vc, pose.last(), m, p.p()[0], p.p()[1], p.p()[2], s * fade, p.u(), p.vv(), light);
            }
            pose.popPose();
        }
        buffers.endBatch(RenderType.entityTranslucent(EFFECTS.get(0).skin.texture()));
    }

    private static void cube(VertexConsumer vc, PoseStack.Pose last, Matrix4f m, float x, float y, float z, float r, float u, float v, int light)
    {
        float[][] faces = {
                { 0, 1, 0, -1, 1, -1, -1, 1, 1, 1, 1, 1, 1, 1, -1 }, { 0, -1, 0, -1, -1, 1, -1, -1, -1, 1, -1, -1, 1, -1, 1 },
                { 0, 0, -1, -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1, -1 }, { 0, 0, 1, 1, -1, 1, 1, 1, 1, -1, 1, 1, -1, -1, 1 },
                { -1, 0, 0, -1, -1, 1, -1, 1, 1, -1, 1, -1, -1, -1, -1 }, { 1, 0, 0, 1, -1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1 } };
        for (float[] f : faces)
        {
            for (int i = 0; i < 4; i++)
            {
                vc.addVertex(m, x + f[3 + i * 3] * r, y + f[4 + i * 3] * r, z + f[5 + i * 3] * r).setColor(255, 255, 255, 255).setUv(u, v)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, f[0], f[1], f[2]);
            }
        }
    }

    private ShellShatter()
    {
    }
}
