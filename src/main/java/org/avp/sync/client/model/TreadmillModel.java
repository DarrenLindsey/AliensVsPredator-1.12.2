/*
 * AliensVsPredator - shell syncing, ported from Sync by iChun (https://github.com/iChun/Sync).
 * Copyright (C) iChun and Sync contributors; NeoForge 1.21.1 port for AliensVsPredator.
 *
 * This file is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, version 3.
 * It is distributed WITHOUT ANY WARRANTY; see META-INF/licenses/sync/COPYING.LESSER and COPYING.
 */
package org.avp.sync.client.model;

import java.util.LinkedHashMap;
import java.util.Map;

import org.avp.AliensVsPredator;
import org.avp.client.model.GeneratedModel;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Geometry converted automatically from the 1.12.2 ModelTreadmill by tools/convert_models.py.
 * Re-running the script overwrites this file - put custom code in another class.
 */
@SuppressWarnings("unused")
public class TreadmillModel implements GeneratedModel
{
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "treadmill"), "main");

    private final ModelPart root;
    private final Map<String, ModelPart> parts = new LinkedHashMap<>();
    public final ModelPart track;
    public final ModelPart footLegL;
    public final ModelPart footLegR;
    public final ModelPart foorFront;
    public final ModelPart dashboard;
    public final ModelPart supportR;
    public final ModelPart supportL;
    public final ModelPart skirtL;
    public final ModelPart skirtR;
    public final ModelPart sideGuardLTop;
    public final ModelPart sideGuardLFront;
    public final ModelPart sideGuardLBack;
    public final ModelPart sideGuardRTop;
    public final ModelPart sideGuardRFront;
    public final ModelPart sideGuardRBack;
    public final ModelPart sideGuardL;
    public final ModelPart sideGuardR;

    public TreadmillModel(ModelPart root)
    {
        this.root = root;
        this.track = root.getChild("track");
        this.parts.put("track", this.track);
        this.footLegL = root.getChild("footLegL");
        this.parts.put("footLegL", this.footLegL);
        this.footLegR = root.getChild("footLegR");
        this.parts.put("footLegR", this.footLegR);
        this.foorFront = root.getChild("foorFront");
        this.parts.put("foorFront", this.foorFront);
        this.dashboard = root.getChild("dashboard");
        this.parts.put("dashboard", this.dashboard);
        this.supportR = root.getChild("supportR");
        this.parts.put("supportR", this.supportR);
        this.supportL = root.getChild("supportL");
        this.parts.put("supportL", this.supportL);
        this.skirtL = root.getChild("skirtL");
        this.parts.put("skirtL", this.skirtL);
        this.skirtR = root.getChild("skirtR");
        this.parts.put("skirtR", this.skirtR);
        this.sideGuardLTop = root.getChild("sideGuardLTop");
        this.parts.put("sideGuardLTop", this.sideGuardLTop);
        this.sideGuardLFront = root.getChild("sideGuardLFront");
        this.parts.put("sideGuardLFront", this.sideGuardLFront);
        this.sideGuardLBack = root.getChild("sideGuardLBack");
        this.parts.put("sideGuardLBack", this.sideGuardLBack);
        this.sideGuardRTop = root.getChild("sideGuardRTop");
        this.parts.put("sideGuardRTop", this.sideGuardRTop);
        this.sideGuardRFront = root.getChild("sideGuardRFront");
        this.parts.put("sideGuardRFront", this.sideGuardRFront);
        this.sideGuardRBack = root.getChild("sideGuardRBack");
        this.parts.put("sideGuardRBack", this.sideGuardRBack);
        this.sideGuardL = root.getChild("sideGuardL");
        this.parts.put("sideGuardL", this.sideGuardL);
        this.sideGuardR = root.getChild("sideGuardR");
        this.parts.put("sideGuardR", this.sideGuardR);
    }

    @Override
    public ModelPart root()
    {
        return root;
    }

    @Override
    public Map<String, ModelPart> parts()
    {
        return parts;
    }

    public static LayerDefinition createLayer()
    {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_track = root.addOrReplaceChild("track",
                CubeListBuilder.create().texOffs(0, 0).addBox(-9.0F, 0.0F, -16.0F, 18.0F, 4.0F, 62.0F),
                PartPose.offsetAndRotation(0.0F, 17.0F, 1.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_footLegL = root.addOrReplaceChild("footLegL",
                CubeListBuilder.create().texOffs(0, 66).addBox(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 34.0F),
                PartPose.offset(12.5F, 22.0F, -16.0F));
        PartDefinition p_footLegR = root.addOrReplaceChild("footLegR",
                CubeListBuilder.create().texOffs(0, 66).addBox(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 34.0F),
                PartPose.offset(-13.5F, 22.0F, -16.0F));
        PartDefinition p_foorFront = root.addOrReplaceChild("foorFront",
                CubeListBuilder.create().texOffs(0, 0).addBox(-12.5F, 0.0F, 0.0F, 25.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, 22.0F, -16.0F));
        PartDefinition p_dashboard = root.addOrReplaceChild("dashboard",
                CubeListBuilder.create().texOffs(0, 3).addBox(-13.0F, 0.0F, 0.0F, 26.0F, 10.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 6.0F, -15.0F, 1.134464F, 0.0F, 0.0F));
        PartDefinition p_supportR = root.addOrReplaceChild("supportR",
                CubeListBuilder.create().texOffs(0, 66).addBox(0.0F, 0.0F, -1.0F, 1.0F, 15.0F, 2.0F),
                PartPose.offset(-13.5F, 7.0F, -11.0F));
        PartDefinition p_supportL = root.addOrReplaceChild("supportL",
                CubeListBuilder.create().texOffs(0, 66).addBox(0.0F, 0.0F, -1.0F, 1.0F, 15.0F, 2.0F),
                PartPose.offset(12.5F, 7.0F, -11.0F));
        PartDefinition p_skirtL = root.addOrReplaceChild("skirtL",
                CubeListBuilder.create().texOffs(98, 3).addBox(-2.0F, 0.0F, -16.0F, 4.0F, 5.0F, 64.0F),
                PartPose.offsetAndRotation(11.0F, 16.5F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_skirtR = root.addOrReplaceChild("skirtR",
                CubeListBuilder.create().texOffs(98, 3).addBox(-2.0F, 0.0F, -16.0F, 4.0F, 5.0F, 64.0F),
                PartPose.offsetAndRotation(-11.0F, 16.5F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_sideGuardLTop = root.addOrReplaceChild("sideGuardLTop",
                CubeListBuilder.create().texOffs(70, 72).addBox(0.0F, 2.0F, 1.0F, 1.0F, 1.0F, 32.0F),
                PartPose.offsetAndRotation(12.5F, 5.0F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_sideGuardLFront = root.addOrReplaceChild("sideGuardLFront",
                CubeListBuilder.create().texOffs(146, 0).addBox(0.0F, 3.0F, 1.0F, 1.0F, 11.0F, 1.0F),
                PartPose.offsetAndRotation(12.5F, 5.0F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_sideGuardLBack = root.addOrReplaceChild("sideGuardLBack",
                CubeListBuilder.create().texOffs(146, 0).addBox(0.0F, 3.0F, 32.0F, 1.0F, 11.0F, 1.0F),
                PartPose.offsetAndRotation(12.5F, 5.0F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_sideGuardRTop = root.addOrReplaceChild("sideGuardRTop",
                CubeListBuilder.create().texOffs(70, 72).addBox(0.0F, 2.0F, 1.0F, 1.0F, 1.0F, 32.0F),
                PartPose.offsetAndRotation(-13.5F, 5.0F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_sideGuardRFront = root.addOrReplaceChild("sideGuardRFront",
                CubeListBuilder.create().texOffs(146, 0).addBox(0.0F, 3.0F, 1.0F, 1.0F, 11.0F, 1.0F),
                PartPose.offsetAndRotation(-13.5F, 5.0F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_sideGuardRBack = root.addOrReplaceChild("sideGuardRBack",
                CubeListBuilder.create().texOffs(146, 0).addBox(0.0F, 3.0F, 32.0F, 1.0F, 11.0F, 1.0F),
                PartPose.offsetAndRotation(-13.5F, 5.0F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_sideGuardL = root.addOrReplaceChild("sideGuardL",
                CubeListBuilder.create().texOffs(180, 0).addBox(0.0F, 3.0F, 2.0F, 0.0F, 10.0F, 30.0F),
                PartPose.offsetAndRotation(13.1F, 5.0F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        PartDefinition p_sideGuardR = root.addOrReplaceChild("sideGuardR",
                CubeListBuilder.create().texOffs(180, 0).addBox(0.0F, 3.0F, 2.0F, 0.0F, 10.0F, 30.0F),
                PartPose.offsetAndRotation(-13.1F, 5.0F, 0.0F, -0.0436332F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }
}
