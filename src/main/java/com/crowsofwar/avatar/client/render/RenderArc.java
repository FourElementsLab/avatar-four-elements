package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.ControlPoint;
import com.crowsofwar.avatar.entity.EntityArc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class RenderArc<T extends EntityArc> extends EntityRenderer<T> {
    private static final ResourceLocation DEFAULT_TEX = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/lightning-ribbon.png");

    public RenderArc(EntityRendererProvider.Context context) {
        super(context);
    }

    protected float getRibbonWidth(T entity) {
        return 0.18F;
    }

    protected int getRibbonColor(T entity) {
        return 0xFFFFFFFF;
    }

    protected boolean isFullBright() {
        return true;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        List<ControlPoint> points = entity.getControlPoints();
        if (points.size() < 2) {
            return;
        }
        poseStack.pushPose();
        Vec3 origin = entity.position();
        VertexConsumer consumer = buffer.getBuffer(
                isFullBright()
                        ? RenderType.entityTranslucentEmissive(getTextureLocation(entity))
                        : RenderType.entityTranslucent(getTextureLocation(entity))
        );
        int light = isFullBright() ? LightTexture.FULL_BRIGHT : packedLight;
        float width = getRibbonWidth(entity);
        int color = getRibbonColor(entity);

        for (int i = 0; i < points.size() - 1; i++) {
            Vec3 p0 = points.get(i).position().subtract(origin);
            Vec3 p1 = points.get(i + 1).position().subtract(origin);
            RenderUtils.drawRibbonSegment(
                    poseStack,
                    consumer,
                    new Vector3f((float) p0.x, (float) p0.y, (float) p0.z),
                    new Vector3f((float) p1.x, (float) p1.y, (float) p1.z),
                    width,
                    light,
                    color
            );
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return DEFAULT_TEX;
    }
}
