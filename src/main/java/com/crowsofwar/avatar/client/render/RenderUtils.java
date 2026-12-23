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

    /**
     * Draws a continuous, watertight 4-sided 3D square-section tube along a chain of points
     * using parallel transport so bends stay smooth with zero gaps or twisting.
     */
    public static void drawBoxChain(
            PoseStack poseStack,
            VertexConsumer consumer,
            Vector3f[] points,
            float[] halfWidths,
            int[] colors,
            float uScroll,
            float uRepeatPerSegment,
            float v0,
            float v1,
            int packedLight,
            boolean capEnds
    ) {
        if (points == null || points.length < 2) {
            return;
        }
        int n = points.length;
        Vector3f[] tangents = new Vector3f[n];
        Vector3f lastValid = new Vector3f(0.0F, 0.0F, 1.0F);
        for (int i = 0; i < n; i++) {
            Vector3f t;
            if (i == 0) {
                t = new Vector3f(points[1]).sub(points[0]);
            } else if (i == n - 1) {
                t = new Vector3f(points[n - 1]).sub(points[n - 2]);
            } else {
                t = new Vector3f(points[i + 1]).sub(points[i - 1]);
            }
            if (t.lengthSquared() < 1.0e-6F) {
                t.set(lastValid);
            } else {
                t.normalize();
                lastValid.set(t);
            }
            tangents[i] = t;
        }

        Vector3f[] rights = new Vector3f[n];
        Vector3f[] ups = new Vector3f[n];

        Vector3f refUp = Math.abs(tangents[0].y) > 0.92F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
        rights[0] = new Vector3f(tangents[0]).cross(refUp).normalize();
        ups[0] = new Vector3f(rights[0]).cross(tangents[0]).normalize();

        for (int i = 1; i < n; i++) {
            Vector3f prevRight = rights[i - 1];
            Vector3f t = tangents[i];
            // Project previous right onto plane perpendicular to new tangent (parallel transport)
            float dot = prevRight.dot(t);
            Vector3f r = new Vector3f(prevRight).fma(-dot, t);
            if (r.lengthSquared() < 1.0e-5F) {
                Vector3f fallback = Math.abs(t.y) > 0.92F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
                r = new Vector3f(t).cross(fallback).normalize();
            } else {
                r.normalize();
            }
            rights[i] = r;
            ups[i] = new Vector3f(r).cross(t).normalize();
        }

        // Precompute 4 square corners at each node: 0=BL, 1=BR, 2=TR, 3=TL
        Vector3f[][] ring = new Vector3f[n][4];
        for (int i = 0; i < n; i++) {
            float hw = halfWidths[Math.min(i, halfWidths.length - 1)];
            Vector3f p = points[i];
            Vector3f rx = new Vector3f(rights[i]).mul(hw);
            Vector3f ux = new Vector3f(ups[i]).mul(hw);
            ring[i][0] = new Vector3f(p).sub(rx).sub(ux);
            ring[i][1] = new Vector3f(p).add(rx).sub(ux);
            ring[i][2] = new Vector3f(p).add(rx).add(ux);
            ring[i][3] = new Vector3f(p).sub(rx).add(ux);
        }

        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        for (int i = 0; i < n - 1; i++) {
            int color = colors[Math.min(i, colors.length - 1)];
            float u0 = i * uRepeatPerSegment + uScroll;
            float u1 = (i + 1) * uRepeatPerSegment + uScroll;

            Vector3f[] a = ring[i];
            Vector3f[] b = ring[i + 1];

            Vector3f nRight = new Vector3f(rights[i]).add(rights[i + 1]);
            if (nRight.lengthSquared() > 1.0e-5F) nRight.normalize(); else nRight.set(rights[i]);
            Vector3f nUp = new Vector3f(ups[i]).add(ups[i + 1]);
            if (nUp.lengthSquared() > 1.0e-5F) nUp.normalize(); else nUp.set(ups[i]);

            // Top face (+up): TL -> TR
            quad(mat, pose, consumer,
                    a[3].x, a[3].y, a[3].z, a[2].x, a[2].y, a[2].z,
                    b[2].x, b[2].y, b[2].z, b[3].x, b[3].y, b[3].z,
                    nUp.x, nUp.y, nUp.z, u0, u1, v0, v1, packedLight, color);
            // Bottom face (-up): BR -> BL
            quad(mat, pose, consumer,
                    a[1].x, a[1].y, a[1].z, a[0].x, a[0].y, a[0].z,
                    b[0].x, b[0].y, b[0].z, b[1].x, b[1].y, b[1].z,
                    -nUp.x, -nUp.y, -nUp.z, u0, u1, v0, v1, packedLight, color);
            // Right face (+right): TR -> BR
            quad(mat, pose, consumer,
                    a[2].x, a[2].y, a[2].z, a[1].x, a[1].y, a[1].z,
                    b[1].x, b[1].y, b[1].z, b[2].x, b[2].y, b[2].z,
                    nRight.x, nRight.y, nRight.z, u0, u1, v0, v1, packedLight, color);
            // Left face (-right): BL -> TL
            quad(mat, pose, consumer,
                    a[0].x, a[0].y, a[0].z, a[3].x, a[3].y, a[3].z,
                    b[3].x, b[3].y, b[3].z, b[0].x, b[0].y, b[0].z,
                    -nRight.x, -nRight.y, -nRight.z, u0, u1, v0, v1, packedLight, color);
        }

        if (capEnds) {
            int startColor = colors[0];
            Vector3f[] s = ring[0];
            Vector3f st = tangents[0];
            quad(mat, pose, consumer,
                    s[0].x, s[0].y, s[0].z, s[1].x, s[1].y, s[1].z,
                    s[2].x, s[2].y, s[2].z, s[3].x, s[3].y, s[3].z,
                    -st.x, -st.y, -st.z, 0.0F, 1.0F, v0, v1, packedLight, startColor);

            int endColor = colors[Math.min(n - 1, colors.length - 1)];
            Vector3f[] e = ring[n - 1];
            Vector3f et = tangents[n - 1];
            quad(mat, pose, consumer,
                    e[3].x, e[3].y, e[3].z, e[2].x, e[2].y, e[2].z,
                    e[1].x, e[1].y, e[1].z, e[0].x, e[0].y, e[0].z,
                    et.x, et.y, et.z, 0.0F, 1.0F, v0, v1, packedLight, endColor);
        }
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
