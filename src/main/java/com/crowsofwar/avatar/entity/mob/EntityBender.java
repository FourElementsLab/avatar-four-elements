package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BenderEntityComponent;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public abstract class EntityBender extends PathfinderMob {
    private static final EntityDataAccessor<Integer> SYNC_LEVEL =
            SynchedEntityData.defineId(EntityBender.class, EntityDataSerializers.INT);

    @Nullable
    private Bender bender;

    protected EntityBender(EntityType<? extends EntityBender> type, Level level) {
        super(type, level);
        UUID element = this.getElement();
        if (element != null) {
            this.getData().addBendingId(element);
            this.getData().setActiveBendingId(element);
        }
    }

    protected Bender initBender() {
        return new BenderEntityComponent(this);
    }

    public static AttributeSupplier.Builder createBaseBenderAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_LEVEL, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.getBender().onUpdate();
        }
    }

    @Nullable
    public abstract UUID getElement();

    public void applyAbilityLevels(int level) {
    }

    public void applyModifiers(int level) {
    }

    public int getBenderLevel() {
        return this.entityData.get(SYNC_LEVEL);
    }

    public void setBenderLevel(int level) {
        this.entityData.set(SYNC_LEVEL, Math.max(1, level));
    }

    public Bender getBender() {
        if (this.bender == null) {
            this.bender = this.initBender();
        }
        return this.bender;
    }

    public BendingData getData() {
        return this.getBender().getData();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BenderLevel", this.getBenderLevel());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BenderLevel")) {
            this.setBenderLevel(tag.getInt("BenderLevel"));
        }
    }
}
