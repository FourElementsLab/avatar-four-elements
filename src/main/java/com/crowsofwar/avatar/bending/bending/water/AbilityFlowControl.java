package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityWaterBubble;
import com.crowsofwar.avatar.entity.data.WaterBubbleBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityFlowControl extends Ability {
    public AbilityFlowControl() {
        super(Waterbending.ID, "flow_control");
        this.setBaseTier(1);
        this.requireRaytrace(8.0, true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.consumeWater(1) || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityWaterBubble bubble = AvatarEntities.WATER_BUBBLE.get().create(level);
        if (bubble != null) {
            Vec3 pos = entity.getEyePosition().add(entity.getLookAngle().scale(2.5));
            bubble.setPos(pos.x, pos.y, pos.z);
            bubble.setOwner(entity);
            bubble.setBehavior(new WaterBubbleBehavior.PlayerControlled());
            level.addFreshEntity(bubble);
            ctx.getData().addStatusControl(StatusControlController.LOB_BUBBLE);
            ctx.getData().addStatusControl(StatusControlController.SHIELD_BUBBLE);
        }
    }
}
