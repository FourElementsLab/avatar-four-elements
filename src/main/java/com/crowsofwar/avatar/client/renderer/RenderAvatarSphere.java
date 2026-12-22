package com.crowsofwar.avatar.client.renderer;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.client.particles.newparticles.ParticleFire;
import com.crowsofwar.avatar.client.particles.newparticles.ParticleSpark;
import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.ParticleBatchRenderer;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Renders the canonical Ozai-finale gyroscope/atom 4-element sphere around a player in the Avatar State:
 * 1. Outer translucent swirling Air Dome shell (radius ~3.05 blocks) enclosing the volume
 * 2. Water Ribbon Ring (radius ~2.80 blocks) tilted at +35 deg X / +24 deg Z
 * 3. Fire Ribbon Ring (radius ~2.96 blocks) tilted perpendicularly at -42 deg X / -34 deg Z
 * 4. Earth Rock Belt (radius ~3.28 blocks) tilted in a third plane (+14 deg X / -12 deg Z)
 * Automatically reduces opacity for the local player in 1st-person view so vision stays clear.
 */
public class RenderAvatarSphere extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEX_AIR =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/avatar_sphere_air.png");
    private static final ResourceLocation TEX_WATER =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/avatar_sphere_water.png");
    private static final ResourceLocation TEX_FIRE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/avatar_sphere_fire.png");

    private static final BlockState STONE_STATE = Blocks.STONE.defaultBlockState();
    private static final BlockState COBBLE_STATE = Blocks.COBBLESTONE.defaultBlockState();
    private static final BlockState DEEPSLATE_STATE = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
    private static final BlockState DIRT_STATE = Blocks.COARSE_DIRT.defaultBlockState();

    private static final int RING_SEGMENTS = 40;
    private static final int EARTH_ROCK_COUNT = 12;

    public RenderAvatarSphere(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            AbstractClientPlayer player,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (player.isInvisible() || !AvatarStateHandler.isInAvatarState(player)) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        boolean isSelfFirstPerson = (player == mc.player && mc.options.getCameraType().isFirstPerson());
        float alphaScale = isSelfFirstPerson ? 0.36F : 1.0F;
        float time = ageInTicks;

        poseStack.pushPose();
        // Center around player's torso in PlayerModel space
        poseStack.translate(0.0F, 0.45F, 0.0F);

        // 1. Outer translucent gently warped Air Dome Shell (~3.05 blocks)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.4F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(6.0F * Mth.sin(time * 0.04F)));
        renderAirDomeShell(poseStack, bufferSource, 3.05F, time, 200, 244, 255, Math.round(78 * alphaScale));
        poseStack.popPose();

        // Secondary delicate inner air swirl band
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(68.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-18.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(-time * 4.6F));
        renderRibbonRing(poseStack, bufferSource, TEX_AIR, 3.00F, 0.42F, -time * 0.055F, 225, 250, 255, Math.round(135 * alphaScale));
        poseStack.popPose();

        // 2. Water Ring: smooth luminous white-aqua stream (~2.80 blocks), tilted +35 deg X / +24 deg Z
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(35.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(24.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 5.4F));
        renderRibbonRing(poseStack, bufferSource, TEX_WATER, 2.80F, 0.38F, time * 0.062F, 155, 232, 255, Math.round(230 * alphaScale));
        poseStack.popPose();

        // 3. Fire Ring: blazing orange-gold stream (~2.96 blocks), crossed perpendicularly at -42 deg X / -34 deg Z
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(-42.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-34.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(-time * 6.8F));
        renderRibbonRing(poseStack, bufferSource, TEX_FIRE, 2.96F, 0.40F, -time * 0.078F, 255, 212, 132, Math.round(240 * alphaScale));
        poseStack.popPose();

        // 4. Earth Ring: scattered orbiting stone/earth shards (~3.28 blocks) in 3rd plane (+14 deg X / -12 deg Z)
        if (!isSelfFirstPerson) {
            renderEarthRing(poseStack, bufferSource, time);
        }

        poseStack.popPose();
    }

    private void renderAirDomeShell(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float baseRadius,
            float time,
            int r,
            int g,
            int b,
            int a
    ) {
        if (a <= 2) {
            return;
        }
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_AIR));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        float uvScroll = time * 0.022F;
        int stacks = 12;
        int slices = 28;
        for (int i = 0; i < stacks; i++) {
            float phi0 = -Mth.HALF_PI + (i / (float) stacks) * Mth.PI;
            float phi1 = -Mth.HALF_PI + ((i + 1) / (float) stacks) * Mth.PI;
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;

            for (int j = 0; j < slices; j++) {
                float theta0 = (j / (float) slices) * Mth.TWO_PI;
                float theta1 = ((j + 1) / (float) slices) * Mth.TWO_PI;

                // Subtle organic air-vortex radial undulation
                float rad00 = baseRadius + 0.07F * Mth.sin(theta0 * 3.0F + phi0 * 2.0F + time * 0.12F);
                float rad10 = baseRadius + 0.07F * Mth.sin(theta1 * 3.0F + phi0 * 2.0F + time * 0.12F);
                float rad11 = baseRadius + 0.07F * Mth.sin(theta1 * 3.0F + phi1 * 2.0F + time * 0.12F);
                float rad01 = baseRadius + 0.07F * Mth.sin(theta0 * 3.0F + phi1 * 2.0F + time * 0.12F);

                float c0 = Mth.cos(theta0), s0 = Mth.sin(theta0);
                float c1 = Mth.cos(theta1), s1 = Mth.sin(theta1);
                float cp0 = Mth.cos(phi0), sp0 = Mth.sin(phi0);
                float cp1 = Mth.cos(phi1), sp1 = Mth.sin(phi1);

                float u0 = (float) j / slices * 2.0F + uvScroll;
                float u1 = (float) (j + 1) / slices * 2.0F + uvScroll;

                // Outer shell
                addVertex(consumer, mat, pose, c0 * cp0 * rad00, sp0 * rad00, s0 * cp0 * rad00, r, g, b, a, u0, v0, c0 * cp0, sp0, s0 * cp0);
                addVertex(consumer, mat, pose, c1 * cp0 * rad10, sp0 * rad10, s1 * cp0 * rad10, r, g, b, a, u1, v0, c1 * cp0, sp0, s1 * cp0);
                addVertex(consumer, mat, pose, c1 * cp1 * rad11, sp1 * rad11, s1 * cp1 * rad11, r, g, b, a, u1, v1, c1 * cp1, sp1, s1 * cp1);
                addVertex(consumer, mat, pose, c0 * cp1 * rad01, sp1 * rad01, s0 * cp1 * rad01, r, g, b, a, u0, v1, c0 * cp1, sp1, s0 * cp1);
            }
        }
    }

    private void renderRibbonRing(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float radius,
            float halfHeight,
            float uvScroll,
            int r,
            int g,
            int b,
            int a
    ) {
        if (a <= 2) {
            return;
        }
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(texture));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        float uvRepeats = 4.0F;
        for (int i = 0; i < RING_SEGMENTS; i++) {
            float frac0 = (float) i / RING_SEGMENTS;
            float frac1 = (float) (i + 1) / RING_SEGMENTS;

            float angle0 = frac0 * Mth.TWO_PI;
            float angle1 = frac1 * Mth.TWO_PI;

            float cos0 = Mth.cos(angle0);
            float sin0 = Mth.sin(angle0);
            float cos1 = Mth.cos(angle1);
            float sin1 = Mth.sin(angle1);

            float x0 = cos0 * radius;
            float z0 = sin0 * radius;
            float x1 = cos1 * radius;
            float z1 = sin1 * radius;

            float wave0 = Mth.sin(angle0 * 3.0F + uvScroll * 7.0F) * 0.08F;
            float wave1 = Mth.sin(angle1 * 3.0F + uvScroll * 7.0F) * 0.08F;

            float u0 = frac0 * uvRepeats + uvScroll;
            float u1 = frac1 * uvRepeats + uvScroll;

            // Outer face
            addVertex(consumer, mat, pose, x0, -halfHeight + wave0, z0, r, g, b, a, u0, 0.0F, cos0, 0.0F, sin0);
            addVertex(consumer, mat, pose, x1, -halfHeight + wave1, z1, r, g, b, a, u1, 0.0F, cos1, 0.0F, sin1);
            addVertex(consumer, mat, pose, x1, halfHeight + wave1, z1, r, g, b, a, u1, 1.0F, cos1, 0.0F, sin1);
            addVertex(consumer, mat, pose, x0, halfHeight + wave0, z0, r, g, b, a, u0, 1.0F, cos0, 0.0F, sin0);

            // Inner face (double-sided)
            addVertex(consumer, mat, pose, x0, halfHeight + wave0, z0, r, g, b, a, u0, 1.0F, -cos0, 0.0F, -sin0);
            addVertex(consumer, mat, pose, x1, halfHeight + wave1, z1, r, g, b, a, u1, 1.0F, -cos1, 0.0F, -sin1);
            addVertex(consumer, mat, pose, x1, -halfHeight + wave1, z1, r, g, b, a, u1, 0.0F, -cos1, 0.0F, -sin1);
            addVertex(consumer, mat, pose, x0, -halfHeight + wave0, z0, r, g, b, a, u0, 0.0F, -cos0, 0.0F, -sin0);
        }
    }

    private void addVertex(
            VertexConsumer consumer,
            Matrix4f mat,
            PoseStack.Pose pose,
            float x,
            float y,
            float z,
            int r,
            int g,
            int b,
            int a,
            float u,
            float v,
            float nx,
            float ny,
            float nz
    ) {
        consumer.addVertex(mat, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }

    private void renderEarthRing(PoseStack poseStack, MultiBufferSource bufferSource, float time) {
        BlockRenderDispatcher blockRenderer = Minecraft.getInstance().getBlockRenderer();
        float baseOrbitRadius = 3.28F;

        poseStack.pushPose();
        // Third gyroscope plane: slight ~14 deg X / -12 deg Z tilt
        poseStack.mulPose(Axis.XP.rotationDegrees(14.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-12.0F));

        for (int i = 0; i < EARTH_ROCK_COUNT; i++) {
            float baseAngle = (i / (float) EARTH_ROCK_COUNT) * Mth.TWO_PI + time * 0.088F;
            float radialJitter = ((i % 3) - 1) * 0.14F;
            float r = baseOrbitRadius + radialJitter;
            float rx = Mth.cos(baseAngle) * r;
            float rz = Mth.sin(baseAngle) * r;
            float ry = Mth.sin(baseAngle * 2.0F + i * 1.1F + time * 0.06F) * 0.24F;

            BlockState state = switch (i % 4) {
                case 0 -> STONE_STATE;
                case 1 -> COBBLE_STATE;
                case 2 -> DEEPSLATE_STATE;
                default -> DIRT_STATE;
            };
            float scale = 0.20F + (i % 3) * 0.055F;

            poseStack.pushPose();
            poseStack.translate(rx, ry, rz);
            poseStack.mulPose(Axis.YP.rotationDegrees(time * 7.2F + i * 37.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(time * 5.4F + i * 29.0F));
            poseStack.scale(scale, scale * 0.85F, scale);
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            blockRenderer.renderSingleBlock(state, poseStack, bufferSource, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    /**
     * Spawns client-side orbiting particles matching the tilted gyroscope Fire, Water, and Air planes.
     */
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null) {
            return;
        }
        ClientLevel level = mc.level;
        long tick = level.getGameTime();
        for (Player player : level.players()) {
            if (!AvatarStateHandler.isInAvatarState(player)) {
                continue;
            }
            boolean selfFirstPerson = (player == mc.player && mc.options.getCameraType().isFirstPerson());
            if (selfFirstPerson && tick % 2L != 0L) {
                continue;
            }
            double cy = player.getY() + 1.1;

            // Fire tilted ring sparks (-42 X / -34 Z, radius 2.96)
            float fAng = -tick * 0.32F;
            Vector3f firePos = new Vector3f(Mth.cos(fAng) * 2.96F, 0.0F, Mth.sin(fAng) * 2.96F);
            firePos.rotateX(-42.0F * Mth.DEG_TO_RAD).rotateZ(-34.0F * Mth.DEG_TO_RAD);
            ParticleBatchRenderer.INSTANCE.addParticle(new ParticleFire(level, player.getX() + firePos.x, cy + firePos.y, player.getZ() + firePos.z, 0.0, 0.02, 0.0));
            if (tick % 2L == 0L) {
                ParticleBatchRenderer.INSTANCE.addParticle(new ParticleSpark(level, player.getX() + firePos.x, cy + firePos.y, player.getZ() + firePos.z, 0.0, 0.03, 0.0));
            }

            // Water tilted ring droplets (+35 X / +24 Z, radius 2.80)
            float wAng = tick * 0.28F;
            Vector3f waterPos = new Vector3f(Mth.cos(wAng) * 2.80F, 0.0F, Mth.sin(wAng) * 2.80F);
            waterPos.rotateX(35.0F * Mth.DEG_TO_RAD).rotateZ(24.0F * Mth.DEG_TO_RAD);
            level.addParticle(ParticleTypes.SPLASH, player.getX() + waterPos.x, cy + waterPos.y, player.getZ() + waterPos.z, 0.0, 0.02, 0.0);

            // Outer Air Dome swirls (radius 3.05)
            if (tick % 2L == 0L) {
                float aAng = tick * 0.24F + Mth.HALF_PI;
                double ax = player.getX() + Mth.cos(aAng) * 3.05;
                double ay = cy + Mth.sin(tick * 0.15F) * 1.35;
                double az = player.getZ() + Mth.sin(aAng) * 3.05;
                level.addParticle(AvatarParticles.AIR.get(), ax, ay, az, 0.0, 0.015, 0.0);
            }
        }
    }

    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : new PlayerSkin.Model[]{PlayerSkin.Model.WIDE, PlayerSkin.Model.SLIM}) {
            if (event.getSkin(skin) instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new RenderAvatarSphere(playerRenderer));
            }
        }
    }
}
