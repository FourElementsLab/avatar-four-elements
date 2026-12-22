package com.crowsofwar.avatar.entity;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public interface ICustomHitbox {
    @Nullable
    Vec3 calculateIntercept(Vec3 origin, Vec3 endpoint, float fuzziness);

    boolean contains(Vec3 point);
}
