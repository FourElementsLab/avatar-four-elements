package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityFireball;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public abstract class FireballBehavior extends Behavior<EntityFireball> {
    public static void register() {
        registerBehavior(Idle.class, Idle::new);
        registerBehavior(PlayerControlled.class, PlayerControlled::new);
        registerBehavior(Thrown.class, Thrown::new);
    }

    public static class Idle extends FireballBehavior {
        @Override
        public Behavior<EntityFireball> onUpdate(EntityFireball entity) {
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

    public static class PlayerControlled extends FireballBehavior {
        @Override
        public Behavior<EntityFireball> onUpdate(EntityFireball entity) {
            LivingEntity owner = entity.getOwner();
            if (owner == null || !owner.isAlive()) {
                return new Thrown();
            }
            if (!entity.level().isClientSide) {
                BendingData data = BendingData.get(owner);
                if (data == null || !data.hasStatusControl(StatusControlController.THROW_FIREBALL) || entity.tickCount > 120) {
                    if (data != null && data.hasStatusControl(StatusControlController.THROW_FIREBALL)) {
                        data.removeStatusControl(StatusControlController.THROW_FIREBALL);
                    }
                    entity.setVelocity(owner.getLookAngle().scale(1.4));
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

    public static class Thrown extends FireballBehavior {
        @Override
        public Behavior<EntityFireball> onUpdate(EntityFireball entity) {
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
