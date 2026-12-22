package com.crowsofwar.avatar.bending.bending.energy;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.blood.BloodDrainHandler;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.entity.mob.EntityHumanBender;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

/**
 * Canonical Energybending Spirit/Beam Clash mini-duel (2-4 seconds):
 * - Visually connects caster and target with a tug-of-war energy beam transitioning between
 *   pure blue/white-gold energy (caster) and crimson-orange dark energy (target).
 * - Caster pushes the clash forward by pressing LMB / swinging or re-triggering Spirit Seal,
 *   scaled by Chi, HP, BattlePerformanceScore, and Avatar State.
 * - Victory: blue/white-gold energy engulfs the target, sealing their bending
 *   (25-30s on EntityHumanBender, 10-15s on Player).
 * - Defeat / Interruption: crimson energy backlash explosion, knockback, and Chi/HP loss.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class SpiritClashHandler {
    private static final double MAX_CLASH_RANGE = 18.0;
    private static final int CLASH_MAX_TICKS = 90; // 4.5 seconds

    private static final DustParticleOptions PURE_BLUE = new DustParticleOptions(new Vector3f(0.22F, 0.85F, 1.0F), 1.4F);
    private static final DustParticleOptions PURE_GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.94F, 0.62F), 1.35F);
    private static final DustParticleOptions DARK_CRIMSON = new DustParticleOptions(new Vector3f(0.95F, 0.14F, 0.16F), 1.4F);
    private static final DustParticleOptions DARK_ORANGE = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.08F), 1.35F);

    private static final class ClashState {
        final ServerLevel level;
        final UUID casterId;
        final UUID targetId;
        final int abilityLevel;
        final int sealDurationTicks;
        final boolean permanent;
        float progress;
        int ticksElapsed;
        int lastSwingTick;

        ClashState(ServerLevel level, UUID casterId, UUID targetId, int abilityLevel, int sealDurationTicks, boolean permanent) {
            this.level = level;
            this.casterId = casterId;
            this.targetId = targetId;
            this.abilityLevel = abilityLevel;
            this.sealDurationTicks = sealDurationTicks;
            this.permanent = permanent;
            this.progress = 0.42F;
            this.ticksElapsed = 0;
            this.lastSwingTick = -10;
        }
    }

    private static final Map<UUID, ClashState> ACTIVE_CLASHES = new ConcurrentHashMap<>();

    private SpiritClashHandler() {
    }

    public static boolean isInClash(LivingEntity entity) {
        return entity != null && ACTIVE_CLASHES.containsKey(entity.getUUID());
    }

    public static void startClash(ServerLevel level, LivingEntity caster, LivingEntity target, int abilityLevel) {
        if (caster == null || target == null) {
            return;
        }
        if (ACTIVE_CLASHES.containsKey(caster.getUUID())) {
            pushClash(caster);
            return;
        }

        // Mobs & bosses: permanent seal; Players: 1 minute (1200 ticks)
        boolean permanent = !(target instanceof Player);
        int sealDuration = permanent ? -1 : 1200;

        ClashState state = new ClashState(level, caster.getUUID(), target.getUUID(), abilityLevel, sealDuration, permanent);
        ACTIVE_CLASHES.put(caster.getUUID(), state);

        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 4, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 4, false, false));

        Vec3 mid = caster.getEyePosition().lerp(target.getEyePosition(), 0.5);
        level.sendParticles(ParticleTypes.FLASH, mid.x, mid.y, mid.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.15F);
        level.playSound(null, target.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.9F, 0.75F);

        if (caster instanceof Player player) {
            player.displayClientMessage(Component.translatable("avatar.ability.spirit_seal.clash_start", target.getDisplayName()), true);
        }
        if (target instanceof Player targetPlayer) {
            targetPlayer.displayClientMessage(Component.translatable("avatar.ability.spirit_seal.clash_target", caster.getDisplayName()), true);
        }
    }

    /**
     * Pushes the caster's pure energy forward during an active clash, scaled by Chi, HP,
     * BattlePerformanceScore, and Avatar State.
     */
    public static void pushClash(LivingEntity caster) {
        if (caster == null) {
            return;
        }
        ClashState state = ACTIVE_CLASHES.get(caster.getUUID());
        if (state == null) {
            return;
        }
        float chiFactor = 1.0F;
        float perfFactor = 1.0F;
        BendingData data = BendingData.getFromEntity(caster);
        if (data != null) {
            float maxChi = Math.max(1.0F, data.chi().getMaxChi());
            float chiRatio = Mth.clamp(data.chi().getAvailableChi() / maxChi, 0.0F, 1.0F);
            chiFactor = 0.75F + 0.50F * chiRatio;
            float perfRatio = Mth.clamp((float) data.getPerformance().getScore() / 100.0F, 0.0F, 1.0F);
            perfFactor = 0.90F + 0.30F * perfRatio;
            if (!(caster instanceof Player p && p.isCreative())) {
                data.chi().consumeChi(0.5F);
            }
        }
        float hpRatio = Mth.clamp(caster.getHealth() / Math.max(1.0F, caster.getMaxHealth()), 0.1F, 1.0F);
        float hpFactor = 0.80F + 0.40F * hpRatio;
        float avatarBonus = (caster instanceof Player p && AvatarStateHandler.isInAvatarState(p)) ? 1.35F : 1.0F;

        float push = 0.068F * chiFactor * hpFactor * perfFactor * avatarBonus;
        state.progress = Mth.clamp(state.progress + push, 0.0F, 1.0F);
        state.lastSwingTick = state.ticksElapsed;

        state.level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.55F, 1.1F + state.progress * 0.5F);
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && ACTIVE_CLASHES.containsKey(player.getUUID())) {
            event.setCanceled(true);
            pushClash(player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_CLASHES.isEmpty()) {
            return;
        }
        List<UUID> keys = new ArrayList<>(ACTIVE_CLASHES.keySet());
        for (UUID casterId : keys) {
            ClashState state = ACTIVE_CLASHES.get(casterId);
            if (state == null) {
                continue;
            }
            tickClash(state);
        }
    }

    private static void tickClash(ClashState state) {
        ServerLevel level = state.level;
        Entity casterEntity = level.getEntity(state.casterId);
        Entity targetEntity = level.getEntity(state.targetId);

        if (!(casterEntity instanceof LivingEntity caster) || !caster.isAlive()
                || !(targetEntity instanceof LivingEntity target) || !target.isAlive()
                || caster.level() != target.level()
                || caster.distanceToSqr(target) > MAX_CLASH_RANGE * MAX_CLASH_RANGE) {
            resolveDefeat(state, casterEntity instanceof LivingEntity l ? l : null,
                    targetEntity instanceof LivingEntity t ? t : null, true);
            return;
        }

        state.ticksElapsed++;

        // Detect LMB swings automatically on the server (must actively click to win)
        if (caster.swinging && caster.swingTime == 1 && state.ticksElapsed - state.lastSwingTick >= 2) {
            pushClash(caster);
        }

        // Check Chi depletion (non-creative)
        BendingData casterData = BendingData.getFromEntity(caster);
        if (casterData != null && !(caster instanceof Player p && p.isCreative())) {
            if (!casterData.chi().consumeChi(0.08F)) {
                resolveDefeat(state, caster, target, true);
                return;
            }
        }

        // Stronger enemy resistance (harder to out-click, but winnable with fast clicks)
        float targetHpRatio = Mth.clamp(target.getHealth() / Math.max(1.0F, target.getMaxHealth()), 0.25F, 1.0F);
        float baseResistance = (target instanceof Player) ? 0.0215F : (target.getMaxHealth() >= 100.0F ? 0.0235F : 0.0195F);
        float enemyPush = baseResistance * (0.80F + 0.30F * targetHpRatio);
        // Target player can also fight back by swinging LMB!
        if (target instanceof Player && target.swinging && target.swingTime == 1) {
            enemyPush += 0.060F;
        }
        state.progress = Mth.clamp(state.progress - enemyPush, 0.0F, 1.0F);

        // Root both combatants briefly during the clash
        if (state.ticksElapsed % 8 == 0) {
            caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 4, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 14, 4, false, false));
        }

        // Render tug-of-war energy beam particles
        spawnClashBeamParticles(level, caster, target, state.progress, state.ticksElapsed);

        // Action-bar progress bar every 3 ticks
        if (state.ticksElapsed % 3 == 0) {
            Component bar = buildProgressBar(state.progress);
            if (caster instanceof ServerPlayer sp) {
                sp.displayClientMessage(bar, true);
            }
            if (target instanceof ServerPlayer tp) {
                tp.displayClientMessage(bar, true);
            }
        }

        // Ambient clash crackle
        if (state.ticksElapsed % 10 == 0) {
            Vec3 nexus = caster.getEyePosition().lerp(target.getEyePosition(), state.progress);
            level.playSound(null, nexus.x, nexus.y, nexus.z, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 0.7F, 0.8F + state.progress * 0.6F);
        }

        // Check win / lose conditions
        if (state.progress >= 1.0F) {
            resolveVictory(state, caster, target);
        } else if (state.progress <= 0.0F) {
            resolveDefeat(state, caster, target, false);
        } else if (state.ticksElapsed >= CLASH_MAX_TICKS) {
            if (state.progress >= 0.52F) {
                resolveVictory(state, caster, target);
            } else {
                resolveDefeat(state, caster, target, false);
            }
        }
    }

    private static void spawnClashBeamParticles(ServerLevel level, LivingEntity caster, LivingEntity target, float progress, int tick) {
        Vec3 start = caster.getEyePosition().add(0.0, -0.25, 0.0);
        Vec3 end = target.getEyePosition().add(0.0, -0.25, 0.0);
        Vec3 nexus = start.lerp(end, progress);

        // Caster side: Pure blue & white-gold energy beam
        int blueSteps = Math.max(3, Math.round(16 * progress));
        for (int i = 1; i <= blueSteps; i++) {
            double t = (double) i / blueSteps;
            Vec3 p = start.lerp(nexus, t);
            DustParticleOptions opt = ((i + tick) % 2 == 0) ? PURE_BLUE : PURE_GOLD;
            level.sendParticles(opt, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.0);
        }

        // Target side: Dark crimson & orange energy beam
        int redSteps = Math.max(3, Math.round(16 * (1.0F - progress)));
        for (int i = 1; i <= redSteps; i++) {
            double t = (double) i / redSteps;
            Vec3 p = nexus.lerp(end, t);
            DustParticleOptions opt = ((i + tick) % 2 == 0) ? DARK_CRIMSON : DARK_ORANGE;
            level.sendParticles(opt, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.0);
        }

        // Collision nexus starburst
        level.sendParticles(PURE_GOLD, nexus.x, nexus.y, nexus.z, 3, 0.16, 0.16, 0.16, 0.04);
        level.sendParticles(DARK_CRIMSON, nexus.x, nexus.y, nexus.z, 3, 0.16, 0.16, 0.16, 0.04);
        if (tick % 3 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, nexus.x, nexus.y, nexus.z, 2, 0.12, 0.12, 0.12, 0.05);
            level.sendParticles(ParticleTypes.FLAME, nexus.x, nexus.y, nexus.z, 2, 0.12, 0.12, 0.12, 0.05);
        }
        if (tick % 12 == 0) {
            level.sendParticles(ParticleTypes.FLASH, nexus.x, nexus.y, nexus.z, 1, 0.0, 0.0, 0.0, 0.0);
        }

        // Canonical Energybending vertical sky-beams rising from caster (cyan/white) and target (gold/orange)
        double casterTopY = caster.getEyeY();
        double targetTopY = target.getEyeY();
        for (int h = 0; h < 18; h++) {
            double dy = h * 0.85;
            DustParticleOptions cOpt = (h % 2 == 0) ? PURE_BLUE : PURE_GOLD;
            DustParticleOptions tOpt = (h % 2 == 0) ? DARK_ORANGE : PURE_GOLD;
            level.sendParticles(cOpt, caster.getX(), casterTopY + dy, caster.getZ(), 1, 0.08, 0.05, 0.08, 0.0);
            level.sendParticles(tOpt, target.getX(), targetTopY + dy, target.getZ(), 1, 0.08, 0.05, 0.08, 0.0);
        }
    }

    private static Component buildProgressBar(float progress) {
        int total = 12;
        int filled = Mth.clamp(Math.round(progress * total), 0, total);
        StringBuilder sb = new StringBuilder();
        sb.append("§b");
        for (int i = 0; i < filled; i++) {
            sb.append("█");
        }
        sb.append("§e✦§c");
        for (int i = filled; i < total; i++) {
            sb.append("█");
        }
        int pct = Math.round(progress * 100.0F);
        sb.append(" §f").append(pct).append("%");
        return Component.literal(sb.toString());
    }

    private static void resolveVictory(ClashState state, LivingEntity caster, LivingEntity target) {
        ACTIVE_CLASHES.remove(state.casterId);
        ServerLevel level = state.level;

        if (state.permanent) {
            BloodDrainHandler.silencePermanently(target);
        } else {
            BloodDrainHandler.silenceBender(target, state.sealDurationTicks);
        }
        int effectDur = state.permanent ? 200 : state.sealDurationTicks;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, effectDur, 1, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, effectDur, 0, false, false));
        if (target instanceof Mob mob) {
            mob.setTarget(null);
        }

        // Pure blue/white-gold wave engulfs target
        Vec3 start = caster.getEyePosition().add(0.0, -0.25, 0.0);
        Vec3 end = target.getEyePosition().add(0.0, -0.25, 0.0);
        for (int i = 0; i <= 18; i++) {
            Vec3 p = start.lerp(end, i / 18.0);
            level.sendParticles(i % 2 == 0 ? PURE_BLUE : PURE_GOLD, p.x, p.y, p.z, 3, 0.08, 0.08, 0.08, 0.02);
        }
        for (int i = 0; i < 24; i++) {
            double ang = (i / 24.0) * Math.PI * 2.0;
            level.sendParticles(i % 2 == 0 ? PURE_GOLD : PURE_BLUE,
                    target.getX() + Math.cos(ang) * 1.25, target.getY() + 1.0, target.getZ() + Math.sin(ang) * 1.25,
                    2, 0.05, 0.35, 0.05, 0.03);
        }
        level.sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + 1.1, target.getZ(), 2, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(), 28, 0.6, 0.8, 0.6, 0.10);

        level.playSound(null, target.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.75F, 1.25F);
        level.playSound(null, target.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.15F, 0.9F);

        int seconds = state.permanent ? 0 : Math.round(state.sealDurationTicks / 20.0F);
        if (caster instanceof Player player) {
            if (state.permanent) {
                player.displayClientMessage(Component.translatable("avatar.ability.spirit_seal.clash_win_permanent", target.getDisplayName()), true);
            } else {
                player.displayClientMessage(Component.translatable("avatar.ability.spirit_seal.clash_win", target.getDisplayName(), seconds), true);
            }
        }
        if (target instanceof Player targetPlayer) {
            targetPlayer.displayClientMessage(Component.translatable("avatar.ability.spirit_seal.sealed", seconds), true);
        }
    }

    private static void resolveDefeat(ClashState state, LivingEntity caster, LivingEntity target, boolean interrupted) {
        ACTIVE_CLASHES.remove(state.casterId);
        ServerLevel level = state.level;
        if (caster == null || !caster.isAlive()) {
            return;
        }

        // Crimson-orange backlash explosion, knockback, and heavy Chi + HP loss
        level.sendParticles(ParticleTypes.EXPLOSION, caster.getX(), caster.getY() + 1.0, caster.getZ(), 2, 0.3, 0.3, 0.3, 0.0);
        level.sendParticles(DARK_CRIMSON, caster.getX(), caster.getY() + 1.0, caster.getZ(), 24, 0.55, 0.55, 0.55, 0.08);
        level.sendParticles(DARK_ORANGE, caster.getX(), caster.getY() + 1.0, caster.getZ(), 18, 0.5, 0.5, 0.5, 0.08);
        level.playSound(null, caster.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 0.85F);

        if (target != null) {
            Vec3 away = caster.position().subtract(target.position());
            if (away.lengthSqr() > 1.0E-4) {
                Vec3 dir = away.normalize();
                caster.push(dir.x * 1.15, 0.45, dir.z * 1.15);
                caster.hurtMarked = true;
            }
        }

        BendingData data = BendingData.getFromEntity(caster);
        if (data != null && !(caster instanceof Player p && p.isCreative())) {
            data.chi().consumeChi(data.chi().getAvailableChi() * 0.40F);
        }
        caster.hurt(level.damageSources().magic(), interrupted ? 4.0F : 6.0F);

        if (caster instanceof Player player) {
            String key = interrupted ? "avatar.ability.spirit_seal.clash_broken" : "avatar.ability.spirit_seal.clash_lose";
            player.displayClientMessage(Component.translatable(key), true);
        }
    }
}
