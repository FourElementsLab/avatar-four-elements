package com.crowsofwar.avatar.bending.bending.water.statctrls.flowcontrol;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityWaterBubble;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class StatCtrlShieldBubble extends StatusControl {
    public StatCtrlShieldBubble() {
        super(32, "CONTROL_RIGHT_CLICK_DOWN", CrosshairPosition.RIGHT_OF_CROSSHAIR);
    }

    @Override
    public boolean execute(BendingContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        Level level = ctx.getWorld();
        if (level == null || level.isClientSide) {
            return true;
        }
        EntityWaterBubble bubble = AvatarEntity.lookupControlledEntity(level, EntityWaterBubble.class, entity);
        if (bubble != null) {
            bubble.discard();
        }
        ctx.getData().removeStatusControl(StatusControlController.LOB_BUBBLE);

        if (entity.isOnFire()) {
            entity.clearFire();
        }
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));

        List<Entity> nearby = level.getEntities(entity, entity.getBoundingBox().inflate(3.5), e -> e != entity);
        for (Entity other : nearby) {
            Vec3 away = other.position().subtract(entity.position());
            Vec3 dir = away.lengthSqr() > 1.0E-4 ? away.normalize() : new Vec3(0.0, 0.5, 0.0);
            if (other instanceof Projectile proj && proj.getOwner() != entity) {
                proj.setDeltaMovement(dir.scale(Math.max(0.8, proj.getDeltaMovement().length())));
                proj.hurtMarked = true;
            } else if (other instanceof Enemy) {
                other.push(dir.x * 1.1, 0.35, dir.z * 1.1);
                other.hurtMarked = true;
            }
        }

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SPLASH, entity.getX(), entity.getY() + 1.0, entity.getZ(), 24, 1.0, 0.7, 1.0, 0.1);
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }
}
