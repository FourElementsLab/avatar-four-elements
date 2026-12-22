package com.crowsofwar.avatar.util;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Raytrace {
    private Raytrace() {
    }

    public static RaytraceResult raytrace(Level level, Vec3 start, Vec3 direction, double range, boolean raycastLiquids) {
        if (range <= 0.0 || direction.lengthSqr() <= 1.0E-8) {
            return RaytraceResult.EMPTY;
        }
        Vec3 end = start.add(direction.normalize().scale(range));
        ClipContext.Fluid fluidMode = raycastLiquids ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE;
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, fluidMode, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        if (hit.getType() == HitResult.Type.BLOCK) {
            return new RaytraceResult(hit.getBlockPos(), hit.getDirection(), hit.getLocation());
        }
        return RaytraceResult.EMPTY;
    }

    public static RaytraceResult getTargetBlock(LivingEntity entity, double maxDistance, boolean raycastLiquids) {
        Vec3 start = entity.getEyePosition();
        Vec3 dir = entity.getLookAngle();
        return raytrace(entity.level(), start, dir, maxDistance, raycastLiquids);
    }

    public static RaytraceResult getTargetBlock(LivingEntity entity, RaytraceResult.Info info) {
        if (info == null || !info.needsRaytrace()) {
            return RaytraceResult.EMPTY;
        }
        return getTargetBlock(entity, info.range(), info.raycastLiquids());
    }

    @Nullable
    public static Entity getTargetEntity(LivingEntity source, double range, Predicate<Entity> filter) {
        Level level = source.level();
        Vec3 start = source.getEyePosition();
        Vec3 look = source.getLookAngle();
        Vec3 end = start.add(look.scale(range));
        AABB searchBox = source.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);

        List<Entity> candidates = level.getEntities(source, searchBox, entity -> entity != source && filter.test(entity));
        Entity closest = null;
        double closestDistSqr = range * range;

        for (Entity candidate : candidates) {
            AABB box = candidate.getBoundingBox().inflate(candidate.getPickRadius() + 0.1);
            Optional<Vec3> hit = box.clip(start, end);
            if (hit.isPresent()) {
                double distSqr = start.distanceToSqr(hit.get());
                if (distSqr < closestDistSqr) {
                    closestDistSqr = distSqr;
                    closest = candidate;
                }
            }
        }
        return closest;
    }
}
