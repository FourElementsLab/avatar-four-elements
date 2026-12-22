package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.spirit.SpiritProjectionHandler;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Dual-purpose spirit entity:
 * 1. Physical meditating body left behind by a player during Astral Projection (SYNC_CUTSCENE_AVATAR == -1).
 * 2. Misty Past Avatar silhouette summoned inside the Spirit Realm cutscenes (SYNC_CUTSCENE_AVATAR in 0..3).
 */
public class EntitySpiritBody extends PathfinderMob {
    private static final double AGGRO_SCAN_RADIUS = 24.0;
    private static final DustParticleOptions ASTRAL_DUST = new DustParticleOptions(new Vector3f(0.35F, 0.88F, 1.0F), 1.1F);
    private static final DustParticleOptions MIST_DUST = new DustParticleOptions(new Vector3f(0.72F, 0.94F, 1.0F), 1.35F);

    private static final EntityDataAccessor<Optional<UUID>> SYNC_OWNER =
            SynchedEntityData.defineId(EntitySpiritBody.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> SYNC_CUTSCENE_AVATAR =
            SynchedEntityData.defineId(EntitySpiritBody.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SYNC_CUTSCENE_ALPHA =
            SynchedEntityData.defineId(EntitySpiritBody.class, EntityDataSerializers.FLOAT);

    public EntitySpiritBody(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ARMOR, 0.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_OWNER, Optional.empty());
        builder.define(SYNC_CUTSCENE_AVATAR, -1);
        builder.define(SYNC_CUTSCENE_ALPHA, 1.0F);
    }

    @Override
    protected void registerGoals() {
        // Meditating body and cutscene silhouettes do not move or attack
    }

    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(SYNC_OWNER).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.entityData.set(SYNC_OWNER, Optional.ofNullable(uuid));
    }

    public boolean isCutsceneGhost() {
        return this.entityData.get(SYNC_CUTSCENE_AVATAR) >= 0;
    }

    public int getCutsceneAvatarIndex() {
        return this.entityData.get(SYNC_CUTSCENE_AVATAR);
    }

    public void setCutsceneAvatarIndex(int index) {
        this.entityData.set(SYNC_CUTSCENE_AVATAR, index);
        if (index >= 0) {
            this.setNoGravity(true);
            this.setInvulnerable(true);
            this.setSilent(true);
        }
    }

    public float getCutsceneAlpha() {
        return this.entityData.get(SYNC_CUTSCENE_ALPHA);
    }

    public void setCutsceneAlpha(float alpha) {
        this.entityData.set(SYNC_CUTSCENE_ALPHA, Mth.clamp(alpha, 0.0F, 1.0F));
    }

    @Override
    public boolean isPickable() {
        return !this.isCutsceneGhost();
    }

    @Override
    public boolean isAttackable() {
        return !this.isCutsceneGhost();
    }

    @Override
    public boolean isInvulnerable() {
        return this.isCutsceneGhost() || super.isInvulnerable();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return !this.isCutsceneGhost() && super.shouldBeSaved();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isCutsceneGhost()) {
            this.setDeltaMovement(Vec3.ZERO);
            this.fallDistance = 0.0F;
            if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
                // Real volumetric fog is rendered on the client (SpiritRealmClientHandler); keep figures clean
                // Safety auto-cleanup if a cutscene ghost is somehow left behind for over 60 seconds
                if (this.tickCount > 1200) {
                    this.discard();
                }
            }
            return;
        }

        Vec3 vel = this.getDeltaMovement();
        this.setDeltaMovement(0.0, vel.y, 0.0);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            if (this.tickCount % 6 == 0) {
                double angle = this.tickCount * 0.25;
                double ox = Math.cos(angle) * 0.55;
                double oz = Math.sin(angle) * 0.55;
                serverLevel.sendParticles(ASTRAL_DUST, this.getX() + ox, this.getY() + 0.75, this.getZ() + oz, 2, 0.08, 0.15, 0.08, 0.01);
            }
            if (this.tickCount % 16 == 0) {
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1.15, this.getZ(), 1, 0.18, 0.12, 0.18, 0.005);
            }
            // Clean up orphaned body if owner is no longer projecting
            UUID ownerId = this.getOwnerUUID();
            if (this.tickCount > 10 && (ownerId == null || !SpiritProjectionHandler.isProjecting(ownerId))) {
                this.discard();
                return;
            }
            // Every 10 ticks, force nearby hostile mobs within 24 blocks to target and pathfind to this physical body
            if (ownerId != null && this.tickCount % 10 == 0) {
                for (Mob mob : serverLevel.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(AGGRO_SCAN_RADIUS))) {
                    if (mob == this || !mob.isAlive()) {
                        continue;
                    }
                    if (mob.getTarget() != null && ownerId.equals(mob.getTarget().getUUID())) {
                        mob.setTarget(this);
                        mob.getNavigation().moveTo(this, 1.0);
                        Avatar.LOGGER.info("[AvatarAstral] Redirected mob {} from spirit {} to EntitySpiritBody at ({}, {}, {})",
                                mob.getType().toShortString(), ownerId,
                                String.format("%.1f", this.getX()), String.format("%.1f", this.getY()), String.format("%.1f", this.getZ()));
                    } else if (mob instanceof Enemy
                            && mob.getTarget() == null
                            && mob.distanceToSqr(this) <= AGGRO_SCAN_RADIUS * AGGRO_SCAN_RADIUS) {
                        mob.setTarget(this);
                        mob.getNavigation().moveTo(this, 1.0);
                        Avatar.LOGGER.info("[AvatarAstral] Aggroed hostile mob {} onto EntitySpiritBody at ({}, {}, {})",
                                mob.getType().toShortString(),
                                String.format("%.1f", this.getX()), String.format("%.1f", this.getY()), String.format("%.1f", this.getZ()));
                    }
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isCutsceneGhost() || this.level().isClientSide || amount <= 0.0F) {
            return false;
        }
        boolean handled = SpiritProjectionHandler.onBodyDamaged(this, source, amount);
        if (handled) {
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID ownerId = this.getOwnerUUID();
        if (ownerId != null) {
            tag.putUUID("OwnerUUID", ownerId);
        }
        tag.putInt("CutsceneAvatar", this.getCutsceneAvatarIndex());
        tag.putFloat("CutsceneAlpha", this.getCutsceneAlpha());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("OwnerUUID")) {
            this.setOwnerUUID(tag.getUUID("OwnerUUID"));
        }
        if (tag.contains("CutsceneAvatar")) {
            this.setCutsceneAvatarIndex(tag.getInt("CutsceneAvatar"));
        }
        if (tag.contains("CutsceneAlpha")) {
            this.setCutsceneAlpha(tag.getFloat("CutsceneAlpha"));
        }
    }
}
