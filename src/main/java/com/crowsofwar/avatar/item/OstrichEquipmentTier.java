package com.crowsofwar.avatar.item;

import org.jetbrains.annotations.Nullable;

public enum OstrichEquipmentTier {
    WOVEN,
    CHAIN,
    PLATE;

    @Nullable
    public static OstrichEquipmentTier get(int id) {
        return id >= 0 && id < values().length ? values()[id] : null;
    }

    public int id() {
        return this.ordinal();
    }
}
