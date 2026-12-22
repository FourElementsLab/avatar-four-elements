package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class ModelFlyingBison extends EntityModel<EntitySkyBison> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart upTail;
    private final ModelPart lowTail;
    private final ModelPart leg1;
    private final ModelPart leg2;
    private final ModelPart leg3;
    private final ModelPart leg4;
    private final ModelPart leg5;
    private final ModelPart leg6;

    public ModelFlyingBison(ModelPart root) {
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.upTail = this.body.getChild("upTail");
        this.lowTail = this.upTail.getChild("lowTail");
        this.leg1 = root.getChild("leg1");
        this.leg2 = root.getChild("leg2");
        this.leg3 = root.getChild("leg3");
        this.leg4 = root.getChild("leg4");
        this.leg5 = root.getChild("leg5");
        this.leg6 = root.getChild("leg6");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-9.0F, -7.5F, -14.0F, 18, 15, 28),
                PartPose.offset(0.0F, 4.5F, 3.0F));

        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 43).addBox(-5.5F, -6.0F, -10.0F, 11, 11, 10),
                PartPose.offset(0.0F, -2.0F, -13.0F));
        head.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(0, 64).addBox(-6.0F, -2.5F, -5.5F, 12, 5, 11), PartPose.offset(0.0F, -3.6F, -5.0F));
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(40, 43).addBox(-2.5F, -1.0F, -1.0F, 5, 2, 1), PartPose.offset(0.0F, 2.5F, -10.0F));
        head.addOrReplaceChild("cheeks", CubeListBuilder.create().texOffs(0, 80).addBox(-5.5F, 0.0F, 0.0F, 11, 1, 3), PartPose.offset(0.0F, 4.5F, -9.99F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(42, 43).addBox(-5.0F, 0.0F, -5.0F, 10, 2, 10), PartPose.offset(0.0F, 4.98F, -4.7F));
        head.addOrReplaceChild("ear1", CubeListBuilder.create().texOffs(32, 43).addBox(0.0F, 0.0F, 0.0F, 2, 4, 2), PartPose.offsetAndRotation(4.0F, -1.0F, -5.0F, 0.0F, 0.0F, -0.38397244F));
        head.addOrReplaceChild("ear2", CubeListBuilder.create().texOffs(32, 43).mirror().addBox(-2.0F, 0.0F, 0.0F, 2, 4, 2), PartPose.offsetAndRotation(-4.0F, -1.0F, -5.0F, 0.0F, 0.0F, 0.38397244F));
        head.addOrReplaceChild("horn1", CubeListBuilder.create().texOffs(0, 64).addBox(-1.0F, -9.0F, -1.0F, 2, 9, 2), PartPose.offsetAndRotation(6.5F, -2.0F, -7.0F, (float) (-Math.PI / 15), 0.0F, 0.034906585F));
        head.addOrReplaceChild("horn2", CubeListBuilder.create().texOffs(0, 64).mirror().addBox(-1.0F, -9.0F, -1.0F, 2, 9, 2), PartPose.offsetAndRotation(-6.5F, -2.0F, -7.0F, (float) (-Math.PI / 15), 0.0F, -0.034906585F));

        PartDefinition upTail = body.addOrReplaceChild("upTail",
                CubeListBuilder.create().texOffs(35, 55).addBox(-8.5F, 0.0F, 0.0F, 17, 3, 14),
                PartPose.offset(0.0F, -2.8F, 12.0F));
        upTail.addOrReplaceChild("lowTail",
                CubeListBuilder.create().texOffs(32, 72).addBox(-8.0F, -1.5F, 0.0F, 16, 3, 14),
                PartPose.offset(0.0F, 1.52F, 13.5F));

        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, 0.0F, -3.0F, 6, 12, 6), PartPose.offset(5.98F, 11.98F, -7.98F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, 0.0F, -3.0F, 6, 12, 6), PartPose.offset(5.98F, 11.98F, 3.0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, 0.0F, -3.0F, 6, 12, 6), PartPose.offset(5.98F, 11.98F, 13.98F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, 0.0F, -3.0F, 6, 12, 6), PartPose.offset(-5.98F, 11.98F, -7.98F));
        root.addOrReplaceChild("leg5", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, 0.0F, -3.0F, 6, 12, 6), PartPose.offset(-5.98F, 11.98F, 3.0F));
        root.addOrReplaceChild("leg6", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, 0.0F, -3.0F, 6, 12, 6), PartPose.offset(-5.98F, 11.98F, 13.98F));

        return LayerDefinition.create(mesh, 112, 96);
    }

    /**
     * Form-fitting armor shell inflated slightly around ModelFlyingBison so armor plates wrap
     * the chest, flanks, brow, tail, and legs cleanly without clipping or protruding awkwardly.
     */
    public static LayerDefinition createArmorLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeDeformation bodyInflate = new CubeDeformation(0.45F);
        CubeDeformation plateInflate = new CubeDeformation(1.15F);
        CubeDeformation headInflate = new CubeDeformation(0.50F);
        CubeDeformation helmPlateInflate = new CubeDeformation(1.10F);
        CubeDeformation legInflate = new CubeDeformation(0.55F);

        // Sculpted 3D body armor: inner harness + raised 3D flank/chest/dorsal armor plates
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-9.0F, -7.5F, -14.0F, 18, 15, 28, bodyInflate)
                        .texOffs(0, 0).addBox(-9.0F, -7.5F, -14.0F, 18, 15, 28, plateInflate),
                PartPose.offset(0.0F, 4.5F, 3.0F));

        // Sculpted 3D brow/helmet armor: inner cap + raised 3D brow/cheek battle plates
        body.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-5.5F, -6.0F, -10.0F, 11, 11, 10, headInflate)
                        .texOffs(0, 43).addBox(-5.5F, -6.0F, -10.0F, 11, 11, 10, helmPlateInflate),
                PartPose.offset(0.0F, -2.0F, -13.0F));

        // Raised 3D tail guard cuff
        PartDefinition upTail = body.addOrReplaceChild("upTail",
                CubeListBuilder.create()
                        .texOffs(35, 55).addBox(-8.5F, 0.0F, 0.0F, 17, 3, 14, new CubeDeformation(0.40F))
                        .texOffs(35, 55).addBox(-8.5F, 0.0F, 0.0F, 17, 3, 14, new CubeDeformation(0.85F)),
                PartPose.offset(0.0F, -2.8F, 12.0F));
        upTail.addOrReplaceChild("lowTail", CubeListBuilder.create(), PartPose.offset(0.0F, 1.52F, 13.5F));

        // Raised 3D leg greaves on all 6 legs
        CubeListBuilder legArmor = CubeListBuilder.create()
                .texOffs(88, 60).addBox(-3.0F, 0.0F, -3.0F, 6, 12, 6, legInflate)
                .texOffs(88, 60).addBox(-3.0F, 0.0F, -3.0F, 6, 12, 6, new CubeDeformation(0.95F));
        root.addOrReplaceChild("leg1", legArmor, PartPose.offset(5.98F, 11.98F, -7.98F));
        root.addOrReplaceChild("leg2", legArmor, PartPose.offset(5.98F, 11.98F, 3.0F));
        root.addOrReplaceChild("leg3", legArmor, PartPose.offset(5.98F, 11.98F, 13.98F));
        root.addOrReplaceChild("leg4", legArmor, PartPose.offset(-5.98F, 11.98F, -7.98F));
        root.addOrReplaceChild("leg5", legArmor, PartPose.offset(-5.98F, 11.98F, 3.0F));
        root.addOrReplaceChild("leg6", legArmor, PartPose.offset(-5.98F, 11.98F, 13.98F));

        return LayerDefinition.create(mesh, 112, 96);
    }

    @Override
    public void setupAnim(EntitySkyBison entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;

        if (entity.isFlying()) {
            float hover = Mth.sin(ageInTicks * 0.15F) * 0.15F;
            this.upTail.xRot = hover;
            this.lowTail.xRot = hover * 1.4F;
            this.leg1.xRot = 0.6F;
            this.leg2.xRot = 0.6F;
            this.leg3.xRot = 0.6F;
            this.leg4.xRot = 0.6F;
            this.leg5.xRot = 0.6F;
            this.leg6.xRot = 0.6F;
        } else if (entity.isSitting()) {
            this.leg1.xRot = -0.35F;
            this.leg2.xRot = 0.0F;
            this.leg3.xRot = 0.35F;
            this.leg4.xRot = -0.35F;
            this.leg5.xRot = 0.0F;
            this.leg6.xRot = 0.35F;
            this.upTail.xRot = -0.22F + Mth.sin(ageInTicks * 0.06F) * 0.03F;
            this.lowTail.xRot = 0.12F;
        } else {
            float swing = Mth.cos(limbSwing * 0.6662F) * 1.1F * limbSwingAmount;
            this.leg1.xRot = swing;
            this.leg2.xRot = -swing;
            this.leg3.xRot = swing;
            this.leg4.xRot = -swing;
            this.leg5.xRot = swing;
            this.leg6.xRot = -swing;
            this.upTail.xRot = -0.15F + Mth.sin(ageInTicks * 0.08F) * 0.05F;
            this.lowTail.xRot = 0.1F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        this.leg1.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        this.leg2.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        this.leg3.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        this.leg4.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        this.leg5.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        this.leg6.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
