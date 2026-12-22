package com.crowsofwar.avatar.bending.bending.fire.tickhandlers;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.entity.EntityFlames;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.ctx.BendingContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FlamethrowerUpdateTick extends TickHandler {
    public FlamethrowerUpdateTick(int id) {
        super(id);
    }

    @Override
    public boolean tick(BendingContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level != null && !level.isClientSide && entity.tickCount % 2 == 0) {
            if (WorldCelestialEvents.isBendingBlockedByEclipse(entity, BendingStyleIds.FIRE)) {
                return true;
            }
            float chiCost = 0.2F
                    * WorldCelestialEvents.getChiCostMultiplier(level, BendingStyleIds.FIRE)
                    * FireKarmaHandler.getChiCostMultiplier(entity, BendingStyleIds.FIRE);
            if (!ctx.getBender().consumeChi(chiCost)) {
                return true;
            }
            EntityFlames flame = AvatarEntities.FLAMES.get().create(level);
            if (flame != null) {
                Vec3 eye = entity.getEyePosition();
                Vec3 look = entity.getLookAngle();
                float dmgMult = WorldCelestialEvents.getPropertyMultiplier(level, BendingStyleIds.FIRE, Ability.DAMAGE)
                        * FireKarmaHandler.getDamageMultiplier(entity, BendingStyleIds.FIRE);
                float speedMult = WorldCelestialEvents.getPropertyMultiplier(level, BendingStyleIds.FIRE, Ability.SPEED);
                flame.setPos(eye.x + look.x, eye.y + look.y - 0.1, eye.z + look.z);
                flame.setOwner(entity);
                flame.setDamage(flame.getDamage() * dmgMult);
                flame.setVelocity(look.scale(0.95 * speedMult));
                flame.setLifeTime(15);
                level.addFreshEntity(flame);
            }
        }
        return ctx.getData().getTickHandlerDuration(this) >= 120;
    }
}
