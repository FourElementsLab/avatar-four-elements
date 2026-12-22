package com.crowsofwar.avatar.bending.bending;

import com.crowsofwar.avatar.bending.bending.blood.BloodDrainHandler;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.RaytraceResult;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public abstract class BendingAi extends Goal {
    protected final Ability ability;
    protected final Mob entity;
    protected final Bender bender;
    protected int timeExecuting;

    protected BendingAi(Ability ability, Mob entity, Bender bender) {
        this.ability = ability;
        this.entity = entity;
        this.bender = bender;
        this.timeExecuting = 0;
        this.setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (BloodDrainHandler.isBendingBlocked(this.entity)) {
            return false;
        }
        LivingEntity target = this.entity.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        double distSq = this.entity.distanceToSqr(target);
        if (distSq > 22.0 * 22.0 || !this.entity.getSensing().hasLineOfSight(target)) {
            return false;
        }
        return this.shouldExec();
    }

    @Override
    public void start() {
        this.timeExecuting = 0;
        this.startExec();
    }

    @Override
    public boolean canContinueToUse() {
        if (BloodDrainHandler.isBendingBlocked(this.entity)) {
            return false;
        }
        return this.applyCustomBehaviour();
    }

    @Override
    public void stop() {
        this.timeExecuting = 0;
        this.cleanUp();
    }

    @Override
    public void tick() {
        this.lookAtAttackTarget();
        this.timeExecuting++;

        List<StatusControl> controls = this.getStatusControls();
        if (controls.size() == 1) {
            if (this.timeExecuting == 8) {
                this.execStatusControl(controls.get(0));
            }
        } else if (controls.size() >= 2) {
            if (this.timeExecuting == 4) {
                this.execStatusControl(controls.get(0));
            } else if (this.timeExecuting == 14) {
                this.execStatusControl(controls.get(1));
            }
        }
    }

    protected boolean shouldExec() {
        BendingData data = this.bender.getData();
        return data.getAbilityData(this.ability.getName()).getAbilityCooldown() <= 0
                && this.entity.getRandom().nextInt(8) == 0;
    }

    protected void startExec() {
        this.execAbility();
    }

    protected boolean applyCustomBehaviour() {
        return this.timeExecuting < 18 && this.entity.getTarget() != null && this.entity.getTarget().isAlive();
    }

    protected void cleanUp() {
        BendingData data = this.bender.getData();
        for (StatusControl sc : this.getStatusControls()) {
            if (data.hasStatusControl(sc)) {
                this.execStatusControl(sc);
                data.removeStatusControl(sc);
            }
        }
    }

    protected List<StatusControl> getStatusControls() {
        return Collections.emptyList();
    }

    protected void execAbility() {
        this.lookAtAttackTarget();
        BendingData data = this.bender.getData();
        if (data.chi().getAvailableChi() < 5.0F) {
            data.chi().changeTotalChi(10.0F);
            data.chi().changeAvailableChi(10.0F);
        }
        RaytraceResult raytrace = Raytrace.getTargetBlock(this.entity, this.ability.getRaytrace());
        double pr = this.bender.calcPowerRating(this.ability.getBendingId());
        AbilityContext ctx = new AbilityContext(data, this.entity, this.bender, raytrace, this.ability.getName(), pr, false);
        this.ability.execute(ctx);
        int cd = Math.max(25, this.ability.getCooldown(ctx) / 2);
        data.getAbilityData(this.ability.getName()).setAbilityCooldown(cd);
    }

    protected void execStatusControl(StatusControl sc) {
        this.lookAtAttackTarget();
        BendingData data = this.bender.getData();
        if (data.hasStatusControl(sc)) {
            RaytraceResult raytrace = Raytrace.getTargetBlock(this.entity, sc.getRaytrace());
            if (sc.execute(new BendingContext(data, this.entity, this.bender, raytrace))) {
                data.removeStatusControl(sc);
            }
        }
    }

    protected void lookAtAttackTarget() {
        LivingEntity target = this.entity.getTarget();
        if (target != null) {
            this.entity.getLookControl().setLookAt(target, 45.0F, 45.0F);
            Vec3 from = this.entity.getEyePosition();
            Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.65, 0.0);
            Vec3 diff = to.subtract(from);
            double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
            if (horiz > 1.0E-5 || Math.abs(diff.y) > 1.0E-5) {
                float yaw = (float) (Mth.atan2(-diff.x, diff.z) * (180.0 / Math.PI));
                float pitch = (float) (Mth.atan2(-diff.y, horiz) * (180.0 / Math.PI));
                this.entity.setYRot(yaw);
                this.entity.setYHeadRot(yaw);
                this.entity.setXRot(pitch);
            }
        }
    }

    public enum AbilityType {
        PROJECTILE,
        OFFENSIVE,
        DEFENSIVE,
        MOBILITY,
        BUFF,
        UTILITY
    }
}
