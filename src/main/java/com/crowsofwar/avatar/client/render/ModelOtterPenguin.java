package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.mob.EntityOtterPenguin;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class ModelOtterPenguin extends EntityModel<EntityOtterPenguin> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftArm1;
    private final ModelPart leftArm2;
    private final ModelPart rightArm1;
    private final ModelPart rightArm2;
    private final ModelPart leftLeg;
    private final ModelPart leftFoot;
    private final ModelPart rightLeg;
    private final ModelPart rightFoot;
    private final ModelPart tail1;
    private final ModelPart tail2;

    public ModelOtterPenguin(ModelPart root) {
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.leftArm1 = this.body.getChild("leftArm1");
        this.leftArm2 = this.body.getChild("leftArm2");
        this.rightArm1 = this.body.getChild("rightArm1");
        this.rightArm2 = this.body.getChild("rightArm2");
        this.leftLeg = this.body.getChild("leftLeg");
        this.leftFoot = this.leftLeg.getChild("leftShin").getChild("leftFoot");
        this.rightLeg = this.body.getChild("rightLeg");
        this.rightFoot = this.rightLeg.getChild("rightShin").getChild("rightFoot");
        this.tail1 = this.body.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Exact 1-to-1 UV & box layout matching textures/mob/otterpenguin.png (64x48)
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 17).addBox(-4.0F, 0.0F, -3.0F, 8, 12, 7),
                PartPose.offset(0.0F, 7.0F, 0.0F));

        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -7.0F, -4.0F, 7, 7, 8),
                PartPose.offset(0.0F, 0.01F, 0.5F));
        head.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -0.5F, -1.0F, 2, 1, 1),
                PartPose.offset(0.0F, -2.5F, -3.6F));
        head.addOrReplaceChild("beard1",
                CubeListBuilder.create().texOffs(0, 2).mirror().addBox(-0.5F, 0.0F, 0.0F, 1, 3, 0),
                PartPose.offset(1.5F, -1.6F, -4.02F));
        head.addOrReplaceChild("beard2",
                CubeListBuilder.create().texOffs(0, 2).addBox(-0.5F, 0.0F, 0.0F, 1, 3, 0),
                PartPose.offset(-1.5F, -1.6F, -4.02F));

        // Upper flipper pair (UV 33, 7)
        body.addOrReplaceChild("leftArm1",
                CubeListBuilder.create().texOffs(33, 7).mirror().addBox(-0.5F, 0.0F, 0.0F, 1, 9, 4),
                PartPose.offsetAndRotation(4.3F, 0.2F, -2.0F, 0.0F, 0.0F, -0.18F));
        // Lower/rear second flipper pair (dedicated UV 45, 7 — clearly separated outside torso)
        body.addOrReplaceChild("leftArm2",
                CubeListBuilder.create().texOffs(45, 7).mirror().addBox(-0.5F, 0.0F, 0.0F, 1, 8, 4),
                PartPose.offsetAndRotation(4.2F, 4.6F, 0.0F, 0.0F, 0.0F, -0.30F));
        body.addOrReplaceChild("rightArm1",
                CubeListBuilder.create().texOffs(33, 7).addBox(-0.5F, 0.0F, 0.0F, 1, 9, 4),
                PartPose.offsetAndRotation(-4.3F, 0.2F, -2.0F, 0.0F, 0.0F, 0.18F));
        body.addOrReplaceChild("rightArm2",
                CubeListBuilder.create().texOffs(45, 7).addBox(-0.5F, 0.0F, 0.0F, 1, 8, 4),
                PartPose.offsetAndRotation(-4.2F, 4.6F, 0.0F, 0.0F, 0.0F, 0.30F));

        PartDefinition leftLeg = body.addOrReplaceChild("leftLeg",
                CubeListBuilder.create().texOffs(25, 0).mirror().addBox(-2.0F, 0.0F, -2.0F, 4, 2, 4),
                PartPose.offset(2.1F, 11.99F, 0.2F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("leftShin",
                CubeListBuilder.create().texOffs(37, 0).mirror().addBox(-1.0F, 0.0F, -2.0F, 2, 2, 2),
                PartPose.offset(0.0F, 2.0F, 1.0F));
        leftShin.addOrReplaceChild("leftFoot",
                CubeListBuilder.create().texOffs(41, 0).mirror().addBox(-1.5F, 0.0F, -2.5F, 3, 1, 4),
                PartPose.offset(0.0F, 2.0F, -1.5F));

        PartDefinition rightLeg = body.addOrReplaceChild("rightLeg",
                CubeListBuilder.create().texOffs(25, 0).addBox(-2.0F, 0.0F, -2.0F, 4, 2, 4),
                PartPose.offset(-2.1F, 11.99F, 0.2F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("rightShin",
                CubeListBuilder.create().texOffs(37, 0).addBox(-1.0F, 0.0F, -2.0F, 2, 2, 2),
                PartPose.offset(0.0F, 2.0F, 1.0F));
        rightShin.addOrReplaceChild("rightFoot",
                CubeListBuilder.create().texOffs(41, 0).addBox(-1.5F, 0.0F, -2.5F, 3, 1, 4),
                PartPose.offset(0.0F, 2.0F, -1.5F));

        PartDefinition tail1 = body.addOrReplaceChild("tail1",
                CubeListBuilder.create().texOffs(31, 22).addBox(-3.0F, 0.0F, -2.0F, 6, 7, 2),
                PartPose.offsetAndRotation(0.0F, 8.0F, 4.0F, 0.38397244F, 0.0F, 0.0F));
        tail1.addOrReplaceChild("tail2",
                CubeListBuilder.create().texOffs(47, 22).addBox(-2.5F, 0.0F, 0.0F, 5, 6, 1),
                PartPose.offsetAndRotation(0.0F, 7.0F, -1.3F, (float) (Math.PI * 2.0 / 9.0), 0.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 48);
    }

    @Override
    public void setupAnim(EntityOtterPenguin entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isSliding()) {
            // Canonical belly-slide pose matching original ModelOtterPenguin state 3
            this.body.xRot = 1.5358897F;
            this.body.yRot = 0.0F;
            this.body.zRot = 0.0F;
            this.body.y = 19.0F;
            this.body.z = -3.0F;

            this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
            this.head.xRot = headPitch * Mth.DEG_TO_RAD - 1.4660766F;

            float flutter = Mth.cos(limbSwing * 0.25F) * limbSwingAmount * 0.036F;
            this.leftArm1.yRot = -0.83775806F;
            this.leftArm1.zRot = flutter - 0.83775806F;
            this.leftArm2.yRot = -0.9773844F;
            this.leftArm2.zRot = flutter - (float) (Math.PI * 2.0 / 9.0);
            this.rightArm1.yRot = 0.83775806F;
            this.rightArm1.zRot = -flutter + 0.83775806F;
            this.rightArm2.yRot = 0.9773844F;
            this.rightArm2.zRot = -flutter + (float) (Math.PI * 2.0 / 9.0);

            this.leftLeg.xRot = 0.0F;
            this.rightLeg.xRot = 0.0F;
            this.leftFoot.xRot = (float) (Math.PI * 2.0 / 5.0);
            this.rightFoot.xRot = (float) (Math.PI * 2.0 / 5.0);
            this.tail1.xRot = 0.06981317F + Mth.cos(limbSwing * 0.25F) * limbSwingAmount * 0.018F;
            this.tail2.xRot = 0.06981317F + Mth.cos(limbSwing * 0.25F) * limbSwingAmount * 0.036F;
            return;
        }

        float globalSpeed = entity.isBaby() ? 1.0F : 2.0F;
        float globalDegree = 1.8F;
        float globalHeight = 1.6F;

        this.body.xRot = 0.0F;
        this.body.z = 0.0F;
        this.body.y = -Math.abs(Mth.sin(limbSwing * (0.5F * globalSpeed)) * limbSwingAmount * (0.4F * globalHeight)) + 7.0F;
        this.body.zRot = limbSwingAmount * (0.06F * globalDegree) * Mth.cos(limbSwing * (0.5F * globalSpeed));
        this.body.yRot = limbSwingAmount * (0.08F * globalDegree) * Mth.cos(limbSwing * (0.5F * globalSpeed));

        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD - this.body.yRot;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;

        this.leftArm1.yRot = 0.0F;
        this.leftArm2.yRot = 0.0F;
        this.rightArm1.yRot = 0.0F;
        this.rightArm2.yRot = 0.0F;
        float armWave = limbSwingAmount * (0.05F * globalDegree) * Mth.cos(limbSwing * globalSpeed);
        float armWave2 = limbSwingAmount * (0.05F * globalDegree) * Mth.cos(limbSwing * globalSpeed + 0.75F);
        this.leftArm1.zRot = armWave - 0.18F;
        this.leftArm2.zRot = armWave2 - 0.30F;
        this.rightArm1.zRot = -armWave + 0.18F;
        this.rightArm2.zRot = -armWave2 + 0.30F;

        this.rightLeg.xRot = limbSwingAmount * (0.3F * globalDegree) * Mth.cos(limbSwing * (0.5F * globalSpeed));
        this.rightFoot.xRot = limbSwingAmount * (0.1F * globalDegree) * Mth.cos(limbSwing * (0.5F * globalSpeed) + 2.6F);
        this.leftLeg.xRot = -limbSwingAmount * (0.3F * globalDegree) * Mth.cos(limbSwing * (0.5F * globalSpeed));
        this.leftFoot.xRot = -limbSwingAmount * (0.1F * globalDegree) * Mth.cos(limbSwing * (0.5F * globalSpeed) + 2.6F);

        this.tail1.xRot = armWave + 0.38397244F;
        this.tail2.xRot = -armWave + (float) (Math.PI * 2.0 / 9.0);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        if (this.young) {
            poseStack.pushPose();
            poseStack.scale(0.5F, 0.5F, 0.5F);
            poseStack.translate(0.0F, 1.48F, 0.0F);
            this.body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
            poseStack.popPose();
        } else {
            this.body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        }
    }
}
