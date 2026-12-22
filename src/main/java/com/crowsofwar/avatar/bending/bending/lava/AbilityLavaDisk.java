package com.crowsofwar.avatar.bending.bending.lava;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityLavaDisk;
import com.crowsofwar.avatar.entity.data.OffensiveBehaviour;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityLavaDisk extends Ability {
    public AbilityLavaDisk() {
        super(Lavabending.ID, "lava_disk");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityLavaDisk disk = AvatarEntities.LAVA_DISK.get().create(level);
        if (disk != null) {
            Vec3 eye = entity.getEyePosition();
            Vec3 look = entity.getLookAngle();
            float speed = this.getProperty(SPEED, ctx, 20.0F) * 0.05F;
            disk.setPos(eye.x + look.x * 1.1, eye.y - 0.1 + look.y * 1.1, eye.z + look.z * 1.1);
            disk.setOwner(entity);
            disk.setBehaviour(new OffensiveBehaviour.Thrown());
            disk.setVelocity(look.scale(speed));
            disk.setDamage(this.getProperty(DAMAGE, ctx, 6.0F));
            disk.setLifeTime(this.getIntProperty(LIFETIME, ctx, 45));
            level.addFreshEntity(disk);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(AvatarParticles.FIRE.get(), disk.getX(), disk.getY(), disk.getZ(), 8, 0.25, 0.15, 0.25, 0.04);
            }
            level.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9F, 0.85F);
            level.playSound(null, entity.blockPosition(), SoundEvents.LAVA_POP, SoundSource.PLAYERS, 1.0F, 0.9F);
        }
    }
}
