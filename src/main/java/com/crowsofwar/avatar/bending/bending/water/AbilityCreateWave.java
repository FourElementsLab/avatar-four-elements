package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.entity.EntityWave;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityCreateWave extends Ability {
    public AbilityCreateWave() {
        super(Waterbending.ID, "wave");
        this.setBaseTier(2);
        this.requireRaytrace(10.0, true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.consumeWater(2, false) || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityWave wave = AvatarEntities.WAVE.get().create(level);
        if (wave != null) {
            Vec3 look = new Vec3(entity.getLookAngle().x, 0.0, entity.getLookAngle().z).normalize();
            float scale = AvatarPlayerTick.getMasteryVisualScale(entity);
            wave.setPos(entity.getX() + look.x * 2.0, entity.getY(), entity.getZ() + look.z * 2.0);
            wave.setOwner(entity);
            wave.setEntitySize(2.0F * scale, 1.8F * scale);
            wave.setVelocity(look.scale(this.getProperty(SPEED, ctx, 14.0F) * 0.05F));
            wave.setDamage(this.getProperty(DAMAGE, ctx, 3.0F));
            wave.setLifeTime(this.getIntProperty(LIFETIME, ctx, 40));
            level.addFreshEntity(wave);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiWave(this, entity, bender);
    }
}
