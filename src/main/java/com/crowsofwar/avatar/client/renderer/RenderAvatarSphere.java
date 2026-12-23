package com.crowsofwar.avatar.client.renderer;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.client.particles.newparticles.ParticleFire;
import com.crowsofwar.avatar.client.particles.newparticles.ParticleSpark;
import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.ParticleBatchRenderer;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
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
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Renders the 4-element Avatar State sphere around the player on cleanly separated concentric levels:
 * 1. Inner Air Dome shell (radius ~2.25 blocks) enclosing the player with soft pole fade
 * 2. Lower-mid Water Ring (radius ~2.75 blocks, y -0.35, +16 X / +12 Z) with animated 32-frame vanilla water_still.png
 * 3. Upper-mid Fire Ring (radius ~3.25 blocks, y +0.35, -18 X / -14 Z) with animated 20-frame vanilla lava/fire pixel art & glowing inner core
 * 4. Outermost Earth Rock Belt (radius ~3.80 blocks, +8 X / -8 Z) with orbiting 3D blocks & stone dust
 * Smoothly expands over ~0.5s on activation and lowers 1st-person opacity so vision stays clear.
 */
public class RenderAvatarSphere extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEX_AIR =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/avatar_sphere_air.png");
    private static final ResourceLocation TEX_WATER_STILL =
            ResourceLocation.withDefaultNamespace("textures/block/water_still.png");
    private static final ResourceLocation TEX_LAVA_STILL =
            ResourceLocation.withDefaultNamespace("textures/block/lava_still.png");
    private static final ResourceLocation TEX_FIRE_MONO =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/fireball_mono.png");

    private static final BlockState STONE_STATE = Blocks.STONE.defaultBlockState();
    private static final BlockState COBBLE_STATE = Blocks.COBBLESTONE.defaultBlockState();
    private static final BlockState DEEPSLATE_STATE = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
    private static final BlockState DIRT_STATE = Blocks.COARSE_DIRT.defaultBlockState();

    private static final int RING_SEGMENTS = 44;
    private static final int EARTH_ROCK_COUNT = 14;
    private static final int WATER_FRAMES = 32;
    private static final int LAVA_FRAMES = 20;
    private static final float EXPAND_DURATION_TICKS = 10.0F;

    private static final float AIR_DOME_RADIUS = 2.25F;
    private static final float WATER_RADIUS = 2.75F;
    private static final float WATER_Y_OFFSET = -0.35F;
    private static final float FIRE_RADIUS = 3.25F;
    private static final float FIRE_Y_OFFSET = 0.35F;
    private static final float EARTH_RADIUS = 3.80F;

    private static final Map<UUID, Float> ACTIVATION_TIME = new ConcurrentHashMap<>();
    private static final float AVATAR_F5_EXTRA_DISTANCE = 2.4F;
    private static float cameraZoomBlend = 0.0F;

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
            ACTIVATION_TIME.remove(player.getUUID());
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        boolean isSelfFirstPerson = (player == mc.player && mc.options.getCameraType().isFirstPerson());
        float alphaScale = isSelfFirstPerson ? 0.15F : 1.0F;
        float time = ageInTicks;

        // Smooth 0.5s ease-out expansion (0.25x -> 1.0x) on Avatar State activation
        float startTick = ACTIVATION_TIME.computeIfAbsent(player.getUUID(), id -> time);
        float elapsed = Math.max(0.0F, time - startTick);
        float t = Mth.clamp(elapsed / EXPAND_DURATION_TICKS, 0.0F, 1.0F);
        float easeOut = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        float expandScale = 0.25F + 0.75F * easeOut;

        FireColor fireColor = FireKarmaHandler.getFireColor(player);
        boolean isBlueFire = (fireColor == FireColor.BLUE);

        poseStack.pushPose();
        // Center around player's torso in PlayerModel space
        poseStack.translate(0.0F, 0.45F, 0.0F);
        poseStack.scale(expandScale, expandScale, expandScale);

        // 1. Innermost Air Dome Shell (radius 2.25) with soft pole fade
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.4F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(5.0F * Mth.sin(time * 0.04F)));
        renderAirDomeShell(poseStack, bufferSource, AIR_DOME_RADIUS, time, 205, 245, 255, Math.round(64 * alphaScale));
        poseStack.popPose();

        // Delicate air swirl band hugging the Air Dome
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(62.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-16.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(-time * 4.6F));
        renderShadedVolumetricRing(
                poseStack,
                bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_AIR)),
                LightTexture.FULL_BRIGHT,
                AIR_DOME_RADIUS + 0.07F, 0.11F, 0.05F,
                -time * 0.055F, 4.0F, 0.0F, 1.0F,
                time, 0.10F,
                225, 250, 255, Math.round(95 * alphaScale)
        );
        poseStack.popPose();

        // 2. Lower-mid Water Ring (radius 2.75, y -0.35) — animated vanilla water_still.png + real face shading
        int waterFrame = ((int) (time * 0.5F)) % WATER_FRAMES;
        float wv0 = (float) waterFrame / WATER_FRAMES;
        float wv1 = (float) (waterFrame + 1) / WATER_FRAMES;
        poseStack.pushPose();
        poseStack.translate(0.0F, WATER_Y_OFFSET, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(16.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(12.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 5.2F));
        renderShadedVolumetricRing(
                poseStack,
                bufferSource.getBuffer(RenderType.entityTranslucent(TEX_WATER_STILL)),
                packedLight,
                WATER_RADIUS, 0.16F, 0.13F,
                time * 0.08F, 14.0F, wv0, wv1,
                time, 0.16F,
                96, 178, 255, Math.round(218 * alphaScale)
        );
        poseStack.popPose();

        // 3. Upper-mid Fire Ring (radius 3.25, y +0.35) — crisp animated vanilla fire/lava pixel art + bright inner core
        poseStack.pushPose();
        poseStack.translate(0.0F, FIRE_Y_OFFSET, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-18.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-14.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(-time * 6.4F));
        if (isBlueFire) {
            VertexConsumer blueFireConsumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_FIRE_MONO));
            // Bright cyan-white inner core
            renderShadedVolumetricRing(
                    poseStack,
                    blueFireConsumer,
                    LightTexture.FULL_BRIGHT,
                    FIRE_RADIUS, 0.085F, 0.075F,
                    -time * 0.11F, 14.0F, 0.0F, 1.0F,
                    time, 0.14F,
                    210, 248, 255, Math.round(240 * alphaScale)
            );
            // Outer electric-blue pixel flame stream
            renderShadedVolumetricRing(
                    poseStack,
                    blueFireConsumer,
                    LightTexture.FULL_BRIGHT,
                    FIRE_RADIUS, 0.175F, 0.135F,
                    -time * 0.08F, 14.0F, 0.0F, 1.0F,
                    time, 0.28F,
                    48, 178, 255, Math.round(205 * alphaScale)
            );
        } else {
            int lavaFrame = ((int) (time * 0.5F)) % LAVA_FRAMES;
            float lv0 = (float) lavaFrame / LAVA_FRAMES;
            float lv1 = (float) (lavaFrame + 1) / LAVA_FRAMES;
            VertexConsumer fireConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(TEX_LAVA_STILL));
            int fr = (fireColor == FireColor.GOLDEN) ? 255 : 255;
            int fg = (fireColor == FireColor.GOLDEN) ? 245 : 220;
            int fb = (fireColor == FireColor.GOLDEN) ? 185 : 145;
            // Solid glowing animated pixel-art flame stream
            renderShadedVolumetricRing(
                    poseStack,
                    fireConsumer,
                    LightTexture.FULL_BRIGHT,
                    FIRE_RADIUS, 0.165F, 0.13F,
                    -time * 0.09F, 16.0F, lv0, lv1,
                    time, 0.26F,
                    fr, fg, fb, Math.round(230 * alphaScale)
            );
            // Subtle hotter outer corona halo
            renderShadedVolumetricRing(
                    poseStack,
                    bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEX_LAVA_STILL)),
                    LightTexture.FULL_BRIGHT,
                    FIRE_RADIUS, 0.205F, 0.16F,
                    -time * 0.12F, 14.0F, lv0, lv1,
                    time, 0.30F,
                    255, (fireColor == FireColor.GOLDEN) ? 235 : 175, (fireColor == FireColor.GOLDEN) ? 130 : 75,
                    Math.round(95 * alphaScale)
            );
        }
        poseStack.popPose();

        // 4. Outermost Earth Ring (radius 3.80): orbiting 3D stone/earth shards completely clear of Fire & Water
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

            float cp0 = Mth.cos(phi0), sp0 = Mth.sin(phi0);
            float cp1 = Mth.cos(phi1), sp1 = Mth.sin(phi1);

            // Soft pole alpha fade so texture pinching at the top/bottom poles disappears cleanly
            int a0 = Math.round(a * Mth.clamp(cp0 * 1.15F, 0.0F, 1.0F));
            int a1 = Math.round(a * Mth.clamp(cp1 * 1.15F, 0.0F, 1.0F));
            if (a0 <= 1 && a1 <= 1) {
                continue;
            }

            for (int j = 0; j < slices; j++) {
                float theta0 = (j / (float) slices) * Mth.TWO_PI;
                float theta1 = ((j + 1) / (float) slices) * Mth.TWO_PI;

                // Subtle organic air-vortex radial undulation
                float rad00 = baseRadius + 0.05F * Mth.sin(theta0 * 3.0F + phi0 * 2.0F + time * 0.12F);
                float rad10 = baseRadius + 0.05F * Mth.sin(theta1 * 3.0F + phi0 * 2.0F + time * 0.12F);
                float rad11 = baseRadius + 0.05F * Mth.sin(theta1 * 3.0F + phi1 * 2.0F + time * 0.12F);
                float rad01 = baseRadius + 0.05F * Mth.sin(theta0 * 3.0F + phi1 * 2.0F + time * 0.12F);

                float c0 = Mth.cos(theta0), s0 = Mth.sin(theta0);
                float c1 = Mth.cos(theta1), s1 = Mth.sin(theta1);

                float u0 = (float) j / slices * 2.0F + uvScroll;
                float u1 = (float) (j + 1) / slices * 2.0F + uvScroll;

                // Outer shell
                addVertex(consumer, mat, pose, c0 * cp0 * rad00, sp0 * rad00, s0 * cp0 * rad00, r, g, b, a0, u0, v0, LightTexture.FULL_BRIGHT, c0 * cp0, sp0, s0 * cp0);
                addVertex(consumer, mat, pose, c1 * cp0 * rad10, sp0 * rad10, s1 * cp0 * rad10, r, g, b, a0, u1, v0, LightTexture.FULL_BRIGHT, c1 * cp0, sp0, s1 * cp0);
                addVertex(consumer, mat, pose, c1 * cp1 * rad11, sp1 * rad11, s1 * cp1 * rad11, r, g, b, a1, u1, v1, LightTexture.FULL_BRIGHT, c1 * cp1, sp1, s1 * cp1);
                addVertex(consumer, mat, pose, c0 * cp1 * rad01, sp1 * rad01, s0 * cp1 * rad01, r, g, b, a1, u0, v1, LightTexture.FULL_BRIGHT, c0 * cp1, sp1, s0 * cp1);
            }
        }
    }

    /**
     * Renders a true 3D volumetric ring with directional face shading (bright top, mid outer, deeper inner,
     * shadowed bottom) and dynamic thickness modulation so the ring reads as solid 3D volume from every angle.
     */
    private void renderShadedVolumetricRing(
            PoseStack poseStack,
            VertexConsumer consumer,
            int light,
            float radius,
            float baseHalfHeight,
            float baseHalfThickness,
            float uvScroll,
            float uvRepeats,
            float v0,
            float v1,
            float time,
            float pulseAmp,
            int r,
            int g,
            int b,
            int a
    ) {
        if (a <= 2) {
            return;
        }
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        // Directional face brightness multipliers so 3D geometry clearly pops instead of flattening
        int topR = Math.min(255, Math.round(r * 1.12F)), topG = Math.min(255, Math.round(g * 1.10F)), topB = Math.min(255, Math.round(b * 1.06F));
        int outR = Math.round(r * 0.88F), outG = Math.round(g * 0.88F), outB = Math.round(b * 0.90F);
        int inR = Math.round(r * 0.74F), inG = Math.round(g * 0.74F), inB = Math.round(b * 0.78F);
        int botR = Math.round(r * 0.56F), botG = Math.round(g * 0.58F), botB = Math.round(b * 0.64F);

        for (int i = 0; i < RING_SEGMENTS; i++) {
            float frac0 = (float) i / RING_SEGMENTS;
            float frac1 = (float) (i + 1) / RING_SEGMENTS;

            float angle0 = frac0 * Mth.TWO_PI;
            float angle1 = frac1 * Mth.TWO_PI;

            float cos0 = Mth.cos(angle0), sin0 = Mth.sin(angle0);
            float cos1 = Mth.cos(angle1), sin1 = Mth.sin(angle1);

            // Organic wave thickness modulation (flame tongues / water swells)
            float mod0 = 1.0F + pulseAmp * (0.65F * Mth.sin(angle0 * 5.0F + time * 0.22F) + 0.35F * Mth.cos(angle0 * 9.0F - time * 0.31F));
            float mod1 = 1.0F + pulseAmp * (0.65F * Mth.sin(angle1 * 5.0F + time * 0.22F) + 0.35F * Mth.cos(angle1 * 9.0F - time * 0.31F));

            float hh0 = baseHalfHeight * mod0;
            float hh1 = baseHalfHeight * mod1;
            float ht0 = baseHalfThickness * mod0;
            float ht1 = baseHalfThickness * mod1;

            float rOut0 = radius + ht0, rIn0 = Math.max(0.2F, radius - ht0);
            float rOut1 = radius + ht1, rIn1 = Math.max(0.2F, radius - ht1);

            float ox0 = cos0 * rOut0, oz0 = sin0 * rOut0;
            float ox1 = cos1 * rOut1, oz1 = sin1 * rOut1;
            float ix0 = cos0 * rIn0, iz0 = sin0 * rIn0;
            float ix1 = cos1 * rIn1, iz1 = sin1 * rIn1;

            float wave0 = Mth.sin(angle0 * 3.0F + uvScroll * 7.0F) * 0.07F;
            float wave1 = Mth.sin(angle1 * 3.0F + uvScroll * 7.0F) * 0.07F;

            float yBot0 = -hh0 + wave0, yTop0 = hh0 + wave0;
            float yBot1 = -hh1 + wave1, yTop1 = hh1 + wave1;

            float u0 = frac0 * uvRepeats + uvScroll;
            float u1 = frac1 * uvRepeats + uvScroll;

            // Outer wall (+radial)
            addVertex(consumer, mat, pose, ox0, yBot0, oz0, outR, outG, outB, a, u0, v0, light, cos0, 0.0F, sin0);
            addVertex(consumer, mat, pose, ox1, yBot1, oz1, outR, outG, outB, a, u1, v0, light, cos1, 0.0F, sin1);
            addVertex(consumer, mat, pose, ox1, yTop1, oz1, outR, outG, outB, a, u1, v1, light, cos1, 0.0F, sin1);
            addVertex(consumer, mat, pose, ox0, yTop0, oz0, outR, outG, outB, a, u0, v1, light, cos0, 0.0F, sin0);

            // Inner wall (-radial)
            addVertex(consumer, mat, pose, ix0, yTop0, iz0, inR, inG, inB, a, u0, v1, light, -cos0, 0.0F, -sin0);
            addVertex(consumer, mat, pose, ix1, yTop1, iz1, inR, inG, inB, a, u1, v1, light, -cos1, 0.0F, -sin1);
            addVertex(consumer, mat, pose, ix1, yBot1, iz1, inR, inG, inB, a, u1, v0, light, -cos1, 0.0F, -sin1);
            addVertex(consumer, mat, pose, ix0, yBot0, iz0, inR, inG, inB, a, u0, v0, light, -cos0, 0.0F, -sin0);

            // Top wall (+Y, brightest highlight)
            addVertex(consumer, mat, pose, ox0, yTop0, oz0, topR, topG, topB, a, u0, v1, light, 0.0F, 1.0F, 0.0F);
            addVertex(consumer, mat, pose, ox1, yTop1, oz1, topR, topG, topB, a, u1, v1, light, 0.0F, 1.0F, 0.0F);
            addVertex(consumer, mat, pose, ix1, yTop1, iz1, topR, topG, topB, a, u1, v0, light, 0.0F, 1.0F, 0.0F);
            addVertex(consumer, mat, pose, ix0, yTop0, iz0, topR, topG, topB, a, u0, v0, light, 0.0F, 1.0F, 0.0F);

            // Bottom wall (-Y, deepest shadow)
            addVertex(consumer, mat, pose, ix0, yBot0, iz0, botR, botG, botB, a, u0, v0, light, 0.0F, -1.0F, 0.0F);
            addVertex(consumer, mat, pose, ix1, yBot1, iz1, botR, botG, botB, a, u1, v0, light, 0.0F, -1.0F, 0.0F);
            addVertex(consumer, mat, pose, ox1, yBot1, oz1, botR, botG, botB, a, u1, v1, light, 0.0F, -1.0F, 0.0F);
            addVertex(consumer, mat, pose, ox0, yBot0, oz0, botR, botG, botB, a, u0, v1, light, 0.0F, -1.0F, 0.0F);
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
            int light,
            float nx,
            float ny,
            float nz
    ) {
        consumer.addVertex(mat, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    private void renderEarthRing(PoseStack poseStack, MultiBufferSource bufferSource, float time) {
        BlockRenderDispatcher blockRenderer = Minecraft.getInstance().getBlockRenderer();

        poseStack.pushPose();
        // Outermost gyroscope plane: gentle +8 deg X / -8 deg Z tilt at radius 3.80
        poseStack.mulPose(Axis.XP.rotationDegrees(8.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-8.0F));

        for (int i = 0; i < EARTH_ROCK_COUNT; i++) {
            float baseAngle = (i / (float) EARTH_ROCK_COUNT) * Mth.TWO_PI + time * 0.082F;
            float radialJitter = ((i % 3) - 1) * 0.14F;
            float r = EARTH_RADIUS + radialJitter;
            float rx = Mth.cos(baseAngle) * r;
            float rz = Mth.sin(baseAngle) * r;
            float ry = Mth.sin(baseAngle * 2.0F + i * 1.1F + time * 0.06F) * 0.22F;

            BlockState state = switch (i % 4) {
                case 0 -> STONE_STATE;
                case 1 -> COBBLE_STATE;
                case 2 -> DEEPSLATE_STATE;
                default -> DIRT_STATE;
            };
            float scale = 0.22F + (i % 3) * 0.055F;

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
     * Spawns client-side orbiting particles matching the separated concentric Fire, Water, Earth, and Air orbits.
     */
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null) {
            return;
        }
        ClientLevel level = mc.level;
        if (mc.player != null && AvatarStateHandler.isInAvatarState(mc.player)) {
            cameraZoomBlend = Math.min(1.0F, cameraZoomBlend + 0.12F);
        } else {
            cameraZoomBlend = Math.max(0.0F, cameraZoomBlend - 0.12F);
        }
        long tick = level.getGameTime();
        for (Player player : level.players()) {
            if (!AvatarStateHandler.isInAvatarState(player)) {
                ACTIVATION_TIME.remove(player.getUUID());
                continue;
            }
            boolean selfFirstPerson = (player == mc.player && mc.options.getCameraType().isFirstPerson());
            if (selfFirstPerson && tick % 2L != 0L) {
                continue;
            }
            double cy = player.getY() + 1.1;

            // Upper-mid Fire ring sparks (-18 X / -14 Z, radius 3.25, y +0.35)
            float fAng = -tick * 0.30F;
            Vector3f firePos = new Vector3f(Mth.cos(fAng) * FIRE_RADIUS, 0.0F, Mth.sin(fAng) * FIRE_RADIUS);
            firePos.rotateX(-18.0F * Mth.DEG_TO_RAD).rotateZ(-14.0F * Mth.DEG_TO_RAD);
            FireColor fireColor = FireKarmaHandler.getFireColor(player);
            if (fireColor == FireColor.BLUE) {
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, player.getX() + firePos.x, cy + FIRE_Y_OFFSET + firePos.y, player.getZ() + firePos.z, 0.0, 0.025, 0.0);
            } else {
                ParticleBatchRenderer.INSTANCE.addParticle(new ParticleFire(level, player.getX() + firePos.x, cy + FIRE_Y_OFFSET + firePos.y, player.getZ() + firePos.z, 0.0, 0.02, 0.0));
                if (tick % 2L == 0L) {
                    ParticleBatchRenderer.INSTANCE.addParticle(new ParticleSpark(level, player.getX() + firePos.x, cy + FIRE_Y_OFFSET + firePos.y, player.getZ() + firePos.z, 0.0, 0.03, 0.0));
                }
            }

            // Lower-mid Water ring droplets & white foam (+16 X / +12 Z, radius 2.75, y -0.35)
            float wAng = tick * 0.28F;
            Vector3f waterPos = new Vector3f(Mth.cos(wAng) * WATER_RADIUS, 0.0F, Mth.sin(wAng) * WATER_RADIUS);
            waterPos.rotateX(16.0F * Mth.DEG_TO_RAD).rotateZ(12.0F * Mth.DEG_TO_RAD);
            level.addParticle(ParticleTypes.SPLASH, player.getX() + waterPos.x, cy + WATER_Y_OFFSET + waterPos.y, player.getZ() + waterPos.z, 0.0, 0.02, 0.0);
            if (tick % 3L == 0L) {
                level.addParticle(ParticleTypes.BUBBLE_POP, player.getX() + waterPos.x, cy + WATER_Y_OFFSET + waterPos.y + 0.08, player.getZ() + waterPos.z, 0.0, 0.02, 0.0);
            }

            // Outermost Earth ring stone-dust trail (+8 X / -8 Z, radius 3.80)
            if (tick % 3L == 0L) {
                float eAng = tick * 0.16F;
                Vector3f earthPos = new Vector3f(Mth.cos(eAng) * EARTH_RADIUS, 0.0F, Mth.sin(eAng) * EARTH_RADIUS);
                earthPos.rotateX(8.0F * Mth.DEG_TO_RAD).rotateZ(-8.0F * Mth.DEG_TO_RAD);
                level.addParticle(
                        new BlockParticleOption(ParticleTypes.BLOCK, STONE_STATE),
                        player.getX() + earthPos.x,
                        cy + earthPos.y,
                        player.getZ() + earthPos.z,
                        0.0, 0.01, 0.0
                );
            }

            // Inner Air Dome swirls (radius 2.25)
            if (tick % 2L == 0L) {
                float aAng = tick * 0.24F + Mth.HALF_PI;
                double ax = player.getX() + Mth.cos(aAng) * AIR_DOME_RADIUS;
                double ay = cy + Mth.sin(tick * 0.15F) * 1.05;
                double az = player.getZ() + Mth.sin(aAng) * AIR_DOME_RADIUS;
                level.addParticle(AvatarParticles.AIR.get(), ax, ay, az, 0.0, 0.015, 0.0);
            }
        }
    }

    /**
     * Smoothly zooms out the 3rd-person (F5) camera while in the Avatar State so the full 4-element sphere fits nicely in view.
     */
    public static void onCalculateCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (cameraZoomBlend > 0.001F) {
            float ease = cameraZoomBlend * cameraZoomBlend * (3.0F - 2.0F * cameraZoomBlend);
            event.setDistance(event.getDistance() + AVATAR_F5_EXTRA_DISTANCE * ease);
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
