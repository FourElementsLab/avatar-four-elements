package com.crowsofwar.avatar.bending.bending.blood;

import com.crowsofwar.avatar.entity.ControlPoint;
import com.crowsofwar.avatar.entity.EntityArc;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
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

public class BloodPuppetHandler extends TickHandler {
    private static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(new Vector3f(0.75F, 0.04F, 0.08F), 1.35F);

    private record PuppetSession(UUID targetId, ControlPoint controlPoint, int maxTicks) {
    }

    private static final Map<UUID, PuppetSession> SESSIONS = new ConcurrentHashMap<>();

    public BloodPuppetHandler(int id) {
        super(id);
    }

    public static void grabTarget(LivingEntity bender, LivingEntity target, int maxTicks) {
        Vec3 holdPos = bender.getEyePosition().add(bender.getLookAngle().scale(4.5));
        EntityArc dummyArc = AvatarEntities.WATER_ARC.get().create(bender.level());
        if (dummyArc == null) return;
        ControlPoint cp = new ControlPoint(dummyArc, 0.8F, holdPos.x, holdPos.y, holdPos.z);
        SESSIONS.put(bender.getUUID(), new PuppetSession(target.getUUID(), cp, maxTicks));
    }

    public static boolean throwHeldTarget(LivingEntity bender, BendingData data) {
        PuppetSession session = SESSIONS.remove(bender.getUUID());
        if (session == null || !(bender.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        Entity entity = serverLevel.getEntity(session.targetId());
        if (entity instanceof LivingEntity target && target.isAlive()) {
            Vec3 look = bender.getLookAngle().normalize();
            Vec3 throwVel = new Vec3(look.x * 2.1, Math.max(0.45, look.y * 2.1 + 0.35), look.z * 2.1);
            target.setDeltaMovement(throwVel);
            target.hurtMarked = true;
            DamageUtils.attackEntity(bender, target, AvatarDamageSource.causeWaterDamage(serverLevel, bender, bender), 5.0F, 15, "blood_puppet", 3.0F);
            serverLevel.sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            serverLevel.sendParticles(BLOOD_DUST, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 18, 0.4, 0.5, 0.4, 0.08);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.0F, 0.75F);
        }
        if (data != null) {
            data.removeTickHandler(TickHandlerController.BLOOD_PUPPET_HANDLER);
            data.removeStatusControl(StatusControlController.BLOOD_PUPPET_THROW);
        }
        return true;
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity bender = ctx.getBenderEntity();
        if (bender == null || !bender.isAlive() || !(bender.level() instanceof ServerLevel serverLevel)) {
            return true;
        }
        PuppetSession session = SESSIONS.get(bender.getUUID());
        if (session == null) {
            ctx.getData().removeStatusControl(StatusControlController.BLOOD_PUPPET_THROW);
            return true;
        }
        Entity ent = serverLevel.getEntity(session.targetId());
        int dur = ctx.getData().getTickHandlerDuration(this);
        boolean free = bender instanceof Player p && p.isCreative();
        if (!(ent instanceof LivingEntity target) || !target.isAlive() || dur >= session.maxTicks()
                || (!free && !ctx.getBender().consumeChi(0.12F))) {
            SESSIONS.remove(bender.getUUID());
            ctx.getData().removeStatusControl(StatusControlController.BLOOD_PUPPET_THROW);
            return true;
        }

        Vec3 desired = bender.getEyePosition().add(bender.getLookAngle().scale(4.5));
        session.controlPoint().setPosition(desired);
        session.controlPoint().onUpdate();

        Vec3 targetCenter = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
        Vec3 diff = session.controlPoint().position().subtract(targetCenter);
        Vec3 vel = diff.scale(0.35);
        if (vel.lengthSqr() > 1.2 * 1.2) {
            vel = vel.normalize().scale(1.2);
        }
        target.setDeltaMovement(vel);
        target.hurtMarked = true;
        target.fallDistance = 0.0F;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 5, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 15, 2, false, false));

        if (dur % 2 == 0) {
            serverLevel.sendParticles(BLOOD_DUST, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 4, 0.3, 0.4, 0.3, 0.02);
        }
        if (dur % 8 == 0) {
            serverLevel.sendParticles(AvatarParticles.ELECTRICITY.get(), target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 2, 0.25, 0.35, 0.25, 0.01);
        }
        return false;
    }
}
