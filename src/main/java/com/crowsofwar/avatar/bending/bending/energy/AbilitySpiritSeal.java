package com.crowsofwar.avatar.bending.bending.energy;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Canonical Spirit Seal (Energybending): initiates a 2-4 second Energy/Spirit Clash mini-duel
 * against an enemy bender (EntityHumanBender or Player). Winning seals their bending;
 * losing or breaking the beam triggers an energy backlash.
 */
public class AbilitySpiritSeal extends Ability {
    public AbilitySpiritSeal() {
        super(Energybending.ID, "spirit_seal");
        this.setBaseTier(4);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity caster = ctx.getBenderEntity();
        if (!(level instanceof ServerLevel serverLevel) || caster == null) {
            return;
        }

        // Re-activating Spirit Seal mid-clash pushes the caster's energy beam forward
        if (SpiritClashHandler.isInClash(caster)) {
            SpiritClashHandler.pushClash(caster);
            return;
        }

        double range = this.getProperty(RANGE, ctx, 14.0F);
        Entity targetEntity = Raytrace.getTargetEntity(caster, range, e -> e instanceof LivingEntity && e != caster && e.isAlive());
        if (!(targetEntity instanceof LivingEntity target)) {
            if (caster instanceof Player player) {
                player.displayClientMessage(Component.translatable("avatar.ability.spirit_seal.no_target"), true);
            }
            return;
        }

        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        int lvl = ctx.getAbilityData() != null ? ctx.getAbilityData().getLevel() : 0;
        SpiritClashHandler.startClash(serverLevel, caster, target, lvl);
    }
}
