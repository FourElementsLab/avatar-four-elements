package com.crowsofwar.avatar.bending.bending.lightning;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public abstract class LightningChargeHandler extends TickHandler {
    protected LightningChargeHandler(int id) {
        super(id);
    }

    protected int getChargeTime(BendingContext ctx) {
        Ability ability = Abilities.get("lightning_arc");
        AbilityData data = ctx.getData().getAbilityData("lightning_arc");
        if (ability != null && data != null) {
            float charge = ability.getProperty(Ability.CHARGE_TIME, data, 20.0F);
            return Math.max(8, Math.min(35, Math.round(charge)));
        }
        return 20;
    }

    protected abstract void fireLightning(BendingContext ctx);

    @Override
    public boolean tick(BendingContext ctx) {
        int duration = ctx.getData().getTickHandlerDuration(this);
        int chargeTime = this.getChargeTime(ctx);
        LivingEntity entity = ctx.getBenderEntity();
        if (entity == null || !entity.isAlive()) {
            return true;
        }
        if (entity.level() instanceof ServerLevel serverLevel) {
            if (duration % 2 == 0) {
                Vec3 look = entity.getLookAngle();
                Vec3 pos = entity.getEyePosition().add(look.scale(0.85));
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y - 0.15, pos.z, 6, 0.3, 0.3, 0.3, 0.06);
            }
            if (duration == 1 || duration == Math.max(2, chargeTime / 2)) {
                serverLevel.playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.35F, 1.8F);
            }
        }
        if (duration >= chargeTime) {
            this.fireLightning(ctx);
            return true;
        }
        return false;
    }
}
