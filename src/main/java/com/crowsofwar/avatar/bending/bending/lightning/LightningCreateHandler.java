package com.crowsofwar.avatar.bending.bending.lightning;

import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityLightningArc;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class LightningCreateHandler extends LightningChargeHandler {
    public LightningCreateHandler(int id) {
        super(id);
    }

    @Override
    protected void fireLightning(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || entity == null) {
            return;
        }

        Ability ability = Abilities.get("lightning_arc");
        AbilityData data = ctx.getData().getAbilityData("lightning_arc");
        float damage = 6.0F;
        float size = 1.0F;
        float speedProp = 7.0F;
        int lifeTime = 35;
        float knockback = 2.0F;
        int performance = 25;
        float xp = 3.0F;
        int abilityLevel = 0;

        if (ability != null && data != null) {
            damage = ability.getProperty(Ability.DAMAGE, data, 6.0F);
            size = Math.max(0.75F, ability.getProperty(Ability.SIZE, data, 1.0F));
            speedProp = ability.getProperty(Ability.SPEED, data, 7.0F);
            lifeTime = Math.max(25, Math.round(ability.getProperty(Ability.LIFETIME, data, 35.0F)));
            knockback = ability.getProperty(Ability.KNOCKBACK, data, 2.0F);
            performance = Math.round(ability.getProperty(Ability.PERFORMANCE, data, 25.0F));
            xp = ability.getProperty(Ability.XP_HIT, data, 3.0F);
            abilityLevel = data.getLevel();
        }

        double boltSpeed = Math.min(2.8, Math.max(1.8, 1.45 + speedProp * 0.1));
        Vec3 eye = entity.getEyePosition();
        Vec3 look = entity.getLookAngle().normalize();

        spawnArc(level, entity, eye, look, boltSpeed, damage, size, lifeTime, knockback, performance, xp, true);

        // At master level (level 4), fork a secondary side bolt
        if (abilityLevel >= 3) {
            Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0));
            if (side.lengthSqr() < 1.0E-4) {
                side = new Vec3(1.0, 0.0, 0.0);
            } else {
                side = side.normalize();
            }
            Vec3 forkedLook = look.add(side.scale(0.14)).normalize();
            spawnArc(level, entity, eye, forkedLook, boltSpeed * 0.95, damage * 0.6F, size * 0.8F, lifeTime, knockback * 0.6F, performance / 2, xp * 0.5F, false);
        }

        if (level instanceof ServerLevel serverLevel) {
            Vec3 muzzle = eye.add(look.scale(1.1));
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y - 0.1, muzzle.z, 14, 0.25, 0.25, 0.25, 0.12);
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.0F, 1.25F);
    }

    private static void spawnArc(
            Level level,
            LivingEntity owner,
            Vec3 eye,
            Vec3 dir,
            double speed,
            float damage,
            float size,
            int lifeTime,
            float knockback,
            int performance,
            float xp,
            boolean mainArc
    ) {
        EntityLightningArc arc = AvatarEntities.LIGHTNING_ARC.get().create(level);
        if (arc == null) {
            return;
        }
        Vec3 start = eye.add(dir.scale(0.9)).add(0.0, -0.1, 0.0);
        arc.setPos(start.x, start.y, start.z);
        arc.setOwner(owner);
        arc.setDamage(damage);
        arc.setSizeMultiplier(size);
        arc.setLifeTime(lifeTime);
        arc.setKnockback(knockback);
        arc.setPerformanceAmount(performance);
        arc.setXpOnHit(xp);
        arc.setMainArc(mainArc);
        arc.setTurbulence(mainArc ? 0.65F : 0.85F);
        arc.setVelocity(dir.scale(speed));
        level.addFreshEntity(arc);
    }
}
