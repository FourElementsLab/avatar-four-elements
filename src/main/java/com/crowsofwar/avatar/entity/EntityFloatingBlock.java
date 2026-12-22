package com.crowsofwar.avatar.entity;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.entity.data.FloatingBlockBehavior;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import java.util.Optional;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class EntityFloatingBlock extends EntityOffensive {
    private static final EntityDataAccessor<BlockState> SYNC_BLOCK_STATE =
            SynchedEntityData.defineId(EntityFloatingBlock.class, AvatarDataSerializers.BLOCK_STATE_SERIALIZER);
    private static final EntityDataAccessor<Optional<Behavior<?>>> SYNC_FLOATING_BEHAVIOR =
            SynchedEntityData.defineId(EntityFloatingBlock.class, AvatarDataSerializers.BEHAVIOR_SERIALIZER);
    private static final EntityDataAccessor<Integer> SYNC_PLACE_ID =
            SynchedEntityData.defineId(EntityFloatingBlock.class, EntityDataSerializers.INT);

    private boolean dropItem = true;

    public EntityFloatingBlock(EntityType<? extends EntityFloatingBlock> type, Level level) {
        super(type, level);
        this.setAbilityName("earth_control");
        this.setElement(BendingStyleIds.EARTH);
        this.setDamageTypeKey(AvatarDamageSource.FLOATING_BLOCK);
        this.setLifeTime(2400);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_BLOCK_STATE, Blocks.STONE.defaultBlockState());
        builder.define(SYNC_FLOATING_BEHAVIOR, Optional.of(new FloatingBlockBehavior.Fall()));
        builder.define(SYNC_PLACE_ID, 0);
    }

    @Override
    @Nullable
    public LivingEntity getController() {
        return this.getFloatingBehavior() instanceof FloatingBlockBehavior.PlayerControlled ? this.getOwner() : null;
    }

    @Override
    public void tick() {
        super.tick();
        Behavior<?> b = this.entityData.get(SYNC_FLOATING_BEHAVIOR).orElse(null);
        if (b instanceof FloatingBlockBehavior fb) {
            Behavior<EntityFloatingBlock> next = fb.onUpdate(this);
            if (next != null && next != fb) {
                this.setFloatingBehavior((FloatingBlockBehavior) next);
            }
        }
    }

    public BlockState getBlockState() {
        return this.entityData.get(SYNC_BLOCK_STATE);
    }

    public void setBlockState(BlockState state) {
        this.entityData.set(SYNC_BLOCK_STATE, state);
    }

    public FloatingBlockBehavior getFloatingBehavior() {
        Behavior<?> b = this.entityData.get(SYNC_FLOATING_BEHAVIOR).orElse(null);
        return b instanceof FloatingBlockBehavior fb ? fb : new FloatingBlockBehavior.Fall();
    }

    public void setFloatingBehavior(FloatingBlockBehavior behavior) {
        this.entityData.set(SYNC_FLOATING_BEHAVIOR, Optional.ofNullable(behavior));
    }

    public int getPlaceId() {
        return this.entityData.get(SYNC_PLACE_ID);
    }

    public void setPlaceId(int placeId) {
        this.entityData.set(SYNC_PLACE_ID, placeId);
    }

    public boolean doesDropItem() {
        return this.dropItem;
    }

    public void setDropItem(boolean dropItem) {
        this.dropItem = dropItem;
    }
}
