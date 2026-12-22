package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityLavaDisk;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RenderLavaDisk extends EntityRenderer<EntityLavaDisk> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/lava_disk.png");

    public RenderLavaDisk(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityLavaDisk entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        float spin = (entity.tickCount + partialTick) * 28.0F;
        float radius = Math.max(0.75F, entity.getEntityWidth() * 0.65F);
        poseStack.translate(0.0F, 0.2F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.scale(radius, 0.14F, radius);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        RenderUtils.drawTexturedCube(poseStack, consumer, 1.0F, LightTexture.FULL_BRIGHT, 0xFFFFFFFF);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityLavaDisk entity) {
        return TEXTURE;
    }
}
