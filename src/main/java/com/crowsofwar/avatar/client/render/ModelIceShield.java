package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityIceShield;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelIceShield extends EntityModel<EntityIceShield> {
    private final ModelPart root;

    public ModelIceShield(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Geodesic ice sphere facets matching original 256x128 shield model
        float[] zRolls = {0.0F, (float) (-Math.PI / 8), (float) (-Math.PI / 4), 0.44505897F};
        float[] radii = {-20.0F, -19.0F, -21.0F, -19.0F};
        int idx = 0;
        for (int ring = 0; ring < zRolls.length; ring++) {
            float zRot = zRolls[ring];
            float r = radii[ring];
            for (int step = 0; step < 12; step++) {
                float angle = (float) (step * Math.PI * 2.0 / 12.0);
                root.addOrReplaceChild(
                        "facet_y_" + (idx++),
                        CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -5.0F, r, 10, 10, 2),
                        PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, angle, zRot)
                );
                root.addOrReplaceChild(
                        "facet_x_" + (idx++),
                        CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -5.0F, r, 10, 10, 2),
                        PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, angle, 0.0F, zRot)
                );
            }
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(EntityIceShield entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
