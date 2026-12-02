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
 * Geometry converted automatically from the 1.12.2 ModelShellConstructor by tools/convert_models.py.
 * Re-running the script overwrites this file - put custom code in another class.
 */
@SuppressWarnings("unused")
public class ShellConstructorModel implements GeneratedModel
{
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "shell_constructor"), "main");

    private final ModelPart root;
    private final Map<String, ModelPart> parts = new LinkedHashMap<>();
    public final ModelPart base;
    public final ModelPart ceiling;
    public final ModelPart baseSkirtBack;
    public final ModelPart ceilingSkirtBack;
    public final ModelPart baseSkirtLeft;
    public final ModelPart baseSkirtRight;
    public final ModelPart ceilingSkirtRight;
    public final ModelPart ceilingSkirtLeft;
    public final ModelPart backWall;
    public final ModelPart backPillarRight;
    public final ModelPart backPillarLeft;
    public final ModelPart sideWallLeft;
    public final ModelPart sideWallRight;
    public final ModelPart baseSkirtFront;
    public final ModelPart ceilingSkirtFront;
    public final ModelPart frontPillarRight;
    public final ModelPart frontPillarLeft;
    public final ModelPart bodyPixel;
    public final ModelPart bodyLayer;
    public final ModelPart armLayer;
    public final ModelPart headLayer;
    public final ModelPart printerR;
    public final ModelPart printerL;
    public final ModelPart sprayGStand;
    public final ModelPart sprayRStand;
    public final ModelPart sprayBStand;
    public final ModelPart sprayerG;
    public final ModelPart sprayerR;
    public final ModelPart sprayerB;
    public final ModelPart doorRight;
    public final ModelPart doorLeft;
    public final ModelPart stencilBuffer;

    public ShellConstructorModel(ModelPart root)
    {
        this.root = root;
        this.base = root.getChild("base");
        this.parts.put("base", this.base);
        this.ceiling = root.getChild("ceiling");
        this.parts.put("ceiling", this.ceiling);
        this.baseSkirtBack = root.getChild("baseSkirtBack");
        this.parts.put("baseSkirtBack", this.baseSkirtBack);
        this.ceilingSkirtBack = root.getChild("ceilingSkirtBack");
        this.parts.put("ceilingSkirtBack", this.ceilingSkirtBack);
        this.baseSkirtLeft = root.getChild("baseSkirtLeft");
        this.parts.put("baseSkirtLeft", this.baseSkirtLeft);
        this.baseSkirtRight = root.getChild("baseSkirtRight");
        this.parts.put("baseSkirtRight", this.baseSkirtRight);
        this.ceilingSkirtRight = root.getChild("ceilingSkirtRight");
        this.parts.put("ceilingSkirtRight", this.ceilingSkirtRight);
        this.ceilingSkirtLeft = root.getChild("ceilingSkirtLeft");
        this.parts.put("ceilingSkirtLeft", this.ceilingSkirtLeft);
        this.backWall = root.getChild("backWall");
        this.parts.put("backWall", this.backWall);
        this.backPillarRight = root.getChild("backPillarRight");
        this.parts.put("backPillarRight", this.backPillarRight);
        this.backPillarLeft = root.getChild("backPillarLeft");
        this.parts.put("backPillarLeft", this.backPillarLeft);
        this.sideWallLeft = root.getChild("sideWallLeft");
        this.parts.put("sideWallLeft", this.sideWallLeft);
        this.sideWallRight = root.getChild("sideWallRight");
        this.parts.put("sideWallRight", this.sideWallRight);
        this.baseSkirtFront = root.getChild("baseSkirtFront");
        this.parts.put("baseSkirtFront", this.baseSkirtFront);
        this.ceilingSkirtFront = root.getChild("ceilingSkirtFront");
        this.parts.put("ceilingSkirtFront", this.ceilingSkirtFront);
        this.frontPillarRight = root.getChild("frontPillarRight");
        this.parts.put("frontPillarRight", this.frontPillarRight);
        this.frontPillarLeft = root.getChild("frontPillarLeft");
        this.parts.put("frontPillarLeft", this.frontPillarLeft);
        this.bodyPixel = root.getChild("bodyPixel");
        this.parts.put("bodyPixel", this.bodyPixel);
        this.bodyLayer = root.getChild("bodyLayer");
        this.parts.put("bodyLayer", this.bodyLayer);
        this.armLayer = root.getChild("armLayer");
        this.parts.put("armLayer", this.armLayer);
        this.headLayer = root.getChild("headLayer");
        this.parts.put("headLayer", this.headLayer);
        this.printerR = root.getChild("printerR");
        this.parts.put("printerR", this.printerR);
        this.printerL = root.getChild("printerL");
        this.parts.put("printerL", this.printerL);
        this.sprayGStand = root.getChild("sprayGStand");
        this.parts.put("sprayGStand", this.sprayGStand);
        this.sprayRStand = root.getChild("sprayRStand");
        this.parts.put("sprayRStand", this.sprayRStand);
        this.sprayBStand = root.getChild("sprayBStand");
        this.parts.put("sprayBStand", this.sprayBStand);
        this.sprayerG = root.getChild("sprayerG");
        this.parts.put("sprayerG", this.sprayerG);
        this.sprayerR = root.getChild("sprayerR");
        this.parts.put("sprayerR", this.sprayerR);
        this.sprayerB = root.getChild("sprayerB");
        this.parts.put("sprayerB", this.sprayerB);
        this.doorRight = root.getChild("doorRight");
        this.parts.put("doorRight", this.doorRight);
        this.doorLeft = root.getChild("doorLeft");
        this.parts.put("doorLeft", this.doorLeft);
        this.stencilBuffer = root.getChild("stencilBuffer");
        this.parts.put("stencilBuffer", this.stencilBuffer);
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
        PartDefinition p_base = root.addOrReplaceChild("base",
                CubeListBuilder.create().texOffs(64, 62).addBox(-16.0F, 0.0F, -16.0F, 32.0F, 1.0F, 32.0F),
                PartPose.offset(0.0F, 23.0F, 0.0F));
        PartDefinition p_ceiling = root.addOrReplaceChild("ceiling",
                CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, 0.0F, -16.0F, 32.0F, 2.0F, 32.0F),
                PartPose.offset(0.0F, -40.0F, 0.0F));
        PartDefinition p_baseSkirtBack = root.addOrReplaceChild("baseSkirtBack",
                CubeListBuilder.create().texOffs(0, 34).addBox(-16.0F, 0.0F, -1.0F, 32.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, 22.0F, 14.0F));
        PartDefinition p_ceilingSkirtBack = root.addOrReplaceChild("ceilingSkirtBack",
                CubeListBuilder.create().texOffs(0, 34).addBox(-16.0F, 0.0F, -1.0F, 32.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, -38.0F, 14.0F));
        PartDefinition p_baseSkirtLeft = root.addOrReplaceChild("baseSkirtLeft",
                CubeListBuilder.create().texOffs(0, 38).addBox(-1.0F, 0.0F, -16.0F, 3.0F, 1.0F, 27.0F),
                PartPose.offset(14.0F, 22.0F, 2.0F));
        PartDefinition p_baseSkirtRight = root.addOrReplaceChild("baseSkirtRight",
                CubeListBuilder.create().texOffs(0, 38).addBox(-1.0F, 0.0F, -16.0F, 3.0F, 1.0F, 27.0F),
                PartPose.offset(-15.0F, 22.0F, 2.0F));
        PartDefinition p_ceilingSkirtRight = root.addOrReplaceChild("ceilingSkirtRight",
                CubeListBuilder.create().texOffs(0, 38).addBox(-1.0F, 0.0F, -16.0F, 3.0F, 1.0F, 27.0F),
                PartPose.offset(-15.0F, -38.0F, 2.0F));
        PartDefinition p_ceilingSkirtLeft = root.addOrReplaceChild("ceilingSkirtLeft",
                CubeListBuilder.create().texOffs(0, 38).addBox(-1.0F, 0.0F, -16.0F, 3.0F, 1.0F, 27.0F),
                PartPose.offset(14.0F, -38.0F, 2.0F));
        PartDefinition p_backWall = root.addOrReplaceChild("backWall",
                CubeListBuilder.create().texOffs(0, 66).addBox(-16.0F, 0.0F, 0.0F, 26.0F, 59.0F, 1.0F),
                PartPose.offset(3.0F, -37.0F, 14.0F));
        PartDefinition p_backPillarRight = root.addOrReplaceChild("backPillarRight",
                CubeListBuilder.create().texOffs(0, 126).addBox(0.0F, 0.0F, 0.0F, 3.0F, 59.0F, 3.0F),
                PartPose.offset(-16.0F, -37.0F, 13.0F));
        PartDefinition p_backPillarLeft = root.addOrReplaceChild("backPillarLeft",
                CubeListBuilder.create().texOffs(0, 126).addBox(0.0F, 0.0F, 0.0F, 3.0F, 59.0F, 3.0F),
                PartPose.offset(13.0F, -37.0F, 13.0F));
        PartDefinition p_sideWallLeft = root.addOrReplaceChild("sideWallLeft",
                CubeListBuilder.create().texOffs(12, 126).addBox(0.0F, 0.0F, 0.0F, 1.0F, 59.0F, 27.0F),
                PartPose.offset(15.05F, -37.0F, -14.0F));
        PartDefinition p_sideWallRight = root.addOrReplaceChild("sideWallRight",
                CubeListBuilder.create().texOffs(12, 126).addBox(0.0F, 0.0F, 0.0F, 1.0F, 59.0F, 27.0F),
                PartPose.offset(-16.05F, -37.0F, -14.0F));
        PartDefinition p_baseSkirtFront = root.addOrReplaceChild("baseSkirtFront",
                CubeListBuilder.create().texOffs(70, 34).addBox(-16.0F, 0.0F, -1.0F, 26.0F, 1.0F, 3.0F),
                PartPose.offset(3.0F, 22.0F, -13.0F));
        PartDefinition p_ceilingSkirtFront = root.addOrReplaceChild("ceilingSkirtFront",
                CubeListBuilder.create().texOffs(70, 34).addBox(-16.0F, 0.0F, -1.0F, 26.0F, 1.0F, 3.0F),
                PartPose.offset(3.0F, -38.0F, -13.0F));
        PartDefinition p_frontPillarRight = root.addOrReplaceChild("frontPillarRight",
                CubeListBuilder.create().texOffs(60, 38).addBox(0.0F, -7.0F, 0.0F, 1.0F, 61.0F, 1.0F),
                PartPose.offset(-16.0F, -31.0F, -15.0F));
        PartDefinition p_frontPillarLeft = root.addOrReplaceChild("frontPillarLeft",
                CubeListBuilder.create().texOffs(60, 38).addBox(0.0F, -7.0F, 0.0F, 1.0F, 61.0F, 1.0F),
                PartPose.offset(15.0F, -31.0F, -15.0F));
        PartDefinition p_bodyPixel = root.addOrReplaceChild("bodyPixel",
                CubeListBuilder.create().texOffs(192, 200).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(22.0F, 0.0F, 0.0F));
        PartDefinition p_bodyLayer = root.addOrReplaceChild("bodyLayer",
                CubeListBuilder.create().texOffs(192, 200).addBox(-8.0F, -1.0F, -4.0F, 16.0F, 2.0F, 8.0F),
                PartPose.offset(35.0F, 0.0F, 0.0F));
        PartDefinition p_armLayer = root.addOrReplaceChild("armLayer",
                CubeListBuilder.create().texOffs(192, 200).addBox(-4.0F, -1.0F, -4.0F, 8.0F, 2.0F, 8.0F),
                PartPose.offset(49.0F, 0.0F, 0.0F));
        PartDefinition p_headLayer = root.addOrReplaceChild("headLayer",
                CubeListBuilder.create().texOffs(192, 200).addBox(-8.0F, -1.0F, -8.0F, 16.0F, 2.0F, 16.0F),
                PartPose.offset(35.0F, 8.0F, 0.0F));
        PartDefinition p_printerR = root.addOrReplaceChild("printerR",
                CubeListBuilder.create().texOffs(54, 66).addBox(0.0F, -1.0F, -1.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-14.0F, 21.0F, 13.0F, 0.0F, 0.7853982F, 0.0F));
        PartDefinition p_printerL = root.addOrReplaceChild("printerL",
                CubeListBuilder.create().texOffs(54, 66).addBox(-1.0F, -1.0F, -1.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(14.0F, 21.0F, 13.0F, 0.0F, -0.7853982F, 0.0F));
        PartDefinition p_sprayGStand = root.addOrReplaceChild("sprayGStand",
                CubeListBuilder.create().texOffs(128, 0).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 32.0F, 1.0F),
                PartPose.offsetAndRotation(11.0F, -8.0F, -9.0F, 0.0F, -0.7853982F, 0.0F));
        PartDefinition p_sprayRStand = root.addOrReplaceChild("sprayRStand",
                CubeListBuilder.create().texOffs(128, 0).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 32.0F, 1.0F),
                PartPose.offsetAndRotation(-11.0F, -8.0F, -9.0F, 0.0F, 0.7853982F, 0.0F));
        PartDefinition p_sprayBStand = root.addOrReplaceChild("sprayBStand",
                CubeListBuilder.create().texOffs(128, 0).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 32.0F, 1.0F),
                PartPose.offset(0.0F, -8.0F, 12.0F));
        PartDefinition p_sprayerG = root.addOrReplaceChild("sprayerG",
                CubeListBuilder.create().texOffs(132, 0).addBox(-1.0F, 0.0F, -0.55F, 2.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(11.0F, -9.0F, -9.0F, 0.0F, -0.7853982F, 0.0F));
        PartDefinition p_sprayerR = root.addOrReplaceChild("sprayerR",
                CubeListBuilder.create().texOffs(132, 0).addBox(-1.0F, 0.0F, -0.55F, 2.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(-11.0F, -9.0F, -9.0F, 0.0F, 0.7853982F, 0.0F));
        PartDefinition p_sprayerB = root.addOrReplaceChild("sprayerB",
                CubeListBuilder.create().texOffs(132, 0).addBox(-1.0F, 0.0F, -1.45F, 2.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, -9.0F, 12.0F));
        PartDefinition p_doorRight = root.addOrReplaceChild("doorRight",
                CubeListBuilder.create().texOffs(140, 0).addBox(-0.5F, -30.0F, 0.0F, 15.0F, 61.0F, 1.0F),
                PartPose.offset(-14.5F, -8.0F, -15.0F));
        PartDefinition p_doorLeft = root.addOrReplaceChild("doorLeft",
                CubeListBuilder.create().texOffs(140, 0).addBox(-14.5F, -30.0F, 0.0F, 15.0F, 61.0F, 1.0F),
                PartPose.offset(14.5F, -8.0F, -15.0F));
        PartDefinition p_stencilBuffer = root.addOrReplaceChild("stencilBuffer",
                CubeListBuilder.create().texOffs(0, 0).addBox(-17.0F, 0.5F, -8.5F, 34.0F, 60.0F, 17.0F),
                PartPose.offset(0.0F, -9.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
