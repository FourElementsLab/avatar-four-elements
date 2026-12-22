package com.crowsofwar.avatar.bending.bending.sand;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityAirGust;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilitySandGust extends Ability {
    public AbilitySandGust() {
        super(Sandbending.ID, "sand_gust");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityAirGust gust = AvatarEntities.AIR_GUST.get().create(level);
        if (gust != null) {
            Vec3 eye = entity.getEyePosition();
            Vec3 look = entity.getLookAngle();
            gust.setPos(eye.x + look.x, eye.y + look.y, eye.z + look.z);
            gust.setOwner(entity);
            gust.setAbilityName("sand_gust");
            gust.setElement(Sandbending.ID);
            gust.setDamageTypeKey(AvatarDamageSource.SAND);
            gust.setVelocity(look.scale(1.1));
            level.addFreshEntity(gust);
        }
    }
}
