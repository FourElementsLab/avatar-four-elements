package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Manages the 5-branch "Avatar: Four Elements" advancement progression tree
 * (Water, Earth, Fire, Air, and Avatar & Spirit) and grants the Avatar Guide on first login.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class AvatarAdvancements {
    private static final String TAG_GUIDE_GIVEN = "avatarmod_guide_given";

    private AvatarAdvancements() {
    }

    public static void grant(ServerPlayer player, String name) {
        if (player == null || name == null || name.isEmpty()) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "avatar/" + name);
        AdvancementHolder holder = server.getAdvancements().get(id);
        if (holder == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(holder, criterion);
            }
        }
    }

    public static void onElementUnlocked(ServerPlayer player, UUID styleId, BendingData data) {
        if (player == null || styleId == null) {
            return;
        }
        grant(player, "root");
        if (BendingStyleIds.WATER.equals(styleId)) {
            grant(player, "water_base");
        } else if (BendingStyleIds.EARTH.equals(styleId)) {
            grant(player, "earth_base");
        } else if (BendingStyleIds.FIRE.equals(styleId)) {
            grant(player, "fire_base");
        } else if (BendingStyleIds.AIR.equals(styleId)) {
            grant(player, "air_base");
        } else if (BendingStyleIds.ICE.equals(styleId)) {
            grant(player, "water_base");
            grant(player, "sub_ice");
        } else if (BendingStyleIds.BLOOD.equals(styleId)) {
            grant(player, "water_base");
            grant(player, "sub_blood");
        } else if (BendingStyleIds.SAND.equals(styleId)) {
            grant(player, "earth_base");
            grant(player, "sub_sand");
        } else if (BendingStyleIds.METAL.equals(styleId)) {
            grant(player, "earth_base");
            grant(player, "sub_metal");
        } else if (BendingStyleIds.LAVA.equals(styleId)) {
            grant(player, "earth_base");
            grant(player, "sub_lava");
        } else if (BendingStyleIds.LIGHTNING.equals(styleId)) {
            grant(player, "fire_base");
            grant(player, "sub_lightning");
        } else if (BendingStyleIds.COMBUSTION.equals(styleId)) {
            grant(player, "fire_base");
            grant(player, "sub_combustion");
        } else if (BendingStyleIds.SPIRIT.equals(styleId)) {
            grant(player, "air_base");
            grant(player, "sub_spirit");
        } else if (BendingStyleIds.ENERGY.equals(styleId)) {
            grant(player, "lion_turtle_altar");
            grant(player, "sub_energy");
        }

        if (data != null
                && data.hasBendingId(BendingStyleIds.EARTH)
                && data.hasBendingId(BendingStyleIds.SAND)
                && data.hasBendingId(BendingStyleIds.METAL)
                && data.hasBendingId(BendingStyleIds.LAVA)) {
            grant(player, "master_earth");
        }

        if (data != null
                && data.hasBendingId(BendingStyleIds.AIR)
                && data.hasBendingId(BendingStyleIds.WATER)
                && data.hasBendingId(BendingStyleIds.EARTH)
                && data.hasBendingId(BendingStyleIds.FIRE)) {
            grant(player, "master_all_four");
        }
    }

    public static void onAvatarStateActivated(ServerPlayer player) {
        grant(player, "root");
        grant(player, "master_all_four");
        grant(player, "avatar_state");
    }

    public static void onFireColorChanged(ServerPlayer player, FireColor color) {
        if (color == FireColor.BLUE) {
            grant(player, "fire_base");
            grant(player, "fire_blue");
        } else if (color == FireColor.GOLDEN) {
            grant(player, "fire_base");
            grant(player, "fire_golden");
        }
    }

    public static void onGliderDeployed(ServerPlayer player) {
        grant(player, "air_glider");
    }

    public static void onSpiritProjectionCast(ServerPlayer player) {
        grant(player, "sub_spirit");
        grant(player, "astral_projection");
    }

    public static void onLionTurtleAltarFound(ServerPlayer player) {
        grant(player, "lion_turtle_altar");
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        grant(player, "root");

        CompoundTag persistent = player.getPersistentData();
        if (!persistent.getBoolean(TAG_GUIDE_GIVEN)) {
            persistent.putBoolean(TAG_GUIDE_GIVEN, true);
            ItemStack guide = new ItemStack(AvatarItems.AVATAR_GUIDE.get());
            if (!player.getInventory().add(guide)) {
                player.drop(guide, false);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim == null) {
            return;
        }
        ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
        String path = typeId != null ? typeId.getPath() : "";
        String className = victim.getClass().getSimpleName();
        if (path.contains("combustion_man") || className.equals("EntityCombustionMan")) {
            grant(player, "boss_combustion");
        } else if (path.equals("azula") || className.equals("EntityAzula")) {
            grant(player, "boss_azula");
        } else if (path.equals("hama") || className.equals("EntityHama")) {
            grant(player, "boss_hama");
        }
    }
}
