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
 * Geometry converted automatically from the 1.12.2 ModelShellStorage by tools/convert_models.py.
 * Re-running the script overwrites this file - put custom code in another class.
 */
@SuppressWarnings("unused")
public class ShellStorageModel implements GeneratedModel
{
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "shell_storage"), "main");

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
    public final ModelPart backSupport1;
    public final ModelPart backPillarRight;
    public final ModelPart backPillarLeft;
    public final ModelPart sideWallLeft;
    public final ModelPart sideWallRight;
    public final ModelPart baseSkirtFront;
    public final ModelPart ceilingSkirtFront;
    public final ModelPart frontPillarRight;
    public final ModelPart frontPillarLeft;
    public final ModelPart doorRight;
    public final ModelPart doorLeft;
    public final ModelPart bracketFeetFront;
    public final ModelPart bracketFeetBack;
    public final ModelPart bracketFeetRight;
    public final ModelPart bracketFeetLeft;
    public final ModelPart bracketFeetSupportRight;
    public final ModelPart bracketFeetSupportLeft;
    public final ModelPart bracketShoulderSupportL;
    public final ModelPart bracketShoulderSupportL2;
    public final ModelPart bracketShoulderSupportR;
    public final ModelPart bracketShoulderSupportR2;
    public final ModelPart headJackLeft;
    public final ModelPart headJackTop;
    public final ModelPart headJackBottom;
    public final ModelPart headJackRight;
    public final ModelPart headJackCore;
    public final ModelPart backWall;
    public final ModelPart backSupport2;
    public final ModelPart backSupport3;
    public final ModelPart backSupport4;
    public final ModelPart indicatorBottom;
    public final ModelPart indicatorTop;
    public final ModelPart indicatorRight;
    public final ModelPart indicatorLeft;
    public final ModelPart indicator2;

    public ShellStorageModel(ModelPart root)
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
        this.backSupport1 = root.getChild("backSupport1");
        this.parts.put("backSupport1", this.backSupport1);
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
        this.doorRight = root.getChild("doorRight");
        this.parts.put("doorRight", this.doorRight);
        this.doorLeft = root.getChild("doorLeft");
        this.parts.put("doorLeft", this.doorLeft);
        this.bracketFeetFront = root.getChild("bracketFeetFront");
        this.parts.put("bracketFeetFront", this.bracketFeetFront);
        this.bracketFeetBack = root.getChild("bracketFeetBack");
        this.parts.put("bracketFeetBack", this.bracketFeetBack);
        this.bracketFeetRight = root.getChild("bracketFeetRight");
        this.parts.put("bracketFeetRight", this.bracketFeetRight);
        this.bracketFeetLeft = root.getChild("bracketFeetLeft");
        this.parts.put("bracketFeetLeft", this.bracketFeetLeft);
        this.bracketFeetSupportRight = root.getChild("bracketFeetSupportRight");
        this.parts.put("bracketFeetSupportRight", this.bracketFeetSupportRight);
        this.bracketFeetSupportLeft = root.getChild("bracketFeetSupportLeft");
        this.parts.put("bracketFeetSupportLeft", this.bracketFeetSupportLeft);
        this.bracketShoulderSupportL = root.getChild("bracketShoulderSupportL");
        this.parts.put("bracketShoulderSupportL", this.bracketShoulderSupportL);
        this.bracketShoulderSupportL2 = root.getChild("bracketShoulderSupportL2");
        this.parts.put("bracketShoulderSupportL2", this.bracketShoulderSupportL2);
        this.bracketShoulderSupportR = root.getChild("bracketShoulderSupportR");
        this.parts.put("bracketShoulderSupportR", this.bracketShoulderSupportR);
        this.bracketShoulderSupportR2 = root.getChild("bracketShoulderSupportR2");
        this.parts.put("bracketShoulderSupportR2", this.bracketShoulderSupportR2);
        this.headJackLeft = root.getChild("headJackLeft");
        this.parts.put("headJackLeft", this.headJackLeft);
        this.headJackTop = root.getChild("headJackTop");
        this.parts.put("headJackTop", this.headJackTop);
        this.headJackBottom = root.getChild("headJackBottom");
        this.parts.put("headJackBottom", this.headJackBottom);
        this.headJackRight = root.getChild("headJackRight");
        this.parts.put("headJackRight", this.headJackRight);
        this.headJackCore = root.getChild("headJackCore");
        this.parts.put("headJackCore", this.headJackCore);
        this.backWall = root.getChild("backWall");
        this.parts.put("backWall", this.backWall);
        this.backSupport2 = root.getChild("backSupport2");
        this.parts.put("backSupport2", this.backSupport2);
        this.backSupport3 = root.getChild("backSupport3");
        this.parts.put("backSupport3", this.backSupport3);
        this.backSupport4 = root.getChild("backSupport4");
        this.parts.put("backSupport4", this.backSupport4);
        this.indicatorBottom = root.getChild("indicatorBottom");
        this.parts.put("indicatorBottom", this.indicatorBottom);
        this.indicatorTop = root.getChild("indicatorTop");
        this.parts.put("indicatorTop", this.indicatorTop);
        this.indicatorRight = root.getChild("indicatorRight");
        this.parts.put("indicatorRight", this.indicatorRight);
        this.indicatorLeft = root.getChild("indicatorLeft");
        this.parts.put("indicatorLeft", this.indicatorLeft);
        this.indicator2 = root.getChild("indicator2");
        this.parts.put("indicator2", this.indicator2);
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
        PartDefinition p_backSupport1 = root.addOrReplaceChild("backSupport1",
                CubeListBuilder.create().texOffs(88, 128).addBox(-16.0F, 0.0F, 0.0F, 3.0F, 59.0F, 1.0F),
                PartPose.offset(5.5F, -37.0F, 13.0F));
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
        PartDefinition p_doorRight = root.addOrReplaceChild("doorRight",
                CubeListBuilder.create().texOffs(140, 0).addBox(-0.5F, -30.0F, 0.0F, 15.0F, 61.0F, 1.0F),
                PartPose.offset(-14.5F, -8.0F, -15.0F));
        PartDefinition p_doorLeft = root.addOrReplaceChild("doorLeft",
                CubeListBuilder.create().texOffs(140, 0).addBox(-14.5F, -30.0F, 0.0F, 15.0F, 61.0F, 1.0F),
                PartPose.offset(14.5F, -8.0F, -15.0F));
        PartDefinition p_bracketFeetFront = root.addOrReplaceChild("bracketFeetFront",
                CubeListBuilder.create().texOffs(70, 100).addBox(-9.0F, 17.0F, 0.0F, 18.0F, 3.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition p_bracketFeetBack = root.addOrReplaceChild("bracketFeetBack",
                CubeListBuilder.create().texOffs(70, 100).addBox(-9.0F, 17.0F, 0.0F, 18.0F, 3.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p_bracketFeetRight = root.addOrReplaceChild("bracketFeetRight",
                CubeListBuilder.create().texOffs(70, 104).addBox(-9.0F, 17.0F, -4.0F, 1.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_bracketFeetLeft = root.addOrReplaceChild("bracketFeetLeft",
                CubeListBuilder.create().texOffs(70, 104).addBox(8.0F, 17.0F, -4.0F, 1.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_bracketFeetSupportRight = root.addOrReplaceChild("bracketFeetSupportRight",
                CubeListBuilder.create().texOffs(70, 115).addBox(-9.25F, 16.75F, -1.0F, 1.0F, 9.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_bracketFeetSupportLeft = root.addOrReplaceChild("bracketFeetSupportLeft",
                CubeListBuilder.create().texOffs(70, 115).addBox(8.25F, 16.75F, -1.0F, 1.0F, 9.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_bracketShoulderSupportL = root.addOrReplaceChild("bracketShoulderSupportL",
                CubeListBuilder.create().texOffs(70, 107).addBox(-0.5F, -1.0F, -19.0F, 1.0F, 1.0F, 19.0F),
                PartPose.offset(7.0F, -15.0F, 14.0F));
        PartDefinition p_bracketShoulderSupportL2 = root.addOrReplaceChild("bracketShoulderSupportL2",
                CubeListBuilder.create().texOffs(78, 115).addBox(-0.5F, -4.0F, -19.0F, 1.0F, 4.0F, 1.0F),
                PartPose.offset(7.0F, -15.0F, 14.0F));
        PartDefinition p_bracketShoulderSupportR = root.addOrReplaceChild("bracketShoulderSupportR",
                CubeListBuilder.create().texOffs(70, 107).addBox(-0.5F, -1.0F, -19.0F, 1.0F, 1.0F, 19.0F),
                PartPose.offset(-7.0F, -15.0F, 14.0F));
        PartDefinition p_bracketShoulderSupportR2 = root.addOrReplaceChild("bracketShoulderSupportR2",
                CubeListBuilder.create().texOffs(78, 115).addBox(-0.5F, -4.0F, -19.0F, 1.0F, 4.0F, 1.0F),
                PartPose.offset(-7.0F, -15.0F, 14.0F));
        PartDefinition p_headJackLeft = root.addOrReplaceChild("headJackLeft",
                CubeListBuilder.create().texOffs(70, 127).addBox(0.5F, -2.0F, -6.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, -27.0F, 15.0F));
        PartDefinition p_headJackTop = root.addOrReplaceChild("headJackTop",
                CubeListBuilder.create().texOffs(70, 134).addBox(-1.5F, -3.0F, -6.0F, 3.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, -27.0F, 15.0F));
        PartDefinition p_headJackBottom = root.addOrReplaceChild("headJackBottom",
                CubeListBuilder.create().texOffs(70, 134).addBox(-1.5F, -1.0F, -6.0F, 3.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, -27.0F, 15.0F));
        PartDefinition p_headJackRight = root.addOrReplaceChild("headJackRight",
                CubeListBuilder.create().texOffs(70, 127).addBox(-1.5F, -2.0F, -6.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, -27.0F, 15.0F));
        PartDefinition p_headJackCore = root.addOrReplaceChild("headJackCore",
                CubeListBuilder.create().texOffs(70, 141).addBox(-0.5F, -2.0F, -5.0F, 1.0F, 1.0F, 5.0F),
                PartPose.offset(0.0F, -27.0F, 15.0F));
        PartDefinition p_backWall = root.addOrReplaceChild("backWall",
                CubeListBuilder.create().texOffs(96, 128).addBox(-16.0F, 0.0F, 0.0F, 26.0F, 59.0F, 2.0F),
                PartPose.offset(3.0F, -37.0F, 14.0F));
        PartDefinition p_backSupport2 = root.addOrReplaceChild("backSupport2",
                CubeListBuilder.create().texOffs(88, 128).addBox(-16.0F, 0.0F, 0.0F, 3.0F, 59.0F, 1.0F),
                PartPose.offset(11.5F, -37.0F, 13.0F));
        PartDefinition p_backSupport3 = root.addOrReplaceChild("backSupport3",
                CubeListBuilder.create().texOffs(88, 128).addBox(-16.0F, 0.0F, 0.0F, 3.0F, 59.0F, 1.0F),
                PartPose.offset(17.5F, -37.0F, 13.0F));
        PartDefinition p_backSupport4 = root.addOrReplaceChild("backSupport4",
                CubeListBuilder.create().texOffs(88, 128).addBox(-16.0F, 0.0F, 0.0F, 3.0F, 59.0F, 1.0F),
                PartPose.offset(23.5F, -37.0F, 13.0F));
        PartDefinition p_indicatorBottom = root.addOrReplaceChild("indicatorBottom",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, 7.0F, 0.3F, 5.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(10.5F, 16.0F, 12.0F, -0.4833219F, 0.0F, 0.0F));
        PartDefinition p_indicatorTop = root.addOrReplaceChild("indicatorTop",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, 0.0F, 0.3F, 5.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(10.5F, 16.0F, 12.0F, -0.4833219F, 0.0F, 0.0F));
        PartDefinition p_indicatorRight = root.addOrReplaceChild("indicatorRight",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, 1.0F, 0.3F, 1.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(10.5F, 16.0F, 12.0F, -0.4833219F, 0.0F, 0.0F));
        PartDefinition p_indicatorLeft = root.addOrReplaceChild("indicatorLeft",
                CubeListBuilder.create().texOffs(0, 0).addBox(1.5F, 1.0F, 0.3F, 1.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(10.5F, 16.0F, 12.0F, -0.4833219F, 0.0F, 0.0F));
        PartDefinition p_indicator2 = root.addOrReplaceChild("indicator2",
                CubeListBuilder.create().texOffs(0, 9).addBox(-2.5F, 1.0F, 0.5F, 5.0F, 8.0F, 1.0F),
                PartPose.offsetAndRotation(10.5F, 16.0F, 12.0F, -0.4833219F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
