package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import java.util.EnumSet;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;

public class EntityAiBisonWander extends Goal {
    private final EntitySkyBison bison;
    private double targetX;
    private double targetY;
    private double targetZ;
    private int cooldown = 0;

    public EntityAiBisonWander(EntitySkyBison bison) {
        this.bison = bison;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.bison.isSitting() || this.bison.isVehicle()) {
            return false;
        }
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        RandomSource random = this.bison.getRandom();
        this.targetX = this.bison.getX() + (random.nextDouble() * 2.0 - 1.0) * 16.0;
        this.targetY = this.bison.getY() + (this.bison.isFlying() ? (random.nextDouble() * 2.0 - 1.0) * 6.0 : 0.0);
        this.targetZ = this.bison.getZ() + (random.nextDouble() * 2.0 - 1.0) * 16.0;
        this.cooldown = 60 + random.nextInt(80);
        return true;
    }

    @Override
    public void start() {
        this.bison.getMoveControl().setWantedPosition(this.targetX, this.targetY, this.targetZ, 0.9);
    }

    @Override
    public boolean canContinueToUse() {
        return !this.bison.isSitting()
                && !this.bison.isVehicle()
                && this.bison.distanceToSqr(this.targetX, this.targetY, this.targetZ) > 4.0;
    }
}
