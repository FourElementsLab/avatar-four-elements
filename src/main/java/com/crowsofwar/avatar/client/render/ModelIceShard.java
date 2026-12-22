package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityIceShard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelIceShard extends EntityModel<EntityIceShard> {
    private final ModelPart bulb;
    private final ModelPart spike;

    public ModelIceShard(ModelPart root) {
        this.bulb = root.getChild("bulb");
        this.spike = root.getChild("spike");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bulb", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 6, 6, 9), PartPose.offset(-0.15F, -0.15F, 1.0F));
        root.addOrReplaceChild("spike", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 3, 3, 18), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(EntityIceShard entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        poseStack.pushPose();
        poseStack.scale(0.33333334F, 0.33333334F, 0.33333334F);
        poseStack.pushPose();
        poseStack.scale(0.7F, 0.7F, 1.0F);
        this.bulb.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        poseStack.popPose();
        this.spike.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        poseStack.popPose();
    }
}
