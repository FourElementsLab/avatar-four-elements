package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import java.util.UUID;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;

public class EntityFirebender extends EntityHumanBender {
    public EntityFirebender(EntityType<? extends EntityFirebender> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBenderAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0);
    }

    @Override
    protected void addBendingTasks() {
        BendingAi fireShotAi = Abilities.getAi("fire_shot", this, this.getBender());
        if (fireShotAi != null) {
            this.goalSelector.addGoal(1, fireShotAi);
        }
        BendingAi fireballAi = Abilities.getAi("fireball", this, this.getBender());
        if (fireballAi != null) {
            this.goalSelector.addGoal(2, fireballAi);
        }
        BendingAi flameAi = Abilities.getAi("flamethrower", this, this.getBender());
        if (flameAi != null) {
            this.goalSelector.addGoal(3, flameAi);
        }
        this.goalSelector.addGoal(5, new MeleeAttackGoal(this, 1.05, true));
    }

    @Override
    protected int getNumSkins() {
        return 1;
    }

    @Override
    public UUID getElement() {
        return BendingStyleIds.FIRE;
    }
}
