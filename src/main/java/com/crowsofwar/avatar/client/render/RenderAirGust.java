package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.EntityAirGust;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Vanilla 1.21 Breeze-style Air Gust renderer:
 * 3 trailing counter-rotating blocky wind cubes with crisp 16x16 pixel-art wind curls,
 * scaled dynamically by the bender's Air mastery.
 */
public class RenderAirGust extends EntityRenderer<EntityAirGust> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/air-gust.png");

    public RenderAirGust(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityAirGust entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float time = entity.tickCount + partialTick;
        float masteryScale = Mth.clamp(entity.getEntityWidth() / 0.8F, 0.75F, 1.9F);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        Vec3 vel = entity.getDeltaMovement();
        Vec3 trail = vel.lengthSqr() > 1.0E-5 ? vel.normalize().scale(-0.42 * (0.75 + 0.25 * masteryScale)) : Vec3.ZERO;

        float[] sizes = {0.78F, 0.56F, 0.36F};
        int[] colors = {0xF2FFFFFF, 0xD8EEF3F8, 0xB8DCE4EE};
        float[] ySpeeds = {22.0F, -28.0F, 34.0F};
        float[] zSpeeds = {14.0F, 18.0F, -22.0F};

        for (int i = 0; i < 3; i++) {
            poseStack.pushPose();
            poseStack.translate(trail.x * i, 0.42F * masteryScale + trail.y * i, trail.z * i);
            poseStack.mulPose(Axis.YP.rotationDegrees(time * ySpeeds[i] + i * 45.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(time * zSpeeds[i] + i * 30.0F));
            RenderUtils.drawTexturedCube(poseStack, consumer, sizes[i] * masteryScale, packedLight, colors[i]);
            poseStack.popPose();
        }

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityAirGust entity) {
        return TEXTURE;
    }
}
