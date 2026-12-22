package com.crowsofwar.avatar.entity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntityArc extends AvatarEntity {
    protected final List<ControlPoint> controlPoints = new ArrayList<>();
    protected float controlPointSize = 0.5F;
    protected double controlPointSpacing = 0.6;
    private boolean controlPointsInitialized = false;

    public EntityArc(EntityType<? extends EntityArc> type, Level level) {
        super(type, level);
        this.initControlPoints(4);
    }

    protected void initControlPoints(int count) {
        this.controlPoints.clear();
        for (int i = 0; i < count; i++) {
            this.controlPoints.add(this.createControlPoint(this.controlPointSize, i));
        }
        this.controlPointsInitialized = false;
    }

    protected ControlPoint createControlPoint(float size, int index) {
        return new ControlPoint(this, size, this.getX(), this.getY(), this.getZ());
    }

    public ControlPoint getLeader() {
        return this.controlPoints.get(0);
    }

    public ControlPoint getControlPoint(int index) {
        return this.controlPoints.get(index);
    }

    public List<ControlPoint> getControlPoints() {
        return this.controlPoints;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.controlPoints.isEmpty()) {
            Vec3 motion = this.getDeltaMovement();
            if (!this.controlPointsInitialized) {
                Vec3 start = this.position();
                if (motion.lengthSqr() > 1.0E-5) {
                    Vec3 back = motion.normalize().scale(-this.controlPointSpacing * 0.85);
                    for (int i = 0; i < this.controlPoints.size(); i++) {
                        this.controlPoints.get(i).setPosition(start.add(back.scale(i)));
                    }
                    this.controlPointsInitialized = true;
                } else {
                    for (int i = 0; i < this.controlPoints.size(); i++) {
                        this.controlPoints.get(i).setPosition(start);
                    }
                }
            }
            this.getLeader().setPosition(this.position());
            for (int i = 1; i < this.controlPoints.size(); i++) {
                ControlPoint prev = this.controlPoints.get(i - 1);
                ControlPoint current = this.controlPoints.get(i);
                Vec3 diff = prev.position().subtract(current.position());
                double dist = diff.length();
                if (dist > this.controlPointSpacing) {
                    current.setPosition(prev.position().subtract(diff.normalize().scale(this.controlPointSpacing)));
                }
            }
            for (ControlPoint cp : this.controlPoints) {
                cp.onUpdate();
            }
        }
    }
}
