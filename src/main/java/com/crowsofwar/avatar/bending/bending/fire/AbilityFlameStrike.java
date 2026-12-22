package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.Mob;

public class AbilityFlameStrike extends Ability {
    public AbilityFlameStrike() {
        super(Firebending.ID, "flame_strike");
        this.setBaseTier(1);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            ctx.getData().addStatusControl(StatusControlController.FLAME_STRIKE_MAIN);
            ctx.getData().addStatusControl(StatusControlController.FLAME_STRIKE_OFF);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiFlameStrike(this, entity, bender);
    }
}
