package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.util.data.PowerRatingModifier;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public class EarthbendingJingModifier extends PowerRatingModifier {
    @Override
    public double get(BendingContext ctx) {
        return ctx.getBenderEntity().onGround() ? 15.0 : -10.0;
    }
}
