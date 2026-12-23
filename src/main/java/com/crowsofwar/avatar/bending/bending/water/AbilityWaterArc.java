package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.entity.EntityWaterArc;
import com.crowsofwar.avatar.entity.data.WaterArcBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityWaterArc extends Ability {
    public AbilityWaterArc() {
        super(Waterbending.ID, "water_arc");
        this.setBaseTier(1);
        this.requireRaytrace(10.0, true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.consumeWater(1) || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityWaterArc arc = AvatarEntities.WATER_ARC.get().create(level);
        if (arc != null) {
            Vec3 look = entity.getLookAngle().normalize();
            Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
            right = right.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
            Vec3 pos = entity.getEyePosition().add(look.scale(2.6)).add(right.scale(0.85)).add(0.0, -0.35, 0.0);
            arc.setPos(pos.x, pos.y, pos.z);
            arc.setOwner(entity);
            arc.setArcScale(AvatarPlayerTick.getMasteryVisualScale(entity));
            arc.setBehavior(new WaterArcBehavior.PlayerControlled());
            level.addFreshEntity(arc);
            ctx.getData().addStatusControl(StatusControlController.THROW_WATER);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiWaterArc(this, entity, bender);
    }
}
