package com.crowsofwar.avatar.bending.bending.blood;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.util.Raytrace;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class AbilityBloodPuppet extends Ability {
    public AbilityBloodPuppet() {
        super(Bloodbending.ID, "blood_puppet");
        this.setBaseTier(4);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || entity == null) {
            return;
        }

        BendingData data = ctx.getData();
        AbilityData abilityData = data.getAbilityData("blood_puppet");
        if (!canUseBloodbending(level, entity, data, abilityData)) {
            if (entity instanceof Player player) {
                player.displayClientMessage(Component.translatable("avatar.ability.blood_puppet.need_moon"), true);
            }
            level.playSound(null, entity.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return;
        }

        Entity targetEntity = Raytrace.getTargetEntity(entity, 14.0, e -> e instanceof LivingEntity && e != entity);
        if (!(targetEntity instanceof LivingEntity target)) {
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        int duration = this.getIntProperty(DURATION, ctx, 100);
        BloodPuppetHandler.grabTarget(entity, target, duration);
        data.addTickHandler(TickHandlerController.BLOOD_PUPPET_HANDLER, ctx);
        data.addStatusControl(StatusControlController.BLOOD_PUPPET_THROW);
        level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 0.85F);
    }

    public static boolean canUseBloodbending(Level level, LivingEntity entity, BendingData data, AbilityData abilityData) {
        boolean isFullMoon = WorldCelestialEvents.isFullMoon(level);
        boolean isLevel4 = abilityData != null && (abilityData.getLevel() >= 3 || abilityData.isMaxLevel());
        boolean isAvatarState = data.hasBendingId(BendingStyleIds.AIR)
                && data.hasBendingId(BendingStyleIds.FIRE)
                && data.hasBendingId(BendingStyleIds.WATER)
                && data.hasBendingId(BendingStyleIds.EARTH);
        boolean isCreative = entity instanceof Player p && p.isCreative();
        return isFullMoon || isLevel4 || isAvatarState || isCreative;
    }
}
