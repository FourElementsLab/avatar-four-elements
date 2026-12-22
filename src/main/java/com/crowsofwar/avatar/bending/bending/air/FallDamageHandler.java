package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.bending.bending.air.statctrls.StatCtrlAirJump;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class FallDamageHandler {
    private static final int MEDIUM_AIR_PROGRESSION_LEVELS = 6;

    private FallDamageHandler() {
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        BendingData data = BendingData.getFromEntity(entity);
        StatCtrlAirJump.onLand(entity, data);

        if (data != null && data.hasBendingId(Airbending.ID)) {
            int totalAirLevels = getTotalAirbendingLevels(data);
            if (totalAirLevels >= MEDIUM_AIR_PROGRESSION_LEVELS) {
                float origDist = event.getDistance();
                event.setDistance(0.0F);
                event.setDamageMultiplier(0.0F);
                if (origDist >= 5.0F && entity.level() instanceof ServerLevel sl) {
                    sl.sendParticles(AvatarParticles.AIR.get(), entity.getX(), entity.getY() + 0.15, entity.getZ(), 10, 0.45, 0.08, 0.45, 0.08);
                    sl.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY() + 0.10, entity.getZ(), 5, 0.35, 0.06, 0.35, 0.03);
                    sl.playSound(null, entity.blockPosition(), SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS, 0.45F, 1.45F);
                }
            } else {
                event.setDistance(Math.max(0.0F, event.getDistance() - 2.0F));
            }
        }
    }

    private static int getTotalAirbendingLevels(BendingData data) {
        BendingStyle air = BendingStyles.get(Airbending.ID);
        if (air == null) {
            return 0;
        }
        int total = 0;
        for (Ability ability : air.getAllAbilities()) {
            AbilityData ad = data.getAbilityData(ability.getName());
            if (ad != null && !ad.isLocked()) {
                total += ad.getLevel() + 1;
            }
        }
        return total;
    }
}
