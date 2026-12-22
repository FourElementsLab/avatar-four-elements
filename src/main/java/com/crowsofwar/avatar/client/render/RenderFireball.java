package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.entity.EntityFireball;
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

public class RenderFireball extends EntityRenderer<EntityFireball> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/fireball_together.png");
    private static final ResourceLocation MONO_TEXTURE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/fireball_mono.png");

    public RenderFireball(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityFireball entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float ticks = entity.tickCount + partialTick;
        float pulse = 0.85F + Mth.cos(ticks * 0.2F) * 0.06F;
        float cometScale = WorldCelestialEvents.isClientSozinsComet() ? 1.28F : 1.0F;
        float size = Math.max(0.65F, entity.getSize() * 0.75F) * pulse * cometScale;

        FireColor fireColor = FireKarmaHandler.getFireColor(entity.getOwner());
        ResourceLocation tex = (fireColor == FireColor.DEFAULT) ? TEXTURE : MONO_TEXTURE;
        int coreColor = switch (fireColor) {
            case BLUE -> 0xFFE6FAFF;   // Electric cyan-white core (Azula)
            case GOLDEN -> 0xFFFFF3B0; // Warm white-yellow core (Ran & Shaw)
            default -> 0xFFFFFFFF;
        };
        int shellColor = switch (fireColor) {
            case BLUE -> 0xDD18A8FF;   // Vivid azure-blue flame shell
            case GOLDEN -> 0xDDFFD84D; // Warm bright golden flame shell
            default -> 0xCCFFCC88;
        };

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(tex));

        // Inner glowing core (left half of texture: u 0.0 -> 0.5)
        poseStack.pushPose();
        poseStack.translate(0.0F, size * 0.5F, 0.0F);
        float coreSpin = ticks * 6.0F;
        poseStack.mulPose(Axis.XP.rotationDegrees(coreSpin));
        poseStack.mulPose(Axis.YP.rotationDegrees(coreSpin));
        poseStack.mulPose(Axis.ZP.rotationDegrees(coreSpin));
        RenderUtils.drawTexturedCube(poseStack, consumer, size * 0.55F, 0.0F, 0.5F, 0.0F, 1.0F, LightTexture.FULL_BRIGHT, coreColor);
        poseStack.popPose();

        // Outer flame shell (right half of texture: u 0.5 -> 1.0)
        poseStack.pushPose();
        poseStack.translate(0.0F, size * 0.5F, 0.0F);
        float shellSpin = ticks * 16.0F;
        poseStack.mulPose(Axis.XP.rotationDegrees(shellSpin * 0.25F));
        poseStack.mulPose(Axis.YP.rotationDegrees(shellSpin));
        poseStack.mulPose(Axis.ZP.rotationDegrees(shellSpin * -0.4F));
        RenderUtils.drawTexturedCube(poseStack, consumer, size, 0.5F, 1.0F, 0.0F, 1.0F, LightTexture.FULL_BRIGHT, shellColor);
        if (fireColor == FireColor.GOLDEN) {
            // Warm golden-amber outer corona (no cool cyan/green tint)
            RenderUtils.drawTexturedCube(poseStack, consumer, size * 1.12F, 0.5F, 1.0F, 0.0F, 1.0F, LightTexture.FULL_BRIGHT, 0x77FFB82E);
        }
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityFireball entity) {
        return FireKarmaHandler.getFireColor(entity.getOwner()) == FireColor.DEFAULT ? TEXTURE : MONO_TEXTURE;
    }
}
