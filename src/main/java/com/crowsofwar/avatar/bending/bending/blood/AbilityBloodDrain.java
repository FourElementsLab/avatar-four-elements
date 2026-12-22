package com.crowsofwar.avatar.bending.bending.blood;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Blood Drain: crushes/squeezes the target in place, dealing true armor-piercing damage,
 * applying Slowness IV + Weakness, and blocking enemy bending for 2.5-3 seconds.
 */
public class AbilityBloodDrain extends Ability {
    private static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(new Vector3f(0.72F, 0.03F, 0.06F), 1.45F);

    public AbilityBloodDrain() {
        super(Bloodbending.ID, "blood_drain");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || entity == null || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Entity targetEntity = Raytrace.getTargetEntity(entity, 12.0, e -> e instanceof LivingEntity && e != entity);
        if (!(targetEntity instanceof LivingEntity target)) {
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        float damage = this.getFloatProperty(DAMAGE, ctx, 5.5F);
        int silenceTicks = this.getIntProperty(DURATION, ctx, 55); // ~2.75s bending block

        // Squeeze target in place
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;

        // True damage ignoring armor (magic damage bypasses armor in MC 1.21.1)
        target.hurt(serverLevel.damageSources().magic(), damage);

        // Slowness IV (amp 3) and Weakness II (amp 1)
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, silenceTicks, 3, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, silenceTicks, 1, false, true));

        // Temporarily block target's bending (2-3s)
        BloodDrainHandler.silenceBender(target, silenceTicks);

        serverLevel.sendParticles(BLOOD_DUST, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 26, 0.45, 0.6, 0.45, 0.04);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.1F, 0.65F);
    }
}
