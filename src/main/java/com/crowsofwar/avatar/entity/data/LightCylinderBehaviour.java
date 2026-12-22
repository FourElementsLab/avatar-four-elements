package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityLightCylinder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public abstract class LightCylinderBehaviour extends Behavior<EntityLightCylinder> {
    public static void register() {
        registerBehavior(Idle.class, Idle::new);
    }

    public static class Idle extends LightCylinderBehaviour {
        @Override
        public Behavior<EntityLightCylinder> onUpdate(EntityLightCylinder entity) {
            return this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
        }

        @Override
        public void load(CompoundTag nbt) {
        }

        @Override
        public void save(CompoundTag nbt) {
        }
    }
}
