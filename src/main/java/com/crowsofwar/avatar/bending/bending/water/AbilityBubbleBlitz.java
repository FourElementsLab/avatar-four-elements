package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityWaterCannon;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityBubbleBlitz extends Ability {
    public AbilityBubbleBlitz() {
        super(Waterbending.ID, "bubble_blitz");
        this.setBaseTier(3);
        this.requireRaytrace(10.0, true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.consumeWater(2) || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityWaterCannon cannon = AvatarEntities.WATER_CANNON.get().create(level);
        if (cannon != null) {
            Vec3 eye = entity.getEyePosition();
            Vec3 look = entity.getLookAngle();
            cannon.setPos(eye.x + look.x, eye.y + look.y, eye.z + look.z);
            cannon.setOwner(entity);
            cannon.setAbilityName("bubble_blitz");
            cannon.setDamage(this.getProperty(DAMAGE, ctx, 4.0F));
            cannon.setPush(1.8F);
            cannon.setVelocity(look.scale(1.3));
            level.addFreshEntity(cannon);
            level.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.9F, 1.2F);
        }
    }
}
