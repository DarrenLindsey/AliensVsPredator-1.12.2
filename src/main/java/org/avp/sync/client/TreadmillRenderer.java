/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.client;

import org.avp.sync.Sync;
import org.avp.sync.TreadmillBlockEntity;
import org.avp.sync.client.model.TreadmillModel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/** Draws the treadmill and keeps its runner facing forward, legs going. Derived from Sync's TileRendererTreadmill by iChun (LGPL-3.0). */
public class TreadmillRenderer implements BlockEntityRenderer<TreadmillBlockEntity>
{
    public static final ResourceLocation TEXTURE = Sync.id("textures/sync/treadmill.png");
    private final TreadmillModel model;

    public TreadmillRenderer(BlockEntityRendererProvider.Context ctx)
    {
        model = new TreadmillModel(ctx.bakeLayer(TreadmillModel.LAYER));
    }

    public TreadmillRenderer(TreadmillModel model)
    {
        this.model = model;
    }

    @Override
    public void render(TreadmillBlockEntity tm, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
    {
        pose.pushPose();
        pose.translate(0.5, 0.75, 0.5);
        pose.scale(-0.5F, -0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(tm.face().toYRot()));
        model.root().render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay);
        pose.popPose();
        if (tm.latchedEnt != null)
        {
            float yaw = tm.face().getOpposite().toYRot();
            tm.latchedEnt.yBodyRot = tm.latchedEnt.yBodyRotO = tm.latchedEnt.yHeadRot = tm.latchedEnt.yHeadRotO = yaw;
        }
    }

    @Override
    public AABB getRenderBoundingBox(TreadmillBlockEntity be)
    {
        return be.renderBox();
    }
}
