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

public class EntityEarthbender extends EntityHumanBender {
    public EntityEarthbender(EntityType<? extends EntityEarthbender> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBenderAttributes()
                .add(Attributes.MAX_HEALTH, 34.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 4.5);
    }

    @Override
    protected void addBendingTasks() {
        BendingAi earthControlAi = Abilities.getAi("earth_control", this, this.getBender());
        if (earthControlAi != null) {
            this.goalSelector.addGoal(1, earthControlAi);
        }
        BendingAi earthSpikesAi = Abilities.getAi("earth_spikes", this, this.getBender());
        if (earthSpikesAi != null) {
            this.goalSelector.addGoal(2, earthSpikesAi);
        }
        BendingAi wallAi = Abilities.getAi("wall", this, this.getBender());
        if (wallAi != null) {
            this.goalSelector.addGoal(3, wallAi);
        }
        this.goalSelector.addGoal(5, new MeleeAttackGoal(this, 1.0, true));
    }

    @Override
    protected int getNumSkins() {
        return 1;
    }

    @Override
    public UUID getElement() {
        return BendingStyleIds.EARTH;
    }
}
