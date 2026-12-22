package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.EarthspikesBehavior;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class EntityEarthspike extends EntityOffensive {
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_SPIKE_BEHAVIOR =
            SynchedEntityData.defineId(EntityEarthspike.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Float> SYNC_SIZE =
            SynchedEntityData.defineId(EntityEarthspike.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SYNC_MAX_HEIGHT =
            SynchedEntityData.defineId(EntityEarthspike.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SYNC_MAX_WIDTH =
            SynchedEntityData.defineId(EntityEarthspike.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SYNC_ANGLED =
            SynchedEntityData.defineId(EntityEarthspike.class, EntityDataSerializers.BOOLEAN);

    private int sizeTicks = 0;

    public EntityEarthspike(EntityType<? extends EntityEarthspike> type, Level level) {
        super(type, level);
        this.setAbilityName("earth_spikes");
        this.setElement(Earthbending.ID);
        this.setDamageTypeKey(AvatarDamageSource.EARTHSPIKE);
        this.setPierces(true);
        this.setLifeTime(45);
        this.setEntitySize(0.1F, 0.1F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_SPIKE_BEHAVIOR, Optional.of(new EarthspikesBehavior.Rising()));
        builder.define(SYNC_SIZE, 1.0F);
        builder.define(SYNC_MAX_HEIGHT, 1.5F);
        builder.define(SYNC_MAX_WIDTH, 1.0F);
        builder.define(SYNC_ANGLED, false);
    }

    public boolean shouldDissipate() {
        return this.tickCount >= this.getLifeTime();
    }

    public void dissipate() {
        float h = this.getEntityHeight();
        float w = this.getEntityWidth();
        float nextH = h >= 1.0F ? 0.8F * h / 1.075F : (float) (Math.pow(h, 1.25) / 1.075F);
        float nextW = w >= 1.0F ? 0.8F * w / 1.125F : (float) (Math.pow(w, 1.25) / 1.125F);
        this.setEntitySize(Math.max(0.05F, nextW), Math.max(0.05F, nextH));
        if (this.getEntityHeight() < 0.125F) {
            spawnDebrisParticles(8);
            if (!this.level().isClientSide) {
                this.discard();
            }
        }
    }

    private void spawnDebrisParticles(int count) {
        if (!this.level().isClientSide) {
            return;
        }
        BlockState below = this.level().getBlockState(this.blockPosition().below());
        if (below.isAir()) {
            return;
        }
        BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, below);
        for (int i = 0; i < count; i++) {
            this.level().addParticle(
                    particle,
                    this.getX() + (this.random.nextDouble() - 0.5) * this.getEntityWidth(),
                    this.getY() + 0.1,
                    this.getZ() + (this.random.nextDouble() - 0.5) * this.getEntityWidth(),
                    this.random.nextGaussian() * 0.05,
                    this.random.nextDouble() * 0.12,
                    this.random.nextGaussian() * 0.05
            );
        }
    }

    @Override
    public void tick() {
        // Stationary erupting spike
        this.setDeltaMovement(Vec3.ZERO);

        // Run base AvatarEntity/Entity logic WITHOUT EntityOffensive's premature discard at tickCount >= lifeTime
        // because EntityEarthspike shrinks smoothly via dissipate() after tickCount >= lifeTime!
        if (!this.level().isClientSide) {
            BlockPos pos = this.blockPosition();
            BlockState inState = this.level().getBlockState(pos);
            if (!inState.isAir() && !inState.isSolid()) {
                if (inState.getDestroySpeed(this.level(), pos) == 0.0F) {
                    this.level().destroyBlock(pos, true);
                } else {
                    this.discard();
                    return;
                }
            }
        }

        if (!this.shouldDissipate()) {
            float curH = this.getEntityHeight();
            float curW = this.getEntityWidth();
            float maxH = this.getMaxHeight();
            float maxW = this.getMaxWidth();

            float nextH = curH < maxH ? Math.min(maxH, Math.max(curH + 0.12F, curH * 1.4F)) : maxH;
            float nextW = curW < maxW ? Math.min(maxW, Math.max(curW + 0.08F, curW * 1.35F)) : maxW;
            this.setEntitySize(nextW, nextH);

            if (nextW >= maxW - 0.01F) {
                this.sizeTicks++;
            }
            if (this.sizeTicks <= 1) {
                spawnDebrisParticles(10);
            }

            BlockPos belowPos = this.blockPosition().below();
            if (!this.level().isClientSide && !Earthbending.isBendable(this.level(), belowPos, this.level().getBlockState(belowPos), 2)) {
                this.dissipate();
            }
        } else {
            this.dissipate();
        }

        // Entity collision & upward spike knockback on server
        if (!this.level().isClientSide && this.isAlive()) {
            for (Entity hit : this.level().getEntities(this, this.getBoundingBox().inflate(0.25), this::canCollideWith)) {
                this.onCollideWithEntity(hit);
            }
        }
    }

    @Override
    protected void onCollideWithEntity(Entity hit) {
        LivingEntity owner = this.getOwner();
        if (owner != null && DamageUtils.isDamageable(owner, hit)) {
            boolean wasVulnerable = hit.invulnerableTime <= 0;
            DamageSource src = AvatarDamageSource.create(this.level(), AvatarDamageSource.EARTHSPIKE, this, owner);
            DamageUtils.attackEntity(owner, hit, src, this.getDamage(), this.getPerformanceAmount(), this.getAbilityName(), this.getXp());
            if (wasVulnerable) {
                float knock = Math.max(0.35F, this.getPush() * 0.4F);
                hit.push(
                        (hit.getX() - this.getX()) * 0.15,
                        Math.min(1.1, knock + 0.35),
                        (hit.getZ() - this.getZ()) * 0.15
                );
                hit.hurtMarked = true;
            }
        }
    }

    public void setMaxEntitySize(float maxHeight, float maxWidth) {
        this.entityData.set(SYNC_MAX_HEIGHT, Math.max(0.3F, maxHeight));
        this.entityData.set(SYNC_MAX_WIDTH, Math.max(0.3F, maxWidth));
        this.entityData.set(SYNC_SIZE, maxHeight);
    }

    public float getMaxHeight() {
        return this.entityData.get(SYNC_MAX_HEIGHT);
    }

    public float getMaxWidth() {
        return this.entityData.get(SYNC_MAX_WIDTH);
    }

    public boolean isAngled() {
        return this.entityData.get(SYNC_ANGLED);
    }

    public void setAngled(boolean angled) {
        this.entityData.set(SYNC_ANGLED, angled);
    }

    public EarthspikesBehavior getSpikeBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_SPIKE_BEHAVIOR).orElse(null);
        return b instanceof EarthspikesBehavior eb ? eb : new EarthspikesBehavior.Idle();
    }

    public void setSpikeBehavior(EarthspikesBehavior behavior) {
        this.entityData.set(SYNC_SPIKE_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public float getSize() {
        return this.entityData.get(SYNC_SIZE);
    }

    public void setSize(float size) {
        this.setMaxEntitySize(size, size / 1.5F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MaxHeight")) {
            this.entityData.set(SYNC_MAX_HEIGHT, tag.getFloat("MaxHeight"));
        }
        if (tag.contains("MaxWidth")) {
            this.entityData.set(SYNC_MAX_WIDTH, tag.getFloat("MaxWidth"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("MaxHeight", this.getMaxHeight());
        tag.putFloat("MaxWidth", this.getMaxWidth());
    }
}
