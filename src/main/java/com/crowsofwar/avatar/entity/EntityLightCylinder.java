package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.LightCylinderBehaviour;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import java.util.Optional;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class EntityLightCylinder extends AvatarEntity {
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_BEHAVIOR =
            SynchedEntityData.defineId(EntityLightCylinder.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Float> SYNC_RADIUS =
            SynchedEntityData.defineId(EntityLightCylinder.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SYNC_LENGTH =
            SynchedEntityData.defineId(EntityLightCylinder.class, EntityDataSerializers.FLOAT);

    public EntityLightCylinder(EntityType<? extends EntityLightCylinder> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_BEHAVIOR, Optional.of(new LightCylinderBehaviour.Idle()));
        builder.define(SYNC_RADIUS, 0.5F);
        builder.define(SYNC_LENGTH, 2.0F);
    }

    @Override
    public void tick() {
        super.tick();
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        if (b instanceof LightCylinderBehaviour lcb) {
            Behavior<EntityLightCylinder> next = lcb.onUpdate(this);
            if (next != null && next != lcb) {
                this.setBehavior((LightCylinderBehaviour) next);
            }
        }
    }

    public LightCylinderBehaviour getBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        return b instanceof LightCylinderBehaviour lcb ? lcb : new LightCylinderBehaviour.Idle();
    }

    public void setBehavior(LightCylinderBehaviour behavior) {
        this.entityData.set(SYNC_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public float getCylinderRadius() {
        return this.entityData.get(SYNC_RADIUS);
    }

    public void setCylinderRadius(float radius) {
        this.entityData.set(SYNC_RADIUS, radius);
    }

    public float getCylinderLength() {
        return this.entityData.get(SYNC_LENGTH);
    }

    public void setCylinderLength(float length) {
        this.entityData.set(SYNC_LENGTH, length);
    }
}
