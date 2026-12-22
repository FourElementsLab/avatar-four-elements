package com.crowsofwar.avatar.bending.bending.water.tickhandlers;

import com.crowsofwar.avatar.bending.bending.BuffPowerModifier;
import com.crowsofwar.avatar.util.data.Vision;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class CleansePowerModifier extends BuffPowerModifier {
    @Override
    protected Vision[] getVisions() {
        return new Vision[]{Vision.CLEANSE_WEAK, Vision.CLEANSE_MEDIUM, Vision.CLEANSE_POWERFUL};
    }

    @Override
    protected String getAbilityName() {
        return "cleanse";
    }

    @Override
    public double get(BendingContext ctx) {
        return 25.0;
    }
}
