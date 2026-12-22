package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.config.ConfigChi;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.DataCategory;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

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

            // Passive Chi regeneration every second
            if (player.tickCount % 20 == 0 && data.hasElements()) {
                float regen = ConfigChi.INSTANCE.regenPerSecond.get().floatValue();
                float availRegen = ConfigChi.INSTANCE.availablePerSecond.get().floatValue();
                data.chi().changeTotalChi(regen);
                float maxAvail = Math.min(data.chi().getTotalChi(), ConfigChi.INSTANCE.maxAvailableChi.get().floatValue());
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
}
