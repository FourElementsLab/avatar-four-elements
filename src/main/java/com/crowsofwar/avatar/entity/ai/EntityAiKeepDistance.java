package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntityBender;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Tactical combat positioning for bender masters:
 * - Retreats with lateral strafing when the target gets too close (< minDistance).
 * - Advances when the target is too far (> 14 blocks) so bending abilities stay in range.
 * - Strafes laterally at mid-range to dodge incoming projectiles.
 */
public class EntityAiKeepDistance extends Goal {
    private final EntityBender bender;
    private final double speed;
    private final double minDistance;
    private int strafeDir = 1;
    private int strafeTimer = 0;

    public EntityAiKeepDistance(EntityBender bender, double speed, double minDistance) {
        this.bender = bender;
        this.speed = speed;
        this.minDistance = minDistance;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.bender.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void tick() {
        LivingEntity target = this.bender.getTarget();
        if (target == null) {
            return;
        }
        this.strafeTimer++;
        if (this.strafeTimer >= 35) {
            this.strafeTimer = 0;
            if (this.bender.getRandom().nextBoolean()) {
                this.strafeDir = -this.strafeDir;
            }
        }
        double distSq = this.bender.distanceToSqr(target);
        Vec3 away = this.bender.position().subtract(target.position());
        if (away.lengthSqr() < 1.0E-4) {
            return;
        }
        Vec3 normAway = new Vec3(away.x, 0.0, away.z).normalize();
        Vec3 strafe = new Vec3(-normAway.z * this.strafeDir, 0.0, normAway.x * this.strafeDir);

        if (distSq < this.minDistance * this.minDistance) {
            Vec3 dest = this.bender.position().add(normAway.scale(4.0)).add(strafe.scale(2.5));
            this.bender.getNavigation().moveTo(dest.x, dest.y, dest.z, this.speed * 1.1);
        } else if (distSq > 14.0 * 14.0 || !this.bender.getSensing().hasLineOfSight(target)) {
            this.bender.getNavigation().moveTo(target, this.speed * 1.05);
        } else if (this.strafeTimer % 10 == 0) {
            Vec3 dest = this.bender.position().add(strafe.scale(3.0));
            this.bender.getNavigation().moveTo(dest.x, dest.y, dest.z, this.speed * 0.9);
        }
    }
}
