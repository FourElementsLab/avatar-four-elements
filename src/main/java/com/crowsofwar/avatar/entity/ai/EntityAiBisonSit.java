package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public class EntityAiBisonSit extends Goal {
    private final EntitySkyBison bison;

    public EntityAiBisonSit(EntitySkyBison bison) {
        this.bison = bison;
        this.setFlags(EnumSet.of(Flag.JUMP, Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.bison.isTamed() && this.bison.isOrderedToSit() && !this.bison.isVehicle();
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.bison.getNavigation().stop();
        this.bison.setTarget(null);
        this.bison.setFlying(false);
        Vec3 vel = this.bison.getDeltaMovement();
        this.bison.setDeltaMovement(0.0, Math.min(0.0, vel.y), 0.0);
    }

    @Override
    public void tick() {
        this.bison.getNavigation().stop();
        this.bison.setFlying(false);
        Vec3 vel = this.bison.getDeltaMovement();
        this.bison.setDeltaMovement(0.0, Math.min(0.0, vel.y), 0.0);
    }
}
