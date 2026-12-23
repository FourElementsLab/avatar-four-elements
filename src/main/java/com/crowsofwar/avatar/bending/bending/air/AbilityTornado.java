package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityTornado;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityTornado extends Ability {
    public AbilityTornado() {
        super(Airbending.ID, "tornado");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityTornado tornado = AvatarEntities.TORNADO.get().create(level);
        if (tornado != null) {
            Vec3 look = entity.getLookAngle();
            float scale = AvatarPlayerTick.getMasteryVisualScale(entity);
            tornado.setPos(entity.getX() + look.x * 2.0, entity.getY(), entity.getZ() + look.z * 2.0);
            tornado.setOwner(entity);
            tornado.setEntitySize(2.0F * scale, 5.0F * scale);
            tornado.setVelocity(new Vec3(look.x, 0.0, look.z).normalize().scale(0.35));
            level.addFreshEntity(tornado);
        }
    }
}
