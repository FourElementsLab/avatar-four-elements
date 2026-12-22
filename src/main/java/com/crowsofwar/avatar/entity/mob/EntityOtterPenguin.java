package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.registry.AvatarEntities;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PlayerRideable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntityOtterPenguin extends Animal implements OwnableEntity, PlayerRideable {
    private static final EntityDataAccessor<Optional<UUID>> SYNC_OWNER =
            SynchedEntityData.defineId(EntityOtterPenguin.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> SYNC_SLIDING =
            SynchedEntityData.defineId(EntityOtterPenguin.class, EntityDataSerializers.BOOLEAN);

    public EntityOtterPenguin(EntityType<? extends EntityOtterPenguin> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_OWNER, Optional.empty());
        builder.define(SYNC_SLIDING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.3));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.25));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.05, this::isFood, false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.25));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.COD)
                || stack.is(Items.SALMON)
                || stack.is(Items.TROPICAL_FISH)
                || stack.is(Items.PUFFERFISH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 1. Raw fish: tame untamed penguin, or heal tamed penguin
        if (this.isFood(stack)) {
            if (!this.isTamed()) {
                if (!this.level().isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    ServerLevel sl = (ServerLevel) this.level();
                    sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.9F, 1.15F);
                    boolean guaranteed = stack.is(Items.TROPICAL_FISH);
                    if (guaranteed || this.random.nextInt(5) < 2) {
                        this.setOwnerUUID(player.getUUID());
                        this.navigation.stop();
                        this.setTarget(null);
                        sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.9, this.getZ(), 8, 0.4, 0.35, 0.4, 0.04);
                        sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.65F, 1.35F);
                    } else {
                        sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.85, this.getZ(), 5, 0.3, 0.25, 0.3, 0.02);
                    }
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            if (this.getHealth() < this.getMaxHealth()) {
                if (!this.level().isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.heal(4.0F);
                    ServerLevel sl = (ServerLevel) this.level();
                    sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.9F, 1.15F);
                    sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.9, this.getZ(), 5, 0.35, 0.3, 0.35, 0.03);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            // Full health & tamed -> allow vanilla Animal breeding
            return super.mobInteract(player, hand);
        }

        // 2. Empty-hand right-click on tamed adult penguin -> mount & belly-slide!
        if (this.isTamed() && !this.isBaby() && hand == InteractionHand.MAIN_HAND && !player.isShiftKeyDown()) {
            if (!this.level().isClientSide) {
                player.setYRot(this.getYRot());
                player.setXRot(this.getXRot());
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        Entity first = this.getFirstPassenger();
        return first instanceof LivingEntity living ? living : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return !this.isBaby() && this.getPassengers().isEmpty();
    }

    @Override
    public boolean dismountsUnderwater() {
        return false;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0.0, this.isSliding() ? 0.45 : 0.72, 0.0);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        double seatY = this.isSliding() ? 0.45 : 0.72;
        callback.accept(passenger, this.getX(), this.getY() + seatY, this.getZ());
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isAlive() && this.isVehicle() && this.getControllingPassenger() instanceof Player rider) {
            this.setYRot(rider.getYRot());
            this.yRotO = this.getYRot();
            this.setXRot(rider.getXRot() * 0.4F);
            this.setRot(this.getYRot(), this.getXRot());
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();

            float forward = rider.zza;
            float strafe = rider.xxa * 0.55F;

            BlockState below = this.level().getBlockState(this.getBlockPosBelowThatAffectsMyMovement());
            BlockState atFeet = this.level().getBlockState(this.blockPosition());
            boolean onIce = below.is(Blocks.ICE)
                    || below.is(Blocks.PACKED_ICE)
                    || below.is(Blocks.BLUE_ICE)
                    || below.is(Blocks.FROSTED_ICE);
            boolean onSnow = below.is(Blocks.SNOW_BLOCK)
                    || below.is(Blocks.POWDER_SNOW)
                    || below.is(Blocks.SNOW)
                    || atFeet.is(Blocks.SNOW);
            boolean inWater = this.isInWater();

            float rideSpeed;
            if (onIce) {
                rideSpeed = 0.56F;
            } else if (onSnow) {
                rideSpeed = 0.44F;
            } else if (inWater) {
                rideSpeed = 0.40F;
            } else {
                rideSpeed = 0.24F;
            }

            if (this.isControlledByLocalInstance()) {
                this.setSpeed(rideSpeed);
                if (inWater) {
                    Vec3 vel = this.getDeltaMovement();
                    double vy = isRiderJumping(rider) ? Math.min(0.28, vel.y + 0.12) : Math.max(vel.y * 0.85, 0.04);
                    this.setDeltaMovement(vel.x, vy, vel.z);
                    this.moveRelative(rideSpeed * 0.28F, new Vec3(strafe, 0.0, forward));
                    this.move(MoverType.SELF, this.getDeltaMovement());
                    this.setDeltaMovement(this.getDeltaMovement().multiply(0.88, 0.85, 0.88));
                } else {
                    if (isRiderJumping(rider) && this.onGround()) {
                        Vec3 vel = this.getDeltaMovement();
                        this.setDeltaMovement(vel.x, 0.44, vel.z);
                    }
                    super.travel(new Vec3(strafe, travelVector.y, forward));
                    if ((onIce || onSnow) && forward > 0.05F) {
                        Vec3 vel = this.getDeltaMovement();
                        double boost = onIce ? 1.07 : 1.04;
                        double maxHoriz = onIce ? 0.72 : 0.56;
                        double nx = vel.x * boost;
                        double nz = vel.z * boost;
                        double horiz = Math.sqrt(nx * nx + nz * nz);
                        if (horiz > maxHoriz) {
                            nx = (nx / horiz) * maxHoriz;
                            nz = (nz / horiz) * maxHoriz;
                        }
                        this.setDeltaMovement(nx, vel.y, nz);
                    }
                }
            } else {
                this.setDeltaMovement(Vec3.ZERO);
            }

            this.calculateEntityAnimation(false);
            return;
        }
        super.travel(travelVector);
    }

    private static java.lang.reflect.Field riderJumpingField;
    private static boolean riderJumpingFieldResolved = false;

    private static boolean isRiderJumping(LivingEntity rider) {
        if (!riderJumpingFieldResolved) {
            riderJumpingFieldResolved = true;
            try {
                java.lang.reflect.Field f = LivingEntity.class.getDeclaredField("jumping");
                f.setAccessible(true);
                riderJumpingField = f;
            } catch (Throwable ignored) {
                riderJumpingField = null;
            }
        }
        if (riderJumpingField != null) {
            try {
                return riderJumpingField.getBoolean(rider);
            } catch (Throwable ignored) {
            }
        }
        return rider.yya > 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            boolean slidingNow = this.isVehicle() && !this.isBaby();
            if (slidingNow != this.isSliding()) {
                this.setSliding(slidingNow);
            }
            if (slidingNow && this.getDeltaMovement().horizontalDistanceSqr() > 0.015 && this.tickCount % 2 == 0) {
                ServerLevel sl = (ServerLevel) this.level();
                if (this.isInWater()) {
                    sl.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.15, this.getZ(), 2, 0.25, 0.05, 0.25, 0.02);
                } else {
                    BlockState below = this.level().getBlockState(this.getBlockPosBelowThatAffectsMyMovement());
                    BlockState atFeet = this.level().getBlockState(this.blockPosition());
                    if (below.is(Blocks.ICE) || below.is(Blocks.PACKED_ICE) || below.is(Blocks.BLUE_ICE)
                            || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.SNOW) || atFeet.is(Blocks.SNOW)) {
                        sl.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.1, this.getZ(), 2, 0.25, 0.05, 0.25, 0.02);
                    }
                }
            }
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return super.causeFallDamage(fallDistance * (this.isSliding() ? 0.35F : 1.0F), multiplier, source);
    }

    public boolean isSliding() {
        return this.entityData.get(SYNC_SLIDING);
    }

    public void setSliding(boolean sliding) {
        this.entityData.set(SYNC_SLIDING, sliding);
    }

    @Override
    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(SYNC_OWNER).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.entityData.set(SYNC_OWNER, Optional.ofNullable(uuid));
    }

    @Override
    @Nullable
    public LivingEntity getOwner() {
        UUID uuid = this.getOwnerUUID();
        return uuid == null ? null : this.level().getPlayerByUUID(uuid);
    }

    public boolean isTamed() {
        return this.getOwnerUUID() != null;
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        EntityOtterPenguin baby = AvatarEntities.OTTER_PENGUIN.get().create(level);
        if (baby != null && this.getOwnerUUID() != null) {
            baby.setOwnerUUID(this.getOwnerUUID());
        }
        return baby;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID owner = this.getOwnerUUID();
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putBoolean("Tamed", true);
        } else {
            tag.putBoolean("Tamed", false);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            this.setOwnerUUID(tag.getUUID("Owner"));
        }
    }
}
