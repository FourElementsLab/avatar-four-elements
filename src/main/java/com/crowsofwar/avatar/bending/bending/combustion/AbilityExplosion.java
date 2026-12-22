package com.crowsofwar.avatar.bending.bending.combustion;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import com.crowsofwar.avatar.world.explosions.AvatarCombustionExplosion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AbilityExplosion extends Ability {
    public AbilityExplosion() {
        super(Combustionbending.ID, "explosion");
        this.setBaseTier(2);
        this.requireRaytrace(20.0, false);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        Vec3 target = ctx.getLookPos() != null
                ? ctx.getLookPos()
                : entity.getEyePosition().add(entity.getLookAngle().scale(12.0));
        float power = this.getProperty(SIZE, ctx, 2.5F);

        // Cast animation + forehead ignition & supersonic sonic-ring beam
        entity.swing(InteractionHand.MAIN_HAND, true);
        if (level instanceof ServerLevel serverLevel) {
            AvatarCombustionExplosion.spawnCombustionBeam(serverLevel, entity, target);
        }

        AvatarCombustionExplosion.explode(level, entity, target.x, target.y, target.z, power, true, Level.ExplosionInteraction.MOB);
    }
}
