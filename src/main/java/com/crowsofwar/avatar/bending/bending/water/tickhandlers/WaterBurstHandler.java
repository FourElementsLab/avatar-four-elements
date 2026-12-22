package com.crowsofwar.avatar.bending.bending.water.tickhandlers;

import com.crowsofwar.avatar.entity.EntityWaterCannon;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class WaterBurstHandler extends TickHandler {
    public WaterBurstHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        int duration = ctx.getData().getTickHandlerDuration(this);
        if (level != null && !level.isClientSide && entity != null && duration % 2 == 0) {
            EntityWaterCannon cannon = AvatarEntities.WATER_CANNON.get().create(level);
            if (cannon != null) {
                Vec3 eye = entity.getEyePosition();
                Vec3 look = entity.getLookAngle();
                cannon.setPos(eye.x + look.x * 1.1, eye.y - 0.15 + look.y * 1.1, eye.z + look.z * 1.1);
                cannon.setOwner(entity);
                cannon.setVelocity(look.scale(1.4));
                cannon.setDamage(4.0F);
                cannon.setPush(2.0F);
                cannon.setLifeTime(30);
                level.addFreshEntity(cannon);
            }
            if (duration % 4 == 0) {
                level.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.7F, 1.3F);
            }
        }
        return duration >= 20;
    }
}
