package com.crowsofwar.avatar.entity;

import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Nullable;

public interface IOffensiveEntity {
    float getDamage();

    float getPush();

    @Nullable
    default SoundEvent getImpactSound() {
        return null;
    }
}
