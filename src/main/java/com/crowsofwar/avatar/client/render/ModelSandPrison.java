package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntitySandPrison;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelSandPrison extends EntityModel<EntitySandPrison> {
    private final ModelPart root;

    public ModelSandPrison(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("shape1", CubeListBuilder.create().texOffs(0, 0).addBox(-0.4F, -5.2F, -2.9F, 13, 1, 7), PartPose.offsetAndRotation(-6.6F, 5.0F, 0.2F, -0.121474914F, -0.21031217F, 0.0F));
        root.addOrReplaceChild("shape2", CubeListBuilder.create().texOffs(0, 0).addBox(0.9F, -8.9F, -1.3F, 2, 6, 3), PartPose.offsetAndRotation(-6.7F, -2.0F, 1.3F, -0.21991149F, -0.024085544F, 1.7133898F));
        root.addOrReplaceChild("shape3", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -2.6F, -0.7F, 1, 4, 3), PartPose.offsetAndRotation(-3.6F, -0.3F, 1.0F, (float) (Math.PI / 5), 0.074874625F, -0.23945917F));
        root.addOrReplaceChild("shape4", CubeListBuilder.create().texOffs(0, 0).addBox(-0.55F, -3.4F, 0.7F, 2, 2, 1), PartPose.offsetAndRotation(1.4F, -1.6F, -3.0F, -0.082030475F, (float) (-Math.PI / 180.0), 0.027925268F));
        root.addOrReplaceChild("shape5", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -4.5F, -2.0F, 14, 1, 6), PartPose.offsetAndRotation(-7.0F, 4.7F, -5.0F, (float) (Math.PI / 15), (float) (-Math.PI / 18), -0.006632251F));
        root.addOrReplaceChild("shape6", CubeListBuilder.create().texOffs(0, 0).addBox(0.1F, -2.9F, -1.2F, 1, 2, 2), PartPose.offsetAndRotation(-2.4F, -0.9F, 1.2F, 0.5242969F, -1.5004596F, -0.13910274F));
        root.addOrReplaceChild("shape7", CubeListBuilder.create().texOffs(0, 0).addBox(1.0F, -5.7F, -1.0F, 2, 6, 3), PartPose.offsetAndRotation(-3.0F, -1.3F, -4.0F, -0.2268928F, 0.0F, 1.4887658F));
        root.addOrReplaceChild("shape8", CubeListBuilder.create().texOffs(0, 0).addBox(2.5F, -5.0F, 0.0F, 1, 5, 3), PartPose.offsetAndRotation(0.0F, -0.3F, -4.0F, -0.43633232F, 0.0F, 0.4886922F));
        root.addOrReplaceChild("shape9", CubeListBuilder.create().texOffs(0, 0).addBox(0.1F, -1.9F, 0.4F, 2, 4, 1), PartPose.offsetAndRotation(1.4F, -1.6F, -3.0F, -0.1972222F, -0.08726646F, (float) (-Math.PI / 9)));
        root.addOrReplaceChild("shape10", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -4.7F, 3.8F, 1, 3, 2), PartPose.offsetAndRotation(4.9F, -3.0F, -5.1F, -0.54105204F, -0.2443461F, -0.05235988F));
        root.addOrReplaceChild("shape11", CubeListBuilder.create().texOffs(0, 0).addBox(1.6F, -2.0F, -0.6F, 1, 2, 2), PartPose.offsetAndRotation(-6.1F, -2.2F, -0.8F, (float) (Math.PI / 5), -0.18517943F, 0.015358898F));
        root.addOrReplaceChild("shape12", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 2, 4, 1), PartPose.offsetAndRotation(1.0F, -0.7F, 1.3F, 0.0F, 0.0F, -0.6941174F));
        root.addOrReplaceChild("shape13", CubeListBuilder.create().texOffs(0, 0).addBox(0.6F, -2.9F, 0.4F, 1, 3, 2), PartPose.offsetAndRotation(-2.5F, 1.1F, 1.1F, 0.62133723F, -1.4131931F, 0.056374136F));
        root.addOrReplaceChild("shape14", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -1.7F, -0.2F, 2, 2, 1), PartPose.offsetAndRotation(1.0F, -0.7F, 1.3F, 0.0F, 0.0F, -0.4272566F));
        root.addOrReplaceChild("shape15", CubeListBuilder.create().texOffs(0, 0).addBox(0.6F, -2.8F, 0.4F, 1, 4, 2), PartPose.offsetAndRotation(-2.7F, 1.1F, -2.9F, 0.82152647F, -1.4131931F, 0.056374136F));
        root.addOrReplaceChild("shape16", CubeListBuilder.create().texOffs(0, 0).addBox(0.7F, -3.0F, -1.6F, 1, 2, 2), PartPose.offsetAndRotation(-2.7F, -0.9F, -2.8F, 0.62901664F, -1.4131931F, -0.08325221F));

        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(EntitySandPrison entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
