package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityEarthspike;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityEarthSpear extends Ability {
    public AbilityEarthSpear() {
        super(Earthbending.ID, "earth_spear");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityEarthspike spike = AvatarEntities.EARTHSPIKE.get().create(level);
        if (spike != null) {
            Vec3 eye = entity.getEyePosition();
            Vec3 look = entity.getLookAngle();
            spike.setPos(eye.x + look.x * 1.5, eye.y + look.y * 1.5, eye.z + look.z * 1.5);
            spike.setOwner(entity);
            spike.setAbilityName("earth_spear");
            spike.setVelocity(look.scale(1.1));
            spike.setDamage(this.getProperty(DAMAGE, ctx, 5.0F));
            level.addFreshEntity(spike);
        }
    }
}
