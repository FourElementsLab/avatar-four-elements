package com.crowsofwar.avatar.bending.bending.fire.powermods;

import com.crowsofwar.avatar.bending.bending.BuffPowerModifier;
import com.crowsofwar.avatar.util.data.Vision;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class ImmolatePowerModifier extends BuffPowerModifier {
    @Override
    protected Vision[] getVisions() {
        return new Vision[]{Vision.IMMOLATE_WEAK, Vision.IMMOLATE_MEDIUM, Vision.IMMOLATE_POWERFUL};
    }

    @Override
    protected String getAbilityName() {
        return "immolate";
    }

    @Override
    public double get(BendingContext ctx) {
        return 30.0;
    }
}
