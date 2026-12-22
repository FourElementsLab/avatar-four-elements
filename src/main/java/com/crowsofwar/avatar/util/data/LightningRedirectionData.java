package com.crowsofwar.avatar.util.data;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public class LightningRedirectionData {
    @Nullable
    private final LivingEntity originalShooter;
    private final double speed;
    private final float sizeMultiplier;
    private final float turbulence;
    private final float damage;
    private final boolean mainArc;

    public LightningRedirectionData(
            @Nullable LivingEntity originalShooter,
            double speed,
            float damage,
            float sizeMultiplier,
            float turbulence,
            boolean mainArc
    ) {
        this.originalShooter = originalShooter;
        this.speed = speed;
        this.damage = damage;
        this.sizeMultiplier = sizeMultiplier;
        this.turbulence = turbulence;
        this.mainArc = mainArc;
    }

    @Nullable
    public LivingEntity getOriginalShooter() {
        return this.originalShooter;
    }

    public double getSpeed() {
        return this.speed;
    }

    public float getDamage() {
        return this.damage;
    }

    public float getSizeMultiplier() {
        return this.sizeMultiplier;
    }

    public float getTurbulence() {
        return this.turbulence;
    }

    public boolean isMainArc() {
        return this.mainArc;
    }
}
