package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

public class EntityAiBisonFollowOwner extends Goal {
    private final EntitySkyBison bison;

    public EntityAiBisonFollowOwner(EntitySkyBison bison) {
        this.bison = bison;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.bison.isTamed() || this.bison.isSitting() || this.bison.isVehicle()) {
            return false;
        }
        LivingEntity owner = this.bison.getOwner();
        return owner != null && owner.isAlive() && owner.level() == this.bison.level() && this.bison.distanceToSqr(owner) > 100.0;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.bison.isSitting() || this.bison.isVehicle()) {
            return false;
        }
        LivingEntity owner = this.bison.getOwner();
        return owner != null && owner.isAlive() && owner.level() == this.bison.level() && this.bison.distanceToSqr(owner) > 36.0;
    }

    @Override
    public void tick() {
        LivingEntity owner = this.bison.getOwner();
        if (owner == null) {
            return;
        }
        double distSqr = this.bison.distanceToSqr(owner);
        if (distSqr > 48.0 * 48.0) {
            this.bison.moveTo(owner.getX(), owner.getY() + 2.5, owner.getZ(), this.bison.getYRot(), this.bison.getXRot());
            return;
        }
        this.bison.setFlying(true);
        this.bison.getLookControl().setLookAt(owner, 20.0F, 20.0F);
        this.bison.getMoveControl().setWantedPosition(owner.getX(), owner.getY() + 2.0, owner.getZ(), 1.25);
    }
}
