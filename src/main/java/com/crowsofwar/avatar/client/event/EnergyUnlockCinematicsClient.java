package com.crowsofwar.avatar.client.event;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.client.render.AvatarModelLayers;
import com.crowsofwar.avatar.client.render.ModelLionTurtleSpirit;
import com.crowsofwar.avatar.network.packets.PacketCEnergyUnlockAnim;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Canonical 3D Energybending unlock cinematic (Avatar: The Last Airbender):
 * - Procedural 3D Minecraft-style Lion Turtle spirit head & monumental animated paw (ModelLionTurtleSpirit),
 *   rendered with translucent emissive + glowing cyan eyes shaders (zero flat 2D billboards).
 * - Phase 1 (0.0-1.2s): 3D spirit head materializes smoothly from mist beside the player.
 * - Phase 2 (1.2-3.0s): Monumental 3D paw physically reaches toward forehead (#00E5FF) & chest (#FFD54F),
 *   connected by volumetric concentric rings & sleek twin-core energy threads.
 * - Phase 3 (3.0-4.2s): Smooth 3-layer ascending skyward pillar of cyan-gold light & ground shockwave
 *   without harsh white screen flashes.
 * - Phase 4 (4.2-5.0s): Ethereal fade-out & guaranteed camera/state restoration on finish, death, or disconnect.
 */
public final class EnergyUnlockCinematicsClient {
    public static final EnergyUnlockCinematicsClient INSTANCE = new EnergyUnlockCinematicsClient();

    private static final ResourceLocation LION_TURTLE_3D_TEX =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/lion_turtle_spirit_3d.png");
    private static final ResourceLocation LION_TURTLE_3D_EYES =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/entity/lion_turtle_spirit_3d_eyes.png");

    private static final DustParticleOptions CYAN_DUST = new DustParticleOptions(new Vector3f(0.0F, 0.90F, 1.0F), 1.35F);
    private static final DustParticleOptions GOLD_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.84F, 0.31F), 1.35F);
    private static final DustParticleOptions MIST_DUST = new DustParticleOptions(new Vector3f(0.42F, 0.78F, 0.92F), 2.10F);

    private static final class ActiveAnim {
        final int entityId;
        final double altarX;
        final double altarY;
        final double altarZ;
        final int durationTicks;
        final float anchorYawDeg;
        int ageTicks = 0;

        ActiveAnim(int entityId, double altarX, double altarY, double altarZ, int durationTicks, float anchorYawDeg) {
            this.entityId = entityId;
            this.altarX = altarX;
            this.altarY = altarY;
            this.altarZ = altarZ;
            this.durationTicks = Math.max(60, durationTicks);
            this.anchorYawDeg = anchorYawDeg;
        }
    }

    private final Map<Integer, ActiveAnim> active = new ConcurrentHashMap<>();
    private ClientLevel lastLevel = null;
    private ModelLionTurtleSpirit spiritModel = null;

    private EnergyUnlockCinematicsClient() {
    }

    public void reset() {
        this.active.clear();
        this.spiritModel = null;
    }

    private ModelLionTurtleSpirit getOrBakeModel(Minecraft mc) {
        if (this.spiritModel == null) {
            this.spiritModel = new ModelLionTurtleSpirit(mc.getEntityModels().bakeLayer(AvatarModelLayers.LION_TURTLE_SPIRIT));
        }
        return this.spiritModel;
    }

    public void startAnimation(PacketCEnergyUnlockAnim packet) {
        float yaw = 0.0F;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            this.lastLevel = mc.level;
            Entity target = mc.level.getEntity(packet.playerEntityId());
            if (target != null) {
                yaw = target.getYRot();
            }
        }
        this.active.put(packet.playerEntityId(), new ActiveAnim(
                packet.playerEntityId(),
                packet.altarX(),
                packet.altarY(),
                packet.altarZ(),
                packet.durationTicks(),
                yaw
        ));
    }

    private static float smootherstep(float x) {
        float t = Mth.clamp(x, 0.0F, 1.0F);
        return t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
    }

    private static SpiritPose computeSpiritPose(ActiveAnim anim, double px, double py, double pz, float tSec) {
        float yawRad = anim.anchorYawDeg * Mth.DEG_TO_RAD;
        double fwdX = -Mth.sin(yawRad);
        double fwdZ = Mth.cos(yawRad);
        double leftX = Mth.cos(yawRad);
        double leftZ = Mth.sin(yawRad);

        // Smooth monumental paw extension during Phase 2 (1.2 - 3.0s)
        float reach = 0.0F;
        if (tSec >= 1.2F && tSec < 3.0F) {
            reach = smootherstep((tSec - 1.2F) / 1.6F);
        } else if (tSec >= 3.0F && tSec < 4.2F) {
            reach = 1.0F;
        } else if (tSec >= 4.2F) {
            reach = 1.0F - smootherstep((tSec - 4.2F) / 0.8F) * 0.50F;
        }

        float hover = Mth.sin(tSec * 1.6F) * 0.08F;
        float emergeY = tSec < 1.2F ? -0.60F * (1.0F - smootherstep(tSec / 1.2F)) : 0.0F;
        float dissolveY = tSec > 4.2F ? 0.55F * smootherstep((tSec - 4.2F) / 0.8F) : 0.0F;

        // 3D head positioned majestically forward-left (~3.9 blocks) facing directly toward the player
        double fwdDist = 3.55 - reach * 0.25;
        double leftDist = 2.05 - reach * 0.15;
        Vec3 headOrigin = new Vec3(
                px + fwdX * fwdDist + leftX * leftDist,
                py + 2.35 + hover + emergeY + dissolveY,
                pz + fwdZ * fwdDist + leftZ * leftDist
        );

        // Facing angle from headOrigin toward player (+Z in model space -> direction toward player)
        Vec3 toPlayer = new Vec3(px - headOrigin.x, 0.0, pz - headOrigin.z);
        Vec3 dirToPlayer = toPlayer.lengthSqr() > 1.0E-4 ? toPlayer.normalize() : new Vec3(-fwdX, 0.0, -fwdZ);
        float faceYawRad = (float) Math.atan2(dirToPlayer.x, dirToPlayer.z);

        // Model scale = 1.75 (16 model units = 1 block -> 1 unit = 0.109375 blocks)
        float modelScale = 1.75F;
        // Compute world-space paw claw tip position matching ModelLionTurtleSpirit.animate(reach, tSec)
        double pawForwardBlocks = (Mth.lerp(reach, 4.0, 18.0) + 19.5) / 16.0 * modelScale;
        double pawDownBlocks = Mth.lerp(reach, 11.5, 6.5) / 16.0 * modelScale;
        Vec3 pawTip = headOrigin
                .add(dirToPlayer.scale(pawForwardBlocks))
                .add(0.0, -pawDownBlocks, 0.0);

        return new SpiritPose(headOrigin, dirToPlayer, faceYawRad, modelScale, reach, pawTip, new Vec3(fwdX, 0.0, fwdZ));
    }

    private record SpiritPose(Vec3 headOrigin, Vec3 dirToPlayer, float faceYawRad, float modelScale,
                              float reach, Vec3 pawTip, Vec3 playerFwd) {
    }

    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !mc.player.isAlive()) {
            this.active.clear();
            this.lastLevel = level;
            return;
        }
        if (this.lastLevel != null && this.lastLevel != level) {
            this.active.clear();
        }
        this.lastLevel = level;

        if (this.active.isEmpty()) {
            return;
        }

        Iterator<ActiveAnim> it = this.active.values().iterator();
        while (it.hasNext()) {
            ActiveAnim anim = it.next();
            anim.ageTicks++;
            Entity target = level.getEntity(anim.entityId);
            if (anim.ageTicks > anim.durationTicks || (target != null && !target.isAlive())) {
                it.remove();
                continue;
            }
            double px = target != null ? target.getX() : anim.altarX;
            double py = target != null ? target.getY() : anim.altarY;
            double pz = target != null ? target.getZ() : anim.altarZ;
            float tSec = anim.ageTicks / 20.0F;
            SpiritPose sp = computeSpiritPose(anim, px, py, pz, tSec);

            // Phase 1 (0.0-1.2s): Spiritual mist swirling around the emerging 3D Lion Turtle head
            if (tSec < 1.2F) {
                for (int i = 0; i < 4; i++) {
                    double mx = sp.headOrigin.x + (level.random.nextDouble() - 0.5) * 2.8;
                    double my = sp.headOrigin.y + (level.random.nextDouble() - 0.5) * 2.2;
                    double mz = sp.headOrigin.z + (level.random.nextDouble() - 0.5) * 2.8;
                    level.addParticle(i % 2 == 0 ? MIST_DUST : (i == 1 ? CYAN_DUST : GOLD_DUST),
                            mx, my, mz, 0.0, 0.025, 0.0);
                }
            }
            // Phase 2 (1.2-3.0s): Counter-rotating twin streams & fine sparks from 3D claw tip to forehead & chest
            else if (tSec < 3.0F) {
                float p = (tSec - 1.2F) / 1.8F;
                double radius = Mth.lerp(p, 2.8, 0.85);
                double angle = anim.ageTicks * 0.36;
                for (int arm = 0; arm < 2; arm++) {
                    double a = arm == 0 ? angle : (-angle + Math.PI);
                    double sx = px + Math.cos(a) * radius;
                    double sz = pz + Math.sin(a) * radius;
                    double sy = py + 0.35 + ((anim.ageTicks * 0.13 + arm * 1.4) % 3.0);
                    level.addParticle(arm == 0 ? CYAN_DUST : GOLD_DUST, sx, sy, sz,
                            (px - sx) * 0.07, 0.035, (pz - sz) * 0.07);
                }
                float eyeH = target != null ? target.getEyeHeight() + 0.05F : 1.67F;
                float chestH = target != null ? target.getBbHeight() * 0.62F : 1.12F;
                Vec3 forehead = new Vec3(px + sp.playerFwd.x * 0.24, py + eyeH, pz + sp.playerFwd.z * 0.24);
                Vec3 chest = new Vec3(px + sp.playerFwd.x * 0.26, py + chestH, pz + sp.playerFwd.z * 0.26);
                double frac = level.random.nextDouble();
                Vec3 fPt = sp.pawTip.lerp(forehead, frac);
                Vec3 cPt = sp.pawTip.lerp(chest, frac);
                level.addParticle(CYAN_DUST, fPt.x, fPt.y, fPt.z, 0.0, 0.01, 0.0);
                level.addParticle(GOLD_DUST, cPt.x, cPt.y, cPt.z, 0.0, 0.01, 0.0);
            }
            // Phase 3 (3.0-4.2s): Expanding ground ripple + skyward spirit embers
            else if (tSec < 4.2F) {
                float p = (tSec - 3.0F) / 1.2F;
                double waveR = Mth.lerp(p, 0.9, 8.0);
                int samples = 12;
                for (int i = 0; i < samples; i++) {
                    double a = (Math.PI * 2.0 * i / samples) + tSec * 1.2;
                    double wx = px + Math.cos(a) * waveR;
                    double wz = pz + Math.sin(a) * waveR;
                    level.addParticle((i % 2 == 0) ? CYAN_DUST : GOLD_DUST, wx, py + 0.14, wz,
                            Math.cos(a) * 0.09, 0.04, Math.sin(a) * 0.09);
                }
                if (anim.ageTicks % 2 == 0) {
                    double a = level.random.nextDouble() * Math.PI * 2.0;
                    double r = 0.35 + level.random.nextDouble() * 1.25;
                    level.addParticle(ParticleTypes.END_ROD, px + Math.cos(a) * r, py + 0.4, pz + Math.sin(a) * r,
                            0.0, 0.42 + level.random.nextDouble() * 0.28, 0.0);
                }
            }
            // Phase 4 (4.2-5.0s): Ethereal dissolve around 3D head
            else {
                for (int i = 0; i < 4; i++) {
                    double mx = sp.headOrigin.x + (level.random.nextDouble() - 0.5) * 2.6;
                    double my = sp.headOrigin.y + (level.random.nextDouble() - 0.5) * 2.0;
                    double mz = sp.headOrigin.z + (level.random.nextDouble() - 0.5) * 2.6;
                    level.addParticle(i % 2 == 0 ? CYAN_DUST : GOLD_DUST, mx, my, mz, 0.0, 0.055, 0.0);
                }
            }
        }
    }

    public void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive()) {
            return;
        }
        ActiveAnim anim = this.active.get(mc.player.getId());
        if (anim == null) {
            return;
        }
        float totalSec = anim.durationTicks / 20.0F;
        float tSec = (anim.ageTicks + (float) event.getPartialTick()) / 20.0F;
        if (tSec >= totalSec) {
            return;
        }

        // Smooth ease-in-out envelope (0 at start & end -> guaranteed seamless return to normal camera)
        float easeIn = smootherstep(tSec / 1.20F);
        float easeOut = tSec > (totalSec - 1.10F) ? smootherstep((totalSec - tSec) / 1.10F) : 1.0F;
        float env = easeIn * easeOut;

        float progress = smootherstep(tSec / totalSec);
        if (mc.options.getCameraType().isFirstPerson()) {
            float targetYaw = anim.anchorYawDeg - 18.0F * Mth.sin(progress * Mth.PI);
            float yawDelta = Mth.wrapDegrees(targetYaw - event.getYaw());
            event.setYaw(event.getYaw() + yawDelta * 0.42F * env);
            event.setPitch(Mth.clamp(event.getPitch() - 8.0F * env, -85.0F, 85.0F));
        } else {
            float orbitYaw = 28.0F * Mth.sin(progress * Mth.PI) * env;
            event.setYaw(event.getYaw() + orbitYaw);
            event.setPitch(Mth.clamp(event.getPitch() - 7.5F * env, -85.0F, 85.0F));
        }

        if (tSec >= 2.95F && tSec < 3.65F) {
            float p = 1.0F - smootherstep((tSec - 2.95F) / 0.70F);
            float hum = p * 0.16F;
            float time = tSec * 22.0F;
            event.setPitch(event.getPitch() + Mth.cos(time) * hum);
            event.setRoll(event.getRoll() + Mth.sin(time * 0.75F) * hum * 0.65F);
        }
    }

    public void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive()) {
            return;
        }
        ActiveAnim anim = this.active.get(mc.player.getId());
        if (anim == null) {
            return;
        }
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float tSec = (anim.ageTicks + pt) / 20.0F;
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth();
        int h = g.guiHeight();

        // Deep atmospheric darkening & cinematic vignette (no blinding white flash)
        float vigEnv = 0.0F;
        if (tSec < 1.20F) {
            vigEnv = smootherstep(tSec / 1.20F);
        } else if (tSec < 3.65F) {
            vigEnv = 1.0F;
        } else if (tSec < 4.95F) {
            vigEnv = 1.0F - smootherstep((tSec - 3.65F) / 1.30F);
        }

        if (vigEnv > 0.01F) {
            int skyDarkA = ((int) (vigEnv * 0.22F * 255.0F) & 0xFF) << 24;
            if (skyDarkA != 0) {
                g.fill(0, 0, w, h, skyDarkA | 0x040B18);
            }
            int edgeA = ((int) (vigEnv * 0.60F * 255.0F) & 0xFF) << 24;
            int edge = edgeA | 0x020712;
            int bandH = Math.max(36, (int) (h * 0.27F));
            g.fillGradient(0, 0, w, bandH, edge, 0x00020712);
            g.fillGradient(0, h - bandH, w, h, 0x00020712, edge);
        }

        // Restrained cyan-gold peripheral bloom at pillar surge (capped at 0.13 alpha)
        if (tSec >= 3.0F && tSec < 3.95F) {
            float p = (tSec - 3.0F) / 0.95F;
            float bloom = p < 0.22F ? smootherstep(p / 0.22F) : (1.0F - smootherstep((p - 0.22F) / 0.78F));
            int alpha = ((int) (Mth.clamp(bloom, 0.0F, 1.0F) * 0.13F * 255.0F) & 0xFF) << 24;
            if (alpha != 0) {
                g.fillGradient(0, 0, w, h, alpha | 0x00E5FF, alpha | 0xFFD54F);
            }
        }
    }

    public void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || this.active.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 cam = event.getCamera().getPosition();
        Vector3f look = event.getCamera().getLookVector();
        Vec3 camLook = new Vec3(look.x(), look.y(), look.z());
        PoseStack pose = event.getPoseStack();

        ModelLionTurtleSpirit model = getOrBakeModel(mc);
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

        // --- PASS 1: 3D PROCEDURAL LION TURTLE SPIRIT HEAD & REACHING PAW ---
        for (ActiveAnim anim : this.active.values()) {
            Entity target = level.getEntity(anim.entityId);
            if (target != null && !target.isAlive()) {
                continue;
            }
            double px = target != null ? Mth.lerp(pt, target.xo, target.getX()) : anim.altarX;
            double py = target != null ? Mth.lerp(pt, target.yo, target.getY()) : anim.altarY;
            double pz = target != null ? Mth.lerp(pt, target.zo, target.getZ()) : anim.altarZ;
            float tSec = (anim.ageTicks + pt) / 20.0F;

            float spiritAlpha = 0.0F;
            if (tSec < 1.25F) {
                spiritAlpha = smootherstep(tSec / 1.25F) * 0.72F;
            } else if (tSec < 4.10F) {
                spiritAlpha = 0.72F;
            } else if (tSec < 5.0F) {
                spiritAlpha = (1.0F - smootherstep((tSec - 4.10F) / 0.90F)) * 0.72F;
            }

            if (spiritAlpha > 0.01F) {
                SpiritPose sp = computeSpiritPose(anim, px, py, pz, tSec);
                model.animate(sp.reach, tSec);

                pose.pushPose();
                pose.translate(sp.headOrigin.x - cam.x, sp.headOrigin.y - cam.y, sp.headOrigin.z - cam.z);
                pose.mulPose(Axis.YP.rotation(sp.faceYawRad));
                // Flip Y so standard Minecraft ModelPart coordinates (+Y down) render upright in world space
                pose.scale(sp.modelScale, -sp.modelScale, sp.modelScale);

                int aBody = (int) (Mth.clamp(spiritAlpha, 0.0F, 1.0F) * 255.0F) & 0xFF;
                int bodyColor = (aBody << 24) | 0xA8EEFF;
                VertexConsumer bodyVc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(LION_TURTLE_3D_TEX));
                model.renderToBuffer(pose, bodyVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, bodyColor);

                int aEyes = (int) (Mth.clamp(spiritAlpha * 1.32F, 0.0F, 1.0F) * 255.0F) & 0xFF;
                int eyesColor = (aEyes << 24) | 0xFFFFFF;
                VertexConsumer eyesVc = bufferSource.getBuffer(RenderType.eyes(LION_TURTLE_3D_EYES));
                model.renderToBuffer(pose, eyesVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, eyesColor);

                pose.popPose();
            }
        }
        bufferSource.endBatch();

        // --- PASS 2: ADDITIVE VOLUMETRIC ENERGY VFX (RINGS, THREADS, SMOOTH LIGHT PILLAR) ---
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        for (ActiveAnim anim : this.active.values()) {
            Entity target = level.getEntity(anim.entityId);
            if (target != null && !target.isAlive()) {
                continue;
            }
            double px = target != null ? Mth.lerp(pt, target.xo, target.getX()) : anim.altarX;
            double py = target != null ? Mth.lerp(pt, target.yo, target.getY()) : anim.altarY;
            double pz = target != null ? Mth.lerp(pt, target.zo, target.getZ()) : anim.altarZ;
            float tSec = (anim.ageTicks + pt) / 20.0F;
            boolean isFirstPersonSelf = mc.player.getId() == anim.entityId
                    && mc.options.getCameraType().isFirstPerson();
            float fpScale = isFirstPersonSelf ? 0.42F : 1.0F;

            SpiritPose sp = computeSpiritPose(anim, px, py, pz, tSec);

            float eyeH = target != null ? target.getEyeHeight() + 0.05F : 1.67F;
            float chestH = target != null ? target.getBbHeight() * 0.62F : 1.12F;
            double contactFwd = isFirstPersonSelf ? 0.68 : 0.25;
            Vec3 foreheadWorld = new Vec3(px + sp.playerFwd.x * contactFwd, py + eyeH - (isFirstPersonSelf ? 0.12 : 0.0), pz + sp.playerFwd.z * contactFwd);
            Vec3 chestWorld = new Vec3(px + sp.playerFwd.x * contactFwd, py + chestH, pz + sp.playerFwd.z * contactFwd);

            // Phase 2 (1.2 - 3.25s): Volumetric chakra rings & twin-core energy threads from 3D claw tip
            if (tSec >= 1.2F && tSec < 3.25F) {
                float pIn = smootherstep((tSec - 1.2F) / 0.55F);
                float pOut = tSec > 3.0F ? smootherstep((3.25F - tSec) / 0.25F) : 1.0F;
                float touchAlpha = pIn * pOut;
                float pulse = 0.88F + 0.12F * Mth.sin(tSec * 9.0F);
                float ringPulse = 0.90F + 0.14F * Mth.sin(tSec * 7.5F);

                Vec3 foreheadEnd = sp.pawTip.lerp(foreheadWorld, pIn);
                Vec3 chestEnd = sp.pawTip.lerp(chestWorld, pIn);

                drawEnergyThread(pose, cam, sp.pawTip, foreheadEnd, 0.0F, 0.90F, 1.0F, 0.56F * touchAlpha, 0.10F * pulse, tSec, 0.0F);
                drawEnergyThread(pose, cam, sp.pawTip, foreheadEnd, 0.88F, 0.99F, 1.0F, 0.82F * touchAlpha, 0.036F * pulse, tSec, 0.0F);

                drawEnergyThread(pose, cam, sp.pawTip, chestEnd, 1.0F, 0.84F, 0.31F, 0.56F * touchAlpha, 0.10F * pulse, tSec, 2.2F);
                drawEnergyThread(pose, cam, sp.pawTip, chestEnd, 1.0F, 0.97F, 0.84F, 0.82F * touchAlpha, 0.036F * pulse, tSec, 2.2F);

                float chakraScale = isFirstPersonSelf ? 0.55F : 1.0F;
                drawConcentricBillboardRings(pose, cam, camLook, foreheadEnd, 0.22F * chakraScale * ringPulse, 0.44F * chakraScale * ringPulse,
                        0.0F, 0.90F, 1.0F, 0.80F * touchAlpha, tSec * 2.2F);
                drawConcentricBillboardRings(pose, cam, camLook, chestEnd, 0.26F * chakraScale * ringPulse, 0.52F * chakraScale * ringPulse,
                        1.0F, 0.84F, 0.31F, 0.80F * touchAlpha, -tSec * 1.9F);

                drawGlowSpark(pose, cam, camLook, sp.pawTip, 0.36F * pulse, 0.35F, 0.92F, 1.0F, 0.72F * touchAlpha);
                drawGlowSpark(pose, cam, camLook, foreheadEnd, 0.26F * pulse * chakraScale, 0.0F, 0.90F, 1.0F, 0.88F * touchAlpha);
                drawGlowSpark(pose, cam, camLook, foreheadEnd, 0.11F * pulse * chakraScale, 1.0F, 1.0F, 1.0F, 0.92F * touchAlpha);
                drawGlowSpark(pose, cam, camLook, chestEnd, 0.30F * pulse * chakraScale, 1.0F, 0.84F, 0.31F, 0.88F * touchAlpha);
                drawGlowSpark(pose, cam, camLook, chestEnd, 0.13F * pulse * chakraScale, 1.0F, 0.98F, 0.86F, 0.92F * touchAlpha);
            }

            pose.pushPose();
            pose.translate(px - cam.x, py - cam.y, pz - cam.z);

            if (tSec < 3.2F && !isFirstPersonSelf) {
                float glow = tSec < 1.2F ? smootherstep(tSec / 1.2F) : (tSec < 3.0F ? 1.0F : smootherstep((3.2F - tSec) / 0.20F));
                float pulse = 0.88F + 0.12F * Mth.sin(tSec * 7.5F);
                drawGlowRing(pose, 0.0F, eyeH, 0.0F, 0.28F * glow * pulse, 0.08F, 0.0F, 0.90F, 1.0F, 0.65F * glow);
                drawGlowRing(pose, 0.0F, chestH, 0.0F, 0.38F * glow * pulse, 0.09F, 1.0F, 0.84F, 0.31F, 0.65F * glow);
            }

            if (tSec >= 1.2F && tSec < 4.6F) {
                float fadeIn = smootherstep((tSec - 1.2F) / 0.7F);
                float fadeOut = tSec > 3.9F ? smootherstep((4.6F - tSec) / 0.7F) : 1.0F;
                float a = fadeIn * fadeOut * fpScale;
                float rPulse = 1.18F + 0.16F * Mth.sin(tSec * 5.0F);
                drawGlowRing(pose, 0.0F, 1.05F + 0.28F * Mth.sin(tSec * 2.0F), 0.0F, rPulse, 0.15F, 0.0F, 0.90F, 1.0F, 0.50F * a);
                drawGlowRing(pose, 0.0F, 1.05F - 0.28F * Mth.sin(tSec * 2.0F), 0.0F, rPulse * 1.22F, 0.15F, 1.0F, 0.84F, 0.31F, 0.50F * a);
            }

            if (tSec >= 3.0F && tSec < 4.95F) {
                float p = (tSec - 3.0F) / 1.95F;
                float pillarAlpha = p < 0.14F ? smootherstep(p / 0.14F) : (p < 0.58F ? 1.0F : (1.0F - smootherstep((p - 0.58F) / 0.42F)));
                float beamHeight = 56.0F * smootherstep((tSec - 3.0F) / 0.35F);
                float innerR = (0.48F + 0.08F * Mth.sin(tSec * 10.0F)) * (isFirstPersonSelf ? 1.30F : 1.0F);
                float midR = innerR * 1.85F;
                float outerR = innerR * 2.90F;

                drawVerticalPillar(pose, beamHeight, innerR, 1.0F, 0.97F, 0.84F, 0.58F * pillarAlpha * fpScale, tSec * 1.3F);
                drawVerticalPillar(pose, beamHeight, midR, 0.0F, 0.90F, 1.0F, 0.34F * pillarAlpha * fpScale, -tSec * 0.9F);
                drawVerticalPillar(pose, beamHeight * 0.82F, outerR, 1.0F, 0.84F, 0.31F, 0.16F * pillarAlpha * fpScale, tSec * 0.5F);

                if (tSec < 4.35F) {
                    float wp = (tSec - 3.0F) / 1.35F;
                    float waveR = Mth.lerp(smootherstep(wp), 0.85F, 8.4F);
                    float waveAlpha = (1.0F - wp) * 0.68F;
                    drawGlowRing(pose, 0.0F, 0.16F, 0.0F, waveR, 0.42F, 0.0F, 0.90F, 1.0F, waveAlpha);
                    drawGlowRing(pose, 0.0F, 0.22F, 0.0F, waveR * 0.78F, 0.32F, 1.0F, 0.84F, 0.31F, waveAlpha * 0.80F);
                }
            }

            pose.popPose();
        }

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void drawConcentricBillboardRings(PoseStack pose, Vec3 cam, Vec3 camLook, Vec3 worldPos,
                                                     float innerRadius, float outerRadius,
                                                     float r, float g, float b, float alpha, float rotOffset) {
        if (alpha <= 0.01F) {
            return;
        }
        pose.pushPose();
        pose.translate(worldPos.x - cam.x, worldPos.y - cam.y, worldPos.z - cam.z);
        Matrix4f mat = pose.last().pose();

        Vec3 right = camLook.cross(new Vec3(0.0, 1.0, 0.0));
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1.0, 0.0, 0.0);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(camLook).normalize();

        emitBillboardRing(mat, right, up, innerRadius, innerRadius * 0.26F, r, g, b, alpha, rotOffset);
        emitBillboardRing(mat, right, up, outerRadius, outerRadius * 0.18F, r, g, b, alpha * 0.62F, -rotOffset * 0.7F);
        pose.popPose();
    }

    private static void emitBillboardRing(Matrix4f mat, Vec3 right, Vec3 up, float radius, float thickness,
                                          float r, float g, float b, float alpha, float rotOffset) {
        if (radius <= 0.02F || alpha <= 0.01F) {
            return;
        }
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int segs = 22;
        float rIn = Math.max(0.01F, radius - thickness);
        float rOut = radius + thickness;
        for (int i = 0; i < segs; i++) {
            float a0 = rotOffset + (float) (Math.PI * 2.0 * i / segs);
            float a1 = rotOffset + (float) (Math.PI * 2.0 * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);

            Vec3 pIn0 = right.scale(c0 * rIn).add(up.scale(s0 * rIn));
            Vec3 pIn1 = right.scale(c1 * rIn).add(up.scale(s1 * rIn));
            Vec3 pMid0 = right.scale(c0 * radius).add(up.scale(s0 * radius));
            Vec3 pMid1 = right.scale(c1 * radius).add(up.scale(s1 * radius));
            Vec3 pOut0 = right.scale(c0 * rOut).add(up.scale(s0 * rOut));
            Vec3 pOut1 = right.scale(c1 * rOut).add(up.scale(s1 * rOut));

            buf.addVertex(mat, (float) pIn0.x, (float) pIn0.y, (float) pIn0.z).setColor(r, g, b, 0.0F);
            buf.addVertex(mat, (float) pIn1.x, (float) pIn1.y, (float) pIn1.z).setColor(r, g, b, 0.0F);
            buf.addVertex(mat, (float) pMid1.x, (float) pMid1.y, (float) pMid1.z).setColor(r, g, b, alpha);
            buf.addVertex(mat, (float) pMid0.x, (float) pMid0.y, (float) pMid0.z).setColor(r, g, b, alpha);

            buf.addVertex(mat, (float) pMid0.x, (float) pMid0.y, (float) pMid0.z).setColor(r, g, b, alpha);
            buf.addVertex(mat, (float) pMid1.x, (float) pMid1.y, (float) pMid1.z).setColor(r, g, b, alpha);
            buf.addVertex(mat, (float) pOut1.x, (float) pOut1.y, (float) pOut1.z).setColor(r, g, b, 0.0F);
            buf.addVertex(mat, (float) pOut0.x, (float) pOut0.y, (float) pOut0.z).setColor(r, g, b, 0.0F);
        }
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    private static void drawEnergyThread(PoseStack pose, Vec3 cam, Vec3 start, Vec3 end,
                                         float r, float g, float b, float alpha, float width,
                                         float timeSec, float phaseOffset) {
        if (alpha <= 0.01F || start.distanceToSqr(end) < 0.002) {
            return;
        }
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f mat = pose.last().pose();

        Vec3 dir = end.subtract(start).normalize();
        Vec3 mid = start.lerp(end, 0.5);
        Vec3 toCam = cam.subtract(mid).normalize();
        Vec3 side = dir.cross(toCam);
        if (side.lengthSqr() < 1.0E-4) {
            side = new Vec3(0.0, 1.0, 0.0);
        } else {
            side = side.normalize();
        }
        Vec3 perpUp = side.cross(dir).normalize();

        int segs = 14;
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vec3 prevPt = start;
        for (int i = 1; i <= segs; i++) {
            float t = i / (float) segs;
            float env = Mth.sin(t * Mth.PI);
            float waveA = Mth.sin(t * 7.5F - timeSec * 11.0F + phaseOffset) * 0.075F * env;
            float waveB = Mth.cos(t * 6.0F - timeSec * 9.0F + phaseOffset) * 0.045F * env;
            Vec3 curPt = start.lerp(end, t).add(side.scale(waveA)).add(perpUp.scale(waveB));

            float w0 = width * (0.55F + 0.45F * Mth.sin(((i - 1) / (float) segs) * Mth.PI));
            float w1 = width * (0.55F + 0.45F * env);

            buf.addVertex(mat, (float) (prevPt.x - side.x * w0), (float) (prevPt.y - side.y * w0), (float) (prevPt.z - side.z * w0)).setColor(r, g, b, alpha);
            buf.addVertex(mat, (float) (prevPt.x + side.x * w0), (float) (prevPt.y + side.y * w0), (float) (prevPt.z + side.z * w0)).setColor(r, g, b, alpha);
            buf.addVertex(mat, (float) (curPt.x + side.x * w1), (float) (curPt.y + side.y * w1), (float) (curPt.z + side.z * w1)).setColor(r, g, b, alpha);
            buf.addVertex(mat, (float) (curPt.x - side.x * w1), (float) (curPt.y - side.y * w1), (float) (curPt.z - side.z * w1)).setColor(r, g, b, alpha);

            prevPt = curPt;
        }
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        pose.popPose();
    }

    private static void drawGlowSpark(PoseStack pose, Vec3 cam, Vec3 camLook, Vec3 worldPos,
                                      float radius, float r, float g, float b, float alpha) {
        if (radius <= 0.01F || alpha <= 0.01F) {
            return;
        }
        pose.pushPose();
        pose.translate(worldPos.x - cam.x, worldPos.y - cam.y, worldPos.z - cam.z);
        Matrix4f mat = pose.last().pose();

        Vec3 right = camLook.cross(new Vec3(0.0, 1.0, 0.0));
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1.0, 0.0, 0.0);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(camLook).normalize();

        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int rays = 8;
        for (int i = 0; i < rays; i++) {
            float a0 = (float) (Math.PI * 2.0 * i / rays);
            float a1 = (float) (Math.PI * 2.0 * (i + 1) / rays);
            float r0 = (i % 2 == 0) ? radius : radius * 0.45F;
            float r1 = ((i + 1) % 2 == 0) ? radius : radius * 0.45F;
            Vec3 p0 = right.scale(Mth.cos(a0) * r0).add(up.scale(Mth.sin(a0) * r0));
            Vec3 p1 = right.scale(Mth.cos(a1) * r1).add(up.scale(Mth.sin(a1) * r1));
            buf.addVertex(mat, 0.0F, 0.0F, 0.0F).setColor(r, g, b, alpha);
            buf.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setColor(r, g, b, 0.0F);
            buf.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setColor(r, g, b, 0.0F);
            buf.addVertex(mat, 0.0F, 0.0F, 0.0F).setColor(r, g, b, alpha);
        }
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        pose.popPose();
    }

    private static void drawVerticalPillar(PoseStack pose, float height, float radius, float r, float g, float b, float alpha, float rotOffset) {
        if (height <= 0.1F || alpha <= 0.01F) {
            return;
        }
        Matrix4f mat = pose.last().pose();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int sides = 12;
        for (int i = 0; i < sides; i++) {
            float a0 = rotOffset + (float) (Math.PI * 2.0 * i / sides);
            float a1 = rotOffset + (float) (Math.PI * 2.0 * (i + 1) / sides);
            float x0 = Mth.cos(a0) * radius;
            float z0 = Mth.sin(a0) * radius;
            float x1 = Mth.cos(a1) * radius;
            float z1 = Mth.sin(a1) * radius;
            buf.addVertex(mat, x0, -0.4F, z0).setColor(r, g, b, alpha);
            buf.addVertex(mat, x1, -0.4F, z1).setColor(r, g, b, alpha);
            buf.addVertex(mat, x1 * 1.18F, height, z1 * 1.18F).setColor(r, g, b, 0.0F);
            buf.addVertex(mat, x0 * 1.18F, height, z0 * 1.18F).setColor(r, g, b, 0.0F);
        }
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    private static void drawGlowRing(PoseStack pose, float cx, float cy, float cz, float radius, float thickness, float r, float g, float b, float alpha) {
        if (radius <= 0.05F || alpha <= 0.01F) {
            return;
        }
        Matrix4f mat = pose.last().pose();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int segs = 24;
        float rIn = Math.max(0.02F, radius - thickness);
        float rOut = radius + thickness;
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (Math.PI * 2.0 * i / segs);
            float a1 = (float) (Math.PI * 2.0 * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            buf.addVertex(mat, cx + c0 * rIn, cy, cz + s0 * rIn).setColor(r, g, b, 0.0F);
            buf.addVertex(mat, cx + c1 * rIn, cy, cz + s1 * rIn).setColor(r, g, b, 0.0F);
            buf.addVertex(mat, cx + c1 * radius, cy + thickness * 0.3F, cz + s1 * radius).setColor(r, g, b, alpha);
            buf.addVertex(mat, cx + c0 * radius, cy + thickness * 0.3F, cz + s0 * radius).setColor(r, g, b, alpha);

            buf.addVertex(mat, cx + c0 * radius, cy + thickness * 0.3F, cz + s0 * radius).setColor(r, g, b, alpha);
            buf.addVertex(mat, cx + c1 * radius, cy + thickness * 0.3F, cz + s1 * radius).setColor(r, g, b, alpha);
            buf.addVertex(mat, cx + c1 * rOut, cy, cz + s1 * rOut).setColor(r, g, b, 0.0F);
            buf.addVertex(mat, cx + c0 * rOut, cy, cz + s0 * rOut).setColor(r, g, b, 0.0F);
        }
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }
}
