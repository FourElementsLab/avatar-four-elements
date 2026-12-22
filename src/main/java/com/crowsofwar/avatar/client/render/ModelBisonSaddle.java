package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelBisonSaddle extends EntityModel<EntitySkyBison> {
    private final ModelPart root;

    public ModelBisonSaddle(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-9.5F, -8.5F, -10.0F, 19, 3, 20), PartPose.offset(0.0F, 4.5F, 3.0F));
        root.addOrReplaceChild("rail_left", CubeListBuilder.create().texOffs(0, 24).addBox(8.5F, -13.5F, -10.0F, 2, 5, 20), PartPose.offset(0.0F, 4.5F, 3.0F));
        root.addOrReplaceChild("rail_right", CubeListBuilder.create().texOffs(0, 24).mirror().addBox(-10.5F, -13.5F, -10.0F, 2, 5, 20), PartPose.offset(0.0F, 4.5F, 3.0F));
        root.addOrReplaceChild("rail_back", CubeListBuilder.create().texOffs(44, 24).addBox(-8.5F, -13.5F, 8.0F, 17, 5, 2), PartPose.offset(0.0F, 4.5F, 3.0F));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(EntitySkyBison entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
