package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.EntityEarthspike;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class ModelEarthspikes extends EntityModel<EntityEarthspike> {
    private final ModelPart root;

    public ModelEarthspikes(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("center_spike", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, 0.0F, -2.0F, 4, 11, 4), PartPose.offset(0.0F, 12.0F, 0.0F));

        float[][] outerSpikes = {
                {3.0F, 15.0F, -2.5F, (float) (-Math.PI / 12), (float) (-Math.PI / 4)},
                {-2.0F, 15.0F, 2.5F, (float) (Math.PI / 12), (float) (-Math.PI / 4)},
                {-4.0F, 15.0F, 0.5F, (float) (Math.PI / 12), (float) (-Math.PI / 2)},
                {0.0F, 15.0F, -4.5F, (float) (-Math.PI / 12), 0.0F},
                {0.0F, 15.0F, 3.5F, (float) (Math.PI / 12), 0.0F},
                {3.0F, 15.0F, 2.5F, (float) (Math.PI / 12), (float) (Math.PI / 4)},
                {5.0F, 15.0F, 0.5F, (float) (-Math.PI / 12), (float) (-Math.PI / 2)},
                {-3.0F, 15.0F, -2.5F, (float) (Math.PI / 12), (float) (-Math.PI * 3.0 / 4.0)}
        };

        for (int i = 0; i < outerSpikes.length; i++) {
            float[] s = outerSpikes[i];
            PartDefinition spike = root.addOrReplaceChild(
                    "spike_" + i,
                    CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, 3.0F, -1.0F, 4, 7, 3),
                    PartPose.offsetAndRotation(s[0], s[1], s[2], s[3], s[4], 0.0F)
            );
            spike.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(50, 0).addBox(-2.0F, -5.0F, -1.0F, 3, 8, 2), PartPose.ZERO);
            spike.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(29, 0).addBox(-1.1F, -1.0F, -0.6F, 2, 4, 1), PartPose.offset(0.0F, -8.0F, -0.5F));
        }

        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(EntityEarthspike entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
