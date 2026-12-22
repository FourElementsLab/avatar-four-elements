package com.crowsofwar.avatar.bending.bending.blood;

import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class BloodBurstHandler extends TickHandler {
    private static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(new Vector3f(0.80F, 0.05F, 0.10F), 1.4F);

    private record BurstSession(List<UUID> targetIds, int maxTicks) {
    }

    private static final Map<UUID, BurstSession> SESSIONS = new ConcurrentHashMap<>();

    public BloodBurstHandler(int id) {
        super(id);
    }

    public static void liftTargets(LivingEntity bender, List<LivingEntity> targets, int maxTicks) {
        List<UUID> ids = new ArrayList<>();
        int limit = Math.min(8, targets.size());
        for (int i = 0; i < limit; i++) {
            ids.add(targets.get(i).getUUID());
        }
        SESSIONS.put(bender.getUUID(), new BurstSession(ids, maxTicks));
    }

    public static boolean throwAllTargets(LivingEntity bender, BendingData data) {
        BurstSession session = SESSIONS.remove(bender.getUUID());
        if (session == null || !(bender.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        for (UUID id : session.targetIds()) {
            Entity ent = serverLevel.getEntity(id);
            if (ent instanceof LivingEntity target && target.isAlive()) {
                Vec3 away = target.position().subtract(bender.position());
                Vec3 horiz = new Vec3(away.x, 0.0, away.z);
                Vec3 dir = horiz.lengthSqr() > 1.0E-4 ? horiz.normalize() : bender.getLookAngle().normalize();
                target.setDeltaMovement(dir.x * 2.2, 0.65, dir.z * 2.2);
                target.hurtMarked = true;
                DamageUtils.attackEntity(bender, target, AvatarDamageSource.causeWaterDamage(serverLevel, bender, bender), 6.0F, 15, "blood_burst", 3.5F);
                serverLevel.sendParticles(BLOOD_DUST, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 16, 0.4, 0.4, 0.4, 0.08);
            }
        }
        serverLevel.sendParticles(ParticleTypes.FLASH, bender.getX(), bender.getY() + 1.0, bender.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        serverLevel.playSound(null, bender.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.9F, 1.35F);

        if (data != null) {
            data.removeTickHandler(TickHandlerController.BLOOD_BURST_HANDLER);
            data.removeStatusControl(StatusControlController.BLOOD_BURST_THROW);
        }
        return true;
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity bender = ctx.getBenderEntity();
        if (bender == null || !bender.isAlive() || !(bender.level() instanceof ServerLevel serverLevel)) {
            return true;
        }
        BurstSession session = SESSIONS.get(bender.getUUID());
        if (session == null) {
            ctx.getData().removeStatusControl(StatusControlController.BLOOD_BURST_THROW);
            return true;
        }
        int dur = ctx.getData().getTickHandlerDuration(this);
        boolean free = bender instanceof Player p && p.isCreative();
        if (dur >= session.maxTicks() || (!free && !ctx.getBender().consumeChi(0.18F))) {
            SESSIONS.remove(bender.getUUID());
            ctx.getData().removeStatusControl(StatusControlController.BLOOD_BURST_THROW);
            return true;
        }

        int aliveCount = 0;
        double targetY = bender.getY() + 2.6;
        for (UUID id : session.targetIds()) {
            Entity ent = serverLevel.getEntity(id);
            if (ent instanceof LivingEntity target && target.isAlive()) {
                aliveCount++;
                double dy = (targetY - target.getY()) * 0.25;
                target.setDeltaMovement(0.0, Math.max(-0.3, Math.min(0.45, dy)), 0.0);
                target.hurtMarked = true;
                target.fallDistance = 0.0F;
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 4, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 15, 2, false, false));
                if (dur % 3 == 0) {
                    serverLevel.sendParticles(BLOOD_DUST, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 3, 0.25, 0.35, 0.25, 0.02);
                }
            }
        }
        if (aliveCount == 0) {
            SESSIONS.remove(bender.getUUID());
            ctx.getData().removeStatusControl(StatusControlController.BLOOD_BURST_THROW);
            return true;
        }
        return false;
    }
}
