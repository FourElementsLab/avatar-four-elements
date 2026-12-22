package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import com.crowsofwar.avatar.entity.EntityLavaDisk;
import com.crowsofwar.avatar.entity.data.FloatingBlockBehavior;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class EarthRedirectHandler {
    private EarthRedirectHandler() {
    }

    public static boolean redirectNearbyEarth(LivingEntity bender, double radius) {
        List<AvatarEntity> targets = bender.level().getEntitiesOfClass(
                AvatarEntity.class,
                bender.getBoundingBox().inflate(radius),
                e -> (e instanceof EntityFloatingBlock || e instanceof EntityLavaDisk)
                        && (e.getOwner() != bender || e.getController() == bender)
        );
        if (targets.isEmpty()) {
            return false;
        }
        Vec3 look = bender.getLookAngle();
        Vec3 launchPos = bender.getEyePosition().add(look.scale(1.2));
        for (AvatarEntity proj : targets) {
            proj.setOwner(bender);
            proj.setPos(launchPos.x, launchPos.y, launchPos.z);
            proj.tickCount = 0;
            if (proj instanceof EntityFloatingBlock fb) {
                fb.setFloatingBehavior(new FloatingBlockBehavior.Thrown());
            }
            proj.setVelocity(look.scale(1.75));
            proj.updateRotationFromVelocity(look.scale(1.75));
        }
        bender.level().playSound(null, bender.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.9F, 1.1F);
        return true;
    }
}
