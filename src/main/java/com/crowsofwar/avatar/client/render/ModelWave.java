package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityWave;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelWave extends EntityModel<EntityWave> {
    private final ModelPart root;

    public ModelWave(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("shape_1", CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, 0.0F, 1.3F, 24, 6, 14), PartPose.offsetAndRotation(0.0F, 8.4F, 7.4F, -1.2391838F, 0.0F, 0.0F));
        root.addOrReplaceChild("shape", CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, 0.0F, 0.4F, 24, 6, 8), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, (float) (-Math.PI / 9), 0.0F, 0.0F));
        root.addOrReplaceChild("shapefoam", CubeListBuilder.create().texOffs(90, 70).addBox(-12.0F, 0.2F, -5.6F, 24, 5, 6), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.2443461F, 0.0F, 0.0F));
        root.addOrReplaceChild("shape_2", CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, 0.0F, 1.3F, 24, 6, 9), PartPose.offsetAndRotation(0.0F, 2.0F, 1.0F, -0.83775806F, 0.0F, 0.0F));

        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(EntityWave entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
