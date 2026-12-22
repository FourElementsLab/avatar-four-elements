package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

public class EntityAiBisonFollowAttacker extends Goal {
    private final EntitySkyBison bison;

    public EntityAiBisonFollowAttacker(EntitySkyBison bison) {
        this.bison = bison;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.bison.getTarget();
        return !this.bison.isSitting() && target != null && target.isAlive();
    }

    @Override
    public void tick() {
        LivingEntity target = this.bison.getTarget();
        if (target == null) {
            return;
        }
        this.bison.getLookControl().setLookAt(target, 30.0F, 30.0F);
        this.bison.getMoveControl().setWantedPosition(target.getX(), target.getY() + 1.0, target.getZ(), 1.2);
    }
}
