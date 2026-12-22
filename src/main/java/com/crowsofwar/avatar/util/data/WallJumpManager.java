package com.crowsofwar.avatar.util.data;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.registry.AvatarParticles;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class WallJumpManager {
    public static final ResourceLocation AIR_WALL_JUMP_PARTICLE = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "flash");
    private static final int DEFAULT_WALL_JUMP_DELAY = 3;   // Responsive 0.15s in-air threshold
    private static final long WALL_JUMP_COOLDOWN_TICKS = 6L; // Short cooldown allows chaining wall climbs

    private static final Map<UUID, Long> LAST_WALL_JUMP_TICK = new ConcurrentHashMap<>();

    private final Bender bender;

    public WallJumpManager(Bender bender) {
        this.bender = bender;
    }

    public void doWallJump(@Nullable ResourceLocation particleType) {
        Level level = this.bender.getLevel();
        LivingEntity entity = this.bender.getEntity();
        Vec3 pushNormal = this.getWallPushNormal();
        BlockState state = this.getHorizontalCollisionBlockState();

        if (pushNormal == null || state == null) {
            return;
        }

        // Climb predominantly UPWARD with a gentle push off the wall (never flinging backwards!)
        Vec3 look = entity.getLookAngle();
        Vec3 lookHoriz = new Vec3(look.x, 0.0, look.z);
        if (lookHoriz.lengthSqr() > 1.0E-4) {
            lookHoriz = lookHoriz.normalize();
        } else {
            lookHoriz = Vec3.ZERO;
        }

        // Gentle horizontal separation from the wall + slight steering along the wall if looking sideways
        Vec3 lateral = lookHoriz.subtract(pushNormal.scale(lookHoriz.dot(pushNormal)));
        Vec3 horizVel = pushNormal.scale(0.38).add(lateral.scale(0.28));
        double lift = Math.max(0.92, Math.min(1.12, 0.96 + Math.max(0.0, look.y) * 0.22));

        entity.setDeltaMovement(horizVel.x, lift, horizVel.z);
        entity.fallDistance = 0.0F;
        entity.hurtMarked = true;

        LAST_WALL_JUMP_TICK.put(entity.getUUID(), level.getGameTime());

        if (level instanceof ServerLevel sl) {
            Vec3 contact = entity.position().add(0.0, 0.85, 0.0).subtract(pushNormal.scale(0.35));
            sl.sendParticles(AvatarParticles.AIR.get(), contact.x, contact.y, contact.z, 14, 0.25, 0.3, 0.25, 0.12);
            sl.sendParticles(ParticleTypes.CLOUD, contact.x, contact.y, contact.z, 6, 0.2, 0.2, 0.2, 0.05);
        }

        level.playSound(
                null,
                entity.blockPosition(),
                SoundEvents.WIND_CHARGE_THROW,
                SoundSource.PLAYERS,
                0.95F,
                1.25F
        );
        level.playSound(
                null,
                entity.blockPosition(),
                state.getSoundType(level, entity.blockPosition(), entity).getStepSound(),
                SoundSource.PLAYERS,
                0.9F,
                0.85F
        );

        this.bender.getData().getMiscData().addFallAbsorption(6.0F);
    }

    public boolean canWallJump() {
        LivingEntity entity = this.bender.getEntity();
        if (entity.onGround()) {
            return false;
        }
        if (this.getWallPushNormal() == null) {
            return false;
        }
        long now = entity.level().getGameTime();
        Long last = LAST_WALL_JUMP_TICK.get(entity.getUUID());
        if (last != null && now - last < WALL_JUMP_COOLDOWN_TICKS) {
            return false;
        }
        MiscData md = this.bender.getData().getMiscData();
        return md.getTimeInAir() >= DEFAULT_WALL_JUMP_DELAY;
    }

    public boolean knowsWallJump() {
        return this.getWallJumpParticleType() != null;
    }

    @Nullable
    public ResourceLocation getWallJumpParticleType() {
        return this.bender.getData().hasBendingId(BendingStyleIds.AIR) ? AIR_WALL_JUMP_PARTICLE : null;
    }

    /**
     * Probes solid blocks around the player's body (feet & chest height) within ~0.42 blocks
     * and returns the outward horizontal push normal pointing AWAY from the wall.
     */
    @Nullable
    private Vec3 getWallPushNormal() {
        LivingEntity entity = this.bender.getEntity();
        Level level = this.bender.getLevel();
        double probeDist = entity.getBbWidth() * 0.5 + 0.42;
        double pushX = 0.0;
        double pushZ = 0.0;

        for (Direction dir : Direction.Plane.HORIZONTAL) {
            double px = entity.getX() + dir.getStepX() * probeDist;
            double pz = entity.getZ() + dir.getStepZ() * probeDist;
            BlockPos low = BlockPos.containing(px, entity.getY() + 0.35, pz);
            BlockPos high = BlockPos.containing(px, entity.getY() + 1.25, pz);
            boolean solidLow = !level.isEmptyBlock(low) && !level.getBlockState(low).getCollisionShape(level, low).isEmpty();
            boolean solidHigh = !level.isEmptyBlock(high) && !level.getBlockState(high).getCollisionShape(level, high).isEmpty();
            if (solidLow || solidHigh) {
                pushX -= dir.getStepX();
                pushZ -= dir.getStepZ();
            }
        }

        Vec3 push = new Vec3(pushX, 0.0, pushZ);
        return push.lengthSqr() > 1.0E-4 ? push.normalize() : null;
    }

    @Nullable
    private BlockState getHorizontalCollisionBlockState() {
        LivingEntity entity = this.bender.getEntity();
        Level level = this.bender.getLevel();
        double probeDist = entity.getBbWidth() * 0.5 + 0.42;

        for (Direction dir : Direction.Plane.HORIZONTAL) {
            double px = entity.getX() + dir.getStepX() * probeDist;
            double pz = entity.getZ() + dir.getStepZ() * probeDist;
            BlockPos low = BlockPos.containing(px, entity.getY() + 0.35, pz);
            BlockPos high = BlockPos.containing(px, entity.getY() + 1.25, pz);
            if (!level.isEmptyBlock(low) && !level.getBlockState(low).getCollisionShape(level, low).isEmpty()) {
                return level.getBlockState(low);
            }
            if (!level.isEmptyBlock(high) && !level.getBlockState(high).getCollisionShape(level, high).isEmpty()) {
                return level.getBlockState(high);
            }
        }
        return null;
    }
}
