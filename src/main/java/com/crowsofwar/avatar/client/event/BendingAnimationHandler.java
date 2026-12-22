package com.crowsofwar.avatar.client.event;

import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.GliderData;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Unique martial-arts animations for EVERY bending ability in both first-person (RenderHandEvent)
 * and third-person (RenderPlayerEvent.Pre/Post), plus continuous stance poses for Water Skate,
 * Avatar State, and active StatusControls.
 */
public final class BendingAnimationHandler {
    private static final BendingAnimationHandler INSTANCE = new BendingAnimationHandler();
    private boolean pushedThirdPerson = false;

    private String lastAbility = "";
    private long lastAbilityStartMs = 0L;
    private long lastAbilityDurationMs = 460L;

    private BendingAnimationHandler() {
    }

    public static BendingAnimationHandler getInstance() {
        return INSTANCE;
    }

    /**
     * Triggered on the client whenever the player casts any ability (radial menu or hotkey).
     */
    public void triggerAbilityAnim(String abilityName) {
        if (abilityName == null || abilityName.isEmpty()) {
            return;
        }
        this.lastAbility = abilityName;
        this.lastAbilityStartMs = System.currentTimeMillis();
        this.lastAbilityDurationMs = durationFor(abilityName);
    }

    private static long durationFor(String a) {
        return switch (a) {
            case "flamethrower", "energy_beam", "lightning_arc", "sandstorm", "suffocate" -> 700L;
            case "wave", "wall", "ravine", "lava_wall", "explosive_pillar", "cloudburst", "immolate" -> 580L;
            case "water_whip", "vine_whip", "airblade", "fire_shot", "lava_disk", "lightning_spear" -> 420L;
            default -> 480L;
        };
    }

    private float getAbilityProgress() {
        if (this.lastAbility.isEmpty() || this.lastAbilityStartMs == 0L) {
            return -1.0F;
        }
        long elapsed = System.currentTimeMillis() - this.lastAbilityStartMs;
        if (elapsed < 0L || elapsed >= this.lastAbilityDurationMs) {
            return -1.0F;
        }
        return (float) elapsed / (float) this.lastAbilityDurationMs;
    }

    public void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }

        float p = getAbilityProgress();
        boolean hasControl = !data.getAllStatusControls().isEmpty();
        if (p < 0.0F && !hasControl) {
            return;
        }

        PoseStack pose = event.getPoseStack();
        float time = player.tickCount + event.getPartialTick();

        if (p < 0.0F) {
            // Subtle breathing stance while holding an active StatusControl
            float wave = Mth.sin(time * 0.22F);
            pose.translate(wave * 0.025F, 0.03F + Math.abs(wave) * 0.02F, -0.05F);
            pose.mulPose(Axis.ZP.rotationDegrees(wave * 4.0F));
            return;
        }

        float arc = Mth.sin(p * (float) Math.PI);
        float snap = p < 0.35F ? (p / 0.35F) : Math.max(0.0F, 1.0F - (p - 0.35F) / 0.65F);
        float sCurve = Mth.sin(p * (float) Math.PI * 2.0F);

        switch (this.lastAbility) {
            // --- AIR ---
            case "air_gust" -> {
                // Crisp open-palm forward shove
                pose.translate(0.04F * arc, 0.05F * arc, -0.28F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-20.0F * snap));
                pose.mulPose(Axis.YP.rotationDegrees(-14.0F * arc));
            }
            case "air_jump", "flight" -> {
                // Upward spring & graceful lift
                pose.translate(0.0F, 0.20F * arc, -0.08F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(22.0F * arc));
                pose.mulPose(Axis.ZP.rotationDegrees(10.0F * sCurve));
            }
            case "air_bubble" -> {
                // Circular protective sweep around body
                pose.translate(0.14F * sCurve, 0.08F * arc, -0.10F * arc);
                pose.mulPose(Axis.YP.rotationDegrees(26.0F * sCurve));
            }
            case "air_burst" -> {
                // Explosive outward push from chest
                pose.translate(0.18F * snap, 0.06F * arc, -0.22F * snap);
                pose.mulPose(Axis.ZP.rotationDegrees(-28.0F * snap));
            }
            case "airblade" -> {
                // Razor-sharp diagonal karate chop slash
                pose.translate(-0.22F * sCurve, 0.14F * (1.0F - p) - 0.08F * p, -0.20F * arc);
                pose.mulPose(Axis.ZP.rotationDegrees(-42.0F * arc));
                pose.mulPose(Axis.YP.rotationDegrees(32.0F * sCurve));
            }
            case "cloudburst" -> {
                // Spiral wind-up then punch
                pose.translate(0.10F * sCurve, 0.08F * arc, -0.26F * (p > 0.4F ? snap : -0.12F * p));
                pose.mulPose(Axis.ZP.rotationDegrees(35.0F * sCurve));
            }
            case "slipstream" -> {
                // Aerodynamic forward tuck
                pose.translate(-0.08F * arc, -0.06F * arc, -0.18F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(-32.0F * arc));
            }
            case "suffocate" -> {
                // Slow ominous upward clench-lift
                pose.translate(0.0F, 0.18F * p * (1.0F - p * 0.3F), -0.14F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(18.0F * arc));
                pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.8F) * 3.0F * arc));
            }

            // --- WATER ---
            case "water_whip" -> {
                // Snappy S-curve whip flick!
                pose.translate(-0.24F * sCurve, 0.10F * arc, -0.22F * snap);
                pose.mulPose(Axis.YP.rotationDegrees(44.0F * sCurve));
                pose.mulPose(Axis.ZP.rotationDegrees(-34.0F * snap));
            }
            case "water_arc" -> {
                // Graceful upward-curving water draw
                pose.translate(-0.14F * arc, 0.14F * arc, -0.16F * arc);
                pose.mulPose(Axis.YP.rotationDegrees(26.0F * arc));
                pose.mulPose(Axis.ZP.rotationDegrees(-18.0F * arc));
            }
            case "wave" -> {
                // Wide rising tsunami lift-and-push
                pose.translate(-0.10F * sCurve, 0.22F * arc, -0.24F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(24.0F * arc - 30.0F * snap));
            }
            case "water_skate" -> {
                // Low agile surfer drop
                pose.translate(0.08F * arc, -0.12F * arc, -0.10F * arc);
                pose.mulPose(Axis.ZP.rotationDegrees(-18.0F * arc));
            }
            case "water_blast" -> {
                // High-pressure hydro-jet thrust
                pose.translate(0.0F, 0.04F * arc, -0.30F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-18.0F * snap));
            }
            case "flow_control" -> {
                // Smooth figure-8 Tai Chi orbit
                pose.translate(0.12F * Mth.sin(p * (float) Math.PI * 2.0F), 0.10F * Mth.sin(p * (float) Math.PI * 4.0F), -0.10F * arc);
                pose.mulPose(Axis.ZP.rotationDegrees(20.0F * sCurve));
            }
            case "cleanse", "nature_heal", "energy_restore" -> {
                // Calm restorative upward palm raise
                pose.translate(-0.08F * arc, 0.16F * arc, -0.12F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(28.0F * arc));
                pose.mulPose(Axis.YP.rotationDegrees(18.0F * arc));
            }

            // --- ICE / BLOOD / PLANT ---
            case "ice_burst", "ice_prison" -> {
                // Crisp freezing snap-clench
                pose.translate(0.0F, 0.08F * arc, -0.22F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-26.0F * snap));
                pose.mulPose(Axis.ZP.rotationDegrees(22.0F * snap));
            }
            case "blood_puppet", "blood_burst", "blood_drain" -> {
                // Eerie trembling puppet-master claw pull
                float tremor = Mth.sin(time * 1.4F) * 0.02F;
                pose.translate(-0.06F * arc + tremor, 0.12F * arc, -0.18F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(-14.0F * arc));
                pose.mulPose(Axis.ZP.rotationDegrees(28.0F * sCurve));
            }
            case "vine_whip" -> {
                // Diagonal jungle vine lash
                pose.translate(0.22F * sCurve, 0.08F * arc, -0.22F * snap);
                pose.mulPose(Axis.YP.rotationDegrees(-38.0F * sCurve));
                pose.mulPose(Axis.ZP.rotationDegrees(30.0F * snap));
            }
            case "root_snare" -> {
                // Downward palm-slam into earth
                pose.translate(0.0F, -0.20F * snap, -0.14F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(-38.0F * snap));
            }

            // --- EARTH / METAL / LAVA / SAND ---
            case "earth_control", "wall", "lava_wall" -> {
                // Heavy Hung Gar upward heave
                pose.translate(0.0F, 0.24F * snap, -0.12F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(32.0F * snap));
            }
            case "ravine", "seismic_sense", "melt_ground" -> {
                // Heavy downward ground-slam
                pose.translate(0.0F, 0.10F * (1.0F - snap) - 0.24F * snap, -0.14F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(-42.0F * snap));
            }
            case "earth_spikes", "mine_blocks" -> {
                // Sharp upward uppercut jab
                pose.translate(0.05F * arc, 0.22F * snap, -0.20F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(28.0F * snap));
            }
            case "earth_redirect", "fire_redirect", "lightning_redirect" -> {
                // Wide circular parry-deflect sweep
                pose.translate(-0.22F * sCurve, 0.06F * arc, -0.12F * arc);
                pose.mulPose(Axis.YP.rotationDegrees(48.0F * sCurve));
            }
            case "metal_cables", "disarm" -> {
                // Quick wrist-shoot + yank back
                pose.translate(0.0F, 0.04F * arc, -0.28F * snap + 0.10F * (p > 0.5F ? arc : 0.0F));
                pose.mulPose(Axis.ZP.rotationDegrees(-24.0F * snap));
            }
            case "metal_armor" -> {
                // Chest-brace lock-in
                pose.translate(-0.14F * arc, 0.04F * arc, -0.06F * arc);
                pose.mulPose(Axis.YP.rotationDegrees(34.0F * arc));
            }
            case "lava_disk" -> {
                // Sidearm discus spin-throw
                pose.translate(0.24F * sCurve, 0.02F, -0.20F * snap);
                pose.mulPose(Axis.YP.rotationDegrees(-52.0F * snap));
                pose.mulPose(Axis.ZP.rotationDegrees(18.0F * arc));
            }
            case "sand_prison", "sandstorm" -> {
                // Swirling cyclone hand orbit
                pose.translate(0.16F * Mth.cos(p * (float) Math.PI * 2.5F), 0.10F * arc, -0.14F * arc);
                pose.mulPose(Axis.ZP.rotationDegrees(32.0F * sCurve));
            }

            // --- FIRE / LIGHTNING / COMBUSTION ---
            case "fire_shot" -> {
                // Crisp straight Shaolin fire jab
                pose.translate(0.0F, 0.03F * arc, -0.28F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-16.0F * snap));
            }
            case "fireball" -> {
                // Heavy charged haymaker punch
                pose.translate(-0.08F * arc, 0.08F * arc, -0.34F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-24.0F * snap));
                pose.mulPose(Axis.ZP.rotationDegrees(20.0F * snap));
            }
            case "flamethrower" -> {
                // Sustained forward roaring jet with heat tremor
                float jitter = Mth.sin(time * 2.0F) * 0.015F;
                pose.translate(jitter, 0.05F * arc + jitter, -0.26F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(-18.0F * arc));
            }
            case "flame_strike" -> {
                // Explosive hook-slash
                pose.translate(-0.24F * snap, 0.12F * arc, -0.22F * snap);
                pose.mulPose(Axis.YP.rotationDegrees(46.0F * snap));
                pose.mulPose(Axis.ZP.rotationDegrees(-26.0F * snap));
            }
            case "flame_glide" -> {
                // Jet-propulsion downward push
                pose.translate(0.06F * arc, -0.14F * arc, -0.06F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(-36.0F * arc));
            }
            case "immolate" -> {
                // Outward solar nova flare
                pose.translate(0.20F * snap, 0.14F * arc, -0.14F * snap);
                pose.mulPose(Axis.ZP.rotationDegrees(-36.0F * snap));
            }
            case "lightning_arc" -> {
                // Precision two-finger Azula draw & snap
                float hum = Mth.sin(time * 2.4F) * 0.014F;
                pose.translate(hum, 0.10F * arc, -0.28F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-12.0F * snap));
                pose.mulPose(Axis.ZP.rotationDegrees(14.0F * arc));
            }
            case "lightning_spear" -> {
                // Overhead javelin spear throw
                pose.translate(0.06F * arc, 0.24F * (1.0F - p) - 0.12F * p, -0.30F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-44.0F * snap));
            }
            case "lightning_raze" -> {
                // Sky-calling raise then downward strike
                pose.translate(0.0F, 0.26F * (p < 0.4F ? p * 2.5F : (1.0F - p)), -0.16F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(p < 0.4F ? 36.0F * arc : -40.0F * snap));
            }
            case "explosion", "explosive_pillar" -> {
                // Focused breath-in recoil
                pose.translate(0.0F, 0.06F * arc, 0.12F * snap - 0.10F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(18.0F * snap));
            }

            // --- ENERGY / SPIRIT ---
            case "energy_beam" -> {
                // Focused twin-palm beam channel with intense energy hum
                float hum = Mth.sin(time * 2.2F) * 0.018F;
                pose.translate(-0.08F * arc + hum, 0.06F * arc, -0.26F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(-14.0F * arc));
            }
            case "spirit_projection", "spirit_seal", "spirit_sense" -> {
                // Ethereal serene lotus trace
                pose.translate(0.08F * sCurve, 0.14F * arc, -0.12F * arc);
                pose.mulPose(Axis.YP.rotationDegrees(22.0F * sCurve));
                pose.mulPose(Axis.XP.rotationDegrees(16.0F * arc));
            }

            default -> {
                // Clean fallback martial strike
                pose.translate(0.0F, 0.08F * arc, -0.20F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-18.0F * snap));
            }
        }
    }

    public void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (Minecraft.getInstance().screen instanceof InventoryScreen) {
            return;
        }
        GliderData glider = GliderData.get(player);
        if (glider.isGliderDeployed() && glider.isPlayerGliding()) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }

        float partial = event.getPartialTick();
        float time = player.tickCount + partial;
        float p = (player == Minecraft.getInstance().player) ? getAbilityProgress() : -1.0F;
        float swing = player.getAttackAnim(partial);
        float arc = p >= 0.0F ? Mth.sin(p * (float) Math.PI) : (swing > 0.001F ? Mth.sin(swing * (float) Math.PI) : 0.0F);
        boolean skating = data.hasTickHandler(TickHandlerController.WATER_SKATE);
        boolean avatarState = AvatarStateHandler.isInAvatarState(player);

        if (arc <= 0.001F && !skating && !avatarState) {
            return;
        }

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        this.pushedThirdPerson = true;

        if (avatarState) {
            pose.translate(0.0F, 0.08F + Mth.sin(time * 0.16F) * 0.06F, 0.0F);
        }
        if (skating) {
            float yaw = Mth.lerp(partial, player.yRotO, player.getYRot());
            float turnLean = Mth.clamp(-Mth.wrapDegrees(player.getYRot() - player.yRotO) * 1.4F, -14.0F, 14.0F);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(10.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(turnLean));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
        } else if (arc > 0.01F) {
            float yaw = Mth.lerp(partial, player.yRotO, player.getYRot());
            float leanFwd = 8.0F;
            float twist = 12.0F;
            if (p >= 0.0F) {
                switch (this.lastAbility) {
                    case "water_whip", "vine_whip", "airblade", "lava_disk", "flame_strike" -> {
                        leanFwd = 7.0F;
                        twist = 24.0F;
                    }
                    case "ravine", "seismic_sense", "root_snare", "melt_ground" -> {
                        leanFwd = 15.0F;
                        twist = 4.0F;
                    }
                    case "explosion", "explosive_pillar" -> {
                        leanFwd = -10.0F;
                        twist = 0.0F;
                    }
                    case "wall", "earth_control", "wave", "air_jump" -> {
                        leanFwd = -6.0F;
                        twist = 6.0F;
                    }
                    default -> {
                        leanFwd = 8.0F;
                        twist = 12.0F;
                    }
                }
            }
            pose.mulPose(Axis.YP.rotationDegrees(-yaw + arc * twist));
            pose.mulPose(Axis.XP.rotationDegrees(arc * leanFwd));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
        }
    }

    public void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (this.pushedThirdPerson) {
            this.pushedThirdPerson = false;
            event.getPoseStack().popPose();
        }
    }
}
