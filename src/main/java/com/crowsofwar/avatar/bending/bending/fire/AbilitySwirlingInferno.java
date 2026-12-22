package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityFireball;
import com.crowsofwar.avatar.entity.data.FireballBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilitySwirlingInferno extends Ability {
    public AbilitySwirlingInferno() {
        super(Firebending.ID, "swirling_inferno");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        float damage = this.getProperty(DAMAGE, ctx, 4.0F);
        for (int i = 0; i < 8; i++) {
            double angle = i * (Math.PI * 2.0 / 8.0);
            EntityFireball orb = AvatarEntities.FIREBALL.get().create(level);
            if (orb != null) {
                Vec3 dir = new Vec3(Math.cos(angle), 0.1, Math.sin(angle)).normalize();
                orb.setPos(entity.getX() + dir.x * 1.2, entity.getY() + 1.0, entity.getZ() + dir.z * 1.2);
                orb.setOwner(entity);
                orb.setAbilityName("swirling_inferno");
                orb.setFireballBehavior(new FireballBehavior.Thrown());
                orb.setSize(0.75F);
                orb.setDamage(damage);
                orb.setLifeTime(35);
                orb.setVelocity(dir.scale(0.9));
                level.addFreshEntity(orb);
            }
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.9F);
    }
}
