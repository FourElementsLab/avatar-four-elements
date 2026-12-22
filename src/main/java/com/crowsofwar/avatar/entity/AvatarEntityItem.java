package com.crowsofwar.avatar.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class AvatarEntityItem extends ItemEntity {
    private boolean resistFire = false;
    private boolean resistExplosion = false;

    public AvatarEntityItem(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
    }

    public AvatarEntityItem(Level level, double x, double y, double z, ItemStack stack) {
        super(level, x, y, z, stack);
    }

    public boolean isResistFire() {
        return this.resistFire;
    }

    public void setResistFire(boolean resistFire) {
        this.resistFire = resistFire;
    }

    public boolean isResistExplosion() {
        return this.resistExplosion;
    }

    public void setResistExplosion(boolean resistExplosion) {
        this.resistExplosion = resistExplosion;
    }

    @Override
    public boolean fireImmune() {
        return this.resistFire || super.fireImmune();
    }

    @Override
    public boolean ignoreExplosion(net.minecraft.world.level.Explosion explosion) {
        return this.resistExplosion || super.ignoreExplosion(explosion);
    }
}
