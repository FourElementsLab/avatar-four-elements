package com.crowsofwar.avatar.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class RaytraceResult {
    public static final RaytraceResult EMPTY = new RaytraceResult(null, null, null);

    @Nullable
    private final BlockPos pos;
    @Nullable
    private final Direction side;
    @Nullable
    private final Vec3 posPrecise;

    public RaytraceResult(@Nullable BlockPos pos, @Nullable Direction side, @Nullable Vec3 posPrecise) {
        this.pos = pos;
        this.side = side;
        this.posPrecise = posPrecise;
    }

    public boolean hitSomething() {
        return this.pos != null;
    }

    @Nullable
    public BlockPos getPos() {
        return this.pos;
    }

    @Nullable
    public Direction getSide() {
        return this.side;
    }

    @Nullable
    public Vec3 getPosPrecise() {
        return this.posPrecise;
    }

    public record Info(double range, boolean raycastLiquids, boolean needsRaytrace) {
        public static final Info NONE = new Info(0.0, false, false);

        public Info(double range, boolean raycastLiquids) {
            this(range, raycastLiquids, range > 0.0);
        }
    }
}
