package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityLightOrb;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public abstract class LightOrbBehavior extends Behavior<EntityLightOrb> {
    public static void register() {
        registerBehavior(Idle.class, Idle::new);
        registerBehavior(Moving.class, Moving::new);
    }

    public static class Idle extends LightOrbBehavior {
        @Override
        public Behavior<EntityLightOrb> onUpdate(EntityLightOrb entity) {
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

    public static class Moving extends LightOrbBehavior {
        @Override
        public Behavior<EntityLightOrb> onUpdate(EntityLightOrb entity) {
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
