package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelLightningSpear extends EntityModel<EntityLightningSpear> {
    private final ModelPart spear4;

    public ModelLightningSpear(ModelPart root) {
        this.spear4 = root.getChild("spear4");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition spear4 = root.addOrReplaceChild("spear4",
                CubeListBuilder.create().texOffs(54, 3).addBox(-1.0F, -35.0F, -1.0F, 2, 35, 2),
                PartPose.rotation((float) (Math.PI / 2), 0.0F, 0.0F));
        PartDefinition spear1 = spear4.addOrReplaceChild("spear1",
                CubeListBuilder.create().texOffs(3, 2).addBox(-1.5F, -30.0F, -1.5F, 3, 30, 3),
                PartPose.offset(0.0F, 0.1F, 0.0F));
        spear1.addOrReplaceChild("spear2",
                CubeListBuilder.create().texOffs(16, 1).addBox(-2.0F, -18.0F, -2.0F, 4, 18, 4),
                PartPose.offset(0.0F, -1.0F, 0.0F));
        spear1.addOrReplaceChild("spear3",
                CubeListBuilder.create().texOffs(33, 0).addBox(-2.5F, -10.0F, -2.5F, 5, 10, 5),
                PartPose.offset(0.0F, -2.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 48);
    }

    @Override
    public void setupAnim(EntityLightningSpear entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.spear4.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
