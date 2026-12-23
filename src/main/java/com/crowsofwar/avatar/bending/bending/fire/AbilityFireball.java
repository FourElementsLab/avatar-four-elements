package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.entity.EntityFireball;
import com.crowsofwar.avatar.entity.data.FireballBehavior;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.AvatarPlayerTick;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityFireball extends Ability {
    public AbilityFireball() {
        super(Firebending.ID, "fireball");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityFireball fireball = AvatarEntities.FIREBALL.get().create(level);
        if (fireball != null) {
            Vec3 pos = entity.getEyePosition().add(entity.getLookAngle().scale(2.0));
            fireball.setPos(pos.x, pos.y, pos.z);
            fireball.setOwner(entity);
            fireball.setFireballBehavior(new FireballBehavior.PlayerControlled());
            fireball.setDamage(this.getProperty(DAMAGE, ctx, 5.0F));
            fireball.setSize(AvatarPlayerTick.getMasteryVisualScale(entity));
            level.addFreshEntity(fireball);
            ctx.getData().addStatusControl(StatusControlController.THROW_FIREBALL);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiFireball(this, entity, bender);
    }
}
