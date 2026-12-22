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

public class LightningRedirectHandler extends LightningChargeHandler {
    public LightningRedirectHandler(int id) {
        super(id);
    }

    @Override
    protected int getChargeTime(BendingContext ctx) {
        return 8;
    }

    @Override
    protected void fireLightning(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || entity == null) {
            return;
        }
        EntityLightningArc arc = AvatarEntities.LIGHTNING_ARC.get().create(level);
        if (arc != null) {
            AbilityData redirectData = ctx.getData().getAbilityData("lightning_redirect");
            int abilityLevel = redirectData != null ? redirectData.getLevel() : 0;
            float damage = 10.0F + abilityLevel * 2.0F;
            Vec3 eye = entity.getEyePosition();
            Vec3 look = entity.getLookAngle().normalize();
            Vec3 start = eye.add(look.scale(1.0)).add(0.0, -0.1, 0.0);
            arc.setPos(start.x, start.y, start.z);
            arc.setOwner(entity);
            arc.setCreatedByRedirection(true);
            arc.setDamage(damage);
            arc.setSizeMultiplier(1.25F);
            arc.setLifeTime(45);
            arc.setKnockback(3.5F);
            arc.setAbilityName("lightning_redirect");
            arc.setVelocity(look.scale(2.4));
            level.addFreshEntity(arc);

            if (redirectData != null) {
                Ability redirectAbility = Abilities.get("lightning_redirect");
                float xp = redirectAbility != null ? redirectAbility.getProperty(Ability.XP_USE, redirectData, 4.0F) : 4.0F;
                redirectData.addXp(xp);
            }
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, start.x, start.y, start.z, 16, 0.3, 0.3, 0.3, 0.14);
            }
            level.playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.1F, 1.15F);
        }
    }
}
