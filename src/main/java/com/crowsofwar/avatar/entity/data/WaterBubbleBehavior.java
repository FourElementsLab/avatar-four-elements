package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityWaterBubble;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public abstract class WaterBubbleBehavior extends Behavior<EntityWaterBubble> {
    public static void register() {
        registerBehavior(Drop.class, Drop::new);
        registerBehavior(PlayerControlled.class, PlayerControlled::new);
        registerBehavior(Thrown.class, Thrown::new);
    }

    public static class Drop extends WaterBubbleBehavior {
        @Override
        public Behavior<EntityWaterBubble> onUpdate(EntityWaterBubble entity) {
            entity.setVelocity(entity.velocity().add(0.0, -0.04, 0.0));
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

    public static class PlayerControlled extends WaterBubbleBehavior {
        @Override
        public Behavior<EntityWaterBubble> onUpdate(EntityWaterBubble entity) {
            LivingEntity owner = entity.getOwner();
            if (owner == null || !owner.isAlive()) {
                return new Drop();
            }
            Vec3 target = owner.getEyePosition().add(owner.getLookAngle().scale(3.0));
            entity.setVelocity(target.subtract(entity.position()).scale(0.4));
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

    public static class Thrown extends WaterBubbleBehavior {
        @Override
        public Behavior<EntityWaterBubble> onUpdate(EntityWaterBubble entity) {
            entity.setVelocity(entity.velocity().add(0.0, -0.025, 0.0));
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
