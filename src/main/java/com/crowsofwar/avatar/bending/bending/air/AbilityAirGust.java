package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.entity.EntityAirGust;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityAirGust extends Ability {
    public AbilityAirGust() {
        super(Airbending.ID, "air_gust");
        this.setBaseTier(1);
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
            float speed = this.getProperty(SPEED, ctx, 20.0F) * 0.05F;
            float scale = AvatarPlayerTick.getMasteryVisualScale(entity);
            gust.setPos(eye.x + look.x, eye.y + look.y, eye.z + look.z);
            gust.setOwner(entity);
            gust.setEntitySize(0.8F * scale, 0.8F * scale);
            gust.setVelocity(look.scale(speed));
            gust.setPush(this.getProperty(KNOCKBACK, ctx, 2.0F));
            gust.setLifeTime(this.getIntProperty(LIFETIME, ctx, 20));
            gust.setPierces(this.getBooleanProperty("piercesEnemies", ctx, false));
            gust.setDestroyProjectiles(this.getBooleanProperty("destroyProjectiles", ctx, false));
            gust.setSlowProjectiles(this.getBooleanProperty("slowProjectiles", ctx, false));
            level.addFreshEntity(gust);
            level.playSound(null, entity.blockPosition(), SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiAirGust(this, entity, bender);
    }
}
