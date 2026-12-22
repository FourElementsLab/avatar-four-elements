package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;

public class AbilityWaterBlast extends Ability {
    public AbilityWaterBlast() {
        super(Waterbending.ID, "water_blast");
        this.setBaseTier(3);
        this.requireRaytrace(10.0, true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.consumeWater(2) && ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            ctx.getData().addStatusControl(StatusControlController.CHARGE_WATER);
        }
    }
}
