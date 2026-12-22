package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.jetbrains.annotations.Nullable;

public class EntityAiBisonHelpOwnerTarget extends TargetGoal {
    private final EntitySkyBison bison;
    @Nullable
    private LivingEntity ownerLastHurt;
    private int timestamp;

    public EntityAiBisonHelpOwnerTarget(EntitySkyBison bison) {
        super(bison, false);
        this.bison = bison;
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (!this.bison.isTamed() || this.bison.isSitting()) {
            return false;
        }
        LivingEntity owner = this.bison.getOwner();
        if (owner == null) {
            return false;
        }
        this.ownerLastHurt = owner.getLastHurtMob();
        int hurtTime = owner.getLastHurtMobTimestamp();
        return hurtTime != this.timestamp && this.ownerLastHurt != null && this.ownerLastHurt != this.bison;
    }

    @Override
    public void start() {
        this.bison.setTarget(this.ownerLastHurt);
        LivingEntity owner = this.bison.getOwner();
        if (owner != null) {
            this.timestamp = owner.getLastHurtMobTimestamp();
        }
        super.start();
    }
}
