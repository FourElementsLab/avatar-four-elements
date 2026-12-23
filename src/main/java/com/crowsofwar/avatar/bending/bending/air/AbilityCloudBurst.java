package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityCloudBall;
import com.crowsofwar.avatar.entity.data.CloudburstBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityCloudBurst extends Ability {
    public AbilityCloudBurst() {
        super(Airbending.ID, "cloudburst");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide) {
            return;
        }
        EntityCloudBall existing = AvatarEntity.lookupControlledEntity(level, EntityCloudBall.class, entity);
        if (existing != null) {
            existing.setCloudburstBehavior(new CloudburstBehavior.Thrown());
            existing.setVelocity(entity.getLookAngle().scale(1.3));
            ctx.getData().removeStatusControl(StatusControlController.THROW_CLOUDBURST);
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityCloudBall ball = AvatarEntities.CLOUDBURST.get().create(level);
        if (ball != null) {
            Vec3 pos = entity.getEyePosition().add(entity.getLookAngle().scale(2.0));
            ball.setPos(pos.x, pos.y, pos.z);
            ball.setOwner(entity);
            ball.setCloudburstBehavior(new CloudburstBehavior.PlayerControlled());
            ball.setDamage(this.getProperty(DAMAGE, ctx, 3.0F));
            ball.setSize(AvatarPlayerTick.getMasteryVisualScale(entity));
            level.addFreshEntity(ball);
            ctx.getData().addStatusControl(StatusControlController.THROW_CLOUDBURST);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiCloudBall(this, entity, bender);
    }
}
