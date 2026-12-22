package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BattlePerformanceScore;
import com.crowsofwar.avatar.bending.bending.earth.Earthbending;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.WallBehavior;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntityWallSegment extends AvatarEntity {
    public static final int MAX_HEIGHT = 16;

    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_BEHAVIOR =
            SynchedEntityData.defineId(EntityWallSegment.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Integer> SYNC_SEGMENT_HEIGHT =
            SynchedEntityData.defineId(EntityWallSegment.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_BLOCKS_OFFSET =
            SynchedEntityData.defineId(EntityWallSegment.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_DIRECTION =
            SynchedEntityData.defineId(EntityWallSegment.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_WALL_ID =
            SynchedEntityData.defineId(EntityWallSegment.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SYNC_BOX_HEIGHT =
            SynchedEntityData.defineId(EntityWallSegment.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<CompoundTag> SYNC_BLOCKS_TAG =
            SynchedEntityData.defineId(EntityWallSegment.class, EntityDataSerializers.COMPOUND_TAG);

    private boolean restrictToVertical = true;
    private Vec3 initialPos = Vec3.ZERO;
    private boolean initialPosSet = false;
    private boolean blocksRestored = false;

    public EntityWallSegment(EntityType<? extends EntityWallSegment> type, Level level) {
        super(type, level);
        this.setAbilityName("wall");
        this.setElement(Earthbending.ID);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_BEHAVIOR, Optional.of(new WallBehavior.Rising()));
        builder.define(SYNC_SEGMENT_HEIGHT, 4);
        builder.define(SYNC_BLOCKS_OFFSET, 0);
        builder.define(SYNC_DIRECTION, Direction.NORTH.get3DDataValue());
        builder.define(SYNC_WALL_ID, -1);
        builder.define(SYNC_BOX_HEIGHT, 3.0F);

        CompoundTag defaultBlocks = new CompoundTag();
        int[] ids = new int[MAX_HEIGHT];
        Arrays.fill(ids, Block.getId(Blocks.AIR.defaultBlockState()));
        defaultBlocks.putIntArray("Ids", ids);
        builder.define(SYNC_BLOCKS_TAG, defaultBlocks);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SYNC_BOX_HEIGHT.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float h = Math.max(0.5F, this.entityData.get(SYNC_BOX_HEIGHT));
        return EntityDimensions.scalable(0.95F, h);
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    public void attachToWall(EntityWall wall) {
        this.entityData.set(SYNC_WALL_ID, wall.getId());
        wall.addSegment(this);
    }

    @Nullable
    public EntityWall getWall() {
        int id = this.entityData.get(SYNC_WALL_ID);
        if (id < 0) {
            return null;
        }
        Entity ent = this.level().getEntity(id);
        return ent instanceof EntityWall wall ? wall : null;
    }

    public BlockState getBlock(int index) {
        if (index < 0 || index >= MAX_HEIGHT) {
            return Blocks.AIR.defaultBlockState();
        }
        int[] ids = this.entityData.get(SYNC_BLOCKS_TAG).getIntArray("Ids");
        if (index >= ids.length) {
            return Blocks.AIR.defaultBlockState();
        }
        BlockState state = Block.stateById(ids[index]);
        return state != null ? state : Blocks.AIR.defaultBlockState();
    }

    public void setBlock(int index, @Nullable BlockState state) {
        if (index < 0 || index >= MAX_HEIGHT) {
            return;
        }
        CompoundTag current = this.entityData.get(SYNC_BLOCKS_TAG).copy();
        int[] ids = current.getIntArray("Ids");
        if (ids.length < MAX_HEIGHT) {
            int[] expanded = new int[MAX_HEIGHT];
            Arrays.fill(expanded, Block.getId(Blocks.AIR.defaultBlockState()));
            System.arraycopy(ids, 0, expanded, 0, ids.length);
            ids = expanded;
        }
        ids[index] = Block.getId(state == null ? Blocks.AIR.defaultBlockState() : state);
        current.putIntArray("Ids", ids);
        this.entityData.set(SYNC_BLOCKS_TAG, current);
    }

    /** Legacy single-block accessor kept for compatibility. */
    public BlockState getBlockState() {
        for (int i = this.getSegmentHeight() - 1; i >= 0; i--) {
            BlockState s = this.getBlock(i);
            if (!s.isAir()) {
                return s;
            }
        }
        return Blocks.STONE.defaultBlockState();
    }

    public void setBlockState(BlockState state) {
        this.setBlock(0, state);
    }

    public int getSegmentHeight() {
        return Math.max(1, Math.min(MAX_HEIGHT, this.entityData.get(SYNC_SEGMENT_HEIGHT)));
    }

    public void setSegmentHeight(int height) {
        this.entityData.set(SYNC_SEGMENT_HEIGHT, Math.max(1, Math.min(MAX_HEIGHT, height)));
    }

    public int getWallHeight() {
        return this.getSegmentHeight();
    }

    public void setWallHeight(int height) {
        this.setSegmentHeight(height);
    }

    public float getBoxHeight() {
        return this.entityData.get(SYNC_BOX_HEIGHT);
    }

    public void setBoxHeight(float height) {
        this.entityData.set(SYNC_BOX_HEIGHT, Math.max(0.5F, height));
        this.refreshDimensions();
    }

    public int getBlocksOffset() {
        return this.entityData.get(SYNC_BLOCKS_OFFSET);
    }

    public void setBlocksOffset(int offset) {
        this.entityData.set(SYNC_BLOCKS_OFFSET, offset);
    }

    public Direction getDirection() {
        Direction d = Direction.from3DDataValue(this.entityData.get(SYNC_DIRECTION));
        return d.getAxis().isVertical() ? Direction.NORTH : d;
    }

    public void setDirection(Direction dir) {
        if (dir == null || dir.getAxis().isVertical()) {
            dir = Direction.NORTH;
        }
        this.entityData.set(SYNC_DIRECTION, dir.get3DDataValue());
    }

    public boolean isRestrictToVertical() {
        return this.restrictToVertical;
    }

    public void setRestrictToVertical(boolean restrict) {
        this.restrictToVertical = restrict;
    }

    public Vec3 getInitialPos() {
        return this.initialPos;
    }

    public void setInitialPos(Vec3 pos) {
        this.initialPos = pos;
        this.initialPosSet = true;
    }

    public WallBehavior getBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        return b instanceof WallBehavior wb ? wb : new WallBehavior.Waiting();
    }

    public void setBehavior(WallBehavior behavior) {
        this.entityData.set(SYNC_BEHAVIOR, Optional.ofNullable(behavior));
        if (behavior instanceof WallBehavior.Drop && !this.level().isClientSide && this.getOwner() != null) {
            BendingData data = BendingData.getFromEntity(this.getOwner());
            if (data != null) {
                data.removeStatusControl(StatusControlController.DROP_WALL);
                data.removeStatusControl(StatusControlController.PLACE_WALL);
                data.removeStatusControl(StatusControlController.SHOOT_WALL);
                data.removeStatusControl(StatusControlController.PUSH_WALL);
                data.removeStatusControl(StatusControlController.PULL_WALL);
            }
        }
    }

    public void dropBlocks() {
        if (this.blocksRestored || this.level().isClientSide) {
            return;
        }
        this.blocksRestored = true;
        int baseX = (int) Math.floor(this.getX());
        int baseY = (int) Math.round(this.initialPosSet ? this.initialPos.y : this.getY());
        int baseZ = (int) Math.floor(this.getZ());
        for (int i = 0; i < this.getSegmentHeight(); i++) {
            BlockState state = this.getBlock(i);
            if (!state.isAir()) {
                BlockPos target = new BlockPos(baseX, baseY + i + this.getBlocksOffset(), baseZ);
                if (this.level().isInWorldBounds(target)) {
                    this.level().setBlock(target, state, 3);
                }
            }
        }
    }

    public void placeBlocks() {
        if (this.blocksRestored || this.level().isClientSide) {
            return;
        }
        this.blocksRestored = true;
        int baseX = (int) Math.floor(this.getX());
        int baseY = (int) Math.round(this.getY());
        int baseZ = (int) Math.floor(this.getZ());
        for (int i = 0; i < this.getSegmentHeight(); i++) {
            BlockState state = this.getBlock(i);
            if (!state.isAir()) {
                BlockPos target = new BlockPos(baseX, baseY + i + this.getBlocksOffset(), baseZ);
                if (this.level().isInWorldBounds(target)) {
                    this.level().setBlock(target, state, 3);
                }
            }
        }
    }

    @Override
    public void tick() {
        if (!this.initialPosSet) {
            this.initialPos = this.position();
            this.initialPosSet = true;
        }

        if (this.restrictToVertical) {
            Vec3 v = this.getDeltaMovement();
            this.setDeltaMovement(0.0, v.y, 0.0);
        }

        Behavior<?> b = this.entityData.get(SYNC_BEHAVIOR).orElse(null);
        if (b instanceof WallBehavior wb) {
            Behavior<EntityWallSegment> next = wb.onUpdate(this);
            if (next != null && next != wb && !this.level().isClientSide) {
                this.setBehavior((WallBehavior) next);
            }
        }

        super.tick();

        if (!this.level().isClientSide) {
            if (this.getOwner() == null || !this.getOwner().isAlive()) {
                this.dropBlocks();
                this.discard();
                return;
            }
            handleEntityCollisions();
        }
    }

    private void handleEntityCollisions() {
        List<Entity> collisions = this.level().getEntities(this, this.getBoundingBox().inflate(0.15), this::canCollideWith);
        Direction dir = this.getDirection();
        boolean ns = dir == Direction.NORTH || dir == Direction.SOUTH;
        for (Entity hit : collisions) {
            if (hit == this.getOwner()) {
                if (this.getBehavior() instanceof WallBehavior.Rising) {
                    hit.setDeltaMovement(hit.getDeltaMovement().x, Math.max(hit.getDeltaMovement().y, 0.3), hit.getDeltaMovement().z);
                    hit.hurtMarked = true;
                }
                continue;
            }
            if (hit instanceof EntityOffensive offensive) {
                offensive.discard();
                LivingEntity owner = this.getOwner();
                if (owner != null) {
                    BendingData data = BendingData.getFromEntity(owner);
                    if (data != null) {
                        data.getAbilityData("wall").addXp(3.0F);
                        BattlePerformanceScore.addLargeScore(owner);
                    }
                }
                continue;
            }
            double amt = 0.25;
            if (ns) {
                double sign = hit.getZ() >= this.getZ() ? 1.0 : -1.0;
                hit.setDeltaMovement(hit.getDeltaMovement().x, 0.05, sign * amt);
            } else {
                double sign = hit.getX() >= this.getX() ? 1.0 : -1.0;
                hit.setDeltaMovement(sign * amt, 0.05, hit.getDeltaMovement().z);
            }
            hit.hurtMarked = true;
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!this.level().isClientSide && player.isCreative() && player.isShiftKeyDown()) {
            EntityWall wall = this.getWall();
            if (wall != null) {
                wall.discardWall();
            } else {
                this.dropBlocks();
                this.discard();
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        if (entity == this || entity instanceof EntityWall || entity instanceof EntityWallSegment) {
            return false;
        }
        LivingEntity owner = this.getOwner();
        if (owner != null && entity instanceof AvatarEntity avEnt && avEnt.getOwner() == owner) {
            AbilityData data = AbilityData.get(owner, "wall");
            if (data != null && data.isMaxLevel() && data.getPath() == AbilityData.AbilityTreePath.FIRST) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SegHeight")) {
            this.setSegmentHeight(tag.getInt("SegHeight"));
        }
        if (tag.contains("BlocksOffset")) {
            this.setBlocksOffset(tag.getInt("BlocksOffset"));
        }
        if (tag.contains("BoxHeight")) {
            this.setBoxHeight(tag.getFloat("BoxHeight"));
        }
        if (tag.contains("Direction")) {
            this.setDirection(Direction.from3DDataValue(tag.getInt("Direction")));
        }
        if (tag.contains("BlocksTag")) {
            this.entityData.set(SYNC_BLOCKS_TAG, tag.getCompound("BlocksTag"));
        }
        if (tag.contains("InitX")) {
            this.setInitialPos(new Vec3(tag.getDouble("InitX"), tag.getDouble("InitY"), tag.getDouble("InitZ")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SegHeight", this.getSegmentHeight());
        tag.putInt("BlocksOffset", this.getBlocksOffset());
        tag.putFloat("BoxHeight", this.getBoxHeight());
        tag.putInt("Direction", this.getDirection().get3DDataValue());
        tag.put("BlocksTag", this.entityData.get(SYNC_BLOCKS_TAG).copy());
        tag.putDouble("InitX", this.initialPos.x);
        tag.putDouble("InitY", this.initialPos.y);
        tag.putDouble("InitZ", this.initialPos.z);
    }
}
