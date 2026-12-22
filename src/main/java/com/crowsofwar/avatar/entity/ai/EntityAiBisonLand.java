package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

public class EntityAiBisonLand extends Goal {
    private final EntitySkyBison bison;
    private int ticks = 0;

    public EntityAiBisonLand(EntitySkyBison bison) {
        this.bison = bison;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.bison.isFlying()
                && !this.bison.isVehicle()
                && !this.bison.isSitting()
                && this.bison.getTarget() == null
                && this.bison.getRandom().nextInt(80) == 0;
    }

    @Override
    public void start() {
        this.ticks = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.ticks < 120 && this.bison.isFlying() && !this.bison.onGround() && !this.bison.isVehicle();
    }

    @Override
    public void tick() {
        this.ticks++;
        this.bison.getMoveControl().setWantedPosition(this.bison.getX(), this.bison.getY() - 2.0, this.bison.getZ(), 0.9);
        if (this.bison.onGround() || this.bison.verticalCollision) {
            this.bison.setFlying(false);
        }
    }
}
