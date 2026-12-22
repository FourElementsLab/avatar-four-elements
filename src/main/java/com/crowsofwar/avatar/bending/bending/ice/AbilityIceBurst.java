package com.crowsofwar.avatar.bending.bending.ice;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityIceShield;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class AbilityIceBurst extends Ability {
    public AbilityIceBurst() {
        super(Icebending.ID, "ice_burst");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.consumeWater(2) || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityIceShield shield = AvatarEntities.ICE_SHIELD.get().create(level);
        if (shield != null) {
            shield.setPos(entity.getX(), entity.getY(), entity.getZ());
            shield.setYRot(entity.getYRot());
            shield.yRotO = entity.getYRot();
            shield.setOwner(entity);
            shield.setMaxHealth(this.getProperty("health", ctx, 24.0F));
            shield.setHealth(shield.getMaxHealth());
            level.addFreshEntity(shield);
            ctx.getData().addStatusControl(StatusControlController.SHIELD_SHATTER);
        }
    }
}
