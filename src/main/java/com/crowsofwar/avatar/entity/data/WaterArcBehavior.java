package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityWaterArc;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public abstract class WaterArcBehavior extends Behavior<EntityWaterArc> {
    public static void register() {
        registerBehavior(Idle.class, Idle::new);
        registerBehavior(PlayerControlled.class, PlayerControlled::new);
        registerBehavior(Thrown.class, Thrown::new);
    }

    public static class Idle extends WaterArcBehavior {
        @Override
        public Behavior<EntityWaterArc> onUpdate(EntityWaterArc entity) {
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

    public static class PlayerControlled extends WaterArcBehavior {
        @Override
        public Behavior<EntityWaterArc> onUpdate(EntityWaterArc entity) {
            LivingEntity owner = entity.getOwner();
            if (owner == null || !owner.isAlive()) {
                dissipateWithSplash(entity);
                return this;
            }
            if (!entity.level().isClientSide) {
                BendingData data = BendingData.get(owner);
                if (data == null || !data.hasStatusControl(StatusControlController.THROW_WATER) || entity.tickCount > 120) {
                    if (data != null && data.hasStatusControl(StatusControlController.THROW_WATER)) {
                        data.removeStatusControl(StatusControlController.THROW_WATER);
                    }
                    dissipateWithSplash(entity);
                    return this;
                }
            }
            Vec3 look = owner.getLookAngle().normalize();
            Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
            right = right.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
            Vec3 target = owner.getEyePosition()
                    .add(look.scale(2.6))
                    .add(right.scale(0.85))
                    .add(0.0, -0.35, 0.0);
            entity.setVelocity(target.subtract(entity.position()).scale(0.45));
            return this;
        }

        private static void dissipateWithSplash(EntityWaterArc entity) {
            if (entity.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPLASH, entity.getX(), entity.getY() + 0.15, entity.getZ(), 14, 0.35, 0.25, 0.35, 0.10);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, entity.getX(), entity.getY() + 0.15, entity.getZ(), 6, 0.25, 0.20, 0.25, 0.05);
                entity.level().playSound(null, entity.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.65F, 1.2F);
            }
            entity.discard();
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

    public static class Thrown extends WaterArcBehavior {
        @Override
        public Behavior<EntityWaterArc> onUpdate(EntityWaterArc entity) {
            entity.setVelocity(entity.velocity().add(0.0, -0.02, 0.0));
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
