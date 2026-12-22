package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.entity.EntityFlames;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderFlames extends EntityRenderer<EntityFlames> {
    private static final ResourceLocation FIRE_TEX = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/fireball_together.png");
    private static final ResourceLocation MONO_TEX = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/fireball_mono.png");
    private static final ResourceLocation HALO_TEX = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/spherehalo.png");

    public RenderFlames(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityFlames entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float ticks = entity.tickCount + partialTick;
        float cometScale = WorldCelestialEvents.isClientSozinsComet() ? 1.32F : 1.0F;
        float size = Math.max(0.35F, entity.getEntityWidth() * 0.55F) * cometScale;

        FireColor fireColor = FireKarmaHandler.getFireColor(entity.getOwner());
        ResourceLocation tex = (fireColor == FireColor.DEFAULT) ? FIRE_TEX : MONO_TEX;
        int coreColor = switch (fireColor) {
            case BLUE -> 0xFFE6FAFF;
            case GOLDEN -> 0xFFFFF3B0;
            default -> 0xFFFFDD88;
        };
        int shellColor = switch (fireColor) {
            case BLUE -> 0xCC18A8FF;
            case GOLDEN -> 0xCCFFD84D;
            default -> 0xBBFF7722;
        };
        int haloColor = switch (fireColor) {
            case BLUE -> 0x8800C4FF;
            case GOLDEN -> 0x88FFB82E;
            default -> 0x77FF6611;
        };

        // Glowing flame core
        poseStack.pushPose();
        poseStack.translate(0.0F, size * 0.5F, 0.0F);
        float spin = ticks * 22.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.65F));
        VertexConsumer coreConsumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(tex));
        RenderUtils.drawTexturedCube(poseStack, coreConsumer, size * 0.7F, 0.0F, 0.5F, 0.0F, 1.0F, LightTexture.FULL_BRIGHT, coreColor);
        RenderUtils.drawTexturedCube(poseStack, coreConsumer, size, 0.5F, 1.0F, 0.0F, 1.0F, LightTexture.FULL_BRIGHT, shellColor);
        poseStack.popPose();

        // Soft outer billboard glow
        poseStack.pushPose();
        poseStack.translate(0.0F, size * 0.5F, 0.0F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        VertexConsumer haloConsumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(HALO_TEX));
        RenderUtils.drawBillboardQuad(poseStack, haloConsumer, size * 0.9F, LightTexture.FULL_BRIGHT, haloColor);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityFlames entity) {
        return FireKarmaHandler.getFireColor(entity.getOwner()) == FireColor.DEFAULT ? FIRE_TEX : MONO_TEX;
    }
}
