package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntityHumanBender;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;

public class EntityAIAttackMobs extends NearestAttackableTargetGoal<Monster> {
    public EntityAIAttackMobs(EntityHumanBender bender) {
        super(bender, Monster.class, 10, true, false, target -> target instanceof Enemy);
    }
}
