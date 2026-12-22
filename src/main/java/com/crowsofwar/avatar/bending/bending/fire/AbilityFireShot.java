package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.entity.EntityFlames;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityFireShot extends Ability {
    public AbilityFireShot() {
        super(Firebending.ID, "fire_shot");
        this.setBaseTier(1);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityFlames shot = AvatarEntities.FLAMES.get().create(level);
        if (shot != null) {
            Vec3 eye = entity.getEyePosition();
            Vec3 look = entity.getLookAngle();
            float speed = this.getProperty(SPEED, ctx, 24.0F) * 0.05F;
            shot.setPos(eye.x + look.x, eye.y + look.y, eye.z + look.z);
            shot.setOwner(entity);
            shot.setAbilityName("fire_shot");
            shot.setVelocity(look.scale(speed));
            shot.setDamage(this.getProperty(DAMAGE, ctx, 3.0F));
            shot.setLifeTime(this.getIntProperty(LIFETIME, ctx, 25));
            level.addFreshEntity(shot);
            level.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiFireShot(this, entity, bender);
    }
}
