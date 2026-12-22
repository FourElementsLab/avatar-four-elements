package com.crowsofwar.avatar.client.render.iceprison;

import com.crowsofwar.avatar.entity.EntityIcePrison;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelIcePrison2 extends EntityModel<EntityIcePrison> {
    private final ModelPart root;

    public ModelIcePrison2(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("ice_core", CubeListBuilder.create().texOffs(0, 0).addBox(-8.5F, -24.0F, -8.5F, 17, 24, 17), PartPose.offset(0.0F, 24.0F, 0.0F));
        root.addOrReplaceChild("shard1", CubeListBuilder.create().texOffs(0, 46).addBox(-5.0F, -29.0F, -5.0F, 10, 6, 10), PartPose.offsetAndRotation(2.0F, 24.0F, -1.0F, -0.15F, 0.4F, 0.1F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(EntityIcePrison entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
