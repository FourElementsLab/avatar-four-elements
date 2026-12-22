package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.util.data.ctx.BendingContext;

public abstract class PowerRatingModifier {
    protected int ticks = 20;

    public abstract double get(BendingContext ctx);

    public void setTicks(int ticks) {
        this.ticks = ticks;
    }

    public boolean onUpdate(BendingContext ctx) {
        this.ticks--;
        return this.ticks <= 0;
    }

    public void onAdded(BendingContext ctx) {
    }

    public void onRemoval(BendingContext ctx) {
    }

    @Override
    public boolean equals(Object obj) {
        return obj != null && obj.getClass() == this.getClass();
    }

    @Override
    public int hashCode() {
        return this.getClass().hashCode();
    }
}
