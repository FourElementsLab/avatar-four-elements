package com.crowsofwar.avatar.bending.bending.fire;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.common.AgniKaiDuelManager;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class FirePassiveHandler {
    private FirePassiveHandler() {
    }

    @SubscribeEvent
    public static void onFireDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !event.getSource().is(DamageTypeTags.IS_FIRE)) {
            return;
        }
        BendingData data = BendingData.getFromEntity(entity);
        if (data != null && data.hasBendingId(Firebending.ID)) {
            float mult = AgniKaiDuelManager.isInDuel(entity.getUUID()) ? 0.80F : 0.50F;
            event.setAmount(event.getAmount() * mult);
        }
    }
}
