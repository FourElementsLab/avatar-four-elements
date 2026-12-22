package com.crowsofwar.avatar.entity.mob;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

public class SkyBisonMoveHelper extends MoveControl {
    private final EntitySkyBison bison;

    public SkyBisonMoveHelper(EntitySkyBison bison) {
        super(bison);
        this.bison = bison;
    }

    @Override
    public void tick() {
        if (this.bison.isVehicle() || this.bison.isSitting()) {
            this.operation = Operation.WAIT;
            return;
        }
        if (!this.bison.isFlying()) {
            super.tick();
            return;
        }
        if (this.operation != Operation.MOVE_TO) {
            return;
        }
        double dx = this.wantedX - this.bison.getX();
        double dy = this.wantedY - this.bison.getY();
        double dz = this.wantedZ - this.bison.getZ();
        double distSqr = dx * dx + dy * dy + dz * dz;
        if (distSqr < 0.35) {
            this.operation = Operation.WAIT;
            this.bison.setDeltaMovement(this.bison.getDeltaMovement().scale(0.5));
            return;
        }

        double dist = Math.sqrt(distSqr);
        double speed = this.speedModifier * 0.22;
        Vec3 delta = new Vec3(dx / dist * speed, dy / dist * speed, dz / dist * speed);
        this.bison.setDeltaMovement(this.bison.getDeltaMovement().scale(0.8).add(delta));

        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        this.bison.setYRot(this.rotlerp(this.bison.getYRot(), yaw, 10.0F));
        this.bison.yBodyRot = this.bison.getYRot();
    }
}
