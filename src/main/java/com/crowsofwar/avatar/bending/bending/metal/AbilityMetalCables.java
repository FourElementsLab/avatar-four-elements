package com.crowsofwar.avatar.bending.bending.metal;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;

public class AbilityMetalCables extends Ability {
    public AbilityMetalCables() {
        super(Metalbending.ID, "metal_cables");
        this.setBaseTier(1);
    }

    @Override
    public void execute(AbilityContext ctx) {
        if (ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            ctx.getData().addStatusControl(StatusControlController.METAL_CABLE_GRAPPLE);
            ctx.getData().addStatusControl(StatusControlController.METAL_CABLE_BIND);
        }
    }
}
