package com.crowsofwar.avatar.util.data;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SandstormMovementHandler {
    // Blocks per tick (~7.6 blocks/sec) instead of 1.12.2 blocks-per-second value (8.0)
    private static final double BASE_SPEED = 0.38;

    private final MovementTarget sandstorm;
    @Nullable
    private Vec3 targetVelocity;

    public SandstormMovementHandler(MovementTarget sandstorm) {
        this.sandstorm = sandstorm;
        this.targetVelocity = null;
    }

    public void update() {
        double desiredSpeed = this.sandstorm.getVelocityMultiplier() * BASE_SPEED;
        Vec3 current = this.sandstorm.getSandstormVelocity();
        Vec3 flatCurrent = new Vec3(current.x, 0.0, current.z);

        if (this.targetVelocity != null && this.targetVelocity.lengthSqr() > 1.0E-6) {
            Vec3 desiredVelocity = new Vec3(this.targetVelocity.x, 0.0, this.targetVelocity.z).normalize().scale(desiredSpeed);
            double changeFactor = 0.14;
            Vec3 next = flatCurrent.scale(1.0 - changeFactor).add(desiredVelocity.scale(changeFactor));
            this.sandstorm.setSandstormVelocity(new Vec3(next.x, current.y, next.z));
        } else if (flatCurrent.lengthSqr() > 1.0E-6) {
            Vec3 next = flatCurrent.normalize().scale(desiredSpeed);
            this.sandstorm.setSandstormVelocity(new Vec3(next.x, current.y, next.z));
        }
    }

    public void setTargetVelocity(@Nullable Vec3 targetVelocity) {
        this.targetVelocity = targetVelocity;
    }

    @Nullable
    public Vec3 getTargetVelocity() {
        return this.targetVelocity;
    }

    public interface MovementTarget {
        Vec3 getSandstormVelocity();

        void setSandstormVelocity(Vec3 velocity);

        float getVelocityMultiplier();

        int getSandstormTickCount();
    }
}
