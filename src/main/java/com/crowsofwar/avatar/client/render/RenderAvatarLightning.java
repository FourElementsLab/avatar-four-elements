package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityAvatarLightning;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

public class RenderAvatarLightning extends EntityRenderer<EntityAvatarLightning> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/lightning-ribbon.png");

    public RenderAvatarLightning(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityAvatarLightning entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        Vector3f prev = new Vector3f(0.0F, 0.0F, 0.0F);
        int segments = 12;
        for (int i = 1; i <= segments; i++) {
            float phase = (entity.tickCount * 1.9F) + i * 2.3F + entity.getId() * 0.7F;
            float jitterX = (float) Math.sin(phase) * 0.55F;
            float jitterZ = (float) Math.cos(phase * 0.87F) * 0.55F;
            Vector3f next = new Vector3f(jitterX, i * 2.0F, jitterZ);
            // Outer cyan glow + blinding white core
            RenderUtils.drawRibbonSegment(poseStack, consumer, prev, next, 0.42F, LightTexture.FULL_BRIGHT, 0xAA44CCFF);
            RenderUtils.drawRibbonSegment(poseStack, consumer, prev, next, 0.18F, LightTexture.FULL_BRIGHT, 0xFFFFFFFF);
            // Secondary jagged branches near mid-bolt
            if (i == 4 || i == 7) {
                float dirSign = (i == 4) ? 1.0F : -1.0F;
                Vector3f branch = new Vector3f(next.x + dirSign * 1.6F, next.y - 1.5F, next.z + dirSign * 0.9F);
                RenderUtils.drawRibbonSegment(poseStack, consumer, next, branch, 0.18F, LightTexture.FULL_BRIGHT, 0x9966DDFF);
                RenderUtils.drawRibbonSegment(poseStack, consumer, next, branch, 0.08F, LightTexture.FULL_BRIGHT, 0xFFFFFFFF);
            }
            prev = next;
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityAvatarLightning entity) {
        return TEXTURE;
    }
}
