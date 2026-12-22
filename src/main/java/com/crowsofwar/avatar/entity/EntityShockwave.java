package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.ShockwaveBehaviour;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.damageutils.DamageUtils;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntityShockwave extends EntityOffensive {
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_SHOCKWAVE_BEHAVIOR =
            SynchedEntityData.defineId(EntityShockwave.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Float> SYNC_RANGE =
            SynchedEntityData.defineId(EntityShockwave.class, EntityDataSerializers.FLOAT);

    private final Set<Integer> hitEntityIds = new HashSet<>();

    public EntityShockwave(EntityType<? extends EntityShockwave> type, Level level) {
        super(type, level);
        this.setPierces(true);
        this.setLifeTime(20);
        this.setDamageTypeKey(AvatarDamageSource.AIR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_SHOCKWAVE_BEHAVIOR, Optional.of(new ShockwaveBehaviour.Expanding()));
        builder.define(SYNC_RANGE, 4.0F);
    }

    @Override
    protected boolean shouldDiscardOnBlockCollision() {
        return false;
    }

    @Override
    protected void spawnClientParticles() {
        float radius = this.getEntityWidth() * 0.5F;
        int count = Math.max(8, (int) (radius * 5.0F));
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0 * i) / count;
            double px = this.getX() + Math.cos(angle) * radius;
            double pz = this.getZ() + Math.sin(angle) * radius;
            this.level().addParticle(ParticleTypes.CLOUD, px, this.getY() + 0.2, pz, Math.cos(angle) * 0.15, 0.04, Math.sin(angle) * 0.15);
        }
    }

    @Override
    protected void onCollideWithEntity(Entity hit) {
        if (!this.hitEntityIds.add(hit.getId())) {
            return;
        }
        LivingEntity owner = this.getOwner();
        if (owner != null && DamageUtils.isDamageable(owner, hit)) {
            if (this.getDamage() > 0.0F) {
                DamageSource src = AvatarDamageSource.causeAirDamage(this.level(), this, owner);
                DamageUtils.attackEntity(owner, hit, src, this.getDamage(), this.getPerformanceAmount(), this.getAbilityName(), this.getXp());
            }
            Vec3 away = hit.position().subtract(this.position());
            Vec3 dir = away.lengthSqr() > 1.0E-4 ? away.normalize() : new Vec3(0.0, 1.0, 0.0);
            double pushScale = Math.max(0.8, 0.5 * this.getPush());
            hit.push(dir.x * pushScale, Math.max(0.35, dir.y * pushScale + 0.25), dir.z * pushScale);
            hit.hurtMarked = true;
        }
    }

    @Override
    public void tick() {
        super.tick();
        Behavior<?> b = this.entityData.get(SYNC_SHOCKWAVE_BEHAVIOR).orElse(null);
        if (b instanceof ShockwaveBehaviour sb) {
            Behavior<EntityShockwave> next = sb.onUpdate(this);
            if (next != null && next != sb) {
                this.setShockwaveBehavior((ShockwaveBehaviour) next);
            }
        }
    }

    public ShockwaveBehaviour getShockwaveBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_SHOCKWAVE_BEHAVIOR).orElse(null);
        return b instanceof ShockwaveBehaviour sb ? sb : new ShockwaveBehaviour.Expanding();
    }

    public void setShockwaveBehavior(ShockwaveBehaviour behavior) {
        this.entityData.set(SYNC_SHOCKWAVE_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public float getRange() {
        return this.entityData.get(SYNC_RANGE);
    }

    public void setRange(float range) {
        this.entityData.set(SYNC_RANGE, range);
    }
}
