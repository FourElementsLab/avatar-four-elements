package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.entity.EntityAirblade;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityAirblade extends Ability {
    public AbilityAirblade() {
        super(Airbending.ID, "airblade");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityAirblade blade = AvatarEntities.AIRBLADE.get().create(level);
        if (blade != null) {
            Vec3 eye = entity.getEyePosition();
            Vec3 look = entity.getLookAngle();
            float speed = this.getProperty(SPEED, ctx, 24.0F) * 0.05F;
            blade.setPos(eye.x + look.x, eye.y + look.y, eye.z + look.z);
            blade.setOwner(entity);
            blade.setVelocity(look.scale(speed));
            blade.setDamage(this.getProperty(DAMAGE, ctx, 4.0F));
            blade.setLifeTime(this.getIntProperty(LIFETIME, ctx, 30));
            level.addFreshEntity(blade);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiAirblade(this, entity, bender);
    }
}
