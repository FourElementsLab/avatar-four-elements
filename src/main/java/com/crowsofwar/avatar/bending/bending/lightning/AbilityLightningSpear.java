package com.crowsofwar.avatar.bending.bending.lightning;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityLightningSpear;
import com.crowsofwar.avatar.entity.data.LightningSpearBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityLightningSpear extends Ability {
    public AbilityLightningSpear() {
        super(Lightningbending.ID, "lightning_spear");
        this.setBaseTier(3);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || entity == null || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        // Replace any previously held spear so spears don't stack up
        EntityLightningSpear existing = AvatarEntity.lookupControlledEntity(level, EntityLightningSpear.class, entity);
        if (existing != null) {
            existing.discard();
        }

        EntityLightningSpear spear = AvatarEntities.LIGHTNING_SPEAR.get().create(level);
        if (spear != null) {
            Vec3 pos = entity.getEyePosition().add(entity.getLookAngle().scale(2.2));
            spear.setPos(pos.x, pos.y, pos.z);
            spear.setYRot(entity.getYRot());
            spear.setXRot(entity.getXRot());
            spear.yRotO = entity.getYRot();
            spear.xRotO = entity.getXRot();
            spear.setOwner(entity);
            spear.noPhysics = true;
            spear.setSpearBehavior(new LightningSpearBehavior.PlayerControlled());
            spear.setDamage(Math.max(6.0F, this.getProperty(DAMAGE, ctx, 6.0F) + 2.0F));
            spear.setLifeTime(Math.max(45, Math.round(this.getProperty(LIFETIME, ctx, 45.0F) * 2.0F)));
            spear.setPush(this.getProperty(KNOCKBACK, ctx, 2.0F));
            spear.setPerformanceAmount(Math.round(this.getProperty(PERFORMANCE, ctx, 25.0F)));
            spear.setXp(this.getProperty(XP_HIT, ctx, 3.0F));
            spear.setElectrocute(ctx.getLevel() >= 2);
            if (ctx.getLevel() >= 3) {
                spear.setPierces(true);
            }
            level.addFreshEntity(spear);
            level.playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.45F, 1.8F);
            ctx.getData().addStatusControl(StatusControlController.THROW_LIGHTNINGSPEAR);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiLightningSpear(this, entity, bender);
    }
}
