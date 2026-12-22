package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntitySandstorm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelSandstorm extends EntityModel<EntitySandstorm> {
    private final ModelPart mainPart;
    private final ModelPart topPart;
    private final ModelPart groundPart;

    public ModelSandstorm(ModelPart root) {
        this.mainPart = root.getChild("mainPart");
        this.topPart = this.mainPart.getChild("topPart");
        this.groundPart = this.mainPart.getChild("groundPart");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition mainPart = root.addOrReplaceChild("mainPart",
                CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, 0.0F, -5.0F, 10, 18, 10),
                PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, 0.0F, -0.18203785F, 0.0F));
        mainPart.addOrReplaceChild("groundPart",
                CubeListBuilder.create().texOffs(40, 0).addBox(-3.0F, 0.0F, -3.0F, 6, 14, 6),
                PartPose.offsetAndRotation(0.0F, 16.0F, 0.0F, 0.0F, 0.045553092F, 0.0F));
        mainPart.addOrReplaceChild("topPart",
                CubeListBuilder.create().texOffs(0, 28).addBox(-7.0F, 0.0F, -7.0F, 14, 7, 14),
                PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, 0.0F, -0.31869712F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(EntitySandstorm entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float fullRotation = (float) (Math.PI * 2.0);
        float progress = ageInTicks * Math.max(0.5F, entity.getStrength());
        float topYaw = progress / 60.0F * fullRotation;
        float middleYaw = progress / 20.0F * fullRotation;
        float bottomYaw = progress / 15.0F * fullRotation;

        this.groundPart.yRot = bottomYaw - middleYaw;
        this.groundPart.xRot = (float) (Math.sin(progress / 20.0F) * Math.toRadians(6.0));
        this.mainPart.yRot = middleYaw;
        this.mainPart.zRot = (float) (Math.sin(progress / 60.0F) * Math.toRadians(4.0));
        this.mainPart.xRot = (float) (Math.cos(progress / 60.0F) * Math.toRadians(4.0));
        this.topPart.yRot = topYaw - middleYaw;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.mainPart.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
