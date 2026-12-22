package com.crowsofwar.avatar.entity.data;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.earth.AbilityWall;
import com.crowsofwar.avatar.config.ConfigStats;
import com.crowsofwar.avatar.entity.EntityWall;
import com.crowsofwar.avatar.entity.EntityWallSegment;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import com.crowsofwar.avatar.util.data.StatusControlController;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public abstract class WallBehavior extends Behavior<EntityWallSegment> {
    public static void register() {
        registerBehavior(Rising.class, Rising::new);
        registerBehavior(Waiting.class, Waiting::new);
        registerBehavior(Drop.class, Drop::new);
        registerBehavior(Place.class, Place::new);
        registerBehavior(Push.class, Push::new);
        registerBehavior(Pull.class, Pull::new);
    }

    public static class Rising extends WallBehavior {
        private int ticks = 0;

        @Override
        public Behavior<EntityWallSegment> onUpdate(EntityWallSegment entity) {
            if (entity == null) {
                return this;
            }
            this.ticks++;
            int segHeight = entity.getSegmentHeight();
            double targetY = entity.getInitialPos().y + segHeight;
            double remaining = targetY - entity.getY();

            if (remaining <= 0.05 || this.ticks >= 20) {
                entity.setPos(entity.getX(), targetY, entity.getZ());
                entity.setVelocity(Vec3.ZERO);
                return new Waiting();
            }

            double step = Math.max(0.12, Math.min(0.45, remaining * 0.35));
            entity.setVelocity(new Vec3(0.0, step, 0.0));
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

    public static class Waiting extends WallBehavior {
        private int ticks = 0;

        @Override
        public Behavior<EntityWallSegment> onUpdate(EntityWallSegment entity) {
            if (entity == null) {
                return this;
            }
            entity.setVelocity(Vec3.ZERO);
            this.ticks++;
            int maxTicks = Math.max(40, (int) (ConfigStats.INSTANCE.wallWaitTime.get() * 20.0));
            return this.ticks >= maxTicks ? new Drop() : this;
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

    public static class Drop extends WallBehavior {
        private int ticks = 0;

        @Override
        public Behavior<EntityWallSegment> onUpdate(EntityWallSegment entity) {
            if (entity == null) {
                return this;
            }
            this.ticks++;
            double targetY = entity.getInitialPos().y;
            double currentY = entity.getY();

            if (currentY <= targetY + 0.1 || this.ticks >= 40) {
                entity.setVelocity(Vec3.ZERO);
                if (!entity.level().isClientSide) {
                    EntityWall wall = entity.getWall();
                    if (wall != null) {
                        wall.setDropTypePlace(false);
                        wall.discardWall();
                    } else {
                        entity.dropBlocks();
                        entity.discard();
                    }
                }
                return this;
            }

            double step = Math.min(0.35, currentY - targetY);
            entity.setVelocity(new Vec3(0.0, -step, 0.0));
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

    public static class Place extends WallBehavior {
        private int ticks = 0;

        @Override
        public Behavior<EntityWallSegment> onUpdate(EntityWallSegment entity) {
            if (entity == null) {
                return this;
            }
            this.ticks++;
            entity.setVelocity(Vec3.ZERO);
            if (this.ticks >= 2 && !entity.level().isClientSide) {
                EntityWall wall = entity.getWall();
                if (wall != null) {
                    wall.setDropTypePlace(true);
                    wall.discardWall();
                } else {
                    entity.placeBlocks();
                    entity.discard();
                }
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

    public static class Push extends WallBehavior {
        private int ticks = 0;
        private double lastApplied = 0.0;
        private final Set<UUID> hitEntities = new HashSet<>();

        @Override
        public Behavior<EntityWallSegment> onUpdate(EntityWallSegment entity) {
            if (entity == null || entity.getOwner() == null) {
                return this;
            }
            this.ticks++;
            Direction dir = entity.getDirection();
            entity.setRestrictToVertical(false);

            if (this.ticks == 1) {
                entity.setInitialPos(entity.position());
                double velocity = Math.max(0.65, ConfigStats.INSTANCE.wallMomentum.get() / 5.0 * 4.0 / 12.0);
                this.lastApplied = velocity;
                entity.setVelocity(new Vec3(dir.getStepX() * velocity, 0.0, dir.getStepZ() * velocity));
                if (!entity.level().isClientSide) {
                    LivingEntity owner = entity.getOwner();
                    AbilityData abilityData = AbilityData.get(owner, "wall");
                    AbilityWall wall = (AbilityWall) Abilities.get("wall");
                    BendingData data = BendingData.getFromEntity(owner);
                    if (wall != null && abilityData != null && data != null) {
                        data.chi().consumeChi(wall.getChiCost(abilityData) / 3.0F);
                    }
                }
            } else {
                this.lastApplied *= 0.93;
                entity.setVelocity(new Vec3(dir.getStepX() * this.lastApplied, 0.0, dir.getStepZ() * this.lastApplied));
            }

            if (entity.level() instanceof ServerLevel sl) {
                if (this.ticks % 2 == 0) {
                    sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, entity.getX(), entity.getY() + 0.3, entity.getZ(), 2, 0.35, 0.15, 0.35, 0.02);
                }
                LivingEntity owner = entity.getOwner();
                List<Entity> colliding = sl.getEntities(entity, entity.getBoundingBox().inflate(0.55),
                        e -> !(e instanceof EntityWall) && !(e instanceof EntityWallSegment) && e != owner);
                for (Entity target : colliding) {
                    target.setDeltaMovement(target.getDeltaMovement().add(dir.getStepX() * 0.85, 0.35, dir.getStepZ() * 0.85));
                    target.hurtMarked = true;
                    if (target instanceof LivingEntity living && this.hitEntities.add(living.getUUID())
                            && (owner == null || DamageUtils.isDamageable(owner, living))) {
                        living.hurt(owner != null ? sl.damageSources().mobAttack(owner) : sl.damageSources().inWall(), 6.0F);
                        sl.playSound(null, living.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
                    }
                }
            }

            boolean done = this.ticks > 24;
            if (done) {
                entity.setVelocity(Vec3.ZERO);
                entity.setRestrictToVertical(true);
                if (!entity.level().isClientSide && entity.getOwner() != null) {
                    BendingData data = BendingData.getFromEntity(entity.getOwner());
                    if (data != null) {
                        data.addStatusControl(StatusControlController.PULL_WALL);
                    }
                }
            }
            return done ? new Waiting() : this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
            this.ticks = buf.readVarInt();
            this.lastApplied = buf.readDouble();
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
            buf.writeVarInt(this.ticks);
            buf.writeDouble(this.lastApplied);
        }

        @Override
        public void load(CompoundTag nbt) {
            this.ticks = nbt.getInt("Ticks");
            this.lastApplied = nbt.getDouble("LastApplied");
        }

        @Override
        public void save(CompoundTag nbt) {
            nbt.putInt("Ticks", this.ticks);
            nbt.putDouble("LastApplied", this.lastApplied);
        }
    }

    public static class Pull extends WallBehavior {
        private int ticks = 0;
        private double lastApplied = 0.0;

        @Override
        public Behavior<EntityWallSegment> onUpdate(EntityWallSegment entity) {
            if (entity == null || entity.getOwner() == null) {
                return this;
            }
            this.ticks++;
            Direction dir = entity.getDirection();
            entity.setRestrictToVertical(false);

            if (this.ticks == 1) {
                Vec3 flatCur = new Vec3(entity.getX(), 0.0, entity.getZ());
                Vec3 flatInit = new Vec3(entity.getInitialPos().x, 0.0, entity.getInitialPos().z);
                double pushDist = Math.max(1.0, flatCur.distanceTo(flatInit));
                double velocity = ConfigStats.INSTANCE.wallMomentum.get() / 5.0 * pushDist / 20.0;
                this.lastApplied = velocity;
                entity.setVelocity(new Vec3(-dir.getStepX() * velocity, 0.0, -dir.getStepZ() * velocity));
            } else {
                this.lastApplied *= 0.9;
                entity.setVelocity(new Vec3(-dir.getStepX() * this.lastApplied, 0.0, -dir.getStepZ() * this.lastApplied));
            }

            if (!entity.level().isClientSide) {
                List<Entity> colliding = entity.level().getEntities(entity, entity.getBoundingBox().inflate(0.25),
                        e -> !(e instanceof EntityWall) && !(e instanceof EntityWallSegment) && e != entity.getOwner());
                for (Entity target : colliding) {
                    target.push(-dir.getStepX() * 0.4, 0.15, -dir.getStepZ() * 0.4);
                    target.hurtMarked = true;
                }
            }

            boolean done = this.ticks > 30;
            if (done) {
                entity.setVelocity(Vec3.ZERO);
                entity.setRestrictToVertical(true);
            }
            return done ? new Waiting() : this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
            this.ticks = buf.readVarInt();
            this.lastApplied = buf.readDouble();
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
            buf.writeVarInt(this.ticks);
            buf.writeDouble(this.lastApplied);
        }

        @Override
        public void load(CompoundTag nbt) {
            this.ticks = nbt.getInt("Ticks");
            this.lastApplied = nbt.getDouble("LastApplied");
        }

        @Override
        public void save(CompoundTag nbt) {
            nbt.putInt("Ticks", this.ticks);
            nbt.putDouble("LastApplied", this.lastApplied);
        }
    }
}
