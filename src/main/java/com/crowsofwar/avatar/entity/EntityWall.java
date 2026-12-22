package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntityWall extends AvatarEntity {
    private static final EntityDataAccessor<Integer> SYNC_DIRECTION =
            SynchedEntityData.defineId(EntityWall.class, EntityDataSerializers.INT);

    private final List<EntityWallSegment> segments = new ArrayList<>();
    private boolean dropTypePlace = false;
    private boolean cleanedUp = false;

    public EntityWall(EntityType<? extends EntityWall> type, Level level) {
        super(type, level);
        this.setAbilityName("wall");
        this.setElement(Earthbending.ID);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_DIRECTION, Direction.NORTH.get3DDataValue());
    }

    public void addSegment(EntityWallSegment segment) {
        if (segment != null && !this.segments.contains(segment)) {
            this.segments.add(segment);
        }
    }

    @Nullable
    public EntityWallSegment getSegment(int index) {
        if (index < 0 || index >= this.segments.size()) {
            return null;
        }
        return this.segments.get(index);
    }

    public List<EntityWallSegment> getSegments() {
        return Collections.unmodifiableList(this.segments);
    }

    public Direction getDirection() {
        Direction dir = Direction.from3DDataValue(this.entityData.get(SYNC_DIRECTION));
        return dir.getAxis().isVertical() ? Direction.NORTH : dir;
    }

    public void setDirection(Direction direction) {
        if (direction == null || direction.getAxis().isVertical()) {
            direction = Direction.NORTH;
        }
        this.entityData.set(SYNC_DIRECTION, direction.get3DDataValue());
    }

    public void setDropTypePlace(boolean place) {
        this.dropTypePlace = place;
    }

    public boolean isDropTypePlace() {
        return this.dropTypePlace;
    }

    @Override
    @Nullable
    public LivingEntity getController() {
        return this.getOwner();
    }

    @Override
    public void tick() {
        this.setVelocity(Vec3.ZERO);
        super.tick();
        if (!this.level().isClientSide) {
            if (this.getOwner() == null || !this.getOwner().isAlive()) {
                this.discardWall();
                return;
            }
            this.segments.removeIf(seg -> seg == null || !seg.isAlive());
            if (this.tickCount > 5 && this.segments.isEmpty()) {
                this.discardWall();
            }
        }
    }

    public void discardWall() {
        if (this.cleanedUp) {
            return;
        }
        this.cleanedUp = true;
        if (!this.level().isClientSide) {
            for (EntityWallSegment seg : new ArrayList<>(this.segments)) {
                if (seg != null && seg.isAlive()) {
                    if (this.dropTypePlace) {
                        seg.placeBlocks();
                    } else {
                        seg.dropBlocks();
                    }
                    seg.discard();
                }
            }
            this.segments.clear();
            removeWallStatusControls();
        }
        this.discard();
    }

    private void removeWallStatusControls() {
        LivingEntity owner = this.getOwner();
        if (owner == null) {
            return;
        }
        // Only remove status controls if the player has no other active walls
        List<EntityWall> otherWalls = this.level().getEntitiesOfClass(
                EntityWall.class,
                owner.getBoundingBox().inflate(64.0),
                w -> w != this && w.isAlive() && w.getOwner() == owner
        );
        if (otherWalls.isEmpty()) {
            BendingData data = BendingData.getFromEntity(owner);
            if (data != null) {
                data.removeStatusControl(StatusControlController.DROP_WALL);
                data.removeStatusControl(StatusControlController.PLACE_WALL);
                data.removeStatusControl(StatusControlController.SHOOT_WALL);
                data.removeStatusControl(StatusControlController.PUSH_WALL);
                data.removeStatusControl(StatusControlController.PULL_WALL);
            }
        }
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return super.canCollideWith(entity) && !(entity instanceof EntityWall) && !(entity instanceof EntityWallSegment);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Direction")) {
            this.setDirection(Direction.from3DDataValue(tag.getInt("Direction")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Direction", this.getDirection().get3DDataValue());
    }
}
