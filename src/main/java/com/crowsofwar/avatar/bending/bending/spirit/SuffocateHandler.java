package com.crowsofwar.avatar.bending.bending.spirit;

import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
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

/**
 * TickHandler maintaining a vacuum sphere around the target's head:
 * immobilizes target, drains oxygen, and deals periodic damage.
 */
public class SuffocateHandler extends TickHandler {
    private record SuffocateSession(UUID targetId, int maxTicks) {
    }

    private static final Map<UUID, SuffocateSession> SESSIONS = new ConcurrentHashMap<>();

    public SuffocateHandler(int id) {
        super(id);
    }

    public static void startSuffocate(LivingEntity bender, LivingEntity target, int maxTicks) {
        SESSIONS.put(bender.getUUID(), new SuffocateSession(target.getUUID(), maxTicks));
    }

    @Override
    public boolean tick(BendingContext ctx) {
        LivingEntity bender = ctx.getBenderEntity();
        if (bender == null || !bender.isAlive() || !(bender.level() instanceof ServerLevel serverLevel)) {
            return true;
        }
        SuffocateSession session = SESSIONS.get(bender.getUUID());
        if (session == null) {
            return true;
        }
        Entity ent = serverLevel.getEntity(session.targetId());
        int dur = ctx.getData().getTickHandlerDuration(this);
        boolean free = bender instanceof Player p && p.isCreative();
        if (!(ent instanceof LivingEntity target) || !target.isAlive() || dur >= session.maxTicks()
                || bender.distanceToSqr(target) > 18.0 * 18.0
                || (!free && !ctx.getBender().consumeChi(0.14F))) {
            SESSIONS.remove(bender.getUUID());
            return true;
        }

        // Immobilize target & slightly levitate
        target.setDeltaMovement(0.0, 0.04, 0.0);
        target.hurtMarked = true;
        target.fallDistance = 0.0F;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 5, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 15, 2, false, false));

        // Drain oxygen rapidly
        target.setAirSupply(Math.max(-20, target.getAirSupply() - 12));

        // Swirling vacuum sphere around enemy's head
        Vec3 head = target.getEyePosition();
        if (dur % 2 == 0) {
            double angle = dur * 0.6;
            double r = 0.55;
            serverLevel.sendParticles(AvatarParticles.AIR.get(), head.x + Math.cos(angle) * r, head.y, head.z + Math.sin(angle) * r, 2, 0.06, 0.08, 0.06, 0.01);
            serverLevel.sendParticles(ParticleTypes.SMOKE, head.x - Math.cos(angle) * r, head.y + 0.05, head.z - Math.sin(angle) * r, 1, 0.04, 0.05, 0.04, 0.005);
        }

        // Periodic suffocation damage every 15 ticks
        if (dur > 0 && dur % 15 == 0) {
            target.hurt(AvatarDamageSource.causeAirDamage(serverLevel, bender, bender), 2.5F);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT_DROWN, SoundSource.PLAYERS, 0.7F, 1.2F);
        }
        return false;
    }
}
