package com.crowsofwar.avatar.client.render.ostrich;

import com.crowsofwar.avatar.entity.mob.EntityOstrichHorse;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

public class ModelOstrichHorse extends EntityModel<EntityOstrichHorse> {
    protected final ModelPart root;
    protected final ModelPart neck;
    protected final ModelPart leftLeg;
    protected final ModelPart rightLeg;

    public ModelOstrichHorse(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck1");
        this.leftLeg = root.getChild("Lleg");
        this.rightLeg = root.getChild("Rleg");
    }

    public static LayerDefinition createBodyLayer() {
        return ModelOstrichHorseWild.createBodyLayer();
    }

    @Override
    public void setupAnim(EntityOstrichHorse entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.neck.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.neck.xRot = headPitch * Mth.DEG_TO_RAD + Mth.sin(limbSwing * 0.2F) * 0.05F;
        this.leftLeg.xRot = Mth.sin(limbSwing * 0.6F) * limbSwingAmount * 0.5F + 0.35F;
        this.rightLeg.xRot = Mth.sin(limbSwing * 0.6F + Mth.PI) * limbSwingAmount * 0.5F + 0.35F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        if (this.young) {
            poseStack.pushPose();
            poseStack.scale(0.55F, 0.55F, 0.55F);
            poseStack.translate(0.0F, 1.25F, 0.0F);
            this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
            poseStack.popPose();
        } else {
            this.root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        }
    }
}
