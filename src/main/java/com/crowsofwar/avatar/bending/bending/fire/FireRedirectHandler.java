package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityFireball;
import com.crowsofwar.avatar.entity.data.FireballBehavior;
import com.crowsofwar.avatar.entity.data.IFireEntity;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class FireRedirectHandler {
    private FireRedirectHandler() {
    }

    public static boolean redirectNearbyFire(LivingEntity bender, double radius) {
        List<AvatarEntity> entities = bender.level().getEntitiesOfClass(
                AvatarEntity.class,
                bender.getBoundingBox().inflate(radius),
                e -> e instanceof IFireEntity && (e.getOwner() != bender || e.getController() == bender)
        );
        if (entities.isEmpty()) {
            return false;
        }
        Vec3 look = bender.getLookAngle();
        Vec3 launchPos = bender.getEyePosition().add(look.scale(1.2));
        for (AvatarEntity fire : entities) {
            double speed = Math.max(1.45, fire.velocity().length() * 1.15);
            fire.setOwner(bender);
            fire.setPos(launchPos.x, launchPos.y, launchPos.z);
            fire.tickCount = 0;
            if (fire instanceof EntityFireball fb) {
                fb.setFireballBehavior(new FireballBehavior.Thrown());
            }
            fire.setVelocity(look.scale(speed));
            fire.updateRotationFromVelocity(look.scale(speed));
        }
        bender.level().playSound(null, bender.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9F, 1.1F);
        return true;
    }
}
