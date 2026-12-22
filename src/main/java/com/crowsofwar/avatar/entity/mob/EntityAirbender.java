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

public class EntityAirbender extends EntityHumanBender {
    public EntityAirbender(EntityType<? extends EntityAirbender> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBenderAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34);
    }

    @Override
    protected void addBendingTasks() {
        BendingAi bladeAi = Abilities.getAi("airblade", this, this.getBender());
        if (bladeAi != null) {
            this.goalSelector.addGoal(1, bladeAi);
        }
        BendingAi gustAi = Abilities.getAi("air_gust", this, this.getBender());
        if (gustAi != null) {
            this.goalSelector.addGoal(2, gustAi);
        }
        BendingAi burstAi = Abilities.getAi("air_burst", this, this.getBender());
        if (burstAi != null) {
            this.goalSelector.addGoal(3, burstAi);
        }
        this.goalSelector.addGoal(5, new MeleeAttackGoal(this, 1.15, true));
    }

    @Override
    protected int getNumSkins() {
        return 7;
    }

    @Override
    public UUID getElement() {
        return BendingStyleIds.AIR;
    }
}
