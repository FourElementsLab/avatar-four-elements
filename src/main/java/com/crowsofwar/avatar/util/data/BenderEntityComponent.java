package com.crowsofwar.avatar.util.data;

import net.minecraft.world.entity.LivingEntity;

public class BenderEntityComponent extends Bender {
    private final LivingEntity entity;

    public BenderEntityComponent(LivingEntity entity) {
        this.entity = entity;
    }

    @Override
    public LivingEntity getEntity() {
        return this.entity;
    }

    @Override
    public BendingData getData() {
        return BendingData.get(this.entity);
    }

    @Override
    public boolean isCreativeMode() {
        return false;
    }

    @Override
    public boolean isFlying() {
        return false;
    }

    @Override
    public boolean consumeWaterLevel(int amount) {
        return false;
    }

    @Override
    public BenderInfo getInfo() {
        return new BenderInfoEntity(this.entity.getUUID());
    }
}
