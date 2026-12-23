package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityCloudBall;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public abstract class CloudburstBehavior extends Behavior<EntityCloudBall> {
    public static void register() {
        registerBehavior(Idle.class, Idle::new);
        registerBehavior(PlayerControlled.class, PlayerControlled::new);
        registerBehavior(Thrown.class, Thrown::new);
    }

    public static class Idle extends CloudburstBehavior {
        @Override
        public Behavior<EntityCloudBall> onUpdate(EntityCloudBall entity) {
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

    public static class PlayerControlled extends CloudburstBehavior {
        @Override
        public Behavior<EntityCloudBall> onUpdate(EntityCloudBall entity) {
            LivingEntity owner = entity.getOwner();
            if (owner == null || !owner.isAlive()) {
                return new Thrown();
            }
            if (!entity.level().isClientSide) {
                BendingData data = BendingData.get(owner);
                if (data == null || !data.hasStatusControl(StatusControlController.THROW_CLOUDBURST) || entity.tickCount > 120) {
                    if (data != null && data.hasStatusControl(StatusControlController.THROW_CLOUDBURST)) {
                        data.removeStatusControl(StatusControlController.THROW_CLOUDBURST);
                    }
                    entity.setVelocity(owner.getLookAngle().scale(1.3));
                    return new Thrown();
                }
            }
            Vec3 target = owner.getEyePosition().add(owner.getLookAngle().scale(2.5));
            entity.setVelocity(target.subtract(entity.position()).scale(0.5));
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

    public static class Thrown extends CloudburstBehavior {
        @Override
        public Behavior<EntityCloudBall> onUpdate(EntityCloudBall entity) {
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
