package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityShockwave;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public abstract class ShockwaveBehaviour extends Behavior<EntityShockwave> {
    public static void register() {
        registerBehavior(Expanding.class, Expanding::new);
    }

    public static class Expanding extends ShockwaveBehaviour {
        @Override
        public Behavior<EntityShockwave> onUpdate(EntityShockwave entity) {
            int maxLife = Math.max(1, entity.getLifeTime());
            float progress = Math.min(1.0F, (float) entity.getLifeTicks() / (float) maxLife);
            float targetDiameter = Math.max(1.0F, entity.getRange() * 2.0F);
            float diameter = 1.0F + (targetDiameter - 1.0F) * progress;
            float height = Math.max(1.2F, Math.min(3.0F, diameter * 0.35F));
            entity.setEntitySize(diameter, height);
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
