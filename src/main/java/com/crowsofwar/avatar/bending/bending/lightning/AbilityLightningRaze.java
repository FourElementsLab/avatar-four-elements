package com.crowsofwar.avatar.bending.bending.lightning;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityLightningSpawner;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityLightningRaze extends Ability {
    public AbilityLightningRaze() {
        super(Lightningbending.ID, "lightning_raze");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || entity == null || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityLightningSpawner spawner = AvatarEntities.LIGHTNING_SPAWNER.get().create(level);
        if (spawner != null) {
            Vec3 rawLook = entity.getLookAngle();
            Vec3 horiz = new Vec3(rawLook.x, 0.0, rawLook.z);
            Vec3 look = horiz.lengthSqr() > 1.0E-4
                    ? horiz.normalize()
                    : Vec3.directionFromRotation(0.0F, entity.getYRot()).normalize();
            int abilityLevel = ctx.getLevel();
            double speed = Math.min(1.05, Math.max(0.55, 0.45 + this.getProperty(SPEED, ctx, 5.0F) * 0.045));
            int bolts = 5 + abilityLevel;
            int frequency = Math.max(3, 6 - abilityLevel);

            spawner.setPos(entity.getX() + look.x * 2.5, entity.getY(), entity.getZ() + look.z * 2.5);
            spawner.setOwner(entity);
            spawner.setVelocity(look.scale(speed));
            spawner.setDamage(Math.max(6.0F, this.getProperty(DAMAGE, ctx, 6.0F) + 2.0F));
            spawner.setBoltsRemaining(bolts);
            spawner.setFrequency(frequency);
            spawner.setLifeTime(Math.max(60, bolts * frequency + 16));
            spawner.setPerformanceAmount(Math.round(this.getProperty(PERFORMANCE, ctx, 25.0F)));
            spawner.setXp(this.getProperty(XP_HIT, ctx, 3.0F));
            level.addFreshEntity(spawner);
        }
    }
}
