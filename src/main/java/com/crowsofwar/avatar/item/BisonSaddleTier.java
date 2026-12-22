package com.crowsofwar.avatar.item;

import org.jetbrains.annotations.Nullable;

public enum BisonSaddleTier {
    BASIC(2.0F, 1),
    STURDY(4.0F, 2),
    STUDDED(6.0F, 4),
    MAJESTIC(10.0F, 6);

    private final float armorPoints;
    private final int maxPassengers;

    BisonSaddleTier(float armorPoints, int maxPassengers) {
        this.armorPoints = armorPoints;
        this.maxPassengers = maxPassengers;
    }

    @Nullable
    public static BisonSaddleTier get(int id) {
        return id >= 0 && id < values().length ? values()[id] : null;
    }

    public float getArmorPoints() {
        return this.armorPoints;
    }

    public int getMaxPassengers() {
        return this.maxPassengers;
    }

    public int id() {
        return this.ordinal();
    }
}
