package com.crowsofwar.avatar.bending.bending.ice;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityIceShard;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityFrostClaws extends Ability {
    public AbilityFrostClaws() {
        super(Icebending.ID, "frost_claws");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.consumeWater(1) || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityIceShard shard = AvatarEntities.ICE_SHARD.get().create(level);
        if (shard != null) {
            Vec3 eye = entity.getEyePosition();
            Vec3 look = entity.getLookAngle();
            shard.setPos(eye.x + look.x, eye.y + look.y, eye.z + look.z);
            shard.setOwner(entity);
            shard.setAbilityName("frost_claws");
            shard.setVelocity(look.scale(1.2));
            shard.setDamage(this.getProperty(DAMAGE, ctx, 4.0F));
            level.addFreshEntity(shard);
        }
    }
}
