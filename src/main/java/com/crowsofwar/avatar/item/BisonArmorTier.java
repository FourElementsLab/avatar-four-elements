package com.crowsofwar.avatar.item;

import org.jetbrains.annotations.Nullable;

public enum BisonArmorTier {
    WOVEN(8.0F, 0.8F),
    CHAIN(16.0F, 0.7F),
    WROUGHT(20.0F, 0.6F),
    LEGENDARY(26.0F, 0.75F);

    private final float armorPoints;
    private final float speedMultiplier;

    BisonArmorTier(float armorPoints, float speedMultiplier) {
        this.armorPoints = armorPoints;
        this.speedMultiplier = speedMultiplier;
    }

    @Nullable
    public static BisonArmorTier get(int id) {
        return id >= 0 && id < values().length ? values()[id] : null;
    }

    public float getArmorPoints() {
        return this.armorPoints;
    }

    public float getSpeedMultiplier() {
        return this.speedMultiplier;
    }

    public int id() {
        return this.ordinal();
    }
}
