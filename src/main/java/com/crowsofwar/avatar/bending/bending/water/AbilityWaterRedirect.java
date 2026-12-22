package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityWaterArc;
import com.crowsofwar.avatar.entity.EntityWaterBubble;
import com.crowsofwar.avatar.entity.data.IWaterEntity;
import com.crowsofwar.avatar.entity.data.WaterArcBehavior;
import com.crowsofwar.avatar.entity.data.WaterBubbleBehavior;
import com.crowsofwar.avatar.util.RedirectCancelHandler;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class AbilityWaterRedirect extends Ability {
    public AbilityWaterRedirect() {
        super(Waterbending.ID, "water_redirect");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity.level().isClientSide) {
            return;
        }
        if (entity.isShiftKeyDown() && RedirectCancelHandler.hasAnyRedirectControl(ctx.getData())) {
            RedirectCancelHandler.cancelAllRedirects(entity, ctx.getData(), true);
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        List<AvatarEntity> nearby = entity.level().getEntitiesOfClass(
                AvatarEntity.class,
                entity.getBoundingBox().inflate(8.0),
                e -> e instanceof IWaterEntity && (e.getOwner() != entity || e.getController() == entity)
        );
        Vec3 look = entity.getLookAngle();
        Vec3 launchPos = entity.getEyePosition().add(look.scale(1.2));
        for (AvatarEntity water : nearby) {
            double speed = Math.max(1.5, water.velocity().length() * 1.15);
            water.setOwner(entity);
            water.setPos(launchPos.x, launchPos.y, launchPos.z);
            water.tickCount = 0;
            if (water instanceof EntityWaterArc arc) {
                arc.setBehavior(new WaterArcBehavior.Thrown());
            } else if (water instanceof EntityWaterBubble bubble) {
                bubble.setBehavior(new WaterBubbleBehavior.Thrown());
            }
            water.setVelocity(look.scale(speed));
            water.updateRotationFromVelocity(look.scale(speed));
        }
        if (!nearby.isEmpty()) {
            entity.level().playSound(null, entity.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.9F, 1.1F);
        } else if (RedirectCancelHandler.hasAnyRedirectControl(ctx.getData())) {
            RedirectCancelHandler.cancelAllRedirects(entity, ctx.getData(), true);
        }
    }
}
