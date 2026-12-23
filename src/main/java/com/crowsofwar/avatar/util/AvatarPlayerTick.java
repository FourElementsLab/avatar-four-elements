package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.config.ConfigChi;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.DataCategory;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = Avatar.MODID)
public final class AvatarPlayerTick {
    private static final List<UUID> PRIMARY_ELEMENTS = List.of(
            BendingStyleIds.AIR,
            BendingStyleIds.FIRE,
            BendingStyleIds.WATER,
            BendingStyleIds.EARTH
    );

    private AvatarPlayerTick() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (!Bender.isBenderSupported(player)) {
            return;
        }
        Bender bender = Bender.get(player);
        if (bender == null) {
            return;
        }

        BendingData data = bender.getData();
        bender.onUpdate();

        // Track air time and wall-jump reset on BOTH client and server so passive wall-jump triggers reliably
        if (player.onGround()) {
            data.getMiscData().setTimeInAir(0);
            data.getMiscData().setWallJumping(false);
        } else {
            data.getMiscData().setTimeInAir(data.getMiscData().getTimeInAir() + 1);
        }

        if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {

            // Passive Chi regeneration every second, scaled by active element mastery (0% -> 100%)
            if (player.tickCount % 20 == 0 && data.hasElements()) {
                float mastery = getActiveElementMasteryRatio(data);
                float baseRegen = ConfigChi.INSTANCE.regenPerSecond.get().floatValue();
                float baseAvail = ConfigChi.INSTANCE.availablePerSecond.get().floatValue();
                float regen = baseRegen * (1.0F + 2.0F * mastery);
                float availRegen = baseAvail * (1.0F + 1.35F * mastery);
                if (data.getPerformance() != null && data.getPerformance().getScore() > 30.0) {
                    availRegen *= 1.30F;
                }
                data.chi().changeTotalChi(regen);
                float maxAvail = getEffectiveMaxAvailableChi(data);
                if (data.chi().getAvailableChi() < maxAvail) {
                    data.chi().setAvailableChi(Math.min(maxAvail, data.chi().getAvailableChi() + availRegen));
                }
            }

            // Incremental network sync of dirty categories
            Set<DataCategory> dirty = data.consumeDirtyCategories();
            if (!dirty.isEmpty()) {
                AvatarNetwork.sendToPlayersTrackingEntityAndSelf(
                        serverPlayer,
                        PacketCPlayerData.of(serverPlayer.getUUID(), data, dirty)
                );
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (ConfigSkills.INSTANCE.startWithRandomBending.get()) {
            BendingData data = BendingData.getFromEntity(player);
            if (data != null && !data.hasElements()) {
                int idx = AvatarUtils.getRandomNumberInRange(0, PRIMARY_ELEMENTS.size() - 1);
                UUID chosen = PRIMARY_ELEMENTS.get(idx);
                data.addBendingId(chosen);
                data.setActiveBendingId(chosen);
            }
        }
    }

    /**
     * Computes mastery ratio [0.0..1.0] of the player's active element (or highest mastered element).
     */
    public static float getActiveElementMasteryRatio(BendingData data) {
        if (data == null || !data.hasElements()) {
            return 0.0F;
        }
        UUID activeId = data.getActiveBendingId();
        BendingStyle style = activeId != null ? BendingStyles.get(activeId) : null;
        if (style == null) {
            float best = 0.0F;
            for (UUID id : data.getAllBendingIds()) {
                BendingStyle s = BendingStyles.get(id);
                if (s != null) {
                    best = Math.max(best, computeStyleMastery(data, s));
                }
            }
            return best;
        }
        return computeStyleMastery(data, style);
    }

    /**
     * Computes visual/size scale for bending attacks based on element mastery:
     * 0.85x for a novice (0%), scaling smoothly up to 1.55x for a master (100%),
     * and 1.75x while in the Avatar State.
     */
    public static float getMasteryVisualScale(@Nullable LivingEntity entity) {
        if (entity == null) {
            return 1.0F;
        }
        if (entity instanceof Player player && AvatarStateHandler.isInAvatarState(player)) {
            return 1.75F;
        }
        BendingData data = BendingData.getFromEntity(entity);
        if (data == null || !data.hasElements()) {
            return 1.0F;
        }
        float mastery = getActiveElementMasteryRatio(data);
        return 0.85F + 0.70F * mastery;
    }

    private static float computeStyleMastery(BendingData data, BendingStyle style) {
        int count = style.getAllAbilities().size();
        if (count <= 0) {
            return 0.0F;
        }
        int totalLevel = 0;
        for (Ability ability : style.getAllAbilities()) {
            AbilityData ad = data.getAbilityData(ability.getName());
            if (ad != null && !ad.isLocked()) {
                totalLevel += ad.getLevel() + 1;
            }
        }
        return Mth.clamp((float) totalLevel / (float) (count * 4), 0.0F, 1.0F);
    }

    /**
     * Computes the effective available Chi cap: scales smoothly from 35% of maxChi (novice)
     * up to 95% of maxChi (100% element master), floored by config maxAvailableChi.
     */
    public static float getEffectiveMaxAvailableChi(BendingData data) {
        if (data == null) {
            return ConfigChi.INSTANCE.maxAvailableChi.get().floatValue();
        }
        float mastery = getActiveElementMasteryRatio(data);
        float maxChi = data.chi().getMaxChi();
        float baseFloor = ConfigChi.INSTANCE.maxAvailableChi.get().floatValue();
        float masteryCap = maxChi * (0.35F + 0.60F * mastery);
        return Math.min(data.chi().getTotalChi(), Math.max(baseFloor, masteryCap));
    }

    /**
     * Adds Chi from elemental passives (water/earth/air) to both totalChi and availableChi (half rate),
     * capped at the mastery-scaled available Chi limit.
     */
    public static void addPassiveElementChi(BendingData data, float amount) {
        if (data == null || amount <= 0.0F) {
            return;
        }
        data.chi().changeTotalChi(amount);
        float maxAvail = getEffectiveMaxAvailableChi(data);
        if (data.chi().getAvailableChi() < maxAvail) {
            data.chi().setAvailableChi(Math.min(maxAvail, data.chi().getAvailableChi() + amount * 0.5F));
        }
    }
}
