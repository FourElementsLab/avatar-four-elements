package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.LightOrbBehavior;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import java.util.Optional;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class EntityLightOrb extends AvatarEntity {
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_BEHAVIOR =
            SynchedEntityData.defineId(EntityLightOrb.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Float> SYNC_ORB_SIZE =
            SynchedEntityData.defineId(EntityLightOrb.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SYNC_COLOR =
            SynchedEntityData.defineId(EntityLightOrb.class, EntityDataSerializers.INT);

    public EntityLightOrb(EntityType<? extends EntityLightOrb> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_BEHAVIOR, Optional.of(new LightOrbBehavior.Idle()));
        builder.define(SYNC_ORB_SIZE, 0.5F);
        builder.define(SYNC_COLOR, 0xFFFFFF);
    }

    @Override
    public void tick() {
        super.tick();
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        if (b instanceof LightOrbBehavior lob) {
            Behavior<EntityLightOrb> next = lob.onUpdate(this);
            if (next != null && next != lob) {
                this.setBehavior((LightOrbBehavior) next);
            }
        }
    }

    public LightOrbBehavior getBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        return b instanceof LightOrbBehavior lob ? lob : new LightOrbBehavior.Idle();
    }

    public void setBehavior(LightOrbBehavior behavior) {
        this.entityData.set(SYNC_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public float getOrbSize() {
        return this.entityData.get(SYNC_ORB_SIZE);
    }

    public void setOrbSize(float size) {
        this.entityData.set(SYNC_ORB_SIZE, size);
    }

    public int getColor() {
        return this.entityData.get(SYNC_COLOR);
    }

    public void setColor(int rgb) {
        this.entityData.set(SYNC_COLOR, rgb);
    }
}
