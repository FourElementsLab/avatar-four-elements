package com.crowsofwar.avatar.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class RenderUtils {
    private RenderUtils() {
    }

    public static void drawTexturedCube(
            PoseStack poseStack,
            VertexConsumer consumer,
            float size,
            int packedLight,
            int color
    ) {
        drawTexturedCube(poseStack, consumer, size, 0.0F, 1.0F, 0.0F, 1.0F, packedLight, color);
    }

    public static void drawTexturedCube(
            PoseStack poseStack,
            VertexConsumer consumer,
            float size,
            float u0,
            float u1,
            float v0,
            float v1,
            int packedLight,
            int color
    ) {
        float half = size * 0.5F;
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        // Front (+Z)
        quad(mat, pose, consumer, -half, -half, half, half, -half, half, half, half, half, -half, half, half, 0, 0, 1, u0, u1, v0, v1, packedLight, color);
        // Back (-Z)
        quad(mat, pose, consumer, half, -half, -half, -half, -half, -half, -half, half, -half, half, half, -half, 0, 0, -1, u0, u1, v0, v1, packedLight, color);
        // Left (-X)
        quad(mat, pose, consumer, -half, -half, -half, -half, -half, half, -half, half, half, -half, half, -half, -1, 0, 0, u0, u1, v0, v1, packedLight, color);
        // Right (+X)
        quad(mat, pose, consumer, half, -half, half, half, -half, -half, half, half, -half, half, half, half, 1, 0, 0, u0, u1, v0, v1, packedLight, color);
        // Top (+Y)
        quad(mat, pose, consumer, -half, half, half, half, half, half, half, half, -half, -half, half, -half, 0, 1, 0, u0, u1, v0, v1, packedLight, color);
        // Bottom (-Y)
        quad(mat, pose, consumer, -half, -half, -half, half, -half, -half, half, -half, half, -half, -half, half, 0, -1, 0, u0, u1, v0, v1, packedLight, color);
    }

    public static void drawBillboardQuad(
            PoseStack poseStack,
            VertexConsumer consumer,
            float halfSize,
            int packedLight,
            int color
    ) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        quad(mat, pose, consumer, -halfSize, -halfSize, 0, halfSize, -halfSize, 0, halfSize, halfSize, 0, -halfSize, halfSize, 0, 0, 1, 0, 0.0F, 1.0F, 0.0F, 1.0F, packedLight, color);
    }

    public static void drawRibbonSegment(
            PoseStack poseStack,
            VertexConsumer consumer,
            Vector3f a,
            Vector3f b,
            float halfWidth,
            int packedLight,
            int color
    ) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Vector3f dir = new Vector3f(b).sub(a);
        if (dir.lengthSquared() < 1.0e-6F) {
            return;
        }
        Vector3f up = Math.abs(dir.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f side = new Vector3f(dir).cross(up).normalize().mul(halfWidth);

        quad(mat, pose, consumer,
                a.x - side.x, a.y - side.y, a.z - side.z,
                a.x + side.x, a.y + side.y, a.z + side.z,
                b.x + side.x, b.y + side.y, b.z + side.z,
                b.x - side.x, b.y - side.y, b.z - side.z,
                0, 1, 0, 0.0F, 1.0F, 0.0F, 1.0F, packedLight, color);

        Vector3f side2 = new Vector3f(dir).cross(side).normalize().mul(halfWidth);
        quad(mat, pose, consumer,
                a.x - side2.x, a.y - side2.y, a.z - side2.z,
                a.x + side2.x, a.y + side2.y, a.z + side2.z,
                b.x + side2.x, b.y + side2.y, b.z + side2.z,
                b.x - side2.x, b.y - side2.y, b.z - side2.z,
                0, 1, 0, 0.0F, 1.0F, 0.0F, 1.0F, packedLight, color);
    }


    public static void drawTexturedSphere(
            PoseStack poseStack,
            VertexConsumer consumer,
            float radius,
            int stacks,
            int slices,
            int packedLight,
            int color,
            boolean doubleSided
    ) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        for (int i = 0; i < stacks; i++) {
            float phi0 = (float) (-Math.PI * 0.5 + Math.PI * i / stacks);
            float phi1 = (float) (-Math.PI * 0.5 + Math.PI * (i + 1) / stacks);
            float y0 = (float) Math.sin(phi0);
            float r0 = (float) Math.cos(phi0);
            float y1 = (float) Math.sin(phi1);
            float r1 = (float) Math.cos(phi1);
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;

            for (int j = 0; j < slices; j++) {
                float theta0 = (float) (2.0 * Math.PI * j / slices);
                float theta1 = (float) (2.0 * Math.PI * (j + 1) / slices);
                float c0 = (float) Math.cos(theta0);
                float s0 = (float) Math.sin(theta0);
                float c1 = (float) Math.cos(theta1);
                float s1 = (float) Math.sin(theta1);
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;

                float x00 = radius * r0 * c0, y00 = radius * y0, z00 = radius * r0 * s0;
                float x10 = radius * r0 * c1, y10 = radius * y0, z10 = radius * r0 * s1;
                float x11 = radius * r1 * c1, y11 = radius * y1, z11 = radius * r1 * s1;
                float x01 = radius * r1 * c0, y01 = radius * y1, z01 = radius * r1 * s0;

                float nx = (r0 * c0 + r1 * c1) * 0.5F;
                float ny = (y0 + y1) * 0.5F;
                float nz = (r0 * s0 + r1 * s1) * 0.5F;

                // Outer face
                quad(mat, pose, consumer, x00, y00, z00, x10, y10, z10, x11, y11, z11, x01, y01, z01,
                        nx, ny, nz, u0, u1, v0, v1, packedLight, color);
                if (doubleSided) {
                    // Inner face (visible from inside the dome)
                    quad(mat, pose, consumer, x01, y01, z01, x11, y11, z11, x10, y10, z10, x00, y00, z00,
                            -nx, -ny, -nz, u0, u1, v0, v1, packedLight, color);
                }
            }
        }
    }

    private static void quad(
            Matrix4f mat,
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            float u0, float u1, float v0, float v1,
            int packedLight,
            int color
    ) {
        consumer.addVertex(mat, x0, y0, z0).setColor(color).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, nx, ny, nz);
        consumer.addVertex(mat, x1, y1, z1).setColor(color).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, nx, ny, nz);
        consumer.addVertex(mat, x2, y2, z2).setColor(color).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, nx, ny, nz);
        consumer.addVertex(mat, x3, y3, z3).setColor(color).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(pose, nx, ny, nz);
    }
}
