package com.crowsofwar.avatar.client.event;

import com.crowsofwar.avatar.bending.bending.spirit.SpiritProjectionHandler;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.GliderData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Full-body martial-arts animations for all 66 bending abilities across 3 layers:
 * 1) Whole-body spatial motion (crouches, leaps, 360-degree spins, leans, levitation, seated lotus) in RenderPlayerEvent.Pre.
 * 2) Full 6-bone limb choreography (head, body, arms, legs + skin outer layers) via PlayerModelMixin @At("TAIL").
 * 3) Continuous active-use stances while TickHandlers or StatusControls are active (flamethrower, flame glide,
 *    flight, water skate, lightning charge/redirect, blood puppet, suffocate, held whip/boulder/water/fireball, meditation).
 * Synced per-player UUID so all players see each other's animations in multiplayer.
 */
public final class BendingAnimationHandler {
    private static final BendingAnimationHandler INSTANCE = new BendingAnimationHandler();

    private record ActiveAnim(String abilityName, long startMs, long durationMs) {
        float progress(long nowMs) {
            long elapsed = nowMs - startMs;
            if (elapsed < 0L || elapsed >= durationMs) {
                return -1.0F;
            }
            return (float) elapsed / (float) durationMs;
        }
    }

    private final Map<UUID, ActiveAnim> playerAnims = new ConcurrentHashMap<>();
    private final Set<UUID> meditatingPlayers = ConcurrentHashMap.newKeySet();
    private boolean pushedThirdPerson = false;

    private BendingAnimationHandler() {
    }

    public static BendingAnimationHandler getInstance() {
        return INSTANCE;
    }

    public void triggerAbilityAnim(String abilityName) {
        LocalPlayer local = Minecraft.getInstance().player;
        if (local != null) {
            triggerAbilityAnim(local.getUUID(), abilityName);
        }
    }

    public void triggerAbilityAnim(UUID playerId, String abilityName) {
        if (playerId == null || abilityName == null || abilityName.isEmpty()) {
            return;
        }
        if (!"spirit_projection".equals(abilityName)
                && !"cleanse".equals(abilityName)
                && !"energy_restore".equals(abilityName)
                && !"air_bubble".equals(abilityName)) {
            this.meditatingPlayers.remove(playerId);
        }
        this.playerAnims.put(playerId, new ActiveAnim(abilityName, System.currentTimeMillis(), durationFor(abilityName)));
    }

    public void setMeditating(UUID playerId, boolean meditating) {
        if (playerId == null) {
            return;
        }
        if (meditating) {
            this.meditatingPlayers.add(playerId);
        } else {
            this.meditatingPlayers.remove(playerId);
        }
    }

    public boolean isMeditating(UUID playerId) {
        return playerId != null && this.meditatingPlayers.contains(playerId);
    }

    public boolean isLocalMeditating() {
        LocalPlayer local = Minecraft.getInstance().player;
        return local != null && isMeditating(local.getUUID());
    }

    public void clearAll() {
        this.playerAnims.clear();
        this.meditatingPlayers.clear();
    }

    private static long durationFor(String a) {
        return switch (a) {
            case "flamethrower", "energy_beam", "lightning_arc", "lightning_redirect", "sandstorm",
                 "tornado", "suffocate", "spirit_projection", "spirit_seal", "cleanse", "energy_restore" -> 780L;
            case "wave", "water_arc", "wall", "lava_wall", "ravine", "earth_spikes", "root_snare", "melt_ground",
                 "sand_geyser", "swirling_inferno", "cloudburst", "immolate", "blood_burst", "blood_drain",
                 "explosive_pillar", "nature_heal", "metal_armor", "air_bubble" -> 640L;
            case "water_whip", "vine_whip", "airblade", "fire_shot", "flame_strike", "lava_disk",
                 "lightning_spear", "air_burst", "tectonic_blitz", "frost_claws", "disarm", "earth_spear" -> 480L;
            default -> 520L;
        };
    }

    private ActiveAnim getActiveAnim(UUID playerId) {
        if (playerId == null) {
            return null;
        }
        ActiveAnim anim = this.playerAnims.get(playerId);
        if (anim == null) {
            return null;
        }
        if (anim.progress(System.currentTimeMillis()) < 0.0F) {
            this.playerAnims.remove(playerId);
            return null;
        }
        return anim;
    }

    private boolean isPlayerMeditatingVisual(Player player, BendingData data, ActiveAnim anim) {
        if (player.isPassenger() || player.isSwimming() || player.isFallFlying() || player.isSleeping()) {
            return false;
        }
        if (isMeditating(player.getUUID())) {
            return true;
        }
        if (SpiritProjectionHandler.isProjecting(player)) {
            return false;
        }
        if (anim != null && ("spirit_projection".equals(anim.abilityName())
                || "cleanse".equals(anim.abilityName())
                || "energy_restore".equals(anim.abilityName())
                || "air_bubble".equals(anim.abilityName()))) {
            return true;
        }
        return false;
    }

    private enum ContinuousStance {
        NONE,
        MEDITATE,
        FLIGHT,
        FLAME_GLIDE,
        SLIPSTREAM,
        WATER_SKATE,
        FLAMETHROWER,
        LIGHTNING_CHARGE,
        LIGHTNING_REDIRECT,
        BLOOD_PUPPET,
        SUFFOCATE,
        CHARGE_ENERGY,
        HOLD_WHIP,
        HOLD_ELEMENT,
        BUBBLE_CONTROL
    }

    private ContinuousStance detectContinuousStance(Player player, BendingData data, ActiveAnim anim) {
        if (isPlayerMeditatingVisual(player, data, anim)) {
            return ContinuousStance.MEDITATE;
        }
        if (data == null) {
            return ContinuousStance.NONE;
        }
        if (data.hasTickHandler(TickHandlerController.FLIGHT_HANDLER)) {
            return ContinuousStance.FLIGHT;
        }
        if (data.hasTickHandler(TickHandlerController.FLAME_GLIDE_HANDLER)) {
            return ContinuousStance.FLAME_GLIDE;
        }
        if (data.hasTickHandler(TickHandlerController.SLIPSTREAM_WALK_HANDLER)) {
            return ContinuousStance.SLIPSTREAM;
        }
        if (data.hasTickHandler(TickHandlerController.WATER_SKATE)) {
            return ContinuousStance.WATER_SKATE;
        }
        if (data.hasTickHandler(TickHandlerController.FLAMETHROWER)) {
            return ContinuousStance.FLAMETHROWER;
        }
        if (data.hasTickHandler(TickHandlerController.LIGHTNING_CHARGE)) {
            return ContinuousStance.LIGHTNING_CHARGE;
        }
        if (data.hasTickHandler(TickHandlerController.LIGHTNING_REDIRECT)
                || data.hasStatusControl(StatusControlController.DEFLECT_LIGHTNING)) {
            return ContinuousStance.LIGHTNING_REDIRECT;
        }
        if (data.hasTickHandler(TickHandlerController.BLOOD_PUPPET_HANDLER)) {
            return ContinuousStance.BLOOD_PUPPET;
        }
        if (data.hasTickHandler(TickHandlerController.SUFFOCATE_HANDLER)) {
            return ContinuousStance.SUFFOCATE;
        }
        if (data.hasTickHandler(TickHandlerController.AIRBURST_CHARGE_HANDLER)
                || data.hasTickHandler(TickHandlerController.WATER_CHARGE)
                || data.hasStatusControl(StatusControlController.CHARGE_TORNADO)
                || data.hasStatusControl(StatusControlController.CHARGE_INFERNO)
                || data.hasStatusControl(StatusControlController.CHARGE_EARTH_SPIKE)) {
            return ContinuousStance.CHARGE_ENERGY;
        }
        if (data.hasStatusControl(StatusControlController.LASH_WATER_WHIP)) {
            return ContinuousStance.HOLD_WHIP;
        }
        if (data.hasStatusControl(StatusControlController.BUBBLE_EXPAND)
                || data.hasStatusControl(StatusControlController.BUBBLE_CONTRACT)) {
            return ContinuousStance.BUBBLE_CONTROL;
        }
        if (data.hasStatusControl(StatusControlController.THROW_BLOCK)
                || data.hasStatusControl(StatusControlController.PLACE_BLOCK)
                || data.hasStatusControl(StatusControlController.THROW_WATER)
                || data.hasStatusControl(StatusControlController.THROW_FIREBALL)
                || data.hasStatusControl(StatusControlController.THROW_CLOUDBURST)
                || data.hasStatusControl(StatusControlController.THROW_LIGHTNINGSPEAR)
                || data.hasStatusControl(StatusControlController.PLACE_WALL)
                || data.hasStatusControl(StatusControlController.SHOOT_WALL)
                || data.hasStatusControl(StatusControlController.PUSH_WALL)
                || data.hasStatusControl(StatusControlController.PULL_WALL)
                || data.hasStatusControl(StatusControlController.METAL_CABLE_GRAPPLE)) {
            return ContinuousStance.HOLD_ELEMENT;
        }
        return ContinuousStance.NONE;
    }

    // =========================================================================
    // 1. FIRST-PERSON HAND ANIMATIONS
    // =========================================================================

    public void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }

        ActiveAnim anim = getActiveAnim(player.getUUID());
        float p = anim != null ? anim.progress(System.currentTimeMillis()) : -1.0F;
        ContinuousStance stance = detectContinuousStance(player, data, anim);
        boolean hasControl = !data.getAllStatusControls().isEmpty();
        if (p < 0.0F && stance == ContinuousStance.NONE && !hasControl) {
            return;
        }

        PoseStack pose = event.getPoseStack();
        float time = player.tickCount + event.getPartialTick();

        if (p < 0.0F) {
            float wave = Mth.sin(time * 0.22F);
            switch (stance) {
                case MEDITATE -> {
                    float breath = Mth.sin(time * 0.09F);
                    pose.translate(-0.08F, -0.14F + breath * 0.015F, -0.06F);
                    pose.mulPose(Axis.XP.rotationDegrees(-16.0F));
                    pose.mulPose(Axis.YP.rotationDegrees(18.0F));
                }
                case FLAMETHROWER -> {
                    float tremor = Mth.sin(time * 2.4F) * 0.015F;
                    pose.translate(tremor, 0.04F, -0.22F);
                    pose.mulPose(Axis.XP.rotationDegrees(-16.0F));
                }
                case LIGHTNING_CHARGE -> {
                    pose.translate(Mth.sin(time * 0.55F) * 0.09F, 0.06F + Mth.cos(time * 0.55F) * 0.05F, -0.08F);
                    pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.55F) * 22.0F));
                }
                case HOLD_WHIP -> {
                    pose.translate(0.08F, 0.04F + wave * 0.018F, -0.06F);
                    pose.mulPose(Axis.YP.rotationDegrees(-18.0F));
                    pose.mulPose(Axis.ZP.rotationDegrees(-14.0F + wave * 4.0F));
                }
                case CHARGE_ENERGY -> {
                    float tremor = Mth.sin(time * 1.9F) * 0.012F;
                    pose.translate(-0.06F + tremor, -0.02F, -0.04F);
                    pose.mulPose(Axis.XP.rotationDegrees(14.0F));
                }
                case BLOOD_PUPPET, SUFFOCATE -> {
                    pose.translate(wave * 0.03F, 0.12F + Mth.cos(time * 0.25F) * 0.025F, -0.12F);
                    pose.mulPose(Axis.XP.rotationDegrees(16.0F));
                }
                default -> {
                    pose.translate(wave * 0.025F, 0.03F + Math.abs(wave) * 0.02F, -0.05F);
                    pose.mulPose(Axis.ZP.rotationDegrees(wave * 4.0F));
                }
            }
            return;
        }

        float arc = Mth.sin(p * (float) Math.PI);
        float snap = p < 0.35F ? (p / 0.35F) : Math.max(0.0F, 1.0F - (p - 0.35F) / 0.65F);
        float sCurve = Mth.sin(p * (float) Math.PI * 2.0F);

        switch (anim.abilityName()) {
            case "air_gust", "air_burst", "water_blast", "fire_shot", "fireball", "earth_spear", "energy_beam" -> {
                pose.translate(0.04F * arc, 0.05F * arc, -0.30F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-20.0F * snap));
                pose.mulPose(Axis.YP.rotationDegrees(-14.0F * arc));
            }
            case "water_whip", "vine_whip", "airblade", "lava_disk", "frost_claws", "sand_gust" -> {
                pose.translate(-0.24F * sCurve, 0.09F * arc, -0.22F * snap);
                pose.mulPose(Axis.YP.rotationDegrees(42.0F * sCurve));
                pose.mulPose(Axis.ZP.rotationDegrees(-32.0F * snap));
            }
            case "wall", "lava_wall", "earth_control", "wave", "water_arc", "sand_geyser", "air_jump" -> {
                pose.translate(0.0F, -0.12F * (1.0F - p) + 0.22F * snap, -0.14F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(26.0F * snap));
            }
            case "earth_spikes", "ravine", "root_snare", "melt_ground", "lightning_raze", "restore" -> {
                pose.translate(0.0F, -0.16F * snap, -0.12F * arc);
                pose.mulPose(Axis.XP.rotationDegrees(-34.0F * snap));
            }
            case "lightning_arc", "lightning_spear", "lightning_redirect" -> {
                if (p < 0.45F) {
                    float cp = p / 0.45F;
                    pose.translate(0.14F * Mth.sin(cp * (float) Math.PI * 2.0F), 0.10F * cp, -0.06F * cp);
                    pose.mulPose(Axis.ZP.rotationDegrees(30.0F * cp));
                } else {
                    float thrust = Mth.sin(((p - 0.45F) / 0.55F) * (float) Math.PI);
                    pose.translate(-0.04F * thrust, 0.04F * thrust, -0.34F * thrust);
                    pose.mulPose(Axis.XP.rotationDegrees(-20.0F * thrust));
                }
            }
            case "disarm", "metal_cables", "blood_drain", "nature_heal" -> {
                pose.translate(0.06F * arc, 0.04F * arc, -0.22F * (1.0F - p) + 0.16F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(18.0F * snap));
            }
            default -> {
                pose.translate(0.04F * arc, 0.08F * arc, -0.22F * snap);
                pose.mulPose(Axis.XP.rotationDegrees(-16.0F * snap));
            }
        }
    }

    // =========================================================================
    // 2. THIRD-PERSON FULL 6-BONE LIMB ANIMATIONS (via PlayerModelMixin)
    // =========================================================================

    public void applyPlayerModelPose(Player player, PlayerModel<?> model, float ageInTicks) {
        if (player == null || model == null) {
            return;
        }
        if (Minecraft.getInstance().screen instanceof InventoryScreen) {
            return;
        }
        GliderData glider = GliderData.get(player);
        if (glider != null && glider.isGliderDeployed() && glider.isPlayerGliding()) {
            return;
        }

        BendingData data = BendingData.get(player);
        ActiveAnim anim = getActiveAnim(player.getUUID());
        float p = anim != null ? anim.progress(System.currentTimeMillis()) : -1.0F;
        ContinuousStance stance = detectContinuousStance(player, data, anim);
        boolean avatarState = AvatarStateHandler.isInAvatarState(player);

        if (p < 0.0F && stance == ContinuousStance.NONE) {
            return;
        }

        // Priority 1: Lotus meditation (manual M, Spirit Projection, Cleanse, Energy Restore, Air Bubble cast)
        if (stance == ContinuousStance.MEDITATE) {
            applyMeditationPose(model, ageInTicks, avatarState || (anim != null && "energy_restore".equals(anim.abilityName())));
            syncOuterLayers(model);
            return;
        }

        // Priority 2: Active burst/cast choreography for all 66 abilities
        if (p >= 0.0F) {
            applyAbilityLimbPose(model, anim.abilityName(), p, ageInTicks);
            syncOuterLayers(model);
            return;
        }

        // Priority 3: Continuous active-use stance while holding/channeling/moving
        applyContinuousStancePose(model, stance, ageInTicks);
        syncOuterLayers(model);
    }

    private static void applyMeditationPose(PlayerModel<?> model, float ageInTicks, boolean elevated) {
        float breath = Mth.sin(ageInTicks * 0.08F);

        model.body.xRot = 0.04F;
        model.body.yRot = 0.0F;
        model.body.zRot = 0.0F;
        model.head.xRot = elevated ? (-0.14F + breath * 0.03F) : (0.14F + breath * 0.025F);

        // Crossed lotus legs
        model.rightLeg.xRot = -1.42F;
        model.rightLeg.yRot = 0.54F;
        model.rightLeg.zRot = -0.18F;

        model.leftLeg.xRot = -1.42F;
        model.leftLeg.yRot = -0.54F;
        model.leftLeg.zRot = 0.18F;

        if (elevated) {
            // Avatar State / Energy Restore palms raised openly
            model.rightArm.xRot = -0.85F + breath * 0.05F;
            model.rightArm.yRot = -0.24F;
            model.rightArm.zRot = 0.36F + breath * 0.04F;

            model.leftArm.xRot = -0.85F + breath * 0.05F;
            model.leftArm.yRot = 0.24F;
            model.leftArm.zRot = -0.36F - breath * 0.04F;
        } else {
            // Grounded lotus hands resting calmly on knees
            model.rightArm.xRot = -0.68F + breath * 0.02F;
            model.rightArm.yRot = -0.40F;
            model.rightArm.zRot = 0.14F;

            model.leftArm.xRot = -0.68F + breath * 0.02F;
            model.leftArm.yRot = 0.40F;
            model.leftArm.zRot = -0.14F;
        }
    }

    private static void applyContinuousStancePose(PlayerModel<?> model, ContinuousStance stance, float ageInTicks) {
        float sway = Mth.sin(ageInTicks * 0.22F);
        float fast = Mth.sin(ageInTicks * 1.8F);

        switch (stance) {
            case FLIGHT -> {
                // Free Zaheer levitation — relaxed aerodynamic sweep
                model.head.xRot = -0.35F;
                model.body.xRot = 0.22F;
                model.rightArm.xRot = 0.38F + sway * 0.06F;
                model.rightArm.zRot = 0.42F;
                model.leftArm.xRot = 0.38F - sway * 0.06F;
                model.leftArm.zRot = -0.42F;
                model.rightLeg.xRot = 0.28F + sway * 0.05F;
                model.leftLeg.xRot = 0.16F - sway * 0.05F;
            }
            case FLAME_GLIDE -> {
                // Rocket-jet fire propulsion — arms swept back like thrusters, legs streamlined
                model.head.xRot = -0.32F;
                model.body.xRot = 0.28F;
                model.rightArm.xRot = 0.72F + fast * 0.04F;
                model.rightArm.zRot = 0.26F;
                model.leftArm.xRot = 0.72F - fast * 0.04F;
                model.leftArm.zRot = -0.26F;
                model.rightLeg.xRot = 0.35F;
                model.leftLeg.xRot = 0.35F;
            }
            case SLIPSTREAM -> {
                // High-speed aerodynamic sprint tuck
                model.body.xRot = 0.30F;
                model.rightArm.xRot = 0.85F;
                model.rightArm.zRot = 0.22F;
                model.leftArm.xRot = 0.85F;
                model.leftArm.zRot = -0.22F;
            }
            case WATER_SKATE -> {
                // Wide agile surfer stance on water
                model.body.yRot = 0.32F;
                model.rightArm.xRot = -0.35F + sway * 0.08F;
                model.rightArm.zRot = 0.78F;
                model.leftArm.xRot = -0.25F - sway * 0.08F;
                model.leftArm.zRot = -0.78F;
                model.rightLeg.xRot = -0.30F;
                model.rightLeg.zRot = 0.22F;
                model.leftLeg.xRot = 0.26F;
                model.leftLeg.zRot = -0.22F;
            }
            case FLAMETHROWER -> {
                // Sustained double-hand fire stream with recoil tremor
                model.body.xRot = 0.14F;
                model.rightArm.xRot = -1.52F + fast * 0.06F;
                model.rightArm.yRot = -0.10F;
                model.leftArm.xRot = -1.52F - fast * 0.06F;
                model.leftArm.yRot = 0.10F;
                model.rightLeg.xRot = -0.28F;
                model.leftLeg.xRot = 0.32F;
            }
            case LIGHTNING_CHARGE -> {
                // Canonical circular chi-separation around chest while charging lightning
                float spin = ageInTicks * 0.42F;
                model.body.xRot = 0.08F;
                model.rightArm.xRot = -1.12F + Mth.cos(spin) * 0.45F;
                model.rightArm.zRot = 0.45F + Mth.sin(spin) * 0.38F;
                model.leftArm.xRot = -1.12F - Mth.cos(spin) * 0.45F;
                model.leftArm.zRot = -0.45F - Mth.sin(spin) * 0.38F;
                model.rightLeg.zRot = 0.16F;
                model.leftLeg.zRot = -0.16F;
            }
            case LIGHTNING_REDIRECT -> {
                // Iroh's redirection stance: left arm receiving high, right arm coiled at waist
                model.body.yRot = 0.34F;
                model.leftArm.xRot = -1.95F;
                model.leftArm.zRot = -0.38F;
                model.rightArm.xRot = -0.78F;
                model.rightArm.yRot = -0.45F;
                model.rightLeg.zRot = 0.18F;
                model.leftLeg.zRot = -0.18F;
            }
            case BLOOD_PUPPET -> {
                // Puppeteer marionette hands raised and swaying ominously
                model.body.xRot = 0.06F;
                model.rightArm.xRot = -1.35F + sway * 0.16F;
                model.rightArm.zRot = 0.32F + sway * 0.12F;
                model.leftArm.xRot = -1.35F - sway * 0.16F;
                model.leftArm.zRot = -0.32F + sway * 0.12F;
            }
            case SUFFOCATE -> {
                // Zaheer's ominous upward vacuum-draw
                float pulse = Mth.sin(ageInTicks * 0.18F) * 0.08F;
                model.head.xRot = -0.12F;
                model.rightArm.xRot = -1.92F + pulse;
                model.rightArm.yRot = -0.35F;
                model.rightArm.zRot = 0.25F;
                model.leftArm.xRot = -1.92F + pulse;
                model.leftArm.yRot = 0.35F;
                model.leftArm.zRot = -0.25F;
            }
            case CHARGE_ENERGY -> {
                // Grounded power-gathering stance with coiled fists and subtle tremor
                model.body.xRot = 0.18F;
                model.rightArm.xRot = -0.95F + fast * 0.04F;
                model.rightArm.yRot = -0.45F;
                model.rightArm.zRot = 0.24F;
                model.leftArm.xRot = -0.95F - fast * 0.04F;
                model.leftArm.yRot = 0.45F;
                model.leftArm.zRot = -0.24F;
                model.rightLeg.xRot = -0.25F;
                model.rightLeg.zRot = 0.20F;
                model.leftLeg.xRot = -0.25F;
                model.leftLeg.zRot = -0.20F;
            }
            case HOLD_WHIP -> {
                // Ready-to-lash combat stance with right arm coiled out and left arm guarding
                model.body.yRot = 0.26F;
                model.rightArm.xRot = -0.95F + sway * 0.10F;
                model.rightArm.yRot = -0.38F;
                model.rightArm.zRot = 0.56F;
                model.leftArm.xRot = -0.68F;
                model.leftArm.yRot = 0.34F;
                model.leftArm.zRot = -0.22F;
                model.rightLeg.xRot = -0.18F;
                model.leftLeg.xRot = 0.22F;
            }
            case BUBBLE_CONTROL -> {
                // Gentle circular air-sphere framing stance
                model.rightArm.xRot = -1.05F + sway * 0.12F;
                model.rightArm.zRot = 0.48F;
                model.leftArm.xRot = -1.05F - sway * 0.12F;
                model.leftArm.zRot = -0.48F;
            }
            case HOLD_ELEMENT -> {
                // Holding a raised boulder, water orb, fireball, or wall ready to launch
                model.body.xRot = 0.08F;
                model.rightArm.xRot = -1.25F + sway * 0.05F;
                model.rightArm.yRot = -0.22F;
                model.rightArm.zRot = 0.18F;
                model.leftArm.xRot = -1.25F - sway * 0.05F;
                model.leftArm.yRot = 0.22F;
                model.leftArm.zRot = -0.18F;
                model.rightLeg.zRot = 0.12F;
                model.leftLeg.zRot = -0.12F;
            }
            default -> {
            }
        }
    }

    private static void applyAbilityLimbPose(PlayerModel<?> model, String ability, float p, float ageInTicks) {
        float arc = Mth.sin(p * (float) Math.PI);
        float snap = p < 0.32F ? (p / 0.32F) : Math.max(0.0F, 1.0F - (p - 0.32F) / 0.68F);
        float sCurve = Mth.sin(p * (float) Math.PI * 2.0F);
        float alt = Mth.sin(p * (float) Math.PI * 4.0F);

        switch (ability) {
            // ================= AIR (8) =================
            case "air_gust" -> {
                // Icon match: double open-palm forward shove + forward lunge
                model.body.xRot = 0.18F * snap;
                model.rightArm.xRot = -1.60F * snap;
                model.rightArm.yRot = -0.16F * snap;
                model.rightArm.zRot = 0.20F * arc;
                model.leftArm.xRot = -1.60F * snap;
                model.leftArm.yRot = 0.16F * snap;
                model.leftArm.zRot = -0.20F * arc;
                model.rightLeg.xRot = -0.36F * snap;
                model.leftLeg.xRot = 0.38F * snap;
            }
            case "air_jump" -> {
                // Icon match: buoyant leap with one knee tucked and arm raised over air ring
                model.body.xRot = -0.12F * arc;
                model.rightArm.xRot = -2.55F * arc;
                model.rightArm.zRot = 0.42F * arc;
                model.leftArm.xRot = -1.25F * arc;
                model.leftArm.zRot = -0.68F * arc;
                model.rightLeg.xRot = -0.95F * arc;
                model.leftLeg.xRot = 0.35F * arc;
            }
            case "airblade" -> {
                // Icon match: crisp horizontal/diagonal air-crescent slash across torso
                model.body.yRot = 0.56F * sCurve;
                model.rightArm.xRot = -1.42F * arc;
                model.rightArm.yRot = -1.05F * sCurve;
                model.rightArm.zRot = 0.52F * arc;
                model.leftArm.xRot = -0.55F * arc;
                model.leftArm.zRot = -0.55F * arc;
                model.rightLeg.xRot = -0.28F * arc;
                model.leftLeg.xRot = 0.28F * arc;
            }
            case "air_burst" -> {
                // Icon match: pull hands to chest -> explosive double-palm shockwave push
                if (p < 0.34F) {
                    float c = p / 0.34F;
                    model.body.xRot = 0.18F * c;
                    model.rightArm.xRot = -0.95F * c;
                    model.rightArm.yRot = -0.55F * c;
                    model.leftArm.xRot = -0.95F * c;
                    model.leftArm.yRot = 0.55F * c;
                } else {
                    float e = Mth.sin(((p - 0.34F) / 0.66F) * (float) Math.PI);
                    model.body.xRot = -0.16F * e;
                    model.rightArm.xRot = -1.58F * e;
                    model.rightArm.zRot = 0.68F * e;
                    model.leftArm.xRot = -1.58F * e;
                    model.leftArm.zRot = -0.68F * e;
                    model.rightLeg.xRot = -0.28F * e;
                    model.leftLeg.xRot = 0.34F * e;
                }
            }
            case "cloudburst" -> {
                // Phase 1: gather & compress storm cloud with both hands -> Phase 2: double-palm thrust forward
                if (p < 0.42F) {
                    float g = Mth.sin((p / 0.42F) * (float) (Math.PI * 0.5));
                    model.body.xRot = -0.12F * g;
                    model.head.xRot = -0.10F * g;
                    model.rightArm.xRot = -2.10F * g;
                    model.rightArm.yRot = -0.36F * g;
                    model.rightArm.zRot = 0.42F * g;
                    model.leftArm.xRot = -2.10F * g;
                    model.leftArm.yRot = 0.36F * g;
                    model.leftArm.zRot = -0.42F * g;
                    model.rightLeg.xRot = 0.14F * g;
                    model.leftLeg.xRot = -0.14F * g;
                } else {
                    float t = Mth.sin(((p - 0.42F) / 0.58F) * (float) Math.PI);
                    model.body.xRot = 0.24F * t;
                    model.head.xRot = -0.12F * t;
                    model.rightArm.xRot = -1.62F * t;
                    model.rightArm.yRot = -0.10F * t;
                    model.rightArm.zRot = 0.14F * t;
                    model.leftArm.xRot = -1.62F * t;
                    model.leftArm.yRot = 0.10F * t;
                    model.leftArm.zRot = -0.14F * t;
                    model.rightLeg.xRot = -0.44F * t;
                    model.leftLeg.xRot = 0.48F * t;
                }
            }
            case "slipstream" -> {
                // Aerodynamic forward dash tuck
                model.body.xRot = 0.34F * arc;
                model.head.xRot = -0.22F * arc;
                model.rightArm.xRot = 0.95F * arc;
                model.rightArm.zRot = 0.25F * arc;
                model.leftArm.xRot = 0.95F * arc;
                model.leftArm.zRot = -0.25F * arc;
                model.rightLeg.xRot = -0.45F * arc;
                model.leftLeg.xRot = 0.52F * arc;
            }
            case "tornado" -> {
                // Swirling arms rising upward as body spins 360
                float lift = Mth.lerp(p, -0.65F, -2.35F);
                model.rightArm.xRot = Mth.lerp(arc, model.rightArm.xRot, lift);
                model.rightArm.zRot = 0.95F * arc;
                model.leftArm.xRot = Mth.lerp(arc, model.leftArm.xRot, lift);
                model.leftArm.zRot = -0.95F * arc;
                model.rightLeg.zRot = 0.18F * arc;
                model.leftLeg.zRot = -0.18F * arc;
            }

            // ================= WATER (9) =================
            case "water_whip" -> {
                // Katara S-curve whip flick with shoulder whip-twist and lunge
                model.body.yRot = 0.48F * sCurve;
                model.rightArm.xRot = -1.50F * snap - 0.38F * sCurve;
                model.rightArm.yRot = -0.82F * sCurve;
                model.rightArm.zRot = 0.62F * arc;
                model.leftArm.xRot = -0.68F * arc;
                model.leftArm.yRot = 0.38F * arc;
                model.leftArm.zRot = -0.42F * arc;
                model.rightLeg.xRot = -0.32F * snap;
                model.leftLeg.xRot = 0.32F * snap;
            }
            case "water_arc" -> {
                // Spinning whirlwind kick & sweeping arc release (paired with 360 body spin in Pre)
                model.body.xRot = -0.14F * arc;
                model.rightLeg.xRot = -1.52F * snap;
                model.rightLeg.zRot = 0.28F * arc;
                model.leftLeg.xRot = 0.24F * arc;
                model.rightArm.xRot = -1.35F * arc;
                model.rightArm.zRot = 0.85F * arc;
                model.leftArm.xRot = -0.95F * arc;
                model.leftArm.zRot = -0.85F * arc;
            }
            case "wave" -> {
                // Two-phase Tsunami: deep crouch reaching down to water -> explosive two-handed surge upward
                if (p < 0.42F) {
                    float down = Mth.sin((p / 0.42F) * (float) (Math.PI * 0.5));
                    model.head.xRot = 0.24F * down;
                    model.body.xRot = 0.54F * down;
                    model.rightArm.xRot = -0.62F * down;
                    model.rightArm.zRot = 0.32F * down;
                    model.leftArm.xRot = -0.62F * down;
                    model.leftArm.zRot = -0.32F * down;
                    model.rightLeg.xRot = -0.28F * down;
                    model.rightLeg.zRot = 0.24F * down;
                    model.leftLeg.xRot = -0.28F * down;
                    model.leftLeg.zRot = -0.24F * down;
                } else {
                    float up = Mth.sin(((p - 0.42F) / 0.58F) * (float) Math.PI);
                    model.head.xRot = -0.22F * up;
                    model.body.xRot = -0.20F * up;
                    model.rightArm.xRot = -2.35F * up;
                    model.rightArm.zRot = 0.42F * up;
                    model.leftArm.xRot = -2.35F * up;
                    model.leftArm.zRot = -0.42F * up;
                    model.rightLeg.zRot = 0.24F * up;
                    model.leftLeg.zRot = -0.24F * up;
                }
            }
            case "water_blast" -> {
                // Two-phase Tai Chi hydro-jet: draw water back to right hip -> fluid twin-palm thrust forward
                if (p < 0.36F) {
                    float w = Mth.sin((p / 0.36F) * (float) (Math.PI * 0.5));
                    model.body.yRot = 0.48F * w;
                    model.rightArm.xRot = -0.55F * w;
                    model.rightArm.yRot = 0.35F * w;
                    model.rightArm.zRot = 0.25F * w;
                    model.leftArm.xRot = -0.82F * w;
                    model.leftArm.yRot = 0.65F * w;
                    model.rightLeg.xRot = 0.22F * w;
                    model.leftLeg.xRot = -0.22F * w;
                } else {
                    float t = Mth.sin(((p - 0.36F) / 0.64F) * (float) Math.PI);
                    model.body.xRot = 0.18F * t;
                    model.body.yRot = -0.22F * t;
                    model.rightArm.xRot = -1.62F * t;
                    model.rightArm.yRot = -0.12F * t;
                    model.leftArm.xRot = -1.62F * t;
                    model.leftArm.yRot = 0.12F * t;
                    model.rightLeg.xRot = -0.34F * t;
                    model.leftLeg.xRot = 0.36F * t;
                }
            }
            case "water_skate" -> {
                // Agile drop into surfer stance
                model.body.yRot = 0.35F * arc;
                model.rightArm.xRot = -0.38F * arc;
                model.rightArm.zRot = 0.85F * arc;
                model.leftArm.xRot = -0.28F * arc;
                model.leftArm.zRot = -0.85F * arc;
                model.rightLeg.xRot = -0.34F * arc;
                model.leftLeg.xRot = 0.30F * arc;
            }
            case "bubble_blitz" -> {
                // Rapid alternating left/right palm barrage
                model.body.yRot = 0.28F * alt;
                model.rightArm.xRot = -1.45F * arc + 0.45F * alt;
                model.leftArm.xRot = -1.45F * arc - 0.45F * alt;
                model.rightLeg.xRot = -0.22F * arc;
                model.leftLeg.xRot = 0.22F * arc;
            }
            case "flow_control" -> {
                // Smooth Tai Chi figure-8 orbit with both hands
                model.body.yRot = 0.25F * sCurve;
                model.rightArm.xRot = -1.25F * arc + 0.38F * sCurve;
                model.rightArm.yRot = -0.45F * arc;
                model.rightArm.zRot = 0.55F * arc;
                model.leftArm.xRot = -1.25F * arc - 0.38F * sCurve;
                model.leftArm.yRot = 0.45F * arc;
                model.leftArm.zRot = -0.55F * arc;
            }
            case "water_redirect" -> {
                // Smooth Tai Chi receive on left -> sweeping redirect release with right
                if (p < 0.46F) {
                    float r = Mth.sin((p / 0.46F) * (float) (Math.PI * 0.5));
                    model.body.yRot = -0.46F * r;
                    model.leftArm.xRot = -1.42F * r;
                    model.leftArm.yRot = 0.38F * r;
                    model.leftArm.zRot = -0.48F * r;
                    model.rightArm.xRot = -0.68F * r;
                    model.rightArm.yRot = -0.45F * r;
                    model.leftLeg.xRot = -0.24F * r;
                    model.rightLeg.xRot = 0.24F * r;
                } else {
                    float o = Mth.sin(((p - 0.46F) / 0.54F) * (float) Math.PI);
                    model.body.yRot = 0.48F * o;
                    model.rightArm.xRot = -1.60F * o;
                    model.rightArm.yRot = -0.42F * o;
                    model.rightArm.zRot = 0.28F * o;
                    model.leftArm.xRot = -0.52F * o;
                    model.leftArm.zRot = -0.52F * o;
                    model.rightLeg.xRot = -0.28F * o;
                    model.leftLeg.xRot = 0.28F * o;
                }
            }

            // ================= EARTH (9) =================
            case "earth_spikes", "ravine" -> {
                // Two-phase Toph Earth Stomp: high knee raise -> heavy foot slam into ground + fists wide
                if (p < 0.38F) {
                    float up = Mth.sin((p / 0.38F) * (float) (Math.PI * 0.5));
                    model.body.xRot = -0.14F * up;
                    model.rightLeg.xRot = -1.55F * up;
                    model.rightLeg.zRot = 0.18F * up;
                    model.leftLeg.xRot = 0.14F * up;
                    model.rightArm.xRot = -0.92F * up;
                    model.rightArm.zRot = 0.38F * up;
                    model.leftArm.xRot = -0.92F * up;
                    model.leftArm.zRot = -0.38F * up;
                } else {
                    float impact = Mth.sin(((p - 0.38F) / 0.62F) * (float) Math.PI);
                    model.body.xRot = 0.30F * impact;
                    model.rightLeg.xRot = 0.08F * impact;
                    model.rightLeg.zRot = 0.24F * impact;
                    model.leftLeg.xRot = -0.24F * impact;
                    model.leftLeg.zRot = -0.22F * impact;
                    model.rightArm.xRot = -0.42F * impact;
                    model.rightArm.zRot = 1.18F * impact;
                    model.leftArm.xRot = -0.42F * impact;
                    model.leftArm.zRot = -1.18F * impact;
                }
            }
            case "wall", "lava_wall" -> {
                // Two-phase Wall: drop low & touch ground with both hands -> surge upward raising the wall
                if (p < 0.44F) {
                    float down = Mth.sin((p / 0.44F) * (float) (Math.PI * 0.5));
                    model.head.xRot = 0.32F * down;
                    model.body.xRot = 0.62F * down;
                    model.rightArm.xRot = -0.78F * down;
                    model.rightArm.zRot = 0.22F * down;
                    model.leftArm.xRot = -0.78F * down;
                    model.leftArm.zRot = -0.22F * down;
                    model.rightLeg.xRot = -0.32F * down;
                    model.rightLeg.zRot = 0.26F * down;
                    model.leftLeg.xRot = -0.32F * down;
                    model.leftLeg.zRot = -0.26F * down;
                } else {
                    float up = Mth.sin(((p - 0.44F) / 0.56F) * (float) Math.PI);
                    model.head.xRot = -0.18F * up;
                    model.body.xRot = -0.14F * up;
                    model.rightArm.xRot = -2.28F * up;
                    model.rightArm.zRot = 0.26F * up;
                    model.leftArm.xRot = -2.28F * up;
                    model.leftArm.zRot = -0.26F * up;
                    model.rightLeg.zRot = 0.22F * up;
                    model.leftLeg.zRot = -0.22F * up;
                }
            }
            case "earth_control" -> {
                // Two-phase Hung Gar boulder lift: deep grounded crouch -> heavy vertical double-fist heave
                if (p < 0.42F) {
                    float down = Mth.sin((p / 0.42F) * (float) (Math.PI * 0.5));
                    model.head.xRot = 0.28F * down;
                    model.body.xRot = 0.56F * down;
                    model.rightArm.xRot = -0.70F * down;
                    model.rightArm.zRot = 0.22F * down;
                    model.leftArm.xRot = -0.70F * down;
                    model.leftArm.zRot = -0.22F * down;
                    model.rightLeg.xRot = -0.30F * down;
                    model.rightLeg.zRot = 0.28F * down;
                    model.leftLeg.xRot = -0.30F * down;
                    model.leftLeg.zRot = -0.28F * down;
                } else {
                    float up = Mth.sin(((p - 0.42F) / 0.58F) * (float) Math.PI);
                    model.head.xRot = -0.16F * up;
                    model.body.xRot = -0.14F * up;
                    model.rightArm.xRot = -2.25F * up;
                    model.rightArm.zRot = 0.24F * up;
                    model.leftArm.xRot = -2.25F * up;
                    model.leftArm.zRot = -0.24F * up;
                    model.rightLeg.zRot = 0.24F * up;
                    model.leftLeg.zRot = -0.24F * up;
                }
            }
            case "earth_spear" -> {
                // Sideways martial stance -> explosive straight spear-punch forward
                model.body.yRot = -0.52F * snap;
                model.rightArm.xRot = -1.68F * snap;
                model.rightArm.yRot = 0.18F * snap;
                model.leftArm.xRot = 0.48F * snap;
                model.leftArm.zRot = -0.42F * snap;
                model.rightLeg.xRot = -0.40F * snap;
                model.leftLeg.xRot = 0.42F * snap;
            }
            case "earth_redirect" -> {
                // Heavy forearm guard -> forceful sideways shove
                model.body.yRot = 0.44F * snap;
                model.rightArm.xRot = -1.35F * arc;
                model.rightArm.yRot = -0.65F * snap;
                model.leftArm.xRot = -1.15F * arc;
                model.leftArm.yRot = -0.45F * snap;
                model.rightLeg.zRot = 0.20F * arc;
                model.leftLeg.zRot = -0.20F * arc;
            }
            case "mine_blocks" -> {
                // Parting both hands outward from center to split rock
                model.body.xRot = 0.12F * arc;
                model.rightArm.xRot = -1.32F * arc;
                model.rightArm.yRot = -0.95F * snap;
                model.rightArm.zRot = 0.55F * snap;
                model.leftArm.xRot = -1.32F * arc;
                model.leftArm.yRot = 0.95F * snap;
                model.leftArm.zRot = -0.55F * snap;
            }
            case "restore" -> {
                // Calm palms sweeping down toward ground to smooth terrain
                model.body.xRot = 0.22F * arc;
                model.rightArm.xRot = -0.65F * arc;
                model.rightArm.zRot = 0.52F * arc;
                model.leftArm.xRot = -0.65F * arc;
                model.leftArm.zRot = -0.52F * arc;
            }
            case "tectonic_blitz" -> {
                // Heavy forward front-kick + shoulder charge
                model.body.xRot = 0.24F * snap;
                model.body.yRot = -0.42F * snap;
                model.rightLeg.xRot = -1.58F * snap;
                model.leftLeg.xRot = 0.34F * snap;
                model.rightArm.xRot = -1.25F * snap;
                model.leftArm.xRot = 0.55F * snap;
            }

            // ================= FIRE (8) =================
            case "fire_shot" -> {
                // Crisp Northern Shaolin straight fire-punch
                model.body.yRot = -0.48F * snap;
                model.rightArm.xRot = -1.68F * snap;
                model.rightArm.yRot = 0.14F * snap;
                model.leftArm.xRot = 0.45F * snap;
                model.leftArm.zRot = -0.35F * snap;
                model.rightLeg.xRot = -0.38F * snap;
                model.leftLeg.xRot = 0.38F * snap;
            }
            case "fireball" -> {
                // Two-phase Northern Shaolin fireball: draw back behind right shoulder -> explosive forward launch
                if (p < 0.34F) {
                    float w = Mth.sin((p / 0.34F) * (float) (Math.PI * 0.5));
                    model.body.xRot = -0.10F * w;
                    model.body.yRot = 0.55F * w;
                    model.rightArm.xRot = -1.95F * w;
                    model.rightArm.zRot = 0.55F * w;
                    model.leftArm.xRot = -1.15F * w;
                    model.leftArm.yRot = 0.52F * w;
                    model.rightLeg.xRot = 0.26F * w;
                    model.leftLeg.xRot = -0.24F * w;
                } else {
                    float t = Mth.sin(((p - 0.34F) / 0.66F) * (float) Math.PI);
                    model.body.xRot = 0.22F * t;
                    model.body.yRot = -0.30F * t;
                    model.rightArm.xRot = -1.62F * t;
                    model.rightArm.yRot = -0.16F * t;
                    model.leftArm.xRot = -1.62F * t;
                    model.leftArm.yRot = 0.16F * t;
                    model.rightLeg.xRot = -0.40F * t;
                    model.leftLeg.xRot = 0.42F * t;
                }
            }
            case "flame_strike" -> {
                // Zuko-style high explosive front kick + counter-balance arms
                model.body.xRot = -0.22F * snap;
                model.body.yRot = -0.42F * snap;
                model.rightLeg.xRot = -1.68F * snap;
                model.rightLeg.yRot = -0.18F * snap;
                model.rightLeg.zRot = 0.14F * snap;
                model.leftLeg.xRot = 0.24F * snap;
                model.leftArm.xRot = -1.20F * snap;
                model.leftArm.yRot = 0.32F * snap;
                model.leftArm.zRot = -0.38F * arc;
                model.rightArm.xRot = 0.58F * snap;
                model.rightArm.zRot = 0.58F * arc;
            }
            case "flamethrower" -> {
                // Twin-arm fire stream with recoil tremor
                float tremor = Mth.sin(ageInTicks * 2.2F) * 0.06F * arc;
                model.body.xRot = 0.14F * arc;
                model.rightArm.xRot = -1.55F * arc + tremor;
                model.leftArm.xRot = -1.55F * arc - tremor;
                model.rightLeg.xRot = -0.28F * arc;
                model.leftLeg.xRot = 0.32F * arc;
            }
            case "flame_glide" -> {
                // Jet-thruster arms swept backward
                model.body.xRot = 0.28F * arc;
                model.rightArm.xRot = 0.78F * arc;
                model.rightArm.zRot = 0.28F * arc;
                model.leftArm.xRot = 0.78F * arc;
                model.leftArm.zRot = -0.28F * arc;
                model.rightLeg.xRot = 0.32F * arc;
                model.leftLeg.xRot = 0.32F * arc;
            }
            case "immolate" -> {
                // Cross arms on chest -> burst outward with head tilted back
                if (p < 0.35F) {
                    float c = p / 0.35F;
                    model.rightArm.xRot = -1.05F * c;
                    model.rightArm.yRot = -0.68F * c;
                    model.leftArm.xRot = -1.05F * c;
                    model.leftArm.yRot = 0.68F * c;
                } else {
                    float b = Mth.sin(((p - 0.35F) / 0.65F) * (float) Math.PI);
                    model.head.xRot = -0.32F * b;
                    model.body.xRot = -0.18F * b;
                    model.rightArm.xRot = -0.75F * b;
                    model.rightArm.zRot = 1.25F * b;
                    model.leftArm.xRot = -0.75F * b;
                    model.leftArm.zRot = -1.25F * b;
                }
            }
            case "swirling_inferno" -> {
                // Roundhouse spinning kick (paired with 360 body spin in Pre)
                model.body.xRot = -0.18F * arc;
                model.rightLeg.xRot = -1.55F * arc;
                model.rightLeg.zRot = 0.45F * arc;
                model.leftLeg.xRot = 0.25F * arc;
                model.rightArm.xRot = -1.10F * arc;
                model.rightArm.zRot = 1.05F * arc;
                model.leftArm.xRot = -1.10F * arc;
                model.leftArm.zRot = -1.05F * arc;
            }
            case "fire_redirect" -> {
                // Sharp defensive forearm deflection
                model.body.yRot = 0.48F * snap;
                model.rightArm.xRot = -1.45F * snap;
                model.rightArm.yRot = -0.72F * snap;
                model.leftArm.xRot = -0.55F * arc;
            }

            // ================= LIGHTNING (4) =================
            case "lightning_arc" -> {
                // Circular yin-yang charge -> sharp two-finger thrust
                if (p < 0.48F) {
                    float spin = (p / 0.48F) * (float) Math.PI * 2.0F;
                    model.rightArm.xRot = -1.15F + Mth.cos(spin) * 0.48F;
                    model.rightArm.zRot = 0.48F + Mth.sin(spin) * 0.38F;
                    model.leftArm.xRot = -1.15F - Mth.cos(spin) * 0.48F;
                    model.leftArm.zRot = -0.48F - Mth.sin(spin) * 0.38F;
                } else {
                    float t = Mth.sin(((p - 0.48F) / 0.52F) * (float) Math.PI);
                    model.body.yRot = -0.45F * t;
                    model.rightArm.xRot = -1.65F * t;
                    model.leftArm.xRot = -0.35F * t;
                    model.leftArm.zRot = -0.68F * t;
                    model.rightLeg.xRot = -0.32F * t;
                    model.leftLeg.xRot = 0.32F * t;
                }
            }
            case "lightning_spear" -> {
                // Overhead javelin draw-back -> explosive throw forward
                if (p < 0.35F) {
                    float w = p / 0.35F;
                    model.body.yRot = 0.55F * w;
                    model.rightArm.xRot = -2.65F * w;
                    model.leftArm.xRot = -1.25F * w;
                } else {
                    float t = Mth.sin(((p - 0.35F) / 0.65F) * (float) Math.PI);
                    model.body.yRot = -0.48F * t;
                    model.rightArm.xRot = -1.45F * t;
                    model.leftArm.xRot = 0.45F * t;
                    model.rightLeg.xRot = -0.38F * t;
                    model.leftLeg.xRot = 0.38F * t;
                }
            }
            case "lightning_raze" -> {
                // Raise both hands to sky -> slam down to call lightning strike
                if (p < 0.42F) {
                    float up = p / 0.42F;
                    model.head.xRot = -0.35F * up;
                    model.rightArm.xRot = -2.85F * up;
                    model.leftArm.xRot = -2.85F * up;
                } else {
                    float slam = Mth.sin(((p - 0.42F) / 0.58F) * (float) Math.PI);
                    model.body.xRot = 0.28F * slam;
                    model.rightArm.xRot = -0.55F * slam;
                    model.leftArm.xRot = -0.55F * slam;
                    model.rightLeg.xRot = -0.25F * slam;
                }
            }
            case "lightning_redirect" -> {
                // Authentic 3-phase Iroh redirection: catch high with left -> guide across stomach -> blast out right
                if (p < 0.32F) {
                    float c = Mth.sin((p / 0.32F) * (float) (Math.PI * 0.5));
                    model.body.yRot = -0.45F * c;
                    model.leftArm.xRot = -2.05F * c;
                    model.leftArm.zRot = -0.42F * c;
                    model.rightArm.xRot = -0.65F * c;
                    model.rightArm.yRot = -0.55F * c;
                    model.leftLeg.xRot = -0.25F * c;
                    model.rightLeg.xRot = 0.25F * c;
                } else if (p < 0.60F) {
                    float m = (p - 0.32F) / 0.28F;
                    model.body.yRot = Mth.lerp(m, -0.45F, 0.28F);
                    model.body.xRot = 0.14F * Mth.sin(m * (float) Math.PI);
                    model.leftArm.xRot = Mth.lerp(m, -2.05F, -0.85F);
                    model.leftArm.yRot = 0.65F * Mth.sin(m * (float) Math.PI);
                    model.rightArm.xRot = Mth.lerp(m, -0.65F, -0.95F);
                    model.rightArm.yRot = -0.68F * Mth.sin(m * (float) Math.PI);
                    model.rightLeg.zRot = 0.20F;
                    model.leftLeg.zRot = -0.20F;
                } else {
                    float r = Mth.sin(((p - 0.60F) / 0.40F) * (float) Math.PI);
                    model.body.yRot = -0.50F * r;
                    model.rightArm.xRot = -1.68F * r;
                    model.rightArm.yRot = 0.12F * r;
                    model.leftArm.xRot = -0.45F * r;
                    model.leftArm.zRot = -0.65F * r;
                    model.rightLeg.xRot = -0.38F * r;
                    model.leftLeg.xRot = 0.38F * r;
                }
            }

            // ================= COMBUSTION (2) =================
            case "explosion", "explosive_pillar" -> {
                // Deep inhale head-tilt back -> forceful forehead release + recoil
                if (p < 0.36F) {
                    float c = p / 0.36F;
                    model.head.xRot = -0.38F * c;
                    model.body.xRot = -0.18F * c;
                    model.rightArm.zRot = 0.55F * c;
                    model.leftArm.zRot = -0.55F * c;
                } else {
                    float r = Mth.sin(((p - 0.36F) / 0.64F) * (float) Math.PI);
                    model.head.xRot = 0.22F * r;
                    model.body.xRot = -0.22F * r;
                    model.rightArm.xRot = -0.65F * r;
                    model.rightArm.zRot = 1.18F * r;
                    model.leftArm.xRot = -0.65F * r;
                    model.leftArm.zRot = -1.18F * r;
                }
            }

            // ================= ICE (3) =================
            case "frost_claws" -> {
                // Rapid crossed double-claw slash
                model.body.xRot = 0.16F * snap;
                model.rightArm.xRot = -1.48F * snap;
                model.rightArm.yRot = -0.65F * sCurve;
                model.leftArm.xRot = -1.48F * snap;
                model.leftArm.yRot = 0.65F * sCurve;
            }
            case "ice_burst" -> {
                // Two-phase ice shatter: crouched chest clench -> explosive full-body burst outward
                if (p < 0.38F) {
                    float c = Mth.sin((p / 0.38F) * (float) (Math.PI * 0.5));
                    model.head.xRot = 0.18F * c;
                    model.body.xRot = 0.28F * c;
                    model.rightArm.xRot = -1.05F * c;
                    model.rightArm.yRot = -0.68F * c;
                    model.leftArm.xRot = -1.05F * c;
                    model.leftArm.yRot = 0.68F * c;
                    model.rightLeg.xRot = -0.22F * c;
                    model.leftLeg.xRot = -0.22F * c;
                } else {
                    float b = Mth.sin(((p - 0.38F) / 0.62F) * (float) Math.PI);
                    model.head.xRot = -0.24F * b;
                    model.body.xRot = -0.18F * b;
                    model.rightArm.xRot = -1.10F * b;
                    model.rightArm.zRot = 1.25F * b;
                    model.leftArm.xRot = -1.10F * b;
                    model.leftArm.zRot = -1.25F * b;
                    model.rightLeg.zRot = 0.28F * b;
                    model.leftLeg.zRot = -0.28F * b;
                }
            }
            case "ice_prison" -> {
                // Two-phase freezing trap: wide sweeping embrace -> sharp locking clamp forward with lunge
                if (p < 0.42F) {
                    float w = Mth.sin((p / 0.42F) * (float) (Math.PI * 0.5));
                    model.body.xRot = -0.10F * w;
                    model.rightArm.xRot = -1.28F * w;
                    model.rightArm.zRot = 0.95F * w;
                    model.leftArm.xRot = -1.28F * w;
                    model.leftArm.zRot = -0.95F * w;
                    model.rightLeg.zRot = 0.18F * w;
                    model.leftLeg.zRot = -0.18F * w;
                } else {
                    float l = Mth.sin(((p - 0.42F) / 0.58F) * (float) Math.PI);
                    model.body.xRot = 0.20F * l;
                    model.rightArm.xRot = -1.52F * l;
                    model.rightArm.yRot = -0.62F * l;
                    model.leftArm.xRot = -1.52F * l;
                    model.leftArm.yRot = 0.62F * l;
                    model.rightLeg.xRot = -0.34F * l;
                    model.leftLeg.xRot = 0.36F * l;
                }
            }

            // ================= BLOOD (3) =================
            case "blood_puppet" -> {
                model.rightArm.xRot = -1.40F * arc + 0.25F * sCurve;
                model.rightArm.zRot = 0.38F * arc;
                model.leftArm.xRot = -1.40F * arc - 0.25F * sCurve;
                model.leftArm.zRot = -0.38F * arc;
            }
            case "blood_drain" -> {
                // Slow tense inward crush toward chest
                model.body.xRot = 0.14F * arc;
                model.rightArm.xRot = -1.38F * arc;
                model.rightArm.yRot = 0.62F * arc;
                model.leftArm.xRot = -1.38F * arc;
                model.leftArm.yRot = -0.62F * arc;
            }
            case "blood_burst" -> {
                // Lift enemies up -> fling outward
                if (p < 0.45F) {
                    float up = p / 0.45F;
                    model.rightArm.xRot = -2.25F * up;
                    model.leftArm.xRot = -2.25F * up;
                } else {
                    float fling = Mth.sin(((p - 0.45F) / 0.55F) * (float) Math.PI);
                    model.rightArm.xRot = -1.15F * fling;
                    model.rightArm.zRot = 1.28F * fling;
                    model.leftArm.xRot = -1.15F * fling;
                    model.leftArm.zRot = -1.28F * fling;
                }
            }

            // ================= LAVA (3) =================
            case "lava_disk" -> {
                // Wide sidearm frisbee/shuriken sling with torso twist
                model.body.yRot = 0.58F * sCurve;
                model.rightArm.xRot = -1.35F * arc;
                model.rightArm.yRot = -1.05F * sCurve;
                model.rightArm.zRot = 0.55F * arc;
                model.leftArm.xRot = -0.45F * arc;
                model.leftArm.zRot = -0.58F * arc;
                model.rightLeg.xRot = -0.30F * arc;
                model.leftLeg.xRot = 0.30F * arc;
            }
            case "melt_ground" -> {
                // Smooth 2-phase lava stomp: high knee raise -> heavy slam + palms sweeping low over molten ground
                if (p < 0.38F) {
                    float up = Mth.sin((p / 0.38F) * (float) (Math.PI * 0.5));
                    model.body.xRot = -0.10F * up;
                    model.rightLeg.xRot = -1.42F * up;
                    model.rightLeg.zRot = 0.16F * up;
                    model.leftLeg.xRot = 0.12F * up;
                    model.rightArm.xRot = -0.88F * up;
                    model.rightArm.zRot = 0.36F * up;
                    model.leftArm.xRot = -0.88F * up;
                    model.leftArm.zRot = -0.36F * up;
                } else {
                    float impact = Mth.sin(((p - 0.38F) / 0.62F) * (float) Math.PI);
                    model.body.xRot = 0.30F * impact;
                    model.rightLeg.xRot = 0.08F * impact;
                    model.rightLeg.zRot = 0.22F * impact;
                    model.leftLeg.xRot = -0.22F * impact;
                    model.rightArm.xRot = -0.62F * impact;
                    model.rightArm.zRot = 0.92F * impact;
                    model.leftArm.xRot = -0.62F * impact;
                    model.leftArm.zRot = -0.92F * impact;
                }
            }

            // ================= METAL (3) =================
            case "metal_cables" -> {
                // Beifong twin wrist-cable launch + lean back
                model.body.xRot = -0.14F * snap;
                model.rightArm.xRot = -1.55F * snap;
                model.rightArm.zRot = 0.16F * arc;
                model.leftArm.xRot = -1.55F * snap;
                model.leftArm.zRot = -0.16F * arc;
                model.rightLeg.xRot = -0.25F * snap;
                model.leftLeg.xRot = 0.28F * snap;
            }
            case "metal_armor" -> {
                // Cross forearms -> snap open into armored power stance
                if (p < 0.42F) {
                    float c = p / 0.42F;
                    model.rightArm.xRot = -1.12F * c;
                    model.rightArm.yRot = -0.62F * c;
                    model.leftArm.xRot = -1.12F * c;
                    model.leftArm.yRot = 0.62F * c;
                } else {
                    float o = Mth.sin(((p - 0.42F) / 0.58F) * (float) Math.PI);
                    model.body.xRot = -0.12F * o;
                    model.rightArm.xRot = -0.35F * o;
                    model.rightArm.zRot = 0.75F * o;
                    model.leftArm.xRot = -0.35F * o;
                    model.leftArm.zRot = -0.75F * o;
                    model.rightLeg.zRot = 0.18F * o;
                    model.leftLeg.zRot = -0.18F * o;
                }
            }
            case "disarm" -> {
                // Smooth 2-phase metal disarm: reach forward to grip -> sharp wrenching yank back
                if (p < 0.38F) {
                    float g = Mth.sin((p / 0.38F) * (float) (Math.PI * 0.5));
                    model.body.yRot = -0.28F * g;
                    model.rightArm.xRot = -1.58F * g;
                    model.leftArm.xRot = -0.58F * g;
                } else {
                    float y = Mth.sin(((p - 0.38F) / 0.62F) * (float) Math.PI);
                    model.body.yRot = 0.52F * y;
                    model.rightArm.xRot = -0.45F * y;
                    model.rightArm.yRot = 0.62F * y;
                    model.rightArm.zRot = 0.42F * y;
                    model.leftArm.xRot = -0.72F * y;
                    model.rightLeg.xRot = 0.24F * y;
                    model.leftLeg.xRot = -0.24F * y;
                }
            }

            // ================= SAND (4) =================
            case "sand_gust" -> {
                // Low sweeping arc with right arm
                model.body.yRot = 0.45F * sCurve;
                model.body.xRot = 0.16F * arc;
                model.rightArm.xRot = -1.15F * arc;
                model.rightArm.yRot = -0.88F * sCurve;
                model.leftArm.xRot = -0.55F * arc;
            }
            case "sand_geyser" -> {
                // Smooth 2-phase sand stomp: knee raise -> heavy slam + rising uppercut lift
                if (p < 0.38F) {
                    float up = Mth.sin((p / 0.38F) * (float) (Math.PI * 0.5));
                    model.body.xRot = 0.14F * up;
                    model.rightLeg.xRot = -1.42F * up;
                    model.rightArm.xRot = -0.45F * up;
                    model.leftArm.xRot = -0.65F * up;
                } else {
                    float lift = Mth.sin(((p - 0.38F) / 0.62F) * (float) Math.PI);
                    model.body.xRot = -0.14F * lift;
                    model.rightLeg.xRot = 0.10F * lift;
                    model.leftLeg.xRot = -0.22F * lift;
                    model.rightArm.xRot = -2.48F * lift;
                    model.rightArm.zRot = 0.26F * lift;
                    model.leftArm.xRot = -0.95F * lift;
                    model.leftArm.zRot = -0.52F * lift;
                }
            }
            case "sand_prison" -> {
                // Enclosing circular wrap around target
                model.rightArm.xRot = -1.35F * arc + 0.32F * sCurve;
                model.rightArm.yRot = 0.52F * arc;
                model.leftArm.xRot = -1.35F * arc - 0.32F * sCurve;
                model.leftArm.yRot = -0.52F * arc;
            }
            case "sandstorm" -> {
                // Wide spinning arms summoning storm (paired with 360 spin in Pre)
                model.rightArm.xRot = -1.25F * arc;
                model.rightArm.zRot = 1.15F * arc;
                model.leftArm.xRot = -1.25F * arc;
                model.leftArm.zRot = -1.15F * arc;
            }

            // ================= PLANT (3) =================
            case "vine_whip" -> {
                model.body.yRot = 0.46F * sCurve;
                model.rightArm.xRot = -1.48F * snap - 0.35F * sCurve;
                model.rightArm.yRot = -0.78F * sCurve;
                model.leftArm.xRot = -0.62F * arc;
                model.rightLeg.xRot = -0.28F * snap;
                model.leftLeg.xRot = 0.28F * snap;
            }
            case "root_snare" -> {
                // Smooth 2-phase vine stomp: knee raise -> slam + pressing both palms down to erupt roots
                if (p < 0.38F) {
                    float up = Mth.sin((p / 0.38F) * (float) (Math.PI * 0.5));
                    model.body.xRot = -0.10F * up;
                    model.rightLeg.xRot = -1.45F * up;
                    model.rightLeg.zRot = 0.16F * up;
                    model.rightArm.xRot = -0.95F * up;
                    model.leftArm.xRot = -0.95F * up;
                } else {
                    float impact = Mth.sin(((p - 0.38F) / 0.62F) * (float) Math.PI);
                    model.body.xRot = 0.32F * impact;
                    model.rightLeg.xRot = 0.08F * impact;
                    model.rightLeg.zRot = 0.22F * impact;
                    model.leftLeg.xRot = -0.22F * impact;
                    model.rightArm.xRot = -0.55F * impact;
                    model.rightArm.zRot = 0.95F * impact;
                    model.leftArm.xRot = -0.55F * impact;
                    model.leftArm.zRot = -0.95F * impact;
                }
            }
            case "nature_heal" -> {
                // Gently drawing moisture upward from earth to chest
                float draw = Mth.lerp(p, -0.35F, -1.45F);
                model.rightArm.xRot = Mth.lerp(arc, model.rightArm.xRot, draw);
                model.rightArm.yRot = -0.38F * arc;
                model.leftArm.xRot = Mth.lerp(arc, model.leftArm.xRot, draw);
                model.leftArm.yRot = 0.38F * arc;
            }

            // ================= SPIRIT & ENERGY (7) =================
            case "flight" -> {
                model.head.xRot = -0.32F * arc;
                model.body.xRot = 0.22F * arc;
                model.rightArm.xRot = 0.45F * arc;
                model.rightArm.zRot = 0.55F * arc;
                model.leftArm.xRot = 0.45F * arc;
                model.leftArm.zRot = -0.55F * arc;
            }
            case "spirit_sense" -> {
                // Calm focus: right hand raised near temple, slight bow of head
                model.head.xRot = 0.16F * arc;
                model.rightArm.xRot = -2.05F * arc;
                model.rightArm.yRot = -0.45F * arc;
                model.leftArm.xRot = -0.45F * arc;
                model.leftArm.zRot = -0.25F * arc;
            }
            case "suffocate" -> {
                // Zaheer's slow ominous upward vacuum draw
                model.head.xRot = -0.14F * arc;
                model.rightArm.xRot = -1.95F * arc;
                model.rightArm.yRot = -0.32F * arc;
                model.leftArm.xRot = -1.95F * arc;
                model.leftArm.yRot = 0.32F * arc;
            }
            case "energy_beam" -> {
                float tremor = Mth.sin(ageInTicks * 2.2F) * 0.06F * arc;
                model.body.xRot = -0.10F * arc;
                model.rightArm.xRot = -1.58F * arc + tremor;
                model.rightArm.zRot = 0.16F * arc;
                model.leftArm.xRot = -1.58F * arc - tremor;
                model.leftArm.zRot = -0.16F * arc;
                model.rightLeg.zRot = 0.18F * arc;
                model.leftLeg.zRot = -0.18F * arc;
            }
            case "spirit_seal" -> {
                // Canonical Aang energybending pose: right palm to forehead, left palm to chest
                model.body.xRot = 0.08F * arc;
                model.rightArm.xRot = -1.78F * arc;
                model.rightArm.yRot = -0.18F * arc;
                model.leftArm.xRot = -1.32F * arc;
                model.leftArm.yRot = 0.22F * arc;
                model.rightLeg.xRot = -0.24F * arc;
                model.leftLeg.xRot = 0.24F * arc;
            }

            // Fallback (all 66 abilities are explicitly covered above)
            default -> {
                model.body.yRot = -0.28F * snap;
                model.rightArm.xRot = -1.48F * snap;
                model.leftArm.xRot = -0.48F * arc;
                model.leftArm.zRot = -0.32F * arc;
            }
        }
    }

    private static void syncOuterLayers(PlayerModel<?> model) {
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }

    // =========================================================================
    // 3. THIRD-PERSON WHOLE-BODY SPATIAL MOTION (SPINS, CROUCHES, LEAPS, LEANS)
    // =========================================================================

    public void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (event.isCanceled()) {
            return;
        }
        Player player = event.getEntity();
        if (SpiritProjectionHandler.isProjecting(player)) {
            return;
        }
        if (Minecraft.getInstance().screen instanceof InventoryScreen) {
            return;
        }
        GliderData glider = GliderData.get(player);
        if (glider != null && glider.isGliderDeployed() && glider.isPlayerGliding()) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }

        float partial = event.getPartialTick();
        float time = player.tickCount + partial;
        ActiveAnim anim = getActiveAnim(player.getUUID());
        float p = anim != null ? anim.progress(System.currentTimeMillis()) : -1.0F;
        ContinuousStance stance = detectContinuousStance(player, data, anim);
        boolean avatarState = AvatarStateHandler.isInAvatarState(player);

        if (p < 0.0F && stance == ContinuousStance.NONE && !avatarState) {
            return;
        }

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        this.pushedThirdPerson = true;

        float yaw = Mth.lerp(partial, player.yRotO, player.getYRot());

        // 1) Seated meditation or levitation
        if (stance == ContinuousStance.MEDITATE) {
            boolean levitate = avatarState || (anim != null && "energy_restore".equals(anim.abilityName()));
            if (levitate) {
                float bob = Mth.sin(time * 0.12F) * 0.08F;
                pose.translate(0.0F, 0.16F + bob, 0.0F);
            } else {
                pose.translate(0.0F, -0.42F, 0.0F);
            }
            return;
        }

        if (avatarState) {
            pose.translate(0.0F, 0.08F + Mth.sin(time * 0.16F) * 0.06F, 0.0F);
        }

        // 2) Continuous body transforms (Flight, Flame Glide, Water Skate, Slipstream)
        if (stance == ContinuousStance.WATER_SKATE) {
            float turnLean = Mth.clamp(-Mth.wrapDegrees(player.getYRot() - player.yRotO) * 1.4F, -16.0F, 16.0F);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(10.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(turnLean));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
        } else if (stance == ContinuousStance.FLIGHT) {
            float bob = Mth.sin(time * 0.14F) * 0.06F;
            pose.translate(0.0F, 0.10F + bob, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(18.0F));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
        } else if (stance == ContinuousStance.FLAME_GLIDE || stance == ContinuousStance.SLIPSTREAM) {
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(22.0F));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
        } else if (stance == ContinuousStance.CHARGE_ENERGY) {
            pose.translate(0.0F, -0.10F, 0.0F);
        }

        // 3) Dynamic whole-body cast motion (360 spins, crouches, leaps, lunges)
        if (p >= 0.0F) {
            float arc = Mth.sin(p * (float) Math.PI);
            float snap = p < 0.35F ? (p / 0.35F) : Math.max(0.0F, 1.0F - (p - 0.35F) / 0.65F);

            switch (anim.abilityName()) {
                case "swirling_inferno", "tornado", "water_arc", "sandstorm" -> {
                    // Full 360-degree martial spin + slight aerial lift
                    pose.translate(0.0F, 0.14F * arc, 0.0F);
                    pose.mulPose(Axis.YP.rotationDegrees(360.0F * p));
                }
                case "cloudburst" -> {
                    // Slight lift while gathering storm -> forward body lunge on double-palm thrust
                    float lean = p < 0.42F
                            ? (-6.0F * Mth.sin((p / 0.42F) * (float) (Math.PI * 0.5)))
                            : (10.0F * Mth.sin(((p - 0.42F) / 0.58F) * (float) Math.PI));
                    pose.translate(0.0F, 0.06F * arc, 0.0F);
                    pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                    pose.mulPose(Axis.XP.rotationDegrees(lean));
                    pose.mulPose(Axis.YP.rotationDegrees(yaw));
                }
                case "flame_strike", "air_jump", "tectonic_blitz" -> {
                    // Explosive martial leap + body tilt
                    pose.translate(0.0F, 0.18F * arc, 0.0F);
                    pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                    pose.mulPose(Axis.XP.rotationDegrees(-10.0F * snap));
                    pose.mulPose(Axis.YP.rotationDegrees(yaw));
                }
                case "wall", "lava_wall" -> {
                    // Deep crouch down to touch the ground -> surge upward as the wall rises
                    float yOff = p < 0.44F
                            ? (-0.34F * Mth.sin((p / 0.44F) * (float) (Math.PI * 0.5)))
                            : Mth.lerp((p - 0.44F) / 0.56F, -0.34F, 0.06F);
                    pose.translate(0.0F, yOff, 0.0F);
                }
                case "wave", "earth_control" -> {
                    float yOff = p < 0.42F
                            ? (-0.28F * Mth.sin((p / 0.42F) * (float) (Math.PI * 0.5)))
                            : Mth.lerp((p - 0.42F) / 0.58F, -0.28F, 0.08F);
                    pose.translate(0.0F, yOff, 0.0F);
                }
                case "earth_spikes", "ravine", "root_snare", "melt_ground", "sand_geyser" -> {
                    // Lift during knee raise -> solid stomp drop on impact
                    float yOff = p < 0.38F
                            ? (0.08F * (p / 0.38F))
                            : (-0.18F * Mth.sin(((p - 0.38F) / 0.62F) * (float) Math.PI));
                    pose.translate(0.0F, yOff, 0.0F);
                }
                case "water_whip", "vine_whip", "airblade", "lava_disk", "sand_gust" -> {
                    // Whip-torque body twist around vertical axis
                    pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(p * (float) Math.PI * 2.0F) * 24.0F));
                }
                case "explosion", "explosive_pillar", "immolate", "metal_cables" -> {
                    // Recoil lean back
                    pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                    pose.mulPose(Axis.XP.rotationDegrees(-12.0F * arc));
                    pose.mulPose(Axis.YP.rotationDegrees(yaw));
                }
                default -> {
                    // Subtle dynamic martial lunge forward
                    pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                    pose.mulPose(Axis.XP.rotationDegrees(7.0F * snap));
                    pose.mulPose(Axis.YP.rotationDegrees(yaw));
                }
            }
        }
    }

    public void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (this.pushedThirdPerson) {
            this.pushedThirdPerson = false;
            event.getPoseStack().popPose();
        }
    }
}
