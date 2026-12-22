package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityAirblade;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelAirBlade extends EntityModel<EntityAirblade> {
    private final ModelPart root;

    public ModelAirBlade(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("blade1", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-4.0F, -0.5F, 0.0F, 8, 1, 5), PartPose.offset(0.0F, 10.0F, -0.8F));
        root.addOrReplaceChild("bladeB1", CubeListBuilder.create().texOffs(0, 7).mirror().addBox(-3.0F, -0.5F, 0.0F, 3, 1, 5), PartPose.offsetAndRotation(-4.0F, 10.0F, -0.8F, 0.0F, 0.3490659F, 0.0F));
        root.addOrReplaceChild("bladeB2", CubeListBuilder.create().texOffs(0, 14).mirror().addBox(-3.0F, -0.5F, 0.0F, 3, 1, 4), PartPose.offsetAndRotation(-6.7F, 10.0F, 0.2F, 0.0F, 0.4363323F, 0.0F));
        root.addOrReplaceChild("bladeB3", CubeListBuilder.create().texOffs(0, 20).mirror().addBox(-3.0F, -0.5F, 0.0F, 3, 1, 3), PartPose.offsetAndRotation(-9.4F, 10.0F, 1.5F, 0.0F, 0.6108652F, 0.0F));
        root.addOrReplaceChild("bladeB4", CubeListBuilder.create().texOffs(0, 25).mirror().addBox(-2.0F, -0.5F, 0.0F, 2, 1, 2), PartPose.offsetAndRotation(-11.8F, 10.0F, 3.2F, 0.0F, 0.9599311F, 0.0F));
        root.addOrReplaceChild("bladeB5", CubeListBuilder.create().texOffs(0, 29).mirror().addBox(-1.0F, -0.5F, 0.0F, 1, 1, 1), PartPose.offsetAndRotation(-12.9F, 10.0F, 4.8F, 0.0F, 1.047198F, 0.0F));

        root.addOrReplaceChild("bladeC1", CubeListBuilder.create().texOffs(19, 7).mirror().addBox(0.0F, -0.5F, 0.0F, 3, 1, 5), PartPose.offsetAndRotation(4.0F, 10.0F, -0.8F, 0.0F, -0.3490659F, 0.0F));
        root.addOrReplaceChild("bladeC2", CubeListBuilder.create().texOffs(19, 14).mirror().addBox(0.0F, -0.5F, 0.0F, 3, 1, 4), PartPose.offsetAndRotation(6.7F, 10.0F, 0.2F, 0.0F, -0.4363323F, 0.0F));
        root.addOrReplaceChild("bladeC3", CubeListBuilder.create().texOffs(19, 20).mirror().addBox(0.0F, -0.5F, 0.0F, 3, 1, 3), PartPose.offsetAndRotation(9.4F, 10.0F, 1.5F, 0.0F, -0.6108652F, 0.0F));
        root.addOrReplaceChild("bladeC4", CubeListBuilder.create().texOffs(19, 25).mirror().addBox(0.0F, -0.5F, 0.0F, 2, 1, 2), PartPose.offsetAndRotation(11.8F, 10.0F, 3.2F, 0.0F, -0.9599311F, 0.0F));
        root.addOrReplaceChild("bladeC5", CubeListBuilder.create().texOffs(19, 29).mirror().addBox(0.0F, -0.5F, 0.0F, 1, 1, 1), PartPose.offsetAndRotation(12.9F, 10.0F, 4.8F, 0.0F, -1.047198F, 0.0F));

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(EntityAirblade entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
