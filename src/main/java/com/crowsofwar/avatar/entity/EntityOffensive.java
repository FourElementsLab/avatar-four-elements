package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.blocks.tiles.TempBlockEntity;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.IFireEntity;
import com.crowsofwar.avatar.entity.data.OffensiveBehaviour;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class EntityOffensive extends AvatarEntity implements IOffensiveEntity {
    private static final EntityDataAccessor<Float> SYNC_DAMAGE =
            SynchedEntityData.defineId(EntityOffensive.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SYNC_LIFETIME =
            SynchedEntityData.defineId(EntityOffensive.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SYNC_WIDTH =
            SynchedEntityData.defineId(EntityOffensive.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SYNC_HEIGHT =
            SynchedEntityData.defineId(EntityOffensive.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_BEHAVIOR =
            SynchedEntityData.defineId(EntityOffensive.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Boolean> SYNC_PIERCES =
            SynchedEntityData.defineId(EntityOffensive.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SYNC_REDIRECTABLE =
            SynchedEntityData.defineId(EntityOffensive.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SYNC_DISSIPATE =
            SynchedEntityData.defineId(EntityOffensive.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SYNC_EXPLODE =
            SynchedEntityData.defineId(EntityOffensive.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> SYNC_EXPLOSION_SIZE =
            SynchedEntityData.defineId(EntityOffensive.class, EntityDataSerializers.FLOAT);

    private int lifeTicks = 0;
    private float xp = 3.0F;
    private float push = 1.0F;
    private float chiHit = 1.0F;
    private int fireTime = 0;
    private int performanceAmount = 20;
    private ResourceKey<DamageType> damageTypeKey = AvatarDamageSource.FIRE;

    protected EntityOffensive(EntityType<? extends EntityOffensive> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_DAMAGE, 2.0F);
        builder.define(SYNC_LIFETIME, 60);
        builder.define(SYNC_WIDTH, 0.75F);
        builder.define(SYNC_HEIGHT, 0.75F);
        builder.define(SYNC_BEHAVIOR, Optional.of(new OffensiveBehaviour.Idle()));
        builder.define(SYNC_PIERCES, false);
        builder.define(SYNC_REDIRECTABLE, true);
        builder.define(SYNC_DISSIPATE, true);
        builder.define(SYNC_EXPLODE, false);
        builder.define(SYNC_EXPLOSION_SIZE, 0.0F);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(this.getEntityWidth(), this.getEntityHeight());
    }

    protected boolean shouldTickLifetime() {
        return this.getController() == null;
    }

    protected boolean shouldDiscardOnBlockCollision() {
        return this.getController() == null;
    }

    protected boolean shouldCollideWithEntities() {
        return this.getController() == null;
    }

    protected void tryIgniteAtCollision() {
        if (this.level().isClientSide || (!this.setsFires && !this.lightTnt)) {
            return;
        }
        Level level = this.level();
        BlockPos origin = this.blockPosition();
        if (this.lightTnt) {
            for (Direction dir : Direction.values()) {
                BlockPos adj = origin.relative(dir);
                BlockState adjState = level.getBlockState(adj);
                if (adjState.is(Blocks.TNT)) {
                    adjState.onCaughtFire(level, adj, dir.getOpposite(), this.getOwner());
                    level.removeBlock(adj, false);
                }
            }
        }
        if (this.setsFires) {
            boolean isBlueFire = (this instanceof IFireEntity)
                    && FireKarmaHandler.getFireColor(this.getOwner()) == FireColor.BLUE;
            if (isBlueFire) {
                if (level instanceof ServerLevel serverLevel) {
                    FireKarmaHandler.spawnBlueFireImpactParticles(serverLevel, this.getX(), this.getY(), this.getZ(), 10);
                }
                if (FireKarmaHandler.placeSoulFire(level, origin)) {
                    return;
                }
                for (Direction dir : Direction.values()) {
                    BlockPos adj = origin.relative(dir);
                    if (FireKarmaHandler.placeSoulFire(level, adj)) {
                        return;
                    }
                }
                return;
            }
            if (BaseFireBlock.canBePlacedAt(level, origin, Direction.UP)) {
                level.setBlockAndUpdate(origin, BaseFireBlock.getState(level, origin));
                return;
            }
            for (Direction dir : Direction.values()) {
                BlockPos adj = origin.relative(dir);
                if (BaseFireBlock.canBePlacedAt(level, adj, Direction.UP)) {
                    level.setBlockAndUpdate(adj, BaseFireBlock.getState(level, adj));
                    return;
                }
            }
        }
    }

    protected void onCollideWithBlock() {
        this.tryIgniteAtCollision();
        if (this.doesExplode() && this.getExplosionSize() > 0.0F) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), this.getExplosionSize(), Level.ExplosionInteraction.NONE);
        }
    }

    protected void spawnClientParticles() {
    }

    @SuppressWarnings("unchecked")
    @Override
    public void tick() {
        Vec3 prevPos = this.position();
        AABB prevBox = this.getBoundingBox();

        super.tick();
        Behavior<?> behavior = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        if (behavior instanceof OffensiveBehaviour offensiveBehaviour) {
            Behavior<EntityOffensive> next = offensiveBehaviour.onUpdate(this);
            if (next != null && next != offensiveBehaviour) {
                this.setBehaviour((OffensiveBehaviour) next);
            }
        }

        if (this.level().isClientSide) {
            this.spawnClientParticles();
            return;
        }

        if (this.putsOutFires) {
            BlockPos pos = this.blockPosition();
            BlockState atPos = this.level().getBlockState(pos);
            if (atPos.is(Blocks.FIRE) || atPos.is(Blocks.SOUL_FIRE)
                    || (this.level().getBlockEntity(pos) instanceof TempBlockEntity be && be.getRenderBlock().is(Blocks.SOUL_FIRE))) {
                this.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }

        if (this.shouldTickLifetime()) {
            this.lifeTicks++;
            if (this.lifeTicks >= this.getLifeTime()) {
                this.discard();
                return;
            }
        }

        // Check swept entity collisions BEFORE block-collision discard so fast projectiles
        // never tunnel through targets or vanish on a wall behind the target.
        if (this.shouldCollideWithEntities()) {
            Vec3 currPos = this.position();
            AABB currBox = this.getBoundingBox();
            AABB sweptBox = prevBox.minmax(currBox).inflate(0.35);
            List<Entity> collisions = this.level().getEntities(this, sweptBox, this::canCollideWith);
            if (collisions.size() > 1) {
                collisions.sort(Comparator.comparingDouble(e -> e.distanceToSqr(prevPos)));
            }
            LivingEntity owner = this.getOwner();
            double padX = Math.max(0.25, this.getBbWidth() * 0.5 + 0.15);
            double padY = Math.max(0.25, this.getBbHeight() * 0.5 + 0.15);
            Vec3 startCenter = prevPos.add(0.0, this.getBbHeight() * 0.5, 0.0);
            Vec3 endCenter = currPos.add(0.0, this.getBbHeight() * 0.5, 0.0);

            for (Entity hit : collisions) {
                if (!hit.isAlive() || hit.isSpectator()) {
                    continue;
                }
                boolean isValidHit = (owner == null || DamageUtils.isDamageable(owner, hit)) || (hit instanceof EntityShield);
                if (!isValidHit) {
                    continue;
                }
                AABB expandedTarget = hit.getBoundingBox().inflate(padX, padY, padX);
                boolean intersects = expandedTarget.intersects(currBox)
                        || expandedTarget.intersects(prevBox)
                        || expandedTarget.contains(startCenter)
                        || expandedTarget.contains(endCenter)
                        || expandedTarget.clip(startCenter, endCenter).isPresent();
                if (!intersects) {
                    continue;
                }
                this.onCollideWithEntity(hit);
                if (!this.doesPierce() && this.isAlive()) {
                    this.discard();
                    return;
                }
            }
        }

        if ((this.horizontalCollision || this.verticalCollision) && this.shouldDiscardOnBlockCollision()) {
            this.onCollideWithBlock();
            if (this.isAlive()) {
                this.discard();
            }
        }
    }

    protected void onCollideWithEntity(Entity hit) {
        LivingEntity owner = this.getOwner();
        if (owner != null && DamageUtils.isDamageable(owner, hit)) {
            if (this.getDamage() > 0.0F) {
                DamageSource src = AvatarDamageSource.create(this.level(), this.damageTypeKey, this, owner);
                DamageUtils.attackEntity(owner, hit, src, this.getDamage(), this.performanceAmount, this.getAbilityName(), this.xp);
            }
            if (this.fireTime > 0) {
                hit.igniteForSeconds(this.fireTime);
                if ((this instanceof IFireEntity)
                        && FireKarmaHandler.getFireColor(owner) == FireColor.BLUE
                        && this.level() instanceof ServerLevel serverLevel) {
                    FireKarmaHandler.spawnBlueFireImpactParticles(serverLevel, hit.getX(), hit.getY() + hit.getBbHeight() * 0.4, hit.getZ(), 12);
                    FireKarmaHandler.placeSoulFire(serverLevel, hit.blockPosition());
                }
            }
            if (this.putsOutFires && hit.isOnFire()) {
                hit.clearFire();
            }
            if (this.push > 0.0F) {
                Vec3 vel = this.getDeltaMovement();
                Vec3 dir = vel.lengthSqr() > 1.0E-4 ? vel.normalize() : hit.position().subtract(this.position()).normalize();
                double scale = Math.min(2.5, 0.35 * this.push);
                hit.push(dir.x * scale, Math.max(0.15, dir.y * scale + 0.1), dir.z * scale);
                hit.hurtMarked = true;
            }
            if (this.doesExplode() && this.getExplosionSize() > 0.0F) {
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), this.getExplosionSize(), Level.ExplosionInteraction.NONE);
            }
        }
    }

    public int getLifeTicks() {
        return this.lifeTicks;
    }

    @Override
    public float getDamage() {
        return this.entityData.get(SYNC_DAMAGE);
    }

    public void setDamage(float damage) {
        this.entityData.set(SYNC_DAMAGE, damage);
    }

    @Override
    public float getPush() {
        return this.push;
    }

    public void setPush(float push) {
        this.push = push;
    }

    public int getLifeTime() {
        return this.entityData.get(SYNC_LIFETIME);
    }

    public void setLifeTime(int lifetime) {
        this.entityData.set(SYNC_LIFETIME, lifetime);
    }

    public float getEntityWidth() {
        return this.entityData.get(SYNC_WIDTH);
    }

    public float getEntityHeight() {
        return this.entityData.get(SYNC_HEIGHT);
    }

    public void setEntitySize(float width, float height) {
        this.entityData.set(SYNC_WIDTH, width);
        this.entityData.set(SYNC_HEIGHT, height);
        this.refreshDimensions();
    }

    public OffensiveBehaviour getBehaviour() {
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        return b instanceof OffensiveBehaviour ob ? ob : new OffensiveBehaviour.Idle();
    }

    public void setBehaviour(OffensiveBehaviour behaviour) {
        this.entityData.set(SYNC_BEHAVIOR, Optional.ofNullable(behaviour));
    }

    public boolean doesPierce() {
        return this.entityData.get(SYNC_PIERCES);
    }

    public void setPierces(boolean pierces) {
        this.entityData.set(SYNC_PIERCES, pierces);
    }

    public boolean isRedirectable() {
        return this.entityData.get(SYNC_REDIRECTABLE);
    }

    public void setRedirectable(boolean redirectable) {
        this.entityData.set(SYNC_REDIRECTABLE, redirectable);
    }

    public boolean doesDissipate() {
        return this.entityData.get(SYNC_DISSIPATE);
    }

    public void setDissipate(boolean dissipate) {
        this.entityData.set(SYNC_DISSIPATE, dissipate);
    }

    public boolean doesExplode() {
        return this.entityData.get(SYNC_EXPLODE);
    }

    public void setExplode(boolean explode) {
        this.entityData.set(SYNC_EXPLODE, explode);
    }

    public float getExplosionSize() {
        return this.entityData.get(SYNC_EXPLOSION_SIZE);
    }

    public void setExplosionSize(float size) {
        this.entityData.set(SYNC_EXPLOSION_SIZE, size);
    }

    public float getXp() {
        return this.xp;
    }

    public void setXp(float xp) {
        this.xp = xp;
    }

    public float getChiHit() {
        return this.chiHit;
    }

    public void setChiHit(float chiHit) {
        this.chiHit = chiHit;
    }

    public int getFireTime() {
        return this.fireTime;
    }

    public void setFireTime(int fireTime) {
        this.fireTime = fireTime;
    }

    public int getPerformanceAmount() {
        return this.performanceAmount;
    }

    public void setPerformanceAmount(int performanceAmount) {
        this.performanceAmount = performanceAmount;
    }

    public void setDamageTypeKey(ResourceKey<DamageType> damageTypeKey) {
        this.damageTypeKey = damageTypeKey;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) {
            this.setDamage(tag.getFloat("Damage"));
        }
        if (tag.contains("LifeTime")) {
            this.setLifeTime(tag.getInt("LifeTime"));
        }
        this.lifeTicks = tag.getInt("LifeTicks");
        this.xp = tag.getFloat("Xp");
        this.push = tag.getFloat("Push");
        this.chiHit = tag.getFloat("ChiHit");
        this.fireTime = tag.getInt("FireTime");
        this.performanceAmount = tag.getInt("Performance");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", this.getDamage());
        tag.putInt("LifeTime", this.getLifeTime());
        tag.putInt("LifeTicks", this.lifeTicks);
        tag.putFloat("Xp", this.xp);
        tag.putFloat("Push", this.push);
        tag.putFloat("ChiHit", this.chiHit);
        tag.putInt("FireTime", this.fireTime);
        tag.putInt("Performance", this.performanceAmount);
    }
}
