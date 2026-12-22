package com.crowsofwar.avatar.bending.bending.air.powermods;

import com.crowsofwar.avatar.bending.bending.BuffPowerModifier;
import com.crowsofwar.avatar.util.data.Vision;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class SlipstreamPowerModifier extends BuffPowerModifier {
    @Override
    protected Vision[] getVisions() {
        return new Vision[]{Vision.SLIPSTREAM_WEAK, Vision.SLIPSTREAM_MEDIUM, Vision.SLIPSTREAM_POWERFUL};
    }

    @Override
    protected String getAbilityName() {
        return "slipstream";
    }

    @Override
    public double get(BendingContext ctx) {
        return 25.0;
    }
}
