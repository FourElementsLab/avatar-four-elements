package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.entity.EntityOffensive;
import com.crowsofwar.avatar.entity.mob.EntityAzula;
import com.crowsofwar.avatar.entity.mob.EntityBender;
import com.crowsofwar.avatar.entity.mob.EntityCombustionMan;
import com.crowsofwar.avatar.entity.mob.EntityHama;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.DataCategory;
import com.crowsofwar.avatar.util.data.MiscData;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

/**
 * 3-Level Avatar State system with Stress, Uncontrolled Berserk, Burnout, and Mastery Trials:
 * - Level 0 (Locked): Cannot activate freely; unlocks Level 1 through Canonical Drama or Gradual Pressure
 *   (requires at least 2 base elements, or 1 unlocked element + BattlePerformanceScore >= 20).
 * - Level 1 (Uncontrolled): Automatic berserk episode (12s), cannot be toggled off manually,
 *   auto-attacks nearby entities, followed by severe Burnout (-50% MAX_HEALTH for 2.5m, -50% chi regen,
 *   short Nausea/Weakness) and a 20m persistent cooldown.
 * - Level 2 (Controlled): Unlocked with all 4 base elements + 2 of 3 trials (survive 2 uncontrolled episodes,
 *   defeat a boss without raging, meditate at Lion Turtle Altar). Full manual toggle [X], milder Burnout.
 * - Dying during active Avatar State is NOT a free totem: it immediately interrupts the mode and triggers
 *   a harsh 60-minute persistent lockout.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public class AvatarStateHandler extends TickHandler {
    public static final int LEVEL_LOCKED = 0;
    public static final int LEVEL_UNCONTROLLED = 1;
    public static final int LEVEL_CONTROLLED = 2;

    // Durations & cooldowns (ticks, 20 ticks = 1 second)
    private static final int UNCONTROLLED_DURATION_TICKS = 300;    // 15 seconds
    private static final int CONTROLLED_DURATION_TICKS = 1200;     // 60 seconds

    private static final int UNCONTROLLED_COOLDOWN_TICKS = 24000;  // 20 minutes
    private static final int CONTROLLED_COOLDOWN_TICKS = 8400;     // 7 minutes
    private static final int DEATH_PENALTY_TICKS = 72000;          // 60 minutes

    private static final int UNCONTROLLED_BURNOUT_TICKS = 3000;    // 2.5 minutes
    private static final int CONTROLLED_BURNOUT_TICKS = 1200;      // 1.0 minute

    private static final int STRESS_DAMAGE_COOLDOWN_TICKS = 40;    // 2s anti-swarm cooldown
    private static final int LOW_HP_STRESS_COOLDOWN_TICKS = 1200;  // 1m cooldown for low HP spike
    private static final int CALM_DECAY_INTERVAL_TICKS = 240;      // -1% every 12s out of combat
    private static final int COMBAT_TIMEOUT_TICKS = 200;           // 10s out of combat

    private static final double ACTIVATION_SHOCKWAVE_RADIUS = 6.0;
    private static final double SPHERE_PROJECTILE_RADIUS = 4.5;
    private static final double SPHERE_ENEMY_RADIUS = 3.2;
    private static final double BERSERK_PULSE_RADIUS = 18.0;
    private static final double CONTROLLED_PULSE_RADIUS = 4.5;

    private static final ResourceLocation BURNOUT_HP_MOD_ID = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "avatar_burnout_hp");
    private static final DustParticleOptions EARTH_DUST = new DustParticleOptions(new Vector3f(0.52F, 0.36F, 0.18F), 1.3F);

    private record StateSession(
            boolean prevMayFly,
            boolean prevFlying,
            float prevFlySpeed,
            float lastChi,
            int maxTicks,
            boolean uncontrolled
    ) {
    }

    private static final Map<UUID, StateSession> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_STRESS_HIT_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_COMBAT_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_LOW_HP_STRESS_TICK = new ConcurrentHashMap<>();

    public AvatarStateHandler(int id) {
        super(id);
    }

    public static boolean hasAllFourElements(BendingData data) {
        return data != null
                && data.hasBendingId(BendingStyleIds.AIR)
                && data.hasBendingId(BendingStyleIds.EARTH)
                && data.hasBendingId(BendingStyleIds.FIRE)
                && data.hasBendingId(BendingStyleIds.WATER);
    }

    public static boolean meetsFirstAwakeningPrerequisite(BendingData data) {
        if (data == null) {
            return false;
        }
        int baseCount = ElementalResonanceHandler.countUnlockedBaseElements(data);
        if (baseCount >= 2) {
            return true;
        }
        double score = data.getPerformance() != null ? data.getPerformance().getScore() : 0.0;
        return baseCount >= 1 && score >= 20.0;
    }

    public static boolean canAccessAvatarState(Player player) {
        if (player == null) {
            return false;
        }
        if (player.isCreative()) {
            return true;
        }
        BendingData data = BendingData.get(player);
        return isInAvatarState(player)
                || (data != null && data.getMiscData().getAvatarStateLevel() >= LEVEL_CONTROLLED)
                || hasAllFourElements(data);
    }

    public static boolean isInAvatarState(Player player) {
        if (player == null) {
            return false;
        }
        if (!player.level().isClientSide) {
            return ACTIVE.containsKey(player.getUUID());
        }
        BendingData data = BendingData.get(player);
        return data != null && (data.getMiscData().isAvatarStateActive() || data.hasTickHandler(TickHandlerController.AVATAR_STATE_HANDLER));
    }

    public static boolean isUncontrolledActive(ServerPlayer player) {
        StateSession s = ACTIVE.get(player.getUUID());
        return s != null && s.uncontrolled();
    }

    public static float getRadiusMultiplier(LivingEntity entity) {
        return (entity instanceof Player p && isInAvatarState(p)) ? 1.5F : 1.0F;
    }

    public static void markAltarMeditated(ServerPlayer player) {
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        MiscData misc = data.getMiscData();
        if (!misc.isAvatarAltarMeditated()) {
            misc.setAvatarAltarMeditated(true);
            addStress(player, data, -40.0F, true);
            tryPromoteToControlled(player, data);
        }
    }

    public static void tryManualToggle(ServerPlayer player) {
        if (SpiritCutsceneHandler.isInCutscene(player)) {
            return;
        }
        BendingData data = BendingData.get(player);
        StateSession activeSession = ACTIVE.get(player.getUUID());
        if (activeSession != null) {
            if (activeSession.uncontrolled() && !player.isCreative()) {
                player.displayClientMessage(Component.translatable("avatar.state.uncontrolled_locked"), true);
                return;
            }
            deactivate(player, data, false);
            return;
        }
        if (!player.isCreative()) {
            if (data == null) {
                return;
            }
            MiscData misc = data.getMiscData();
            if (misc.getAvatarStateLevel() < LEVEL_CONTROLLED) {
                if (!hasAllFourElements(data)) {
                    player.displayClientMessage(Component.translatable("avatar.state.need_elements"), true);
                } else {
                    player.displayClientMessage(Component.translatable("avatar.state.need_control_trials"), true);
                }
                return;
            }
            int cd = misc.getAvatarStateCooldownTicks();
            if (cd > 0) {
                player.displayClientMessage(Component.translatable("avatar.state.cooldown", cd / 20), true);
                return;
            }
            if (misc.getAvatarBurnoutTicks() > 0) {
                player.displayClientMessage(Component.translatable("avatar.state.burnout_active", misc.getAvatarBurnoutTicks() / 20), true);
                return;
            }
            double score = data.getPerformance() != null ? data.getPerformance().getScore() : 0.0;
            float chiPct = data.chi().getMaxChi() > 0 ? data.chi().getAvailableChi() / data.chi().getMaxChi() : 0.0F;
            if (score < 50.0 && chiPct < 0.80F) {
                player.displayClientMessage(Component.translatable("avatar.state.need_focus"), true);
                return;
            }
        }
        activate(player, data, false);
    }

    public static void setAvatarState(ServerPlayer player, boolean enable) {
        BendingData data = BendingData.get(player);
        if (enable) {
            if (data != null) {
                data.getMiscData().setAvatarStateCooldownTicksSilent(0);
                data.getMiscData().setAvatarBurnoutTicksSilent(0);
                removeBurnoutModifier(player);
            }
            activate(player, data, false);
        } else {
            deactivate(player, data, false);
        }
    }

    public static void triggerBerserkForTest(ServerPlayer player) {
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            deactivate(player, data, false);
        }
        data.getMiscData().setAvatarStateCooldownTicksSilent(0);
        data.getMiscData().setAvatarBurnoutTicksSilent(0);
        removeBurnoutModifier(player);
        if (data.getMiscData().getAvatarStateLevel() == LEVEL_LOCKED) {
            data.getMiscData().setAvatarStateLevel(LEVEL_UNCONTROLLED);
        }
        activate(player, data, true);
    }

    private static void activate(ServerPlayer player, BendingData data, boolean uncontrolled) {
        if (data == null || ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        boolean prevMayFly = player.getAbilities().mayfly;
        boolean prevFlying = player.getAbilities().flying;
        float prevFlySpeed = player.getAbilities().getFlyingSpeed();

        int maxTicks = uncontrolled ? UNCONTROLLED_DURATION_TICKS : CONTROLLED_DURATION_TICKS;
        ACTIVE.put(player.getUUID(), new StateSession(prevMayFly, prevFlying, prevFlySpeed, data.chi().getAvailableChi(), maxTicks, uncontrolled));

        MiscData misc = data.getMiscData();
        misc.setAvatarStressSilent(0.0F);
        misc.setAvatarStateActive(true);
        misc.markDirty();

        // Levitation & free flight on activation (NO free HP heal / totem!)
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.getAbilities().setFlyingSpeed(uncontrolled ? 0.065F : 0.085F);
        player.onUpdateAbilities();
        player.fallDistance = 0.0F;
        player.setDeltaMovement(player.getDeltaMovement().x, uncontrolled ? 0.42 : 0.55, player.getDeltaMovement().z);
        player.hurtMarked = true;

        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, maxTicks, 1, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, maxTicks, 0, false, false));
        if (uncontrolled) {
            // Temporary elemental shield (Absorption II = +8 golden HP) + Speed II so Berserk actually saves you at low HP
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, maxTicks, 1, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, maxTicks, 1, false, false));
        }

        data.chi().setAvailableChi(data.chi().getMaxChi());
        AvatarAdvancements.onAvatarStateActivated(player);
        data.addTickHandler(TickHandlerController.AVATAR_STATE_HANDLER);
        AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.full(player.getUUID(), data));

        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.1, player.getZ(), 3, 0.25, 0.25, 0.25, 0.0);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 42, 0.9, 1.0, 0.9, 0.16);
        for (int i = 0; i < 24; i++) {
            double ang = (i / 24.0) * Math.PI * 2.0;
            double sx = player.getX() + Math.cos(ang) * 1.4;
            double sz = player.getZ() + Math.sin(ang) * 1.4;
            level.sendParticles(AvatarParticles.AIR.get(), sx, player.getY() + 0.9, sz, 2, Math.cos(ang) * 0.5, 0.05, Math.sin(ang) * 0.5, 0.25);
            level.sendParticles(ParticleTypes.CLOUD, sx, player.getY() + 0.6, sz, 1, Math.cos(ang) * 0.4, 0.05, Math.sin(ang) * 0.4, 0.18);
        }

        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.3F, uncontrolled ? 0.70F : 0.85F);
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.85F, uncontrolled ? 0.95F : 1.15F);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.55F, 1.35F);

        double shockRadius = uncontrolled ? 10.0 : ACTIVATION_SHOCKWAVE_RADIUS;
        if (uncontrolled) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 1.0, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(AvatarParticles.FIRE.get(), player.getX(), player.getY() + 1.0, player.getZ(), 45, 2.2, 1.0, 2.2, 0.14);
        }
        Vec3 center = player.position().add(0.0, 0.8, 0.0);
        List<LivingEntity> nearby = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(shockRadius),
                target -> isValidTarget(player, target, uncontrolled) && target.distanceToSqr(player) <= shockRadius * shockRadius
        );
        for (LivingEntity target : nearby) {
            Vec3 away = target.position().subtract(center);
            double dist = Math.sqrt(away.lengthSqr());
            Vec3 dir = dist > 1.0E-4 ? away.scale(1.0 / dist) : player.getLookAngle();
            double falloff = Math.max(0.50, 1.0 - (dist / shockRadius) * 0.50);
            double kb = uncontrolled ? 2.15 : 1.65;
            double lift = uncontrolled ? 0.62 : 0.48;
            target.setDeltaMovement(dir.x * kb * falloff, lift * falloff, dir.z * kb * falloff);
            target.hurtMarked = true;
            target.hurt(level.damageSources().indirectMagic(player, player), uncontrolled ? 10.0F : 4.0F);
            if (uncontrolled) {
                target.igniteForSeconds(3);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.35, 0.45, 0.35, 0.14);
            }
        }

        player.sendSystemMessage(Component.translatable(uncontrolled ? "avatar.state.uncontrolled_activated" : "avatar.state.activated"));
    }

    public static void deactivate(ServerPlayer player, BendingData data, boolean diedInState) {
        StateSession session = ACTIVE.remove(player.getUUID());
        if (session == null) {
            return;
        }
        boolean keepMayFly = session.prevMayFly() || player.isCreative() || player.isSpectator();
        player.getAbilities().mayfly = keepMayFly;
        player.getAbilities().flying = keepMayFly && session.prevFlying();
        player.getAbilities().setFlyingSpeed(session.prevFlySpeed());
        player.onUpdateAbilities();
        player.fallDistance = 0.0F;

        if (data != null) {
            MiscData misc = data.getMiscData();
            misc.setAvatarStateActive(false);
            data.removeTickHandler(TickHandlerController.AVATAR_STATE_HANDLER);

            if (!diedInState && !player.isCreative()) {
                if (session.uncontrolled()) {
                    misc.setAvatarStateCooldownTicksSilent(UNCONTROLLED_COOLDOWN_TICKS);
                    misc.setAvatarBurnoutTicksSilent(UNCONTROLLED_BURNOUT_TICKS);
                    misc.setAvatarBurnoutSeveritySilent(2);
                    misc.setAvatarUncontrolledSurvivals(misc.getAvatarUncontrolledSurvivals() + 1);
                    applyBurnoutModifier(player, 2);
                    player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, true));
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, true));
                    player.displayClientMessage(Component.translatable("avatar.state.burnout_uncontrolled"), true);
                    int prevLevel = misc.getAvatarStateLevel();
                    tryPromoteToControlled(player, data);
                    if (prevLevel < LEVEL_CONTROLLED && misc.getAvatarStateLevel() < LEVEL_CONTROLLED
                            && misc.getAvatarUncontrolledSurvivals() == 1) {
                        SpiritCutsceneHandler.startCutscene(player, SpiritCutsceneHandler.STAGE_FIRST_AWAKENING, false);
                    }
                } else {
                    misc.setAvatarStateCooldownTicksSilent(CONTROLLED_COOLDOWN_TICKS);
                    misc.setAvatarBurnoutTicksSilent(CONTROLLED_BURNOUT_TICKS);
                    misc.setAvatarBurnoutSeveritySilent(1);
                    applyBurnoutModifier(player, 1);
                    player.displayClientMessage(Component.translatable("avatar.state.burnout_controlled"), true);
                }
            }
            misc.markDirty();
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.full(player.getUUID(), data));
        }

        if (!diedInState) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.9F);
        }
    }

    private static void applyBurnoutModifier(ServerPlayer player, int severity) {
        AttributeInstance attr = player.getAttribute(Attributes.MAX_HEALTH);
        if (attr == null) {
            return;
        }
        attr.removeModifier(BURNOUT_HP_MOD_ID);
        // Severity 2 (uncontrolled): -50% MAX_HEALTH (-5 hearts on base 20 HP)
        // Severity 1 (controlled):   -20% MAX_HEALTH (-2 hearts on base 20 HP)
        double mult = severity >= 2 ? -0.50 : -0.20;
        attr.addPermanentModifier(new AttributeModifier(BURNOUT_HP_MOD_ID, mult, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void removeBurnoutModifier(ServerPlayer player) {
        AttributeInstance attr = player.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) {
            attr.removeModifier(BURNOUT_HP_MOD_ID);
        }
    }

    private static void tryPromoteToControlled(ServerPlayer player, BendingData data) {
        MiscData misc = data.getMiscData();
        if (misc.getAvatarStateLevel() >= LEVEL_CONTROLLED || !hasAllFourElements(data)) {
            return;
        }
        int trials = 0;
        if (misc.getAvatarUncontrolledSurvivals() >= 2) trials++;
        if (misc.isAvatarBossDefeatedNoRage()) trials++;
        if (misc.isAvatarAltarMeditated()) trials++;
        if (trials >= 2) {
            misc.setAvatarStateLevel(LEVEL_CONTROLLED);
            player.sendSystemMessage(Component.translatable("avatar.state.mastered_control"));
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
            syncData(player, data);
            SpiritCutsceneHandler.startCutscene(player, SpiritCutsceneHandler.STAGE_CONTROLLED_MASTERY, false);
        }
    }

    private static void addStress(ServerPlayer player, BendingData data, float delta, boolean forceSync) {
        if (player == null || data == null || player.isCreative() || ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        MiscData misc = data.getMiscData();
        float oldVal = misc.getAvatarStress();
        float newVal = Mth.clamp(oldVal + delta, 0.0F, 100.0F);
        if (Math.abs(newVal - oldVal) < 0.01F) {
            return;
        }
        misc.setAvatarStressSilent(newVal);
        int oldBucket = (int) (oldVal / 5.0F);
        int newBucket = (int) (newVal / 5.0F);
        if (forceSync || newBucket != oldBucket) {
            misc.markDirty();
            syncMiscData(player, data);
        }
    }

    @Override
    public boolean tick(BendingContext ctx) {
        if (!(ctx.getBenderEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return true;
        }
        StateSession session = ACTIVE.get(player.getUUID());
        if (session == null) {
            return true;
        }
        BendingData data = ctx.getData();
        int dur = data.getTickHandlerDuration(this);
        if (dur >= session.maxTicks()) {
            deactivate(player, data, false);
            return true;
        }

        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
        player.fallDistance = 0.0F;

        // Infinite Chi surge in Berserk (or x0.3 Chi cost + fast regen in Controlled)
        if (session.uncontrolled()) {
            data.chi().setAvailableChi(data.chi().getMaxChi());
        } else {
            float currentChi = data.chi().getAvailableChi();
            if (currentChi < session.lastChi()) {
                float spent = session.lastChi() - currentChi;
                data.chi().changeAvailableChi(spent * 0.70F);
            }
            data.chi().changeAvailableChi(0.15F);
        }
        ACTIVE.put(player.getUUID(), new StateSession(
                session.prevMayFly(), session.prevFlying(), session.prevFlySpeed(),
                data.chi().getAvailableChi(), session.maxTicks(), session.uncontrolled()
        ));

        // Accelerated cooldown decay (even faster in Berserk)
        int cdStep = session.uncontrolled() ? 4 : 2;
        if (dur % 2 == 0) {
            for (Ability ab : Abilities.all()) {
                AbilityData ad = data.getAbilityData(ab.getName());
                int cd = ad.getAbilityCooldown(player);
                if (cd > 1) {
                    ad.setAbilityCooldown(Math.max(0, cd - cdStep));
                }
            }
        }

        // Ambient elemental sphere particles
        ServerLevel level = player.serverLevel();
        if (dur % 2 == 0) {
            double t = dur * (session.uncontrolled() ? 0.48 : 0.35);
            double r = session.uncontrolled() ? 1.85 : 1.65;
            double cy = player.getY() + 1.05;
            level.sendParticles(ParticleTypes.SPLASH, player.getX() + Math.cos(t) * r, cy + Math.sin(t * 0.5) * 0.45, player.getZ() + Math.sin(t) * r, 2, 0.08, 0.08, 0.08, 0.02);
            level.sendParticles(AvatarParticles.FIRE.get(), player.getX() + Math.cos(t + Math.PI) * r, cy - Math.sin(t * 0.5) * 0.45, player.getZ() + Math.sin(t + Math.PI) * r, 2, 0.06, 0.06, 0.06, 0.01);
            level.sendParticles(EARTH_DUST, player.getX() + Math.cos(t + Math.PI * 0.5) * r, cy + Math.cos(t * 0.7) * 0.35, player.getZ() + Math.sin(t + Math.PI * 0.5) * r, 2, 0.08, 0.08, 0.08, 0.01);
            level.sendParticles(AvatarParticles.AIR.get(), player.getX() + Math.cos(t - Math.PI * 0.5) * r, cy - Math.cos(t * 0.7) * 0.35, player.getZ() + Math.sin(t - Math.PI * 0.5) * r, 2, 0.08, 0.08, 0.08, 0.02);
        }
        if (dur % 25 == 0) {
            level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        }

        Vec3 sphereCenter = player.position().add(0.0, 1.0, 0.0);

        // Deflect vanilla projectiles
        List<Projectile> projectiles = level.getEntitiesOfClass(
                Projectile.class,
                player.getBoundingBox().inflate(SPHERE_PROJECTILE_RADIUS),
                proj -> proj.isAlive() && !player.equals(proj.getOwner())
                        && proj.position().distanceToSqr(sphereCenter) <= SPHERE_PROJECTILE_RADIUS * SPHERE_PROJECTILE_RADIUS
        );
        for (Projectile proj : projectiles) {
            Vec3 away = proj.position().subtract(sphereCenter);
            if (away.lengthSqr() < 1.69) {
                proj.discard();
                level.sendParticles(AvatarParticles.FIRE.get(), proj.getX(), proj.getY(), proj.getZ(), 5, 0.15, 0.15, 0.15, 0.05);
            } else {
                proj.setOwner(player);
                proj.setDeltaMovement(away.normalize().scale(1.55));
                proj.hurtMarked = true;
                level.sendParticles(AvatarParticles.AIR.get(), proj.getX(), proj.getY(), proj.getZ(), 5, 0.15, 0.15, 0.15, 0.05);
            }
        }

        // Deflect mod bending attacks
        List<EntityOffensive> offensives = level.getEntitiesOfClass(
                EntityOffensive.class,
                player.getBoundingBox().inflate(SPHERE_PROJECTILE_RADIUS),
                off -> off.isAlive() && !player.equals(off.getOwner())
                        && off.position().distanceToSqr(sphereCenter) <= SPHERE_PROJECTILE_RADIUS * SPHERE_PROJECTILE_RADIUS
        );
        for (EntityOffensive off : offensives) {
            Vec3 away = off.position().subtract(sphereCenter);
            Vec3 dir = away.lengthSqr() > 1.0E-4 ? away.normalize() : player.getLookAngle();
            if (off.isRedirectable() && away.lengthSqr() >= 1.96) {
                off.setOwner(player);
                off.setVelocity(dir.scale(1.4));
                off.hurtMarked = true;
                level.sendParticles(AvatarParticles.AIR.get(), off.getX(), off.getY(), off.getZ(), 6, 0.2, 0.2, 0.2, 0.06);
            } else {
                off.discard();
                level.sendParticles(ParticleTypes.SPLASH, off.getX(), off.getY(), off.getZ(), 8, 0.2, 0.2, 0.2, 0.06);
            }
        }

        // Close barrier push
        List<LivingEntity> closeTargets = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(SPHERE_ENEMY_RADIUS),
                target -> isValidTarget(player, target, session.uncontrolled())
                        && target.position().distanceToSqr(player.position()) <= SPHERE_ENEMY_RADIUS * SPHERE_ENEMY_RADIUS
        );
        for (LivingEntity target : closeTargets) {
            Vec3 away = target.position().subtract(player.position());
            Vec3 dir = away.lengthSqr() > 1.0E-4 ? away.normalize() : player.getLookAngle();
            target.setDeltaMovement(dir.x * 0.42, Math.max(target.getDeltaMovement().y, 0.14), dir.z * 0.42);
            target.hurtMarked = true;
        }

        // Elemental auto-attack storm (rapid, 18-block ranged & lethal in Uncontrolled Berserk mode)
        int pulseInterval = session.uncontrolled() ? 15 : 40;
        double pulseRadius = session.uncontrolled() ? BERSERK_PULSE_RADIUS : CONTROLLED_PULSE_RADIUS;
        if (dur > 0 && dur % pulseInterval == 0) {
            List<LivingEntity> pulseTargets = level.getEntitiesOfClass(
                    LivingEntity.class,
                    player.getBoundingBox().inflate(pulseRadius),
                    target -> isValidTarget(player, target, session.uncontrolled())
                            && target.position().distanceToSqr(player.position()) <= pulseRadius * pulseRadius
            );
            pulseTargets.sort((a, b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)));
            if (!pulseTargets.isEmpty()) {
                for (int i = 0; i < 20; i++) {
                    double ang = (i / 20.0) * Math.PI * 2.0;
                    double px = player.getX() + Math.cos(ang) * 2.6;
                    double pz = player.getZ() + Math.sin(ang) * 2.6;
                    level.sendParticles(AvatarParticles.AIR.get(), px, player.getY() + 1.0, pz, 1, Math.cos(ang) * 0.3, 0.04, Math.sin(ang) * 0.3, 0.16);
                    if (session.uncontrolled()) {
                        level.sendParticles(AvatarParticles.FIRE.get(), px, player.getY() + 0.9, pz, 2, 0.14, 0.14, 0.14, 0.06);
                    }
                }
                level.playSound(null, player.blockPosition(), session.uncontrolled() ? SoundEvents.LIGHTNING_BOLT_IMPACT : SoundEvents.PLAYER_ATTACK_SWEEP,
                        SoundSource.PLAYERS, 0.85F, session.uncontrolled() ? 1.25F : 1.35F);

                int hitCount = 0;
                for (LivingEntity target : pulseTargets) {
                    if (hitCount++ >= 5) {
                        break;
                    }
                    Vec3 away = target.position().subtract(player.position());
                    double dist = Math.sqrt(away.lengthSqr());
                    Vec3 dir = dist > 1.0E-4 ? away.scale(1.0 / dist) : player.getLookAngle();
                    target.setDeltaMovement(dir.x * (session.uncontrolled() ? 1.35 : 0.78), Math.max(target.getDeltaMovement().y, session.uncontrolled() ? 0.36 : 0.26), dir.z * (session.uncontrolled() ? 1.35 : 0.78));
                    target.hurtMarked = true;
                    target.hurt(level.damageSources().indirectMagic(player, player), session.uncontrolled() ? 7.0F : 2.5F);
                    if (session.uncontrolled()) {
                        target.igniteForSeconds(2);
                        // Visible elemental lightning/fire strike beam from Avatar to target
                        Vec3 start = player.position().add(0.0, 1.2, 0.0);
                        Vec3 end = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
                        int steps = Math.max(6, (int) (start.distanceTo(end) * 2.2));
                        for (int st = 1; st <= steps; st++) {
                            Vec3 pt = start.lerp(end, st / (double) steps);
                            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 2, 0.12, 0.12, 0.12, 0.02);
                            if (st % 2 == 0) {
                                level.sendParticles(AvatarParticles.FIRE.get(), pt.x, pt.y, pt.z, 1, 0.08, 0.08, 0.08, 0.02);
                            }
                        }
                        level.sendParticles(ParticleTypes.FLASH, end.x, end.y, end.z, 1, 0.0, 0.0, 0.0, 0.0);
                    } else {
                        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 6, 0.2, 0.25, 0.2, 0.08);
                    }
                }
            }
        }
        return false;
    }

    private static boolean isValidTarget(ServerPlayer player, LivingEntity target, boolean berserk) {
        if (target == null || !target.isAlive() || target == player || target.isSpectator()) {
            return false;
        }
        if (target instanceof Player other && (other.isCreative() || other.isSpectator())) {
            return false;
        }
        // Always protect the player's own tamed companions
        if (target instanceof OwnableEntity ownable && player.getUUID().equals(ownable.getOwnerUUID())) {
            return false;
        }
        if (berserk) {
            return true;
        }
        return !player.isAlliedTo(target);
    }

    private static boolean isBossEntity(Entity entity) {
        return entity instanceof EntityAzula || entity instanceof EntityHama || entity instanceof EntityCombustionMan;
    }

    private static boolean isAnyCelestialEventActive(Level level) {
        return WorldCelestialEvents.isFullMoon(level)
                || WorldCelestialEvents.isSozinsComet(level)
                || WorldCelestialEvents.isSolarEclipse(level)
                || WorldCelestialEvents.isLunarEclipse(level);
    }

    // -------------------------------------------------------------------------
    // Persistent Cooldown, Burnout & Calm Stress Decay (every 1s)
    // -------------------------------------------------------------------------
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        MiscData misc = data.getMiscData();
        boolean dirty = false;

        int cd = misc.getAvatarStateCooldownTicks();
        if (cd > 0) {
            misc.setAvatarStateCooldownTicksSilent(Math.max(0, cd - 20));
            dirty = true;
        }

        int burnout = misc.getAvatarBurnoutTicks();
        if (burnout > 0) {
            int nextBurnout = Math.max(0, burnout - 20);
            misc.setAvatarBurnoutTicksSilent(nextBurnout);
            // Chi regeneration penalty during burnout (-50% severe / -25% mild)
            float pen = misc.getAvatarBurnoutSeverity() >= 2 ? 0.50F : 0.25F;
            float maxChi = data.chi().getMaxChi();
            if (data.chi().getAvailableChi() < maxChi) {
                data.chi().changeAvailableChi(-0.15F * pen);
            }
            if (nextBurnout == 0) {
                misc.setAvatarBurnoutSeveritySilent(0);
                removeBurnoutModifier(player);
                player.displayClientMessage(Component.translatable("avatar.state.burnout_recovered"), true);
                dirty = true;
            }
        }

        // Calm out-of-combat stress decay (-1% every 12 seconds)
        if (!ACTIVE.containsKey(player.getUUID()) && misc.getAvatarStress() > 0.0F) {
            long now = player.serverLevel().getGameTime();
            long lastCombat = LAST_COMBAT_TICK.getOrDefault(player.getUUID(), 0L);
            if (now - lastCombat > COMBAT_TIMEOUT_TICKS && (player.tickCount % CALM_DECAY_INTERVAL_TICKS == 0)) {
                addStress(player, data, -1.0F, false);
            }
        }

        if (dirty) {
            misc.markDirty();
            syncMiscData(player, data);
        }
    }

    @SubscribeEvent
    public static void onPlayerWakeUp(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        MiscData misc = data.getMiscData();
        // Sleeping eases stress by -40% and accelerates cooldown/burnout recovery
        if (misc.getAvatarStress() > 0.0F) {
            addStress(player, data, -40.0F, true);
        }
        if (misc.getAvatarStateCooldownTicks() > 0) {
            misc.setAvatarStateCooldownTicksSilent(Math.max(0, misc.getAvatarStateCooldownTicks() - 3600)); // -3 min
        }
        if (misc.getAvatarBurnoutTicks() > 0) {
            int next = Math.max(0, misc.getAvatarBurnoutTicks() - 1200); // -1 min
            misc.setAvatarBurnoutTicksSilent(next);
            if (next == 0) {
                misc.setAvatarBurnoutSeveritySilent(0);
                removeBurnoutModifier(player);
            }
        }
        misc.markDirty();
        syncMiscData(player, data);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        MiscData misc = data.getMiscData();
        if (misc.getAvatarBurnoutTicks() > 0) {
            applyBurnoutModifier(player, Math.max(1, misc.getAvatarBurnoutSeverity()));
        } else {
            removeBurnoutModifier(player);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        // x2.5 damage in Berserk Avatar State, x2.0 in Controlled Avatar State
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            StateSession sess = ACTIVE.get(attacker.getUUID());
            if (sess != null) {
                event.setAmount(event.getAmount() * (sess.uncontrolled() ? 2.5F : 2.0F));
            }
        }
    }

    @SubscribeEvent
    public static void onPostDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        if (player.isCreative() || ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data == null || !meetsFirstAwakeningPrerequisite(data)) {
            return;
        }

        long now = player.serverLevel().getGameTime();
        LAST_COMBAT_TICK.put(player.getUUID(), now);

        MiscData misc = data.getMiscData();
        Entity attacker = event.getSource().getEntity();
        boolean bossHit = isBossEntity(attacker);
        boolean benderOrCelestial = attacker instanceof EntityBender || isAnyCelestialEventActive(player.level());

        // Add stress with internal cooldown so mob swarms don't spike instantaneously
        Long lastHit = LAST_STRESS_HIT_TICK.get(player.getUUID());
        if (lastHit == null || now - lastHit >= STRESS_DAMAGE_COOLDOWN_TICKS) {
            LAST_STRESS_HIT_TICK.put(player.getUUID(), now);
            float gain = bossHit ? 28.0F : (benderOrCelestial ? 8.0F : 2.0F);
            addStress(player, data, gain, false);
        }

        // One-time +15% stress spike when dropping below 25% HP in combat
        if (player.getHealth() < player.getMaxHealth() * 0.25F) {
            Long lastLow = LAST_LOW_HP_STRESS_TICK.get(player.getUUID());
            if (lastLow == null || now - lastLow >= LOW_HP_STRESS_COOLDOWN_TICKS) {
                LAST_LOW_HP_STRESS_TICK.put(player.getUUID(), now);
                addStress(player, data, 15.0F, false);
            }
        }

        // Trigger check (never while on cooldown or in burnout)
        if (misc.getAvatarStateCooldownTicks() > 0 || misc.getAvatarBurnoutTicks() > 0) {
            return;
        }

        boolean criticalHp = player.getHealth() < player.getMaxHealth() * 0.20F;
        boolean canonicalBossDrama = bossHit && isAnyCelestialEventActive(player.level()) && misc.getAvatarStress() >= 20.0F;
        boolean gradualPressure = misc.getAvatarStress() >= 100.0F && criticalHp;
        boolean repeatUncontrolled = misc.getAvatarStateLevel() >= LEVEL_UNCONTROLLED
                && misc.getAvatarStress() >= 70.0F && criticalHp;

        if (canonicalBossDrama || gradualPressure || repeatUncontrolled) {
            if (misc.getAvatarStateLevel() == LEVEL_LOCKED) {
                misc.setAvatarStateLevel(LEVEL_UNCONTROLLED);
                player.sendSystemMessage(Component.translatable("avatar.state.first_awakening"));
            }
            activate(player, data, true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();

        // 1. Dying during active Avatar State: NOT a free totem -> severe 60m lockout
        if (victim instanceof ServerPlayer player && ACTIVE.containsKey(player.getUUID())) {
            BendingData data = BendingData.get(player);
            deactivate(player, data, true);
            if (data != null) {
                MiscData misc = data.getMiscData();
                misc.setAvatarStateCooldownTicksSilent(DEATH_PENALTY_TICKS);
                misc.setAvatarBurnoutTicksSilent(UNCONTROLLED_BURNOUT_TICKS);
                misc.setAvatarBurnoutSeveritySilent(2);
                misc.setAvatarStressSilent(0.0F);
                misc.setPendingDeathCutscene(true);
                misc.markDirty();

                if (ConfigSkills.isHardcoreCanonUnlock()) {
                    int downgraded = 0;
                    for (Ability ab : Abilities.all()) {
                        AbilityData ad = data.getAbilityData(ab.getName());
                        if (!ad.isLocked() && ad.getLevel() > 0) {
                            ad.setLevel(ad.getLevel() - 1);
                            ad.setXp(0.0F);
                            if (++downgraded >= 3) {
                                break;
                            }
                        }
                    }
                }
                syncData(player, data);
            }
            player.sendSystemMessage(Component.translatable("avatar.state.death_penalty"));
            return;
        }

        // 2. Dying outside Avatar State resets stress to 0 (does NOT clear cooldown/burnout)
        if (victim instanceof ServerPlayer player) {
            BendingData data = BendingData.get(player);
            if (data != null && data.getMiscData().getAvatarStress() > 0.0F) {
                data.getMiscData().setAvatarStressSilent(0.0F);
                data.getMiscData().markDirty();
                syncMiscData(player, data);
            }
            return;
        }

        // 3. Emotional break: tamed companion dies within 24 blocks of its owner
        if (victim instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null && victim.level() instanceof ServerLevel sl) {
            ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(ownable.getOwnerUUID());
            if (owner != null && owner.isAlive() && !owner.isCreative() && owner.distanceToSqr(victim) <= 24.0 * 24.0) {
                BendingData data = BendingData.get(owner);
                if (data != null && meetsFirstAwakeningPrerequisite(data) && !ACTIVE.containsKey(owner.getUUID())) {
                    MiscData misc = data.getMiscData();
                    addStress(owner, data, 85.0F, true);
                    if (misc.getAvatarStateCooldownTicks() <= 0 && misc.getAvatarBurnoutTicks() <= 0) {
                        if (misc.getAvatarStateLevel() == LEVEL_LOCKED) {
                            misc.setAvatarStateLevel(LEVEL_UNCONTROLLED);
                            owner.sendSystemMessage(Component.translatable("avatar.state.first_awakening"));
                        }
                        activate(owner, data, true);
                    }
                }
            }
        }

        // 4. Boss defeated without Uncontrolled rage -> trial credit for Level 1 -> Level 2
        if (isBossEntity(victim) && event.getSource().getEntity() instanceof ServerPlayer killer) {
            if (!ACTIVE.containsKey(killer.getUUID())) {
                BendingData data = BendingData.get(killer);
                if (data != null && !data.getMiscData().isAvatarBossDefeatedNoRage()) {
                    data.getMiscData().setAvatarBossDefeatedNoRage(true);
                    tryPromoteToControlled(killer, data);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ACTIVE.containsKey(player.getUUID())) {
            deactivate(player, BendingData.get(player), false);
        }
    }

    private static void syncData(ServerPlayer player, BendingData data) {
        var dirty = data.consumeDirtyCategories();
        if (!dirty.isEmpty()) {
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.of(player.getUUID(), data, dirty));
        }
    }

    private static void syncMiscData(ServerPlayer player, BendingData data) {
        var dirty = data.consumeDirtyCategories();
        dirty.add(DataCategory.MISC_DATA);
        AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.of(player.getUUID(), data, dirty));
    }
}
