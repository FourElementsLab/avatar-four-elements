package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.common.BattleScarHandler;
import com.crowsofwar.avatar.common.AgniKaiDuelManager;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class EntityRavine extends EntityOffensive {
    private static final EntityDataAccessor<Boolean> SYNC_BREAK_BLOCKS =
            SynchedEntityData.defineId(EntityRavine.class, EntityDataSerializers.BOOLEAN);

    private static final DustParticleOptions FISSURE_DARK = new DustParticleOptions(new Vector3f(0.16F, 0.13F, 0.11F), 1.6F);
    private static final DustParticleOptions FISSURE_DUST = new DustParticleOptions(new Vector3f(0.58F, 0.47F, 0.34F), 1.4F);

    private Vec3 initialPosition;
    private double maxTravelDistanceSq = 144.0;
    private boolean dropEquipment = false;

    public EntityRavine(EntityType<? extends EntityRavine> type, Level level) {
        super(type, level);
        this.setAbilityName("ravine");
        this.setElement(Earthbending.ID);
        this.setDamageTypeKey(AvatarDamageSource.RAVINE);
        this.setPierces(true);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_BREAK_BLOCKS, false);
    }

    public boolean doesBreakBlocks() {
        return this.entityData.get(SYNC_BREAK_BLOCKS);
    }

    public void setBreakBlocks(boolean breakBlocks) {
        this.entityData.set(SYNC_BREAK_BLOCKS, breakBlocks);
    }

    public double getDistance() {
        return Math.sqrt(this.maxTravelDistanceSq);
    }

    public void setDistance(double distance) {
        this.maxTravelDistanceSq = distance * distance;
    }

    public void setDropEquipment(boolean dropEquipment) {
        this.dropEquipment = dropEquipment;
    }

    public void spawnGroundTremor() {
        if (this.level().isClientSide) {
            return;
        }
        BlockPos pos = this.blockPosition();
        BlockPos below = pos.below();
        BlockState belowState = this.level().getBlockState(below);
        if (!belowState.isAir()
                && belowState.getDestroySpeed(this.level(), below) >= 0.0F
                && belowState.isSolid()
                && !this.level().getBlockState(pos).isSolid()) {
            FallingBlockEntity falling = FallingBlockEntity.fall(this.level(), below, belowState);
            falling.setDeltaMovement(
                    (this.random.nextDouble() - 0.5) * 0.08,
                    Math.min(0.34, 0.20 + this.velocity().length() * 0.16),
                    (this.random.nextDouble() - 0.5) * 0.08
            );
            falling.dropItem = false;
        }
    }

    private void spawnFissureTrailVfx(ServerLevel level, BlockState groundState) {
        BlockParticleOption rockOpt = new BlockParticleOption(
                ParticleTypes.BLOCK,
                groundState.isAir() ? Blocks.STONE.defaultBlockState() : groundState
        );
        Vec3 vel = this.velocity();
        Vec3 forward = vel.horizontalDistanceSqr() > 1.0E-4
                ? new Vec3(vel.x, 0.0, vel.z).normalize()
                : new Vec3(0.0, 0.0, 1.0);
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);

        double cx = this.getX();
        double cy = this.getY();
        double cz = this.getZ();

        // Dark tearing fissure core in the center
        level.sendParticles(FISSURE_DARK, cx, cy + 0.12, cz, 5, 0.25, 0.06, 0.25, 0.01);

        // Twin jagged rock ridges erupting outward on left and right sides of the ravine
        for (int side = -1; side <= 1; side += 2) {
            double rx = cx + right.x * (0.72 * side);
            double rz = cz + right.z * (0.72 * side);
            level.sendParticles(rockOpt, rx, cy + 0.28, rz, 7, 0.22, 0.28, 0.22, 0.18);
            level.sendParticles(FISSURE_DUST, rx, cy + 0.35, rz, 3, 0.18, 0.22, 0.18, 0.04);
        }

        // Temporary non-griefing cracked stone trail
        if (this.tickCount % 3 == 0) {
            BattleScarHandler.applyCrackPatch(level, this.position(), 1.65);
        }
    }

    private void spawnEndEruptionVfx(ServerLevel level, BlockState groundState) {
        BlockParticleOption rockOpt = new BlockParticleOption(
                ParticleTypes.BLOCK,
                groundState.isAir() ? Blocks.STONE.defaultBlockState() : groundState
        );
        double cx = this.getX();
        double cy = this.getY();
        double cz = this.getZ();
        for (int i = 0; i < 16; i++) {
            double ang = (i / 16.0) * Math.PI * 2.0;
            level.sendParticles(rockOpt, cx + Math.cos(ang) * 1.4, cy + 0.3, cz + Math.sin(ang) * 1.4, 3, 0.15, 0.3, 0.15, 0.22);
        }
        level.sendParticles(FISSURE_DUST, cx, cy + 0.6, cz, 16, 0.85, 0.55, 0.85, 0.08);
        level.playSound(null, cx, cy, cz, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.15F, 0.68F);
    }

    @Override
    public void tick() {
        if (this.initialPosition == null) {
            this.initialPosition = this.position();
        }
        super.tick();
        if (!this.isAlive()) {
            return;
        }

        BlockPos pos = this.blockPosition();
        BlockPos below = pos.below();
        BlockState belowState = this.level().getBlockState(below);

        if (this.tickCount % 3 == 0 && !belowState.isAir()) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    belowState.getSoundType(this.level(), below, this).getBreakSound(),
                    SoundSource.PLAYERS, 1.0F, 0.78F);
        }

        if (this.level().isClientSide && !belowState.isAir()) {
            BlockParticleOption opt = new BlockParticleOption(ParticleTypes.BLOCK, belowState);
            for (int i = 0; i < 5; i++) {
                this.level().addParticle(
                        opt,
                        this.getX() + this.random.nextGaussian() * 0.55,
                        this.getY() + this.random.nextDouble() * 0.45,
                        this.getZ() + this.random.nextGaussian() * 0.55,
                        this.random.nextGaussian() * 0.18,
                        0.22 + this.random.nextDouble() * 0.22,
                        this.random.nextGaussian() * 0.18
                );
            }
            this.level().addParticle(
                    FISSURE_DUST,
                    this.getX() + this.random.nextGaussian() * 0.45,
                    this.getY() + 0.25,
                    this.getZ() + this.random.nextGaussian() * 0.45,
                    0.0, 0.06, 0.0
            );
            return;
        }

        if (this.level() instanceof ServerLevel serverLevel && !belowState.isAir()) {
            spawnFissureTrailVfx(serverLevel, belowState);
        }

        if (this.position().distanceToSqr(this.initialPosition) > this.maxTravelDistanceSq) {
            if (this.level() instanceof ServerLevel serverLevel) {
                spawnEndEruptionVfx(serverLevel, belowState);
            }
            this.discard();
            return;
        }

        BlockState inState = this.level().getBlockState(pos);
        if (inState.getBlock() instanceof LiquidBlock) {
            this.discard();
            return;
        }

        boolean inDuel = this.getOwner() != null && AgniKaiDuelManager.isInDuel(this.getOwner().getUUID());
        if (!inDuel && this.doesBreakBlocks() && !inState.isAir() && Earthbending.isBendable(this.level(), pos, inState, 2)) {
            this.level().destroyBlock(pos, true, this.getOwner());
        } else if (!inState.isAir()) {
            if (Earthbending.isBendable(this.level(), pos, inState, 2) && !this.level().getBlockState(pos.above()).isSolid()) {
                this.setPos(this.getX(), this.getY() + 1.0, this.getZ());
            } else if (!inDuel && inState.getDestroySpeed(this.level(), pos) == 0.0F) {
                this.level().destroyBlock(pos, true, this.getOwner());
            } else if (inState.isSolid()) {
                if (this.level() instanceof ServerLevel serverLevel) {
                    spawnEndEruptionVfx(serverLevel, inState);
                }
                this.discard();
                return;
            }
        }

        if (!Earthbending.isBendable(this.level(), below, belowState, 2)
                && this.level().getEntitiesOfClass(FallingBlockEntity.class, this.getBoundingBox().inflate(1.2)).isEmpty()) {
            BlockPos below2 = below.below();
            if (Earthbending.isBendable(this.level(), below2, this.level().getBlockState(below2), 2)) {
                this.setPos(this.getX(), this.getY() - 1.0, this.getZ());
            } else {
                if (this.level() instanceof ServerLevel serverLevel) {
                    spawnEndEruptionVfx(serverLevel, belowState);
                }
                this.discard();
            }
        }
    }

    @Override
    protected void onCollideWithEntity(Entity hit) {
        super.onCollideWithEntity(hit);
        if (this.canCollideWith(hit) && hit instanceof LivingEntity living) {
            // Upward earth geyser burst on hit!
            if (this.level() instanceof ServerLevel serverLevel) {
                BlockState ground = serverLevel.getBlockState(living.blockPosition().below());
                BlockParticleOption rockOpt = new BlockParticleOption(
                        ParticleTypes.BLOCK,
                        ground.isAir() ? Blocks.STONE.defaultBlockState() : ground
                );
                serverLevel.sendParticles(rockOpt, living.getX(), living.getY() + 0.5, living.getZ(), 24, 0.5, 0.6, 0.5, 0.25);
                serverLevel.sendParticles(FISSURE_DUST, living.getX(), living.getY() + 0.6, living.getZ(), 14, 0.45, 0.5, 0.45, 0.08);
                serverLevel.sendParticles(ParticleTypes.CRIT, living.getX(), living.getY() + 0.9, living.getZ(), 10, 0.35, 0.4, 0.35, 0.2);
                serverLevel.playSound(null, living.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.2F, 0.72F);
            }
            living.setDeltaMovement(living.getDeltaMovement().x, Math.max(living.getDeltaMovement().y, 0.42), living.getDeltaMovement().z);
            living.hurtMarked = true;

            if (this.dropEquipment) {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    ItemStack stack = living.getItemBySlot(slot);
                    if (!stack.isEmpty()) {
                        double chance = slot.getType() == EquipmentSlot.Type.HAND ? 0.35 : 0.15;
                        if (this.random.nextDouble() < chance) {
                            living.spawnAtLocation(stack.copy());
                            living.setItemSlot(slot, ItemStack.EMPTY);
                        }
                    }
                }
            }
        }
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return super.canCollideWith(entity) && !(entity instanceof EntityFloatingBlock) && !(entity instanceof EntityEarthspike);
    }
}
