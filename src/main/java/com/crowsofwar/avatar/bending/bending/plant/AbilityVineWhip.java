package com.crowsofwar.avatar.bending.bending.plant;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.EntityVineWhip;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Plantbending: Vine Whip — launches a physical 3D braided vine grapple (EntityVineWhip)
 * that latches onto enemies (reeling them in + Slowness III + Poison I) or onto solid blocks
 * (pulling the bender toward the anchor point). Prevents overlapping duplicate vine whips.
 */
public class AbilityVineWhip extends Ability {
    public AbilityVineWhip() {
        super(Plantbending.ID, "vine_whip");
        this.setBaseTier(1);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity owner = ctx.getBenderEntity();
        if (level == null || level.isClientSide || owner == null) {
            return;
        }

        // Prevent duplicate/overlapping vine whips from the same bender
        boolean hasActiveVine = !level.getEntitiesOfClass(
                EntityVineWhip.class,
                owner.getBoundingBox().inflate(32.0),
                v -> v.isAlive() && v.getOwner() == owner
        ).isEmpty();
        if (hasActiveVine || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        float range = this.getProperty(RANGE, ctx, 15.0F);
        float damage = this.getProperty(DAMAGE, ctx, 5.5F);
        float pullStrength = this.getProperty(KNOCKBACK, ctx, 1.35F);
        float xp = this.getProperty(XP_HIT, ctx, 3.0F);
        int perf = Math.round(this.getProperty(PERFORMANCE, ctx, 20.0F));

        EntityVineWhip vine = AvatarEntities.VINE_WHIP.get().create(level);
        if (vine != null) {
            Vec3 look = owner.getLookAngle().normalize();
            vine.configure(owner, look, range, damage, pullStrength, xp, perf);
            level.addFreshEntity(vine);
        }

        owner.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, owner.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1.0F, 0.78F);
        level.playSound(null, owner.blockPosition(), SoundEvents.VINE_STEP, SoundSource.PLAYERS, 1.0F, 1.05F);
    }
}
