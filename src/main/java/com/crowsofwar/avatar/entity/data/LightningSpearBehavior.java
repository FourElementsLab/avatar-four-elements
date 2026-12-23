package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public abstract class LightningSpearBehavior extends Behavior<EntityLightningSpear> {
    public static void register() {
        registerBehavior(Idle.class, Idle::new);
        registerBehavior(PlayerControlled.class, PlayerControlled::new);
        registerBehavior(Thrown.class, Thrown::new);
    }

    public static class Idle extends LightningSpearBehavior {
        @Override
        public Behavior<EntityLightningSpear> onUpdate(EntityLightningSpear entity) {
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

    public static class PlayerControlled extends LightningSpearBehavior {
        @Override
        public Behavior<EntityLightningSpear> onUpdate(EntityLightningSpear entity) {
            LivingEntity owner = entity.getOwner();
            if (owner == null || !owner.isAlive()) {
                entity.noPhysics = false;
                return new Thrown();
            }
            if (!entity.level().isClientSide) {
                BendingData data = BendingData.get(owner);
                if (data == null || !data.hasStatusControl(StatusControlController.THROW_LIGHTNINGSPEAR) || entity.tickCount > 120) {
                    if (data != null && data.hasStatusControl(StatusControlController.THROW_LIGHTNINGSPEAR)) {
                        data.removeStatusControl(StatusControlController.THROW_LIGHTNINGSPEAR);
                    }
                    entity.noPhysics = false;
                    entity.setVelocity(owner.getLookAngle().scale(2.1));
                    return new Thrown();
                }
            }
            entity.noPhysics = true;
            Vec3 target = owner.getEyePosition().add(owner.getLookAngle().scale(2.3));
            entity.setVelocity(target.subtract(entity.position()).scale(0.65));
            entity.setYRot(owner.getYRot());
            entity.setXRot(owner.getXRot());
            entity.yRotO = owner.yRotO;
            entity.xRotO = owner.xRotO;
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

    public static class Thrown extends LightningSpearBehavior {
        @Override
        public Behavior<EntityLightningSpear> onUpdate(EntityLightningSpear entity) {
            entity.noPhysics = false;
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
