package com.crowsofwar.avatar.bending.bending.sand;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntitySandstorm;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilitySandstorm extends Ability {
    public AbilitySandstorm() {
        super(Sandbending.ID, "sandstorm");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntitySandstorm storm = AvatarEntities.SANDSTORM.get().create(level);
        if (storm != null) {
            Vec3 look = new Vec3(entity.getLookAngle().x, 0.0, entity.getLookAngle().z).normalize();
            storm.setPos(entity.getX() + look.x * 2.0, entity.getY(), entity.getZ() + look.z * 2.0);
            storm.setOwner(entity);
            storm.setVelocity(look.scale(0.4));
            storm.setDamage(this.getProperty(DAMAGE, ctx, 3.0F));
            level.addFreshEntity(storm);
            ctx.getData().addStatusControl(StatusControlController.SANDSTORM_REDIRECT);
        }
    }
}
