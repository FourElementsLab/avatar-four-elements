package com.crowsofwar.avatar.client.render;

import com.crowsofwar.avatar.entity.ControlPoint;
import com.crowsofwar.avatar.entity.EntityWaterArc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Renders EntityWaterArc as a continuous 3D square-section volumetric water stream
 * using properly sliced 32-frame vanilla animated water_still.png.
 */
public class RenderWaterArc extends RenderArc<EntityWaterArc> {
    private static final ResourceLocation WATER_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/water_still.png");
    private static final int WATER_FRAMES = 32;

    public RenderWaterArc(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected float getRibbonWidth(EntityWaterArc entity) {
        return 0.135F * entity.getArcScale();
    }

    @Override
    protected int getRibbonColor(EntityWaterArc entity) {
        return 0xCC3F82EE;
    }

    @Override
    protected boolean isFullBright() {
        return false;
    }

    @Override
    public void render(EntityWaterArc entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        List<ControlPoint> points = entity.getControlPoints();
        if (points.size() < 2) {
            return;
        }
        int n = points.size();
        Vec3 origin = entity.position();
        Vector3f[] pts = new Vector3f[n];
        float[] widths = new float[n];
        int[] colors = new int[n];
        float baseWidth = getRibbonWidth(entity);

        for (int i = 0; i < n; i++) {
            Vec3 rel = points.get(i).position().subtract(origin);
            pts[i] = new Vector3f((float) rel.x, (float) rel.y, (float) rel.z);
            float frac = (float) i / (n - 1);
            // Sleek water stream: rounded head, fuller front-mid body, tapering tail
            float taper = (i == 0) ? 0.82F : (1.0F - 0.45F * frac * frac);
            widths[i] = baseWidth * taper;
            colors[i] = getRibbonColor(entity);
        }

        int frame = (entity.tickCount / 2) % WATER_FRAMES;
        float v0 = (float) frame / WATER_FRAMES;
        float v1 = (float) (frame + 1) / WATER_FRAMES;

        poseStack.pushPose();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(WATER_TEXTURE));
        float uScroll = -(entity.tickCount + partialTick) * 0.06F;
        RenderUtils.drawBoxChain(
                poseStack,
                consumer,
                pts,
                widths,
                colors,
                uScroll,
                0.75F,
                v0,
                v1,
                packedLight,
                true
        );
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(EntityWaterArc entity) {
        return WATER_TEXTURE;
    }
}
