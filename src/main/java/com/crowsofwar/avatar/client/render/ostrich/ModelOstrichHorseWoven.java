package com.crowsofwar.avatar.client.render.ostrich;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelOstrichHorseWoven extends ModelOstrichHorse {
    public ModelOstrichHorseWoven(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Metalthing4", CubeListBuilder.create().texOffs(46, 20).addBox(0.0F, 0.0F, 0.0F, 1, 5, 1), PartPose.offsetAndRotation(3.5F, -4.5F, -5.0F, 0.0F, -0.0F, -0.87266463F));
        PartDefinition p_Rleg = root.addOrReplaceChild("Rleg", CubeListBuilder.create().texOffs(140, 16).addBox(-4.0F, -2.0F, -4.0F, 4, 6, 8), PartPose.offsetAndRotation(-3.0F, 6.0F, -1.0F, (float) (Math.PI / 12), -0.0F, 0.0F));
        p_Rleg.addOrReplaceChild("Rleg2", CubeListBuilder.create().texOffs(120, 16).addBox(-3.5F, 2.0F, -3.0F, 3, 7, 5), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_Rleg.addOrReplaceChild("Rfoot", CubeListBuilder.create().texOffs(117, 2).addBox(-3.5F, 17.0F, -3.5F, 3, 1, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (-Math.PI / 12), -0.0F, 0.0F));
        p_Rleg.addOrReplaceChild("Rrcrawl1", CubeListBuilder.create().texOffs(107, 0).addBox(-3.5F, 14.7F, -11.7F, 1, 1, 1), PartPose.offset(-0.0F, 0.0F, 0.0F));
        p_Rleg.addOrReplaceChild("Rlcrawl1", CubeListBuilder.create().texOffs(107, 0).addBox(-1.5F, 14.7F, -11.7F, 1, 1, 1), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_Rleg.addOrReplaceChild("Rcrawl", CubeListBuilder.create().texOffs(117, 2).addBox(-2.5F, 17.0F, 1.3F, 1, 1, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.36651915F, -0.0F, 0.0F));
        p_Rleg.addOrReplaceChild("Rleg3", CubeListBuilder.create().texOffs(100, 16).addBox(-3.0F, 6.0F, 1.0F, 2, 11, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (-Math.PI / 6), -0.0F, 0.0F));
        p_Rleg.addOrReplaceChild("Rrcrawl2", CubeListBuilder.create().texOffs(117, 2).addBox(-3.5F, 17.0F, -6.5F, 1, 1, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (-Math.PI / 12), -0.0F, 0.0F));
        p_Rleg.addOrReplaceChild("Rlcrawl2", CubeListBuilder.create().texOffs(117, 2).addBox(-1.5F, 17.0F, -6.5F, 1, 1, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (-Math.PI / 12), -0.0F, 0.0F));
        root.addOrReplaceChild("saddle4", CubeListBuilder.create().texOffs(40, 45).addBox(-0.8F, 0.0F, 0.0F, 1, 2, 4), PartPose.offsetAndRotation(-5.0F, -5.5F, 2.0F, 0.0F, (float) (Math.PI * 2.0 / 9.0), 0.0F));
        root.addOrReplaceChild("Metalthing5", CubeListBuilder.create().texOffs(55, 21).addBox(0.0F, 0.0F, 0.0F, 1, 1, 3), PartPose.offset(-9.1F, 1.0F, -5.1F));
        root.addOrReplaceChild("Metalthing6", CubeListBuilder.create().texOffs(46, 20).addBox(0.0F, 0.0F, 0.0F, 1, 4, 1), PartPose.offset(-8.5F, -2.0F, -5.0F));
        root.addOrReplaceChild("Body2", CubeListBuilder.create().texOffs(205, 111).addBox(0.0F, 0.56F, -2.3F, 10, 4, 4), PartPose.offsetAndRotation(-5.0F, 2.1F, -9.0F, (float) (-Math.PI / 4), -0.0F, 0.0F));
        root.addOrReplaceChild("saddle5", CubeListBuilder.create().texOffs(40, 45).addBox(0.0F, 0.0F, 0.0F, 6, 4, 1), PartPose.offset(-3.0F, -7.5F, 4.5F));
        root.addOrReplaceChild("tier12", CubeListBuilder.create().texOffs(0, 54).addBox(0.0F, 0.0F, 0.0F, 0, 7, 14), PartPose.offset(7.3F, -1.8F, -6.0F));
        PartDefinition p_neck1 = root.addOrReplaceChild("neck1", CubeListBuilder.create().texOffs(194, 4).addBox(-2.0F, -7.0F, -2.5F, 5, 8, 5), PartPose.offsetAndRotation(-0.5F, -4.0F, -9.0F, 0.18203785F, -0.0F, 0.0F));
        p_neck1.addOrReplaceChild("MainHair", CubeListBuilder.create().texOffs(20, 100).addBox(-1.0F, -13.9F, 4.2F, 3, 8, 2), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), -0.0F, 0.0F));
        p_neck1.addOrReplaceChild("hair4", CubeListBuilder.create().texOffs(21, 99).addBox(0.0F, -6.0F, 6.1F, 1, 3, 0), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), 0.0F, 0.0F));
        p_neck1.addOrReplaceChild("hair3", CubeListBuilder.create().texOffs(21, 99).addBox(2.0F, -6.0F, 4.1F, 0, 3, 1), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), 0.0F, 0.0F));
        p_neck1.addOrReplaceChild("hair5", CubeListBuilder.create().texOffs(21, 99).addBox(0.9F, -6.0F, 6.1F, 1, 1, 0), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), 0.0F, 0.0F));
        p_neck1.addOrReplaceChild("hair1", CubeListBuilder.create().texOffs(21, 99).addBox(-1.0F, -6.0F, 6.1F, 1, 2, 0), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), 0.0F, 0.0F));
        p_neck1.addOrReplaceChild("neck3", CubeListBuilder.create().texOffs(137, 0).addBox(-1.0F, -7.2F, -8.9F, 3, 2, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (-Math.PI / 6), -0.0F, 0.0F));
        p_neck1.addOrReplaceChild("neck2", CubeListBuilder.create().texOffs(217, 14).addBox(-1.5F, -10.9F, -0.8F, 4, 5, 5), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), -0.0F, 0.0F));
        p_neck1.addOrReplaceChild("REar", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -15.5F, 2.0F, 1, 2, 1), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), -0.0F, 0.0F));
        p_neck1.addOrReplaceChild("head", CubeListBuilder.create().texOffs(167, 5).addBox(-2.0F, -14.0F, -2.7F, 5, 4, 7), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), -0.0F, 0.0F));
        p_neck1.addOrReplaceChild("hair2", CubeListBuilder.create().texOffs(21, 99).addBox(-1.0F, -6.0F, 5.2F, 0, 3, 1), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), 0.0F, 0.0F));
        p_neck1.addOrReplaceChild("beak1", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -13.7F, -0.8F, 2, 2, 5), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.75049156F, -0.0F, 0.0F));
        p_neck1.addOrReplaceChild("beak2", CubeListBuilder.create().texOffs(0, 0).addBox(-0.9F, -12.0F, -6.5F, 3, 2, 4), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.2268928F, -0.0F, 0.0F));
        p_neck1.addOrReplaceChild("LEar", CubeListBuilder.create().texOffs(0, 0).addBox(1.5F, -15.5F, 2.0F, 1, 2, 1), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (Math.PI / 12), -0.0F, 0.0F));
        root.addOrReplaceChild("LWing2", CubeListBuilder.create().texOffs(170, 100).addBox(0.0F, 0.0F, 0.0F, 1, 7, 14), PartPose.offsetAndRotation(4.9F, -2.0F, -8.0F, -0.01089576F, 0.051214676F, -0.20971859F));
        root.addOrReplaceChild("saddle8", CubeListBuilder.create().texOffs(40, 45).addBox(0.0F, 0.0F, 0.0F, 2, 2, 2), PartPose.offset(-1.0F, -8.5F, -6.2F));
        root.addOrReplaceChild("Body4", CubeListBuilder.create().texOffs(205, 100).addBox(0.0F, 0.0F, 0.0F, 10, 4, 4), PartPose.offsetAndRotation(-5.0F, -0.31F, -9.89F, (float) (-Math.PI / 2), -0.0F, 0.0F));
        PartDefinition p_MainTail = root.addOrReplaceChild("MainTail", CubeListBuilder.create().texOffs(20, 100).addBox(0.0F, 0.0F, 0.0F, 3, 8, 3), PartPose.offset(-1.5F, -0.8F, 11.0F));
        p_MainTail.addOrReplaceChild("tail7", CubeListBuilder.create().texOffs(10, 100).addBox(0.0F, 8.0F, 0.0F, 3, 2, 0), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_MainTail.addOrReplaceChild("tail5", CubeListBuilder.create().texOffs(10, 100).addBox(0.0F, 0.0F, 0.0F, 1, 2, 0), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_MainTail.addOrReplaceChild("tail10", CubeListBuilder.create().texOffs(10, 100).addBox(2.0F, 8.0F, 3.0F, 1, 3, 0), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_MainTail.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(10, 100).addBox(0.0F, 8.0F, 0.0F, 0, 2, 1), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_MainTail.addOrReplaceChild("tail6", CubeListBuilder.create().texOffs(10, 100).addBox(0.0F, 10.0F, 0.0F, 0, 2, 1), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_MainTail.addOrReplaceChild("tail9", CubeListBuilder.create().texOffs(10, 100).addBox(0.0F, 8.0F, 3.0F, 1, 2, 0), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_MainTail.addOrReplaceChild("tail4", CubeListBuilder.create().texOffs(10, 100).addBox(0.0F, 10.0F, 0.0F, 1, 2, 0), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_MainTail.addOrReplaceChild("tail8", CubeListBuilder.create().texOffs(10, 100).addBox(3.0F, 8.0F, 2.0F, 0, 2, 1), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_MainTail.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(10, 100).addBox(0.0F, 8.0F, 2.0F, 0, 3, 1), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_MainTail.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(10, 100).addBox(3.0F, 8.0F, 0.0F, 0, 3, 1), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tier11", CubeListBuilder.create().texOffs(0, 41).addBox(0.0F, 0.0F, 0.0F, 10, 0, 14), PartPose.offset(-5.0F, -3.7F, -6.0F));
        root.addOrReplaceChild("Body3", CubeListBuilder.create().texOffs(168, 63).addBox(0.0F, 0.0F, 0.0F, 10, 3, 11), PartPose.offset(-5.0F, 5.1F, -7.3F));
        root.addOrReplaceChild("Body7", CubeListBuilder.create().texOffs(60, 85).addBox(0.0F, -1.0F, -3.0F, 10, 4, 5), PartPose.offsetAndRotation(-5.0F, -1.82F, -8.65F, -2.268928F, -0.0F, 0.0F));
        root.addOrReplaceChild("saddle", CubeListBuilder.create().texOffs(40, 45).addBox(-0.5F, 0.0F, 0.3F, 1, 2, 4), PartPose.offsetAndRotation(-2.0F, -5.5F, -6.0F, 0.0F, -0.8552113F, 0.0F));
        root.addOrReplaceChild("BodyMain", CubeListBuilder.create().texOffs(100, 100).addBox(0.0F, 0.0F, 0.0F, 11, 6, 21), PartPose.offset(-5.5F, -0.7F, -9.9F));
        root.addOrReplaceChild("tier15", CubeListBuilder.create().texOffs(0, 54).addBox(0.0F, 0.0F, 0.0F, 0, 7, 14), PartPose.offset(-7.3F, -1.8F, -6.0F));
        root.addOrReplaceChild("saddle9", CubeListBuilder.create().texOffs(40, 45).addBox(0.0F, 0.0F, 0.0F, 1, 1, 6), PartPose.offset(-5.5F, -4.5F, -3.5F));
        root.addOrReplaceChild("saddle6", CubeListBuilder.create().texOffs(40, 45).addBox(0.0F, 0.0F, 0.0F, 1, 1, 6), PartPose.offset(4.2F, -4.5F, -3.5F));
        PartDefinition p_Lleg = root.addOrReplaceChild("Lleg", CubeListBuilder.create().texOffs(140, 16).addBox(0.0F, -2.0F, -4.0F, 4, 6, 8), PartPose.offsetAndRotation(3.0F, 6.0F, -1.0F, (float) (Math.PI / 12), 0.0F, 0.0F));
        p_Lleg.addOrReplaceChild("Lcrawl", CubeListBuilder.create().texOffs(117, 2).addBox(1.5F, 17.0F, 1.3F, 1, 1, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.36651915F, -0.0F, 0.0F));
        p_Lleg.addOrReplaceChild("Lleg2", CubeListBuilder.create().texOffs(120, 16).addBox(0.5F, 2.0F, -3.0F, 3, 7, 5), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_Lleg.addOrReplaceChild("Llcrawl1", CubeListBuilder.create().texOffs(107, 0).addBox(2.5F, 14.7F, -11.7F, 1, 1, 1), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_Lleg.addOrReplaceChild("Lleg3", CubeListBuilder.create().texOffs(100, 16).addBox(1.0F, 6.0F, 1.0F, 2, 11, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (-Math.PI / 6), -0.0F, 0.0F));
        p_Lleg.addOrReplaceChild("Llcrawl2", CubeListBuilder.create().texOffs(117, 2).addBox(2.5F, 17.0F, -6.5F, 1, 1, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (-Math.PI / 12), -0.0F, 0.0F));
        p_Lleg.addOrReplaceChild("Lfoot", CubeListBuilder.create().texOffs(117, 2).addBox(0.5F, 17.0F, -3.5F, 3, 1, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (-Math.PI / 12), -0.0F, 0.0F));
        p_Lleg.addOrReplaceChild("Lrcrawl2", CubeListBuilder.create().texOffs(117, 2).addBox(0.5F, 17.0F, -6.5F, 1, 1, 3), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, (float) (-Math.PI / 12), -0.0F, 0.0F));
        p_Lleg.addOrReplaceChild("Lrcrawl1", CubeListBuilder.create().texOffs(107, 0).addBox(0.5F, 14.7F, -11.7F, 1, 1, 1), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("saddle2", CubeListBuilder.create().texOffs(40, 45).addBox(-0.7F, 0.0F, 0.0F, 1, 2, 4), PartPose.offsetAndRotation(5.0F, -5.5F, 2.0F, 0.0F, -0.6457718F, 0.0F));
        root.addOrReplaceChild("Body9", CubeListBuilder.create().texOffs(211, 44).addBox(0.0F, 0.04F, -1.24F, 10, 3, 4), PartPose.offsetAndRotation(-5.0F, 4.85F, 3.31F, (float) (Math.PI / 6), -0.0F, 0.0F));
        root.addOrReplaceChild("tier14", CubeListBuilder.create().texOffs(28, 61).addBox(-3.0F, 0.0F, 0.0F, 3, 0, 14), PartPose.offset(-5.0F, -3.7F, -6.0F));
        root.addOrReplaceChild("Metalthing1", CubeListBuilder.create().texOffs(46, 20).addBox(-1.0F, 0.0F, 0.0F, 1, 5, 1), PartPose.offsetAndRotation(-4.0F, -4.5F, -5.0F, 0.0F, -0.0F, 0.87266463F));
        root.addOrReplaceChild("saddle7", CubeListBuilder.create().texOffs(40, 45).addBox(0.0F, 0.0F, 0.0F, 5, 3, 1), PartPose.offset(-2.5F, -6.5F, -6.2F));
        root.addOrReplaceChild("Body10", CubeListBuilder.create().texOffs(211, 30).addBox(0.0F, 0.04F, -1.8F, 10, 3, 5), PartPose.offsetAndRotation(-5.0F, 3.0F, 7.31F, (float) (Math.PI / 15), -0.0F, 0.0F));
        root.addOrReplaceChild("Body8", CubeListBuilder.create().texOffs(205, 85).addBox(0.0F, 0.04F, -1.24F, 10, 3, 4), PartPose.offsetAndRotation(-5.0F, 4.19F, -8.69F, (float) (-Math.PI / 8), -0.0F, 0.0F));
        root.addOrReplaceChild("Body6", CubeListBuilder.create().texOffs(100, 60).addBox(0.0F, -1.0F, -2.0F, 9, 5, 17), PartPose.offset(-4.5F, -2.5F, -8.0F));
        root.addOrReplaceChild("Body5", CubeListBuilder.create().texOffs(174, 43).addBox(0.0F, -1.0F, -2.0F, 11, 4, 4), PartPose.offsetAndRotation(-5.5F, 0.18F, -10.3F, -2.268928F, -0.0F, 0.0F));
        root.addOrReplaceChild("LWing1", CubeListBuilder.create().texOffs(170, 100).addBox(0.0F, 0.0F, 0.0F, 1, 8, 13), PartPose.offsetAndRotation(5.0F, -3.0F, -11.0F, -0.27269515F, 0.051214676F, -0.20971859F));
        root.addOrReplaceChild("Body1", CubeListBuilder.create().texOffs(60, 100).addBox(0.0F, 0.425F, -1.6F, 10, 3, 5), PartPose.offsetAndRotation(-5.0F, -3.0F, 8.5F, -0.57595867F, -0.0F, 0.0F));
        root.addOrReplaceChild("Metalthing3", CubeListBuilder.create().texOffs(54, 21).addBox(0.0F, 0.0F, 0.0F, 1, 1, 3), PartPose.offset(7.6F, 1.1F, -5.1F));
        root.addOrReplaceChild("tier13", CubeListBuilder.create().texOffs(28, 61).addBox(0.0F, 0.0F, 0.0F, 3, 0, 14), PartPose.offset(5.0F, -3.7F, -6.0F));
        root.addOrReplaceChild("saddle3", CubeListBuilder.create().texOffs(40, 45).addBox(0.0F, 0.0F, 0.0F, 1, 2, 4), PartPose.offsetAndRotation(2.0F, -5.5F, -6.0F, 0.0F, (float) (Math.PI * 2.0 / 9.0), 0.0F));
        root.addOrReplaceChild("Metalthing2", CubeListBuilder.create().texOffs(46, 20).addBox(0.0F, 0.1F, 0.0F, 1, 4, 1), PartPose.offset(6.9F, -2.0F, -5.0F));
        root.addOrReplaceChild("RWing1", CubeListBuilder.create().texOffs(170, 100).addBox(0.0F, 0.0F, 0.0F, 1, 8, 13), PartPose.offsetAndRotation(-6.2F, -3.0F, -11.0F, -0.27269515F, -0.051214676F, 0.20971859F));
        root.addOrReplaceChild("RWing2", CubeListBuilder.create().texOffs(170, 100).addBox(0.0F, 0.0F, 0.0F, 1, 7, 14), PartPose.offsetAndRotation(-6.1F, -2.0F, -8.0F, -0.01089576F, -0.051214676F, 0.20971859F));
        return LayerDefinition.create(mesh, 256, 128);
    }
}
