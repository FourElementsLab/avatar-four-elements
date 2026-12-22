package com.crowsofwar.avatar.bending.bending.blood;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Blood Burst: during full moon or at level 4 (or Avatar State), lifts nearby mobs
 * around the player into the air, and throws all of them away at once on LMB.
 */
public class AbilityBloodBurst extends Ability {
    public AbilityBloodBurst() {
        super(Bloodbending.ID, "blood_burst");
        this.setBaseTier(4);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide || entity == null || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        BendingData data = ctx.getData();
        AbilityData abilityData = data.getAbilityData("blood_burst");
        if (!AbilityBloodPuppet.canUseBloodbending(level, entity, data, abilityData)) {
            if (entity instanceof Player player) {
                player.displayClientMessage(Component.translatable("avatar.ability.blood_puppet.need_moon"), true);
            }
            level.playSound(null, entity.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return;
        }

        double radius = this.getFloatProperty(RANGE, ctx, 9.0F);
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                entity.getBoundingBox().inflate(radius),
                e -> e != entity && e.isAlive() && !e.isSpectator()
        );
        if (targets.isEmpty()) {
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        int duration = this.getIntProperty(DURATION, ctx, 90);
        BloodBurstHandler.liftTargets(entity, targets, duration);
        data.addTickHandler(TickHandlerController.BLOOD_BURST_HANDLER, ctx);
        data.addStatusControl(StatusControlController.BLOOD_BURST_THROW);
        level.playSound(null, entity.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2F, 0.7F);
    }
}
