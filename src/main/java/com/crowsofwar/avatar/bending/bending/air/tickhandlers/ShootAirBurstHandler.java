package com.crowsofwar.avatar.bending.bending.air.tickhandlers;

import com.crowsofwar.avatar.config.AbilityProperties;
import com.crowsofwar.avatar.config.AbilityPropertiesManager;
import com.crowsofwar.avatar.entity.EntityShockwave;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class ShootAirBurstHandler extends TickHandler {
    public ShootAirBurstHandler(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level != null && !level.isClientSide) {
            AbilityData abilityData = ctx.getData().getAbilityData("air_burst");
            AbilityProperties props = AbilityPropertiesManager.INSTANCE.get("air_burst");
            float range = props != null ? props.getProperty("effectRadius", abilityData, 4.0F) : 4.0F;
            float damage = props != null ? props.getProperty("damage", abilityData, 6.0F) : 6.0F;
            float knockback = props != null ? props.getProperty("knockback", abilityData, 2.5F) : 2.5F;
            int lifeTime = props != null ? props.getIntProperty("lifeTime", abilityData, 25) : 25;
            float xp = props != null ? props.getProperty("xpOnHit", abilityData, 2.0F) : 2.0F;

            EntityShockwave wave = AvatarEntities.SHOCKWAVE.get().create(level);
            if (wave != null) {
                wave.setPos(entity.getX(), entity.getY() + 0.5, entity.getZ());
                wave.setOwner(entity);
                wave.setAbilityName("air_burst");
                wave.setRange(range);
                wave.setDamage(damage);
                wave.setPush(knockback);
                wave.setLifeTime(lifeTime);
                wave.setXp(xp);
                level.addFreshEntity(wave);
            }
            level.playSound(null, entity.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return true;
    }
}
