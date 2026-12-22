package com.crowsofwar.avatar.world.explosions;

import com.crowsofwar.avatar.common.BattleScarHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public final class AvatarCombustionExplosion {
    private static final DustParticleOptions SONIC_RING_WHITE = new DustParticleOptions(new Vector3f(0.98F, 0.96F, 0.90F), 1.35F);
    private static final DustParticleOptions BEAM_CORE_GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.35F), 1.25F);
    private static final DustParticleOptions BLAST_CRIMSON = new DustParticleOptions(new Vector3f(0.95F, 0.24F, 0.05F), 1.75F);

    private AvatarCombustionExplosion() {
    }

    /**
     * Spawns the canonical Combustionbending third-eye forehead flash and supersonic sonic-ring beam
     * from the caster's forehead to the detonation target.
     */
    public static void spawnCombustionBeam(ServerLevel level, LivingEntity caster, Vec3 target) {
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 start = caster.getEyePosition().add(look.scale(1.25)).add(0.0, -0.15, 0.0);
        Vec3 delta = target.subtract(start);
        double dist = delta.length();
        if (dist < 0.2) {
            return;
        }
        Vec3 dir = delta.scale(1.0 / dist);

        // Build orthonormal basis (right, up) perpendicular to beam direction for sonic boom rings
        Vec3 worldUp = Math.abs(dir.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 right = dir.cross(worldUp).normalize();
        Vec3 up = right.cross(dir).normalize();

        FireColor fc = FireKarmaHandler.getFireColor(caster);
        DustParticleOptions beamOuter = new DustParticleOptions(FireKarmaHandler.getFireRgb(fc), 1.35F);

        // 1. Clean forward launch burst (no forehead flash)
        level.sendParticles(ParticleTypes.FLAME, start.x, start.y, start.z, 8, 0.14, 0.14, 0.14, 0.05);
        level.playSound(null, start.x, start.y, start.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.1F, 1.55F);
        level.playSound(null, start.x, start.y, start.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.85F, 1.8F);

        // 2. Beam core + periodic expanding sonic-boom pressure rings along the ray
        int steps = Math.max(8, (int) Math.min(64, dist * 2.4));
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 p = start.add(dir.scale(dist * t));
            level.sendParticles(BEAM_CORE_GOLD, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            level.sendParticles(beamOuter, p.x, p.y, p.z, 1, 0.06, 0.06, 0.06, 0.01);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.01);
            }
        }

        // 3. Canonical white supersonic shockwave rings every ~2.6 blocks along the beam
        for (double d = 1.6; d < dist - 0.6; d += 2.6) {
            Vec3 ringCenter = start.add(dir.scale(d));
            double ringRadius = 0.45 + Math.min(0.65, d * 0.045);
            int ringPts = 14;
            for (int k = 0; k < ringPts; k++) {
                double ang = (k / (double) ringPts) * Math.PI * 2.0;
                Vec3 offset = right.scale(Math.cos(ang) * ringRadius).add(up.scale(Math.sin(ang) * ringRadius));
                Vec3 rp = ringCenter.add(offset);
                level.sendParticles(SONIC_RING_WHITE, rp.x, rp.y, rp.z, 1, 0.01, 0.01, 0.01, 0.0);
            }
        }
    }

    /**
     * Spawns a dramatic fiery concussion shockwave & rising plume at the detonation center.
     */
    public static void spawnDetonationVfx(ServerLevel level, @Nullable Entity source, double x, double y, double z, float radius) {
        LivingEntity livingSource = source instanceof LivingEntity l ? l : null;
        FireColor fc = FireKarmaHandler.getFireColor(livingSource);
        DustParticleOptions outerFire = new DustParticleOptions(FireKarmaHandler.getFireRgb(fc), 1.85F);
        DustParticleOptions coreFire = new DustParticleOptions(FireKarmaHandler.getCoreRgb(fc), 1.45F);

        double r = Math.max(1.5, radius);

        // Blinding flash + explosion emitter
        level.sendParticles(ParticleTypes.FLASH, x, y + 0.5, z, 2, 0.15, 0.15, 0.15, 0.0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 0.5, z, 1, 0.0, 0.0, 0.0, 0.0);

        // Expanding double horizontal shockwave rings
        int ringPoints = 32;
        for (int i = 0; i < ringPoints; i++) {
            double ang = (i / (double) ringPoints) * Math.PI * 2.0;
            double cos = Math.cos(ang);
            double sin = Math.sin(ang);
            double rxOuter = x + cos * (r * 1.05);
            double rzOuter = z + sin * (r * 1.05);
            double rxInner = x + cos * (r * 0.58);
            double rzInner = z + sin * (r * 0.58);

            level.sendParticles(outerFire, rxOuter, y + 0.35, rzOuter, 1, 0.08, 0.1, 0.08, 0.04);
            level.sendParticles(SONIC_RING_WHITE, rxOuter, y + 0.55, rzOuter, 1, 0.06, 0.06, 0.06, 0.06);
            level.sendParticles(coreFire, rxInner, y + 0.45, rzInner, 1, 0.05, 0.08, 0.05, 0.03);
        }

        // Rising fiery plume & embers
        level.sendParticles(BLAST_CRIMSON, x, y + 1.0, z, 28, r * 0.45, r * 0.55, r * 0.45, 0.08);
        level.sendParticles(ParticleTypes.LAVA, x, y + 0.6, z, 18, r * 0.35, 0.4, r * 0.35, 0.18);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 1.4, z, 22, r * 0.4, r * 0.5, r * 0.4, 0.06);
        if (fc == FireColor.BLUE) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.8, z, 28, r * 0.4, r * 0.45, r * 0.4, 0.14);
        } else {
            level.sendParticles(AvatarParticles.FIRE.get(), x, y + 0.8, z, 30, r * 0.45, r * 0.45, r * 0.45, 0.14);
            level.sendParticles(AvatarParticles.BIG_FLAME.get(), x, y + 1.1, z, 14, r * 0.35, r * 0.4, r * 0.35, 0.08);
        }

        // Layered concussion audio
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.35F, 0.78F);
        level.playSound(null, x, y, z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.15F, 0.65F);

        // Temporary non-griefing scorch + crack battle scars around impact
        Vec3 impact = new Vec3(x, y, z);
        BattleScarHandler.applyScorchPatch(level, impact, r * 1.1, fc);
        BattleScarHandler.applyCrackPatch(level, impact, r * 1.0);
    }

    public static Explosion explode(
            Level level,
            @Nullable Entity source,
            double x,
            double y,
            double z,
            float radius,
            boolean fire,
            Level.ExplosionInteraction interaction
    ) {
        if (level instanceof ServerLevel serverLevel) {
            spawnDetonationVfx(serverLevel, source, x, y, z, radius);
        }
        DamageSource damageSource = AvatarDamageSource.causeCombustionDamage(level, source, source);
        return level.explode(source, damageSource, null, x, y, z, radius, fire, interaction);
    }
}
