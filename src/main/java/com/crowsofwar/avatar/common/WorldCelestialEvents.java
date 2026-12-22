package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCCelestialEvent;
import com.crowsofwar.avatar.registry.AvatarParticles;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Manages canonical Avatar world celestial events and synchronizes them to all clients
 * with live countdown timers and cinematic start/end transitions (zero chat spam):
 * 1. Full Moon (moonPhase == 0 at night): +30% Water/Ice power, unlocks Bloodbending.
 * 2. Day of Black Sun (Solar Eclipse): every 7 in-game days for 5 min (6000 ticks),
 *    blocks Fire/Lightning/Combustion bending.
 * 3. Sozin's Comet: every 20 in-game days for 10 min (12000 ticks),
 *    boosts Fire/Lightning/Combustion power (2.5x) and cuts Chi cost by 65%.
 * 4. Lunar Eclipse: rare night eclipse (every 14 in-game days, 4 min / 4800 ticks),
 *    weakens/suppresses Water & Ice bending.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class WorldCelestialEvents {

    public enum CelestialEvent {
        NONE(0, "none", "avatar.celestial.none"),
        FULL_MOON(1, "fullmoon", "avatar.celestial.full_moon.name"),
        SOLAR_ECLIPSE(2, "eclipse", "avatar.celestial.eclipse.name"),
        SOZINS_COMET(3, "comet", "avatar.celestial.comet.name"),
        LUNAR_ECLIPSE(4, "lunareclipse", "avatar.celestial.lunar_eclipse.name");

        private final int id;
        private final String commandKey;
        private final String translationKey;

        CelestialEvent(int id, String commandKey, String translationKey) {
            this.id = id;
            this.commandKey = commandKey;
            this.translationKey = translationKey;
        }

        public int getId() {
            return this.id;
        }

        public String getCommandKey() {
            return this.commandKey;
        }

        public String getTranslationKey() {
            return this.translationKey;
        }

        public static CelestialEvent byId(int id) {
            for (CelestialEvent e : values()) {
                if (e.id == id) {
                    return e;
                }
            }
            return NONE;
        }
    }

    // Natural cycle constants
    private static final long ECLIPSE_DAY_INTERVAL = 7L;      // Every 7 in-game days
    private static final long ECLIPSE_START_TICK = 3000L;     // Late morning
    private static final long ECLIPSE_END_TICK = 9000L;       // 6000 ticks = 5 minutes

    private static final long LUNAR_ECLIPSE_DAY_INTERVAL = 14L;
    private static final long LUNAR_ECLIPSE_START_TICK = 14500L;
    private static final long LUNAR_ECLIPSE_END_TICK = 19300L; // 4800 ticks = 4 minutes

    private static final long COMET_DAY_INTERVAL = 20L;       // Rare: every 20 in-game days
    private static final long COMET_START_TICK = 1000L;
    private static final long COMET_END_TICK = 13000L;        // 12000 ticks = 10 minutes

    private static final long NIGHT_START_TICK = 12500L;
    private static final long NIGHT_END_TICK = 23500L;

    // Server state
    private static volatile CelestialEvent forcedEvent = null;
    private static volatile int forcedRemainingTicks = 0;
    private static volatile CelestialEvent activeServerEvent = CelestialEvent.NONE;

    // Client synced state
    private static volatile CelestialEvent activeClientEvent = CelestialEvent.NONE;

    private WorldCelestialEvents() {
    }

    public static CelestialEvent getActiveEvent(@Nullable Level level) {
        if (level != null && level.isClientSide) {
            return activeClientEvent;
        }
        return activeServerEvent;
    }

    public static CelestialEvent getClientEvent() {
        return activeClientEvent;
    }

    public static void setClientEvent(CelestialEvent event) {
        activeClientEvent = event != null ? event : CelestialEvent.NONE;
    }

    public static boolean isClientSozinsComet() {
        return activeClientEvent == CelestialEvent.SOZINS_COMET;
    }

    public static boolean isClientSolarEclipse() {
        return activeClientEvent == CelestialEvent.SOLAR_ECLIPSE;
    }

    public static boolean isClientLunarEclipse() {
        return activeClientEvent == CelestialEvent.LUNAR_ECLIPSE;
    }

    public static boolean isClientFullMoon() {
        return activeClientEvent == CelestialEvent.FULL_MOON;
    }

    public static boolean isFullMoon(@Nullable Level level) {
        if (getActiveEvent(level) == CelestialEvent.FULL_MOON) {
            return true;
        }
        if (getActiveEvent(level) == CelestialEvent.LUNAR_ECLIPSE) {
            return false;
        }
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return false;
        }
        long totalDayTime = level.getDayTime();
        long dayCount = totalDayTime / 24000L;
        long dayTime = totalDayTime % 24000L;
        return dayCount > 0 && dayCount % 16L == 0L && level.getMoonPhase() == 0
                && dayTime >= NIGHT_START_TICK && dayTime <= NIGHT_END_TICK;
    }

    public static boolean isSolarEclipse(@Nullable Level level) {
        return getActiveEvent(level) == CelestialEvent.SOLAR_ECLIPSE;
    }

    public static boolean isLunarEclipse(@Nullable Level level) {
        return getActiveEvent(level) == CelestialEvent.LUNAR_ECLIPSE;
    }

    public static boolean isSozinsComet(@Nullable Level level) {
        return getActiveEvent(level) == CelestialEvent.SOZINS_COMET;
    }

    public static boolean isWaterOrIceStyle(@Nullable UUID bendingId) {
        return BendingStyleIds.WATER.equals(bendingId) || BendingStyleIds.ICE.equals(bendingId);
    }

    public static boolean isFireFamilyStyle(@Nullable UUID bendingId) {
        return BendingStyleIds.FIRE.equals(bendingId)
                || BendingStyleIds.LIGHTNING.equals(bendingId)
                || BendingStyleIds.COMBUSTION.equals(bendingId);
    }

    public static boolean isCometBoostedStyle(@Nullable UUID bendingId) {
        return BendingStyleIds.FIRE.equals(bendingId)
                || BendingStyleIds.COMBUSTION.equals(bendingId)
                || BendingStyleIds.LIGHTNING.equals(bendingId);
    }

    /**
     * Returns true when Day of Black Sun (Solar Eclipse) blocks Fire/Lightning/Combustion bending
     * or Lunar Eclipse blocks Water/Ice/Blood bending for non-Creative, non-Avatar-State benders.
     */
    public static boolean isBendingBlockedByEclipse(@Nullable LivingEntity entity, @Nullable UUID bendingId) {
        if (entity == null || bendingId == null) {
            return false;
        }
        boolean blocked = (isSolarEclipse(entity.level()) && isFireFamilyStyle(bendingId))
                || (isLunarEclipse(entity.level()) && (isWaterOrIceStyle(bendingId) || BendingStyleIds.BLOOD.equals(bendingId)));
        if (!blocked) {
            return false;
        }
        if (entity instanceof Player player) {
            if (player.isCreative() || AvatarStateHandler.isInAvatarState(player)) {
                return false;
            }
        }
        return true;
    }

    public static float getPropertyMultiplier(@Nullable Level level, @Nullable UUID bendingId, String key) {
        if (level == null || bendingId == null || key == null) {
            return 1.0F;
        }
        CelestialEvent event = getActiveEvent(level);
        if (event == CelestialEvent.SOZINS_COMET && isCometBoostedStyle(bendingId)) {
            if (Ability.DAMAGE.equals(key) || Ability.KNOCKBACK.equals(key)) {
                return 2.5F;
            }
            if (Ability.RANGE.equals(key) || Ability.RADIUS.equals(key)
                    || Ability.SIZE.equals(key) || Ability.SPEED.equals(key)
                    || Ability.FIRE_TIME.equals(key)) {
                return 1.6F;
            }
        } else if (event == CelestialEvent.FULL_MOON && isWaterOrIceStyle(bendingId)) {
            if (Ability.DAMAGE.equals(key) || Ability.RANGE.equals(key)
                    || Ability.RADIUS.equals(key) || Ability.SIZE.equals(key)
                    || Ability.SPEED.equals(key) || Ability.KNOCKBACK.equals(key)) {
                return 1.3F;
            }
        } else if (event == CelestialEvent.SOLAR_ECLIPSE && isFireFamilyStyle(bendingId)) {
            if (Ability.DAMAGE.equals(key)) {
                return 0.25F;
            }
        } else if (event == CelestialEvent.LUNAR_ECLIPSE && isWaterOrIceStyle(bendingId)) {
            if (Ability.DAMAGE.equals(key)) {
                return 0.35F;
            }
        }
        return 1.0F;
    }

    public static float getChiCostMultiplier(@Nullable Level level, @Nullable UUID bendingId) {
        if (level == null || bendingId == null) {
            return 1.0F;
        }
        if (getActiveEvent(level) == CelestialEvent.SOZINS_COMET && isCometBoostedStyle(bendingId)) {
            return 0.35F;
        }
        return 1.0F;
    }

    public static int getRemainingTicks(@Nullable ServerLevel overworld) {
        if (activeServerEvent == CelestialEvent.NONE) {
            return 0;
        }
        if (forcedEvent != null) {
            return Math.max(0, forcedRemainingTicks);
        }
        if (overworld == null) {
            return 0;
        }
        long timeOfDay = overworld.getDayTime() % 24000L;
        return switch (activeServerEvent) {
            case SOZINS_COMET -> (int) Math.max(0L, COMET_END_TICK - timeOfDay);
            case SOLAR_ECLIPSE -> (int) Math.max(0L, ECLIPSE_END_TICK - timeOfDay);
            case LUNAR_ECLIPSE -> (int) Math.max(0L, LUNAR_ECLIPSE_END_TICK - timeOfDay);
            case FULL_MOON -> (int) Math.max(0L, NIGHT_END_TICK - timeOfDay);
            default -> 0;
        };
    }

    private static int getDefaultDurationTicks(CelestialEvent event) {
        return switch (event) {
            case SOZINS_COMET -> 12000;
            case SOLAR_ECLIPSE -> 6000;
            case LUNAR_ECLIPSE -> 4800;
            case FULL_MOON -> 11000;
            default -> 0;
        };
    }

    /**
     * Immediately activates or clears an event (used by admin command).
     */
    public static void setForcedEvent(MinecraftServer server, CelestialEvent event) {
        CelestialEvent previous = activeServerEvent;
        ServerLevel overworld = server.overworld();
        if (event == null || event == CelestialEvent.NONE) {
            forcedEvent = null;
            forcedRemainingTicks = 0;
            activeServerEvent = overworld != null ? computeNaturalEvent(overworld) : CelestialEvent.NONE;
        } else {
            forcedEvent = event;
            forcedRemainingTicks = getDefaultDurationTicks(event);
            activeServerEvent = event;
        }

        if (activeServerEvent != previous) {
            broadcastTransition(server, overworld, previous, activeServerEvent);
        } else {
            AvatarNetwork.sendToAllPlayers(new PacketCCelestialEvent(
                    activeServerEvent.getId(), previous.getId(), getRemainingTicks(overworld), false));
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        long gameTime = level.getGameTime();

        if (forcedEvent != null) {
            if (forcedRemainingTicks > 0) {
                forcedRemainingTicks--;
            }
            if (forcedRemainingTicks <= 0) {
                forcedEvent = null;
            }
        }

        // Check natural celestial state transitions once per second
        if (gameTime % 20L == 0L) {
            CelestialEvent desired = forcedEvent != null ? forcedEvent : computeNaturalEvent(level);
            if (desired != activeServerEvent) {
                CelestialEvent previous = activeServerEvent;
                activeServerEvent = desired;
                broadcastTransition(level.getServer(), level, previous, desired);
            } else if (activeServerEvent != CelestialEvent.NONE && gameTime % 100L == 0L) {
                // Keep HUD countdown timer tightly synced every 5 seconds
                AvatarNetwork.sendToAllPlayers(new PacketCCelestialEvent(
                        activeServerEvent.getId(), CelestialEvent.NONE.getId(), getRemainingTicks(level), false));
            }
        }

        // Ambient fiery sparks around Overworld players during Sozin's Comet
        if (activeServerEvent == CelestialEvent.SOZINS_COMET && gameTime % 5L == 0L) {
            for (ServerPlayer player : level.players()) {
                double rx = player.getX() + (level.random.nextDouble() - 0.5) * 18.0;
                double ry = player.getY() + 1.5 + level.random.nextDouble() * 8.0;
                double rz = player.getZ() + (level.random.nextDouble() - 0.5) * 18.0;
                level.sendParticles(AvatarParticles.FIRE.get(), rx, ry, rz, 1, 0.25, 0.15, 0.25, 0.02);
                if (level.random.nextFloat() < 0.45F) {
                    level.sendParticles(ParticleTypes.LAVA, rx, ry + 1.0, rz, 1, 0.2, 0.1, 0.2, 0.02);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
            int rem = getRemainingTicks(player.getServer().overworld());
            AvatarNetwork.sendToPlayer(player, new PacketCCelestialEvent(
                    activeServerEvent.getId(), CelestialEvent.NONE.getId(), rem, false));
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
            int rem = getRemainingTicks(player.getServer().overworld());
            AvatarNetwork.sendToPlayer(player, new PacketCCelestialEvent(
                    activeServerEvent.getId(), CelestialEvent.NONE.getId(), rem, false));
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        forcedEvent = null;
        forcedRemainingTicks = 0;
        activeServerEvent = CelestialEvent.NONE;
        activeClientEvent = CelestialEvent.NONE;
    }

    private static CelestialEvent computeNaturalEvent(ServerLevel overworld) {
        long totalDayTime = overworld.getDayTime();
        long dayCount = totalDayTime / 24000L;
        long timeOfDay = totalDayTime % 24000L;

        // 1. Sozin's Comet (rare, highest priority)
        if (dayCount > 0 && dayCount % COMET_DAY_INTERVAL == 0
                && timeOfDay >= COMET_START_TICK && timeOfDay < COMET_END_TICK) {
            return CelestialEvent.SOZINS_COMET;
        }

        // 2. Day of Black Sun / Solar Eclipse (every 7 days, 5 minutes)
        if (dayCount > 0 && dayCount % ECLIPSE_DAY_INTERVAL == 0
                && timeOfDay >= ECLIPSE_START_TICK && timeOfDay < ECLIPSE_END_TICK) {
            return CelestialEvent.SOLAR_ECLIPSE;
        }

        // 3. Lunar Eclipse (rare night eclipse every 14 days, 4 minutes)
        if (dayCount > 0 && dayCount % LUNAR_ECLIPSE_DAY_INTERVAL == 0
                && timeOfDay >= LUNAR_ECLIPSE_START_TICK && timeOfDay < LUNAR_ECLIPSE_END_TICK) {
            return CelestialEvent.LUNAR_ECLIPSE;
        }

        // 4. Full Moon (skip Day 0; every 16 in-game days on moonPhase == 0)
        if (dayCount > 0 && dayCount % 16L == 0L && overworld.getMoonPhase() == 0
                && timeOfDay >= NIGHT_START_TICK && timeOfDay <= NIGHT_END_TICK) {
            return CelestialEvent.FULL_MOON;
        }

        return CelestialEvent.NONE;
    }

    private static void broadcastTransition(MinecraftServer server, @Nullable ServerLevel overworld,
                                            CelestialEvent previous, CelestialEvent current) {
        int remaining = getRemainingTicks(overworld);
        AvatarNetwork.sendToAllPlayers(new PacketCCelestialEvent(current.getId(), previous.getId(), remaining, true));

        // Canonical ceremonial audio cues (visual Title/Subtitle & HUD handled cleanly on client without chat spam)
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (previous != CelestialEvent.NONE && current == CelestialEvent.NONE) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.AMBIENT, 0.70F, 0.90F);
                player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.55F, 0.72F);
            } else if (current != CelestialEvent.NONE) {
                // Deep ancient horn / resonant bell for every celestial event
                player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 0.90F, 0.65F);
                switch (current) {
                    case SOZINS_COMET -> {
                        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.AMBIENT, 0.65F, 0.72F);
                        player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.AMBIENT, 0.95F, 0.58F);
                    }
                    case SOLAR_ECLIPSE, LUNAR_ECLIPSE -> {
                        player.level().playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.AMBIENT, 0.55F, 0.55F);
                        player.level().playSound(null, player.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.90F, 0.68F);
                    }
                    case FULL_MOON -> {
                        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 0.95F, 0.82F);
                        player.level().playSound(null, player.blockPosition(), SoundEvents.WATER_AMBIENT, SoundSource.AMBIENT, 0.85F, 0.90F);
                    }
                    default -> {
                    }
                }
            }
        }
    }
}
