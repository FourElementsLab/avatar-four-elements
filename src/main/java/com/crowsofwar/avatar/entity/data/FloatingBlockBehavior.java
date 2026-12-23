package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public abstract class FloatingBlockBehavior extends Behavior<EntityFloatingBlock> {
    public static void register() {
        registerBehavior(Fall.class, Fall::new);
        registerBehavior(PickUp.class, PickUp::new);
        registerBehavior(PlayerControlled.class, PlayerControlled::new);
        registerBehavior(Thrown.class, Thrown::new);
        registerBehavior(Place.class, Place::new);
    }

    private static void impactAndPlaceOrBreak(EntityFloatingBlock entity) {
        Level level = entity.level();
        if (level.isClientSide) {
            return;
        }
        BlockPos pos = entity.blockPosition();
        BlockState blockState = entity.getBlockState();
        if (level.isEmptyBlock(pos) || level.getBlockState(pos).canBeReplaced()) {
            level.setBlock(pos, blockState, 3);
        }
        level.playSound(null, pos, blockState.getSoundType(level, pos, entity).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.9F);
        if (level instanceof ServerLevel serverLevel && !blockState.isAir()) {
            serverLevel.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, blockState),
                    entity.getX(), entity.getY() + 0.5, entity.getZ(),
                    14, 0.3, 0.3, 0.3, 0.1
            );
        }
        entity.discard();
    }

    public static class Fall extends FloatingBlockBehavior {
        @Override
        public Behavior<EntityFloatingBlock> onUpdate(EntityFloatingBlock entity) {
            entity.setVelocity(entity.velocity().add(0.0, -0.05, 0.0));
            if (!entity.level().isClientSide && (entity.onGround() || entity.verticalCollision)) {
                impactAndPlaceOrBreak(entity);
            }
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

    public static class PickUp extends FloatingBlockBehavior {
        @Override
        public Behavior<EntityFloatingBlock> onUpdate(EntityFloatingBlock entity) {
            return new PlayerControlled();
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

    public static class PlayerControlled extends FloatingBlockBehavior {
        @Override
        public Behavior<EntityFloatingBlock> onUpdate(EntityFloatingBlock entity) {
            LivingEntity owner = entity.getOwner();
            if (owner == null || !owner.isAlive()) {
                return new Fall();
            }
            if (!entity.level().isClientSide) {
                BendingData data = BendingData.get(owner);
                boolean hasCtrl = data != null && (data.hasStatusControl(StatusControlController.THROW_BLOCK)
                        || data.hasStatusControl(StatusControlController.PLACE_BLOCK));
                if (!hasCtrl || entity.tickCount > 240) {
                    if (data != null) {
                        data.removeStatusControl(StatusControlController.THROW_BLOCK);
                        data.removeStatusControl(StatusControlController.PLACE_BLOCK);
                    }
                    return new Fall();
                }
            }
            Vec3 look = owner.getLookAngle();
            Vec3 side = new Vec3(-look.z, 0.0, look.x);
            if (side.lengthSqr() > 1.0E-4) {
                side = side.normalize();
            }
            double sideOffset = entity.getPlaceId() == 0 ? 0.0 : (entity.getPlaceId() % 2 == 1 ? 1.2 : -1.2);
            Vec3 target = owner.getEyePosition().add(look.scale(3.0)).add(side.scale(sideOffset));
            entity.setVelocity(target.subtract(entity.position()).scale(0.35));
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

    public static class Thrown extends FloatingBlockBehavior {
        private int ticks = 0;

        @Override
        public Behavior<EntityFloatingBlock> onUpdate(EntityFloatingBlock entity) {
            this.ticks++;
            entity.setVelocity(entity.velocity().add(0.0, -0.03, 0.0));
            if (!entity.level().isClientSide && this.ticks > 2 && (entity.horizontalCollision || entity.verticalCollision || entity.onGround())) {
                impactAndPlaceOrBreak(entity);
            }
            return this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
            this.ticks = buf.readVarInt();
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
            buf.writeVarInt(this.ticks);
        }

        @Override
        public void load(CompoundTag nbt) {
            this.ticks = nbt.getInt("Ticks");
        }

        @Override
        public void save(CompoundTag nbt) {
            nbt.putInt("Ticks", this.ticks);
        }
    }

    public static class Place extends FloatingBlockBehavior {
        private BlockPos targetPos = BlockPos.ZERO;
        private int ticks = 0;

        public Place() {
        }

        public Place(BlockPos targetPos) {
            this.targetPos = targetPos;
        }

        @Override
        public Behavior<EntityFloatingBlock> onUpdate(EntityFloatingBlock entity) {
            this.ticks++;
            Vec3 center = Vec3.atCenterOf(this.targetPos);
            if (entity.position().distanceToSqr(center) < 0.35 || this.ticks > 40) {
                if (!entity.level().isClientSide && (entity.level().isEmptyBlock(this.targetPos) || entity.level().getBlockState(this.targetPos).canBeReplaced())) {
                    entity.level().setBlock(this.targetPos, entity.getBlockState(), 3);
                }
                entity.discard();
                return this;
            }
            entity.setVelocity(center.subtract(entity.position()).scale(0.45));
            return this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
            this.targetPos = buf.readBlockPos();
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
            buf.writeBlockPos(this.targetPos);
        }

        @Override
        public void load(CompoundTag nbt) {
            this.targetPos = new BlockPos(nbt.getInt("TargetX"), nbt.getInt("TargetY"), nbt.getInt("TargetZ"));
        }

        @Override
        public void save(CompoundTag nbt) {
            nbt.putInt("TargetX", this.targetPos.getX());
            nbt.putInt("TargetY", this.targetPos.getY());
            nbt.putInt("TargetZ", this.targetPos.getZ());
        }
    }
}
