package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.entity.mob.EntityHumanBender;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public class EntityAIBenderDefendVillage extends TargetGoal {
    private final EntityHumanBender bender;
    @Nullable
    private LivingEntity villageAggressor;

    public EntityAIBenderDefendVillage(EntityHumanBender bender) {
        super(bender, false, true);
        this.bender = bender;
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        List<Villager> villagers = this.bender.level().getEntitiesOfClass(
                Villager.class,
                this.bender.getBoundingBox().inflate(16.0, 8.0, 16.0)
        );
        for (Villager villager : villagers) {
            LivingEntity attacker = villager.getLastHurtByMob();
            if (attacker == null || !attacker.isAlive() || attacker == this.bender) {
                continue;
            }
            if (attacker instanceof EntityHumanBender || attacker instanceof Villager || attacker instanceof IronGolem) {
                continue;
            }
            if (attacker instanceof Player p && (p.isCreative() || p.isSpectator())) {
                continue;
            }
            if (this.bender.distanceToSqr(attacker) <= 24.0 * 24.0) {
                this.villageAggressor = attacker;
                return true;
            }
        }
        return false;
    }

    @Override
    public void start() {
        this.bender.setTarget(this.villageAggressor);
        super.start();
    }
}
