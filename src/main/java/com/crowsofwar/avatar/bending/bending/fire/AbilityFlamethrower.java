package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.Mob;

public class AbilityFlamethrower extends Ability {
    public AbilityFlamethrower() {
        super(Firebending.ID, "flamethrower");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            ctx.getData().addStatusControl(StatusControlController.START_FLAMETHROW);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiFlamethrower(this, entity, bender);
    }
}
