package com.crowsofwar.avatar.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ControlPoint {
    protected final EntityArc arc;
    @Nullable
    protected LivingEntity owner;
    protected float size;
    private Vec3 velocity;
    private Vec3 position;
    private Vec3 lastPosition;
    private AABB hitbox;

    public ControlPoint(EntityArc arc, float size, double x, double y, double z) {
        this.arc = arc;
        this.owner = arc.getOwner();
        this.size = size;
        this.position = new Vec3(x, y, z);
        this.lastPosition = this.position;
        this.velocity = Vec3.ZERO;
        this.updateHitbox();
    }

    private void updateHitbox() {
        double half = this.size * 0.5;
        this.hitbox = new AABB(
                this.position.x - half, this.position.y - half, this.position.z - half,
                this.position.x + half, this.position.y + half, this.position.z + half
        );
    }

    public Vec3 velocity() {
        return this.velocity;
    }

    public void setVelocity(Vec3 velocity) {
        this.velocity = velocity;
    }

    public Vec3 position() {
        return this.position;
    }

    public void setPosition(Vec3 position) {
        this.lastPosition = this.position;
        this.position = position;
        this.updateHitbox();
    }

    public Vec3 lastPosition() {
        return this.lastPosition;
    }

    public double x() {
        return this.position.x;
    }

    public double y() {
        return this.position.y;
    }

    public double z() {
        return this.position.z;
    }

    public void discard() {
        this.arc.discard();
    }

    public AABB getBoundingBox() {
        return this.hitbox;
    }

    public float size() {
        return this.size;
    }

    public void onUpdate() {
        this.lastPosition = this.position;
        this.position = this.position.add(this.velocity.scale(0.05));
        this.updateHitbox();
    }
}
