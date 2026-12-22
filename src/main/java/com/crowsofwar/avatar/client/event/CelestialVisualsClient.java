package com.crowsofwar.avatar.client.event;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.client.particles.newparticles.ParticleFire;
import com.crowsofwar.avatar.client.particles.newparticles.ParticleSpark;
import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.ParticleBatchRenderer;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.common.WorldCelestialEvents.CelestialEvent;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Full client-side cinematic & HUD engine for WorldCelestialEvents:
 * - Start Cinematic (~4.5s / 90 ticks): widescreen bars, subtle camera micro-shake, giant 3D sky spirit emblem,
 *   event-themed particle cascades, and ornate centered Title/Subtitle banner (non-blocking).
 * - Persistent Event HUD (top-right): mini spirit icon, event name, live MM:SS countdown timer,
 *   exact effect description, and smoothly pulsing elemental border.
 * - End Cinematic (~3.0s / 60 ticks): smooth sky/fog fade-out, spirit emblem dissolving into rising particles,
 *   and clean end Title/Subtitle.
 */
public class CelestialVisualsClient {
    public static final CelestialVisualsClient INSTANCE = new CelestialVisualsClient();

    private static final int START_CINEMATIC_TICKS = 90; // 4.5s
    private static final int END_CINEMATIC_TICKS = 60;   // 3.0s

    private static final ResourceLocation COMET_SPIRIT =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/effect/comet_event_spirit.png");
    private static final ResourceLocation ECLIPSE_SPIRIT =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/effect/eclipse_event_spirit.png");
    private static final ResourceLocation MOON_SPIRIT =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/effect/moon_event_spirit.png");
    private static final ResourceLocation SKY_SOZINS_COMET =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/environment/sky_sozins_comet.png");
    private static final ResourceLocation SKY_SOLAR_ECLIPSE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/environment/sky_solar_eclipse.png");
    private static final ResourceLocation SKY_LUNAR_ECLIPSE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/environment/sky_lunar_eclipse.png");
    private static final ResourceLocation SKY_FULL_MOON =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/environment/sky_full_moon.png");
    private static final ResourceLocation COMET_ICON_16 =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/celestial_comet_16.png");
    private static final ResourceLocation ECLIPSE_ICON_16 =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/celestial_eclipse_16.png");
    private static final ResourceLocation MOON_ICON_16 =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/celestial_full_moon_16.png");
    private static final ResourceLocation LUNAR_ECLIPSE_ICON_16 =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/gui/celestial_lunar_eclipse_16.png");

    private static final DustParticleOptions COMET_GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.72F, 0.16F), 1.55F);
    private static final DustParticleOptions COMET_CRIMSON = new DustParticleOptions(new Vector3f(0.95F, 0.18F, 0.06F), 1.45F);
    private static final DustParticleOptions MOON_CYAN = new DustParticleOptions(new Vector3f(0.28F, 0.88F, 1.0F), 1.45F);
    private static final DustParticleOptions MOON_WHITE = new DustParticleOptions(new Vector3f(0.88F, 0.96F, 1.0F), 1.35F);
    private static final DustParticleOptions ECLIPSE_SHADOW = new DustParticleOptions(new Vector3f(0.22F, 0.12F, 0.34F), 1.65F);

    private enum Phase {
        IDLE,
        STARTING,
        ACTIVE,
        ENDING
    }

    private Phase phase = Phase.IDLE;
    private CelestialEvent displayEvent = CelestialEvent.NONE;
    private int phaseTicks = 0;
    private int remainingTicks = 0;

    private CelestialVisualsClient() {
    }

    public void onCelestialPacket(CelestialEvent current, CelestialEvent previous, int remainingTicks, boolean announce) {
        this.remainingTicks = Math.max(0, remainingTicks);
        if (current != CelestialEvent.NONE) {
            this.displayEvent = current;
            if (announce) {
                this.phase = Phase.STARTING;
                this.phaseTicks = 0;
                AtmosphericAudioClient.INSTANCE.onCelestialEventStart(current);
            } else if (this.phase != Phase.STARTING) {
                this.phase = Phase.ACTIVE;
            }
        } else {
            if (announce && previous != CelestialEvent.NONE) {
                this.displayEvent = previous;
                this.phase = Phase.ENDING;
                this.phaseTicks = 0;
            } else {
                this.displayEvent = CelestialEvent.NONE;
                this.phase = Phase.IDLE;
                this.phaseTicks = 0;
            }
        }
    }

    private float getAtmosphereStrength(float pt) {
        if (this.displayEvent == CelestialEvent.NONE || this.phase == Phase.IDLE) {
            return 0.0F;
        }
        if (this.phase == Phase.STARTING) {
            float p = Mth.clamp((this.phaseTicks + pt) / 40.0F, 0.0F, 1.0F);
            return p * p * (3.0F - 2.0F * p);
        }
        if (this.phase == Phase.ENDING) {
            float p = Mth.clamp((this.phaseTicks + pt) / (float) END_CINEMATIC_TICKS, 0.0F, 1.0F);
            return 1.0F - p * p;
        }
        return 1.0F;
    }

    public void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return;
        }
        float strength = getAtmosphereStrength((float) event.getPartialTick());
        if (strength <= 0.005F) {
            return;
        }

        float r = event.getRed();
        float g = event.getGreen();
        float b = event.getBlue();

        switch (this.displayEvent) {
            case SOZINS_COMET -> {
                event.setRed(Mth.lerp(0.76F * strength, r, 0.90F));
                event.setGreen(Mth.lerp(0.76F * strength, g, 0.25F));
                event.setBlue(Mth.lerp(0.76F * strength, b, 0.06F));
            }
            case SOLAR_ECLIPSE -> {
                event.setRed(Mth.lerp(0.84F * strength, r, 0.07F));
                event.setGreen(Mth.lerp(0.84F * strength, g, 0.04F));
                event.setBlue(Mth.lerp(0.84F * strength, b, 0.12F));
            }
            case LUNAR_ECLIPSE -> {
                event.setRed(Mth.lerp(0.78F * strength, r, 0.14F));
                event.setGreen(Mth.lerp(0.78F * strength, g, 0.03F));
                event.setBlue(Mth.lerp(0.78F * strength, b, 0.10F));
            }
            case FULL_MOON -> {
                event.setRed(Mth.lerp(0.32F * strength, r, 0.34F));
                event.setGreen(Mth.lerp(0.32F * strength, g, 0.58F));
                event.setBlue(Mth.lerp(0.32F * strength, b, 0.88F));
            }
            default -> {
            }
        }
    }

    public void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (this.phase != Phase.STARTING || this.displayEvent == CelestialEvent.NONE) {
            return;
        }
        float tSec = (this.phaseTicks + (float) event.getPartialTick()) / 20.0F;
        // Smooth resonant micro-shake during 1.0 - 2.8s climax (works smoothly in both 1st & 3rd person)
        if (tSec >= 1.0F && tSec < 2.8F) {
            float p = (tSec - 1.0F) / 1.8F;
            float env = Mth.sin(p * Mth.PI);
            float amp = (this.displayEvent == CelestialEvent.SOZINS_COMET ? 0.58F : 0.42F) * env;
            float wave = tSec * 32.0F;
            event.setYaw(event.getYaw() + Mth.sin(wave * 1.11F) * amp);
            event.setPitch(event.getPitch() + Mth.cos(wave * 1.33F) * amp * 0.72F);
            event.setRoll(event.getRoll() + Mth.sin(wave * 0.87F) * amp * 0.55F);
        }
    }

    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null || mc.player == null) {
            if (mc.level == null) {
                this.phase = Phase.IDLE;
                this.displayEvent = CelestialEvent.NONE;
                this.remainingTicks = 0;
            }
            return;
        }
        ClientLevel level = mc.level;

        if (this.phase == Phase.STARTING) {
            this.phaseTicks++;
            if (this.phaseTicks >= START_CINEMATIC_TICKS) {
                this.phase = WorldCelestialEvents.getClientEvent() != CelestialEvent.NONE ? Phase.ACTIVE : Phase.IDLE;
                this.phaseTicks = 0;
            }
        } else if (this.phase == Phase.ENDING) {
            this.phaseTicks++;
            if (this.phaseTicks >= END_CINEMATIC_TICKS) {
                this.phase = Phase.IDLE;
                this.displayEvent = CelestialEvent.NONE;
                this.phaseTicks = 0;
            }
        }

        if (this.remainingTicks > 0 && WorldCelestialEvents.getClientEvent() != CelestialEvent.NONE) {
            this.remainingTicks--;
        }

        if (level.dimension() != Level.OVERWORLD || this.displayEvent == CelestialEvent.NONE || this.phase == Phase.IDLE) {
            return;
        }

        Player player = mc.player;
        spawnEventParticles(level, player);
    }

    private void spawnEventParticles(ClientLevel level, Player player) {
        boolean intense = this.phase == Phase.STARTING;
        boolean ending = this.phase == Phase.ENDING;

        if (ending) {
            // Dissipating particles drifting upward into the sky during the 3.0s ending cinematic
            if (level.getGameTime() % 2L == 0L) {
                for (int i = 0; i < 4; i++) {
                    double a = level.random.nextDouble() * Math.PI * 2.0;
                    double r = 2.0 + level.random.nextDouble() * 10.0;
                    double px = player.getX() + Math.cos(a) * r;
                    double py = player.getY() + 1.0 + level.random.nextDouble() * 4.0;
                    double pz = player.getZ() + Math.sin(a) * r;
                    DustParticleOptions dust = switch (this.displayEvent) {
                        case SOZINS_COMET -> (i % 2 == 0 ? COMET_GOLD : COMET_CRIMSON);
                        case FULL_MOON -> (i % 2 == 0 ? MOON_CYAN : MOON_WHITE);
                        default -> ECLIPSE_SHADOW;
                    };
                    level.addParticle(dust, px, py, pz, 0.0, 0.14, 0.0);
                    if (i == 0) {
                        level.addParticle(ParticleTypes.END_ROD, px, py + 0.5, pz, 0.0, 0.18, 0.0);
                    }
                }
            }
            return;
        }

        switch (this.displayEvent) {
            case SOZINS_COMET -> {
                // Swirling crimson-gold vortex & fiery streaks during start cinematic + ambient embers
                if (intense) {
                    double baseA = this.phaseTicks * 0.28;
                    for (int arm = 0; arm < 3; arm++) {
                        double a = baseA + arm * (Math.PI * 2.0 / 3.0);
                        double r = 4.5 + Mth.sin(this.phaseTicks * 0.12F + arm) * 1.6;
                        double sx = player.getX() + Math.cos(a) * r;
                        double sy = player.getY() + 0.8 + ((this.phaseTicks * 0.22 + arm * 2.0) % 7.0);
                        double sz = player.getZ() + Math.sin(a) * r;
                        level.addParticle(arm == 0 ? COMET_GOLD : COMET_CRIMSON, sx, sy, sz,
                                -Math.sin(a) * 0.18, 0.08, Math.cos(a) * 0.18);
                        ParticleBatchRenderer.INSTANCE.addParticle(new ParticleSpark(level, sx, sy, sz,
                                -Math.sin(a) * 0.22, 0.10, Math.cos(a) * 0.22));
                    }
                }
                if (level.getGameTime() % 2L == 0L) {
                    for (int i = 0; i < 2; i++) {
                        double px = player.getX() + (level.random.nextDouble() - 0.5) * 24.0;
                        double py = player.getY() + 1.0 + level.random.nextDouble() * 10.0;
                        double pz = player.getZ() + (level.random.nextDouble() - 0.5) * 24.0;
                        double vx = 0.05 + (level.random.nextDouble() - 0.5) * 0.03;
                        double vy = 0.02 + level.random.nextDouble() * 0.04;
                        double vz = 0.04 + (level.random.nextDouble() - 0.5) * 0.03;
                        if (i == 0) {
                            ParticleBatchRenderer.INSTANCE.addParticle(new ParticleFire(level, px, py, pz, vx, vy, vz));
                        } else {
                            ParticleBatchRenderer.INSTANCE.addParticle(new ParticleSpark(level, px, py, pz, vx * 1.4, vy * 1.2, vz * 1.4));
                        }
                    }
                }
            }
            case FULL_MOON -> {
                // Turquoise-white luminous moonlight ribbons & drifting mist
                if (intense || level.getGameTime() % 3L == 0L) {
                    int count = intense ? 4 : 2;
                    for (int i = 0; i < count; i++) {
                        double a = (this.phaseTicks * 0.16) + i * (Math.PI * 2.0 / count);
                        double r = intense ? 5.5 : (4.0 + level.random.nextDouble() * 14.0);
                        double px = player.getX() + Math.cos(a) * r;
                        double py = player.getY() + 0.6 + level.random.nextDouble() * 6.5;
                        double pz = player.getZ() + Math.sin(a) * r;
                        level.addParticle(i % 2 == 0 ? MOON_CYAN : MOON_WHITE, px, py, pz,
                                -Math.sin(a) * 0.05, 0.04, Math.cos(a) * 0.05);
                        if (intense && i == 0) {
                            level.addParticle(ParticleTypes.END_ROD, px, py + 0.5, pz, 0.0, 0.06, 0.0);
                        }
                    }
                }
            }
            case SOLAR_ECLIPSE, LUNAR_ECLIPSE -> {
                // Ash & twilight shadow wisps
                if (intense || level.getGameTime() % 3L == 0L) {
                    int count = intense ? 5 : 2;
                    for (int i = 0; i < count; i++) {
                        double px = player.getX() + (level.random.nextDouble() - 0.5) * 20.0;
                        double py = player.getY() + 1.0 + level.random.nextDouble() * 8.0;
                        double pz = player.getZ() + (level.random.nextDouble() - 0.5) * 20.0;
                        level.addParticle(i % 2 == 0 ? ParticleTypes.ASH : ECLIPSE_SHADOW, px, py, pz, 0.0, -0.02, 0.0);
                    }
                }
            }
            default -> {
            }
        }
    }

    public void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        if (this.displayEvent == CelestialEvent.NONE || this.phase == Phase.IDLE) {
            return;
        }

        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth();
        int h = g.guiHeight();
        Font font = mc.font;

        // 1. Atmospheric screen-edge elemental vignette + crisp Minecraft pixel-art Crest & Title during Start (4.5s)
        if (this.phase == Phase.STARTING) {
            float tSec = (this.phaseTicks + pt) / 20.0F;
            float p = Mth.clamp(tSec / 4.5F, 0.0F, 1.0F);
            // Subtle elemental vignette pulse peaking during arrival climax (0.7s - 3.0s)
            float vigIn = smoothstep(Mth.clamp((tSec - 0.25F) / 0.95F, 0.0F, 1.0F));
            float vigOut = tSec > 2.9F ? 1.0F - smoothstep((tSec - 2.9F) / 1.5F) : 1.0F;
            float vigAlpha = vigIn * vigOut * 0.42F;
            if (vigAlpha > 0.01F) {
                renderScreenVignette(g, w, h, getEventAccentRgb(this.displayEvent), vigAlpha);
            }

            // Sleek thin letterbox frame (less intrusive, smoother easing)
            float barIn = Mth.clamp(tSec / 0.65F, 0.0F, 1.0F);
            float barOut = tSec > 3.55F ? Mth.clamp((4.5F - tSec) / 0.95F, 0.0F, 1.0F) : 1.0F;
            float barEase = smoothstep(barIn) * smoothstep(barOut);
            int barH = (int) (Math.max(12, h / 15) * barEase);
            if (barH > 0) {
                g.fill(0, 0, w, barH, 0xB8040710);
                g.fill(0, h - barH, w, h, 0xB8040710);
                int accent = getEventAccentRgb(this.displayEvent);
                int lineCol = (((int) (barEase * 175.0F) & 0xFF) << 24) | accent;
                g.fill(0, barH, w, barH + 1, lineCol);
                g.fill(0, h - barH - 1, w, h - barH, lineCol);
            }

            // Centered pixel-art Spirit Crest + animated expanding rule + Title & Subtitle (0.30s - 4.25s)
            float txtIn = Mth.clamp((tSec - 0.30F) / 0.55F, 0.0F, 1.0F);
            float txtOut = tSec > 3.35F ? Mth.clamp((4.25F - tSec) / 0.90F, 0.0F, 1.0F) : 1.0F;
            float txtAlpha = smoothstep(txtIn) * smoothstep(txtOut);
            if (txtAlpha > 0.04F) {
                renderCinematicBanner(g, font, w, h,
                        this.displayEvent,
                        Component.translatable(getStartTitleKey(this.displayEvent)),
                        Component.translatable(getStartSubtitleKey(this.displayEvent)),
                        getEventAccentRgb(this.displayEvent),
                        txtAlpha,
                        smoothstep(Mth.clamp((tSec - 0.30F) / 0.75F, 0.0F, 1.0F)),
                        true);
            }
        }
        // 2. End Cinematic Title/Subtitle (3.0s)
        else if (this.phase == Phase.ENDING) {
            float tSec = (this.phaseTicks + pt) / 20.0F;
            float txtIn = Mth.clamp(tSec / 0.50F, 0.0F, 1.0F);
            float txtOut = tSec > 2.1F ? Mth.clamp((3.0F - tSec) / 0.90F, 0.0F, 1.0F) : 1.0F;
            float txtAlpha = smoothstep(txtIn) * smoothstep(txtOut);
            if (txtAlpha > 0.04F) {
                renderCinematicBanner(g, font, w, h,
                        this.displayEvent,
                        Component.translatable(getEndTitleKey(this.displayEvent)),
                        Component.translatable(getEndSubtitleKey(this.displayEvent)),
                        getEventAccentRgb(this.displayEvent),
                        txtAlpha,
                        smoothstep(txtIn),
                        false);
            }
        }

        // 3. Persistent Atmospheric Top-Right Event HUD (while active)
        if (WorldCelestialEvents.getClientEvent() != CelestialEvent.NONE && this.phase != Phase.ENDING) {
            float hudAlpha = this.phase == Phase.STARTING
                    ? smoothstep(Mth.clamp(((this.phaseTicks + pt) / 20.0F - 1.2F) / 0.8F, 0.0F, 1.0F))
                    : 1.0F;
            if (hudAlpha > 0.04F) {
                renderPersistentEventHud(g, font, w, pt, hudAlpha);
            }
        }
    }

    private void renderScreenVignette(GuiGraphics g, int w, int h, int rgb, float alpha) {
        int edge = Math.max(24, Math.min(w, h) / 7);
        int topCol = (Mth.clamp((int) (alpha * 255.0F), 0, 255) << 24) | (rgb & 0x00FFFFFF);
        int zeroCol = rgb & 0x00FFFFFF;
        g.fillGradient(0, 0, w, edge, topCol, zeroCol);
        g.fillGradient(0, h - edge, w, h, zeroCol, topCol);
    }

    private void renderCinematicBanner(GuiGraphics g, Font font, int screenW, int screenH,
                                       CelestialEvent ev, Component title, Component subtitle,
                                       int accentRgb, float alpha, float revealProgress, boolean showCrest) {
        int a = Mth.clamp((int) (alpha * 255.0F), 4, 255);
        int lineA = Mth.clamp((int) (alpha * 230.0F), 0, 255);

        int cx = screenW / 2;
        int cy = (int) (screenH * 0.28F);
        int titleW = (int) (font.width(title) * 1.45F);
        int subW = font.width(subtitle);
        int halfRuleW = (int) ((Math.max(Math.max(titleW, subW) / 2 + 28, 105)) * revealProgress);

        // Crisp Minecraft pixel-art Spirit Crest popping in smoothly above the Title
        if (showCrest) {
            float overshoot = revealProgress < 0.7F
                    ? Mth.lerp(revealProgress / 0.7F, 0.55F, 1.08F)
                    : Mth.lerp((revealProgress - 0.7F) / 0.3F, 1.08F, 1.0F);
            int crestSize = 36;
            PoseStack cp = g.pose();
            cp.pushPose();
            cp.translate(cx, cy - 30.0F, 0.0F);
            cp.scale(overshoot, overshoot, 1.0F);
            RenderSystem.enableBlend();
            float cr = ev == CelestialEvent.LUNAR_ECLIPSE ? 0.96F : 1.0F;
            float cg = ev == CelestialEvent.LUNAR_ECLIPSE ? 0.36F : 1.0F;
            float cb = ev == CelestialEvent.LUNAR_ECLIPSE ? 0.44F : 1.0F;
            RenderSystem.setShaderColor(cr, cg, cb, alpha);
            g.blit(getSpiritTexture(ev), -crestSize / 2, -crestSize / 2, crestSize, crestSize,
                    0.0F, 0.0F, 64, 64, 64, 64);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            cp.popPose();
        }

        // Animated expanding elemental divider line (no heavy dark box — clean Minecraft title aesthetic)
        int lineCol = (lineA << 24) | accentRgb;
        int shadowCol = (Mth.clamp((int) (alpha * 140.0F), 0, 255) << 24) | 0x04060A;
        if (halfRuleW > 4) {
            g.fill(cx - halfRuleW, cy + 5, cx + halfRuleW, cy + 7, shadowCol);
            g.fill(cx - halfRuleW, cy + 4, cx + halfRuleW, cy + 6, lineCol);
            // Small crisp pixel diamonds at both tips
            g.fill(cx - halfRuleW - 3, cy + 3, cx - halfRuleW - 1, cy + 7, lineCol);
            g.fill(cx + halfRuleW + 1, cy + 3, cx + halfRuleW + 3, cy + 7, lineCol);
        }

        // Scaled Title with slight rise-in motion
        float slideY = (1.0F - revealProgress) * 5.0F;
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy - 12.0F + slideY, 0.0F);
        pose.scale(1.45F, 1.45F, 1.0F);
        g.drawCenteredString(font, title, 0, 0, (a << 24) | accentRgb);
        pose.popPose();

        // Crisp Subtitle below the animated divider
        g.drawCenteredString(font, subtitle, cx, cy + 12, (a << 24) | 0xF2F6FC);
    }

    private int computeEffectBoxX(Minecraft mc, int screenW) {
        int beneficialCount = 0;
        if (mc.player != null) {
            for (MobEffectInstance eff : mc.player.getActiveEffects()) {
                if (eff.showIcon() && eff.getEffect().value().isBeneficial()) {
                    beneficialCount++;
                }
            }
        }
        // Vanilla beneficial effects occupy screenW - 25*1, screenW - 25*2, ... at y=1
        // Place our 24x24 celestial icon cleanly to the left of them with zero overlap
        return Math.max(4, screenW - 25 * (beneficialCount + 1) - 1);
    }

    private void renderPersistentEventHud(GuiGraphics g, Font font, int screenW, float pt, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        CelestialEvent ev = WorldCelestialEvents.getClientEvent();
        if (ev == CelestialEvent.NONE) {
            return;
        }
        int boxX = computeEffectBoxX(mc, screenW);
        int boxY = 1;
        drawVanillaEffectBadge(g, font, ev, boxX, boxY, alpha);
    }

    /**
     * Renders the same compact 24x24 icon in open screens (Inventory, Pause menu, etc.)
     * and displays the full localized tooltip ONLY when hovering over the icon.
     */
    public void onRenderScreen(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        CelestialEvent ev = WorldCelestialEvents.getClientEvent();
        if (ev == CelestialEvent.NONE || this.phase == Phase.IDLE || this.phase == Phase.ENDING) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        Font font = mc.font;
        int screenW = g.guiWidth();
        int boxX = computeEffectBoxX(mc, screenW);
        int boxY = 1;

        drawVanillaEffectBadge(g, font, ev, boxX, boxY, 1.0F);

        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        if (mouseX >= boxX && mouseX <= boxX + 24 && mouseY >= boxY && mouseY <= boxY + 34) {
            int totalSec = Math.max(0, (this.remainingTicks + 19) / 20);
            String timerStr = String.format("%02d:%02d", totalSec / 60, totalSec % 60);
            Component title = Component.translatable(ev.getTranslationKey())
                    .withStyle(style -> style.withColor(getEventAccentRgb(ev)).withBold(true));
            Component effect = Component.translatable(getHudEffectKey(ev))
                    .withStyle(ChatFormatting.GRAY);
            Component timeLine = Component.literal(timerStr).withStyle(ChatFormatting.DARK_GRAY);
            g.renderTooltip(font, List.of(title, effect, timeLine), Optional.empty(), mouseX, mouseY);
        }
    }

    private void drawVanillaEffectBadge(GuiGraphics g, Font font, CelestialEvent ev, int x, int y, float alpha) {
        int aBg = Mth.clamp((int) (alpha * 184.0F), 0, 255);
        int aLight = Mth.clamp((int) (alpha * 204.0F), 0, 255);
        int aDark = Mth.clamp((int) (alpha * 210.0F), 0, 255);
        int aText = Mth.clamp((int) (alpha * 240.0F), 4, 255);

        // Vanilla MobEffect-style 24x24 dark square with subtle bevel border
        g.fill(x, y, x + 24, y + 24, (aBg << 24) | 0x10141C);
        g.fill(x, y, x + 24, y + 1, (aLight << 24) | 0x525A6A);
        g.fill(x, y, x + 1, y + 24, (aLight << 24) | 0x525A6A);
        g.fill(x, y + 23, x + 24, y + 24, (aDark << 24) | 0x242832);
        g.fill(x + 23, y, x + 24, y + 24, (aDark << 24) | 0x242832);

        // Crisp 16x16 pixel-art event icon centered inside the 24x24 box
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(getHudIcon16(ev), x + 4, y + 4, 16, 16, 0.0F, 0.0F, 16, 16, 16, 16);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // Compact MM:SS timer centered neatly below the icon (0.75x scale, zero extra text)
        int totalSec = Math.max(0, (this.remainingTicks + 19) / 20);
        String timerStr = String.format("%02d:%02d", totalSec / 60, totalSec % 60);
        float scale = 0.75F;
        g.pose().pushPose();
        g.pose().translate(x + 12.0F, y + 25.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawCenteredString(font, timerStr, 0, 0, (aText << 24) | 0xE6EEF8);
        g.pose().popPose();
    }

    public void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float strength = getAtmosphereStrength(partialTick);
        if (strength <= 0.005F) {
            return;
        }

        // In NeoForge 1.21.1 AFTER_SKY, event.getPoseStack() is identity; camera rotation is in event.getModelViewMatrix().
        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(event.getModelViewMatrix());
        float time = (level.getGameTime() + partialTick) * 0.05F;

        FogRenderer.setupNoFog();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();
        switch (this.displayEvent) {
            case SOZINS_COMET -> renderSozinsCometSky(poseStack, partialTick, time, strength);
            case SOLAR_ECLIPSE -> renderSolarEclipseSky(poseStack, level, partialTick, time, strength);
            case LUNAR_ECLIPSE -> renderLunarEclipseSky(poseStack, level, partialTick, time, strength);
            case FULL_MOON -> renderFullMoonHalo(poseStack, level, partialTick, time, strength);
            default -> {
            }
        }
        poseStack.popPose();

        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static float getVisibleCelestialAngle(float rawDeg) {
        float norm = ((rawDeg % 360.0F) + 360.0F) % 360.0F;
        return (norm > 95.0F && norm < 265.0F) ? 35.0F : norm;
    }

    private float getStartProgress(float partialTick) {
        if (this.phase == Phase.STARTING) {
            return Mth.clamp((this.phaseTicks + partialTick) / (float) START_CINEMATIC_TICKS, 0.0F, 1.0F);
        }
        return 1.0F;
    }

    private static float easeOutCubic(float t) {
        float u = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - u * u * u;
    }

    private static void emitSkyQuad(Matrix4f mat, float y, float half, float r, float g, float b, float a) {
        emitSkyQuadOffset(mat, 0.0F, y, 0.0F, half, r, g, b, a);
    }

    private static void emitSkyQuadOffset(Matrix4f mat, float cx, float y, float cz, float half,
                                          float r, float g, float b, float a) {
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buf.addVertex(mat, cx - half, y, cz - half).setUv(0.0F, 0.0F).setColor(r, g, b, a);
        buf.addVertex(mat, cx + half, y, cz - half).setUv(1.0F, 0.0F).setColor(r, g, b, a);
        buf.addVertex(mat, cx + half, y, cz + half).setUv(1.0F, 1.0F).setColor(r, g, b, a);
        buf.addVertex(mat, cx - half, y, cz + half).setUv(0.0F, 1.0F).setColor(r, g, b, a);
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    private static void emitSolidSkySquare(BufferBuilder buf, Matrix4f mat, float cx, float y, float cz, float half,
                                           float r, float g, float b, float a) {
        buf.addVertex(mat, cx - half, y, cz - half).setColor(r, g, b, a);
        buf.addVertex(mat, cx + half, y, cz - half).setColor(r, g, b, a);
        buf.addVertex(mat, cx + half, y, cz + half).setColor(r, g, b, a);
        buf.addVertex(mat, cx - half, y, cz + half).setColor(r, g, b, a);
    }

    private void renderSozinsCometSky(PoseStack poseStack, float partialTick, float time, float strength) {
        Tesselator tesselator = Tesselator.getInstance();
        float startP = getStartProgress(partialTick);
        float arrival = easeOutCubic(Mth.clamp(startP / 0.85F, 0.0F, 1.0F));
        // Brief fiery arrival flash as the comet blazes into the sky
        float arrivalFlash = (this.phase == Phase.STARTING)
                ? Mth.sin(Mth.clamp((startP - 0.35F) / 0.45F, 0.0F, 1.0F) * Mth.PI) * 0.22F
                : 0.0F;

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.defaultBlendFunc();
        // Fiery crimson-orange atmospheric sky dome tint
        renderSkyVeil(poseStack, tesselator, 0.85F, 0.24F, 0.04F, (0.28F + arrivalFlash) * strength);

        poseStack.pushPose();
        // During Start cinematic, Sozin's Comet dynamically streaks up from the horizon into the high sky!
        float yawDeg = Mth.lerp(arrival, -24.0F, 35.0F) + Mth.sin(time * 0.025F) * 5.0F;
        float pitchDeg = Mth.lerp(arrival, -76.0F, -36.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitchDeg));

        Matrix4f mat = poseStack.last().pose();
        float dist = 92.0F;
        float scale = Mth.lerp(arrival, 0.65F, 1.0F);
        float flicker = 1.0F + Mth.sin(time * 5.5F) * 0.03F + Mth.cos(time * 9.2F) * 0.02F;
        float half = 38.0F * scale;

        // 1. Live blocky Minecraft-style pixel embers streaming backward along the comet's diagonal tail (+x, -z)
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        BufferBuilder embers = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 22; i++) {
            float seed = i * 1.6180339F;
            float age = ((time * (0.42F + (i % 4) * 0.11F) + seed) % 1.0F);
            // Comet head sits near bottom-left (-0.45*half, +0.45*half); tail streams toward top-right (+x, -z)
            float startX = -half * 0.42F + Mth.sin(seed * 7.3F) * 5.5F;
            float startZ = half * 0.42F + Mth.cos(seed * 5.1F) * 5.5F;
            float travel = age * (half * 2.15F + (i % 3) * 10.0F);
            float spread = (Mth.sin(seed * 13.7F + age * 4.0F)) * (2.5F + age * 11.0F);
            float ex = startX + travel * 0.72F + spread * 0.68F;
            float ez = startZ - travel * 0.72F + spread * 0.68F;
            float eSize = Mth.lerp(age, 1.65F, 0.55F) * scale;
            float ea = (1.0F - age) * (1.0F - age * 0.5F) * 0.92F * strength;
            // Color shifts from white-gold near head -> blazing orange -> deep crimson at tail tip
            float er = 1.0F;
            float eg = Mth.lerp(age, 0.94F, 0.18F);
            float eb = Mth.lerp(age, 0.55F, 0.02F);
            emitSolidSkySquare(embers, mat, ex, dist + 0.4F, ez, eSize, er, eg, eb, ea);
        }
        MeshData emberMesh = embers.build();
        if (emberMesh != null) {
            BufferUploader.drawWithShader(emberMesh);
        }

        // 2. Main crisp 64x64 Minecraft pixel-art Sozin's Comet sprite
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SKY_SOZINS_COMET);
        RenderSystem.defaultBlendFunc();
        emitSkyQuad(mat, dist, half, 1.0F, 1.0F, 1.0F, strength);

        // 3. Animated flickering secondary flame layer so the comet fire looks alive
        float fx = Mth.sin(time * 7.5F) * 0.75F;
        float fz = Mth.cos(time * 6.3F) * 0.75F;
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        emitSkyQuadOffset(mat, fx, dist - 0.3F, fz, half * 1.05F * flicker, 1.0F, 0.82F, 0.52F, (0.36F + arrivalFlash) * strength);
        poseStack.popPose();
    }

    private void renderSolarEclipseSky(PoseStack poseStack, ClientLevel level, float partialTick, float time, float strength) {
        Tesselator tesselator = Tesselator.getInstance();
        float startP = getStartProgress(partialTick);
        // Moon slides across the Sun during 0..68% of start cinematic, snapping into totality!
        float slideP = easeOutCubic(Mth.clamp(startP / 0.68F, 0.0F, 1.0F));
        float totalityP = smoothstep(Mth.clamp((startP - 0.52F) / 0.30F, 0.0F, 1.0F));
        float veilStrength = (this.phase == Phase.STARTING) ? Mth.lerp(slideP, 0.10F, 1.0F) * strength : strength;

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.defaultBlendFunc();
        // Eerie deep twilight darkening across the sky
        renderSkyVeil(poseStack, tesselator, 0.02F, 0.02F, 0.06F, 0.74F * veilStrength);

        float sunAngleDeg = getVisibleCelestialAngle(level.getTimeOfDay(partialTick) * 360.0F);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(sunAngleDeg));

        Matrix4f mat = poseStack.last().pose();
        float dist = 94.0F;
        float pulse = 1.0F + Mth.sin(time * 1.8F) * 0.035F;

        if (this.phase == Phase.STARTING && startP < 0.72F) {
            // Sliding pitch-black square Minecraft Moon gliding over the vanilla Sun!
            float offset = (1.0F - slideP) * 34.0F;
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.defaultBlendFunc();
            BufferBuilder moonBuf = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            emitSolidSkySquare(moonBuf, mat, offset, dist - 0.2F, 0.0F, 15.5F, 0.02F, 0.02F, 0.05F, strength);
            MeshData moonMesh = moonBuf.build();
            if (moonMesh != null) {
                BufferUploader.drawWithShader(moonMesh);
            }
        }

        if (totalityP > 0.01F) {
            // Authentic Minecraft square Solar Eclipse sprite (opaque black square Moon + blazing pixel corona)
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, SKY_SOLAR_ECLIPSE);
            RenderSystem.defaultBlendFunc();
            emitSkyQuad(mat, dist, 34.0F, 1.0F, 1.0F, 1.0F, totalityP * strength);

            // Corona flare flash on totality + gentle pulse while active
            float flareBoost = (this.phase == Phase.STARTING)
                    ? Mth.sin(Mth.clamp((startP - 0.58F) / 0.35F, 0.0F, 1.0F) * Mth.PI) * 0.45F
                    : 0.0F;
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            emitSkyQuad(mat, dist - 0.3F, (36.0F + flareBoost * 8.0F) * pulse,
                    1.0F, 0.88F, 0.62F, (0.28F + flareBoost) * totalityP * strength);
        }
        poseStack.popPose();
    }

    private void renderLunarEclipseSky(PoseStack poseStack, ClientLevel level, float partialTick, float time, float strength) {
        Tesselator tesselator = Tesselator.getInstance();
        float startP = getStartProgress(partialTick);
        float sweepP = easeOutCubic(Mth.clamp(startP / 0.72F, 0.0F, 1.0F));

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.defaultBlendFunc();
        // Deep blood-crimson darkened sky veil
        renderSkyVeil(poseStack, tesselator, 0.14F, 0.02F, 0.05F, 0.52F * sweepP * strength);

        float moonAngleDeg = getVisibleCelestialAngle(level.getTimeOfDay(partialTick) * 360.0F + 180.0F);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(moonAngleDeg));

        Matrix4f mat = poseStack.last().pose();
        float dist = 94.0F;
        float pulse = 1.0F + Mth.sin(time * 1.5F) * 0.035F;

        // Authentic Minecraft square Blood Moon pixel-art sprite
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SKY_LUNAR_ECLIPSE);
        RenderSystem.defaultBlendFunc();
        emitSkyQuad(mat, dist, 24.0F, 1.0F, 1.0F, 1.0F, sweepP * strength);

        // Sweeping crimson-black Earth umbra shadow during Start cinematic
        if (this.phase == Phase.STARTING && startP < 0.75F) {
            float umbraOffset = (1.0F - sweepP) * 26.0F;
            float umbraAlpha = (1.0F - sweepP) * 0.75F * strength;
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.defaultBlendFunc();
            BufferBuilder umbra = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            emitSolidSkySquare(umbra, mat, umbraOffset, dist - 0.15F, 0.0F, 15.0F, 0.12F, 0.01F, 0.03F, umbraAlpha);
            MeshData umbraMesh = umbra.build();
            if (umbraMesh != null) {
                BufferUploader.drawWithShader(umbraMesh);
            }
        }

        // Subtle crimson glow pulse
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SKY_LUNAR_ECLIPSE);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        emitSkyQuad(mat, dist - 0.3F, 26.0F * pulse, 1.0F, 0.45F, 0.48F, 0.26F * sweepP * strength);
        poseStack.popPose();
    }

    private void renderFullMoonHalo(PoseStack poseStack, ClientLevel level, float partialTick, float time, float strength) {
        Tesselator tesselator = Tesselator.getInstance();
        float startP = getStartProgress(partialTick);
        float swell = easeOutCubic(Mth.clamp(startP / 0.75F, 0.0F, 1.0F));

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.defaultBlendFunc();
        // Subtle cool moonlit sky wash
        renderSkyVeil(poseStack, tesselator, 0.12F, 0.26F, 0.50F, 0.15F * swell * strength);

        float moonAngleDeg = getVisibleCelestialAngle(level.getTimeOfDay(partialTick) * 360.0F + 180.0F);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(moonAngleDeg));

        Matrix4f mat = poseStack.last().pose();
        float dist = 94.0F;
        float pulse = 1.0F + Mth.sin(time * 1.3F) * 0.035F;
        float half = Mth.lerp(swell, 20.0F, 26.5F);

        // Twinkling blocky square Minecraft stars around the Super Full Moon
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        BufferBuilder stars = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 12; i++) {
            float a = i * (Mth.TWO_PI / 12.0F) + 0.25F;
            float r = 24.0F + (i % 3) * 7.5F;
            float twinkle = 0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(time * 2.8F + i * 2.1F));
            float sx = Mth.cos(a) * r;
            float sz = Mth.sin(a) * r;
            float sSize = (i % 2 == 0) ? 1.1F : 0.75F;
            emitSolidSkySquare(stars, mat, sx, dist + 0.3F, sz, sSize, 0.78F, 0.96F, 1.0F, twinkle * 0.85F * swell * strength);
        }
        MeshData starMesh = stars.build();
        if (starMesh != null) {
            BufferUploader.drawWithShader(starMesh);
        }

        // Authentic Minecraft square Super Full Moon pixel-art sprite
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SKY_FULL_MOON);
        RenderSystem.defaultBlendFunc();
        emitSkyQuad(mat, dist, half, 1.0F, 1.0F, 1.0F, swell * strength);

        // Gentle luminous moonlight aura pass
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        emitSkyQuad(mat, dist - 0.3F, (half + 2.5F) * pulse, 0.80F, 0.95F, 1.0F, 0.34F * swell * strength);
        poseStack.popPose();
    }

    private static ResourceLocation getHudIcon16(CelestialEvent ev) {
        return switch (ev) {
            case SOZINS_COMET -> COMET_ICON_16;
            case SOLAR_ECLIPSE -> ECLIPSE_ICON_16;
            case LUNAR_ECLIPSE -> LUNAR_ECLIPSE_ICON_16;
            default -> MOON_ICON_16;
        };
    }

    private static ResourceLocation getSpiritTexture(CelestialEvent ev) {
        return switch (ev) {
            case SOZINS_COMET -> COMET_SPIRIT;
            case SOLAR_ECLIPSE, LUNAR_ECLIPSE -> ECLIPSE_SPIRIT;
            default -> MOON_SPIRIT;
        };
    }

    private static int getEventAccentRgb(CelestialEvent ev) {
        return switch (ev) {
            case SOZINS_COMET -> 0xFF7B26;
            case SOLAR_ECLIPSE -> 0xD49A3A;
            case LUNAR_ECLIPSE -> 0xD9405B;
            case FULL_MOON -> 0x5CE6FF;
            default -> 0xFFFFFF;
        };
    }

    private static String getStartTitleKey(CelestialEvent ev) {
        return switch (ev) {
            case SOZINS_COMET -> "avatar.celestial.comet.banner.start.title";
            case SOLAR_ECLIPSE -> "avatar.celestial.eclipse.banner.start.title";
            case LUNAR_ECLIPSE -> "avatar.celestial.lunar_eclipse.banner.start.title";
            default -> "avatar.celestial.full_moon.banner.start.title";
        };
    }

    private static String getStartSubtitleKey(CelestialEvent ev) {
        return switch (ev) {
            case SOZINS_COMET -> "avatar.celestial.comet.banner.start.sub";
            case SOLAR_ECLIPSE -> "avatar.celestial.eclipse.banner.start.sub";
            case LUNAR_ECLIPSE -> "avatar.celestial.lunar_eclipse.banner.start.sub";
            default -> "avatar.celestial.full_moon.banner.start.sub";
        };
    }

    private static String getEndTitleKey(CelestialEvent ev) {
        return switch (ev) {
            case SOZINS_COMET -> "avatar.celestial.comet.banner.end.title";
            case SOLAR_ECLIPSE -> "avatar.celestial.eclipse.banner.end.title";
            case LUNAR_ECLIPSE -> "avatar.celestial.lunar_eclipse.banner.end.title";
            default -> "avatar.celestial.full_moon.banner.end.title";
        };
    }

    private static String getEndSubtitleKey(CelestialEvent ev) {
        return switch (ev) {
            case SOZINS_COMET -> "avatar.celestial.comet.banner.end.sub";
            case SOLAR_ECLIPSE -> "avatar.celestial.eclipse.banner.end.sub";
            case LUNAR_ECLIPSE -> "avatar.celestial.lunar_eclipse.banner.end.sub";
            default -> "avatar.celestial.full_moon.banner.end.sub";
        };
    }

    private static String getHudEffectKey(CelestialEvent ev) {
        return switch (ev) {
            case SOZINS_COMET -> "avatar.celestial.comet.hud.effect";
            case SOLAR_ECLIPSE -> "avatar.celestial.eclipse.hud.effect";
            case LUNAR_ECLIPSE -> "avatar.celestial.lunar_eclipse.hud.effect";
            default -> "avatar.celestial.full_moon.hud.effect";
        };
    }

    private static float smoothstep(float x) {
        float t = Mth.clamp(x, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private void renderSkyVeil(PoseStack poseStack, Tesselator tesselator, float r, float g, float b, float a) {
        Matrix4f mat = poseStack.last().pose();
        float s = 96.0F;
        BufferBuilder buf = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buf.addVertex(mat, -s, s, -s).setColor(r, g, b, a);
        buf.addVertex(mat, s, s, -s).setColor(r, g, b, a);
        buf.addVertex(mat, s, s, s).setColor(r, g, b, a);
        buf.addVertex(mat, -s, s, s).setColor(r, g, b, a);
        buf.addVertex(mat, -s, -s, -s).setColor(r, g, b, a);
        buf.addVertex(mat, s, -s, -s).setColor(r, g, b, a);
        buf.addVertex(mat, s, s, -s).setColor(r, g, b, a);
        buf.addVertex(mat, -s, s, -s).setColor(r, g, b, a);
        buf.addVertex(mat, s, -s, s).setColor(r, g, b, a);
        buf.addVertex(mat, -s, -s, s).setColor(r, g, b, a);
        buf.addVertex(mat, -s, s, s).setColor(r, g, b, a);
        buf.addVertex(mat, s, s, s).setColor(r, g, b, a);
        buf.addVertex(mat, -s, -s, s).setColor(r, g, b, a);
        buf.addVertex(mat, -s, -s, -s).setColor(r, g, b, a);
        buf.addVertex(mat, -s, s, -s).setColor(r, g, b, a);
        buf.addVertex(mat, -s, s, s).setColor(r, g, b, a);
        buf.addVertex(mat, s, -s, -s).setColor(r, g, b, a);
        buf.addVertex(mat, s, -s, s).setColor(r, g, b, a);
        buf.addVertex(mat, s, s, s).setColor(r, g, b, a);
        buf.addVertex(mat, s, s, -s).setColor(r, g, b, a);
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

}
