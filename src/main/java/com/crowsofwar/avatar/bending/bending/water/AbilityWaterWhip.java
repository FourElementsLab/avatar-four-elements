package com.crowsofwar.avatar.bending.bending.water;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityWaterWhip;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Water Whip (Katara-style active mode):
 * Summons a living water whip in the bender's hand with 4 lashes.
 * While held: LMB = wide alternating cleave, Shift+LMB = forward pull lash,
 * pressing Water Whip again dismisses the whip cleanly (never spawns duplicates).
 */
public class AbilityWaterWhip extends Ability {
    private static final int DEFAULT_CHARGES = 4;

    public AbilityWaterWhip() {
        super(Waterbending.ID, "water_whip");
        this.setBaseTier(1);
        this.requireRaytrace(10.0, true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity owner = ctx.getBenderEntity();
        if (level == null || level.isClientSide || owner == null) {
            return;
        }

        // Toggle off cleanly if the bender already has an active Water Whip (no duplicates, no wasted water/chi)
        EntityWaterWhip existing = AvatarEntity.lookupOwnedEntity(level, EntityWaterWhip.class, owner);
        if (existing != null && existing.isAlive()) {
            existing.dismiss();
            ctx.getData().removeStatusControl(StatusControlController.LASH_WATER_WHIP);
            level.playSound(null, owner.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.55F, 0.9F);
            return;
        }

        if (!ctx.consumeWater(1) || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        float range = this.getProperty("range", ctx, 9.0F);
        float damage = this.getProperty("damage", ctx, 6.5F);
        float knockback = this.getProperty("pullStrength", ctx, 0.90F);
        float xp = this.getProperty("xpOnHit", ctx, 2.0F);

        EntityWaterWhip whip = AvatarEntities.WATER_WHIP.get().create(level);
        if (whip != null) {
            whip.configure(owner, range, damage, knockback, xp, 11, DEFAULT_CHARGES);
            level.addFreshEntity(whip);
            ctx.getData().addStatusControl(StatusControlController.LASH_WATER_WHIP);
        }

        owner.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, owner.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.85F, 1.35F);
    }
}
