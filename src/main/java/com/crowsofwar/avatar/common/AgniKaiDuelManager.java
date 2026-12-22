package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.registry.AvatarSounds;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Ceremonial 1v1 Agni Kai Duel system for multiplayer & co-op servers:
 * - Challenged via /agnikai <player>, /avatar duel <player>, or right-clicking a player with the Agni Kai Seal.
 * - Spawns a 13-block rotating twin-fire-color arena ring (matching each duelist's FireKarma color!).
 * - 3-second ceremonial countdown with Agni Kai gong/drums & Title banner.
 * - Strict 1v1 protection: outsiders cannot interfere, duelists cannot harm outsiders.
 * - Fair 1 HP finish: cancels lethal blow, restores HP & Chi, zero item loss, awards Bending XP.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class AgniKaiDuelManager {
    public static final double ARENA_RADIUS = 13.0;
    private static final double MAX_CHALLENGE_DIST = 36.0;
    private static final long INVITE_TIMEOUT_TICKS = 600L;  // 30s
    private static final int COUNTDOWN_TICKS = 60;          // 3s
    private static final int MAX_DUEL_TICKS = 3600;         // 3 min safety cap

    private record PendingChallenge(UUID challengerId, UUID targetId, long expiresAtTick, boolean lethal) {
    }

    private static final class ActiveDuel {
        final UUID playerA;
        final UUID playerB;
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final FireColor colorA;
        final FireColor colorB;
        final float preHealthA;
        final float preHealthB;
        final boolean lethal;
        int ticksElapsed = 0;
        boolean fighting = false;

        ActiveDuel(ServerPlayer a, ServerPlayer b, Vec3 center, boolean lethal) {
            this.playerA = a.getUUID();
            this.playerB = b.getUUID();
            this.dimension = a.level().dimension();
            this.center = center;
            this.colorA = FireKarmaHandler.getFireColor(a);
            this.colorB = FireKarmaHandler.getFireColor(b);
            this.preHealthA = a.getHealth();
            this.preHealthB = b.getHealth();
            this.lethal = lethal;
        }

        boolean involves(UUID id) {
            return playerA.equals(id) || playerB.equals(id);
        }

        UUID getOpponent(UUID id) {
            return playerA.equals(id) ? playerB : playerA;
        }
    }

    /** targetUUID -> pending challenge */
    private static final Map<UUID, PendingChallenge> PENDING_BY_TARGET = new ConcurrentHashMap<>();
    /** participantUUID -> ActiveDuel */
    private static final Map<UUID, ActiveDuel> ACTIVE_BY_PLAYER = new ConcurrentHashMap<>();
    private static final List<ActiveDuel> ACTIVE_DUELS = new ArrayList<>();

    private AgniKaiDuelManager() {
    }

    public static boolean isInDuel(UUID playerId) {
        return ACTIVE_BY_PLAYER.containsKey(playerId);
    }

    public static boolean hasPendingInvite(UUID targetId) {
        return PENDING_BY_TARGET.containsKey(targetId);
    }

    public static boolean sendChallenge(ServerPlayer challenger, ServerPlayer target) {
        return sendChallenge(challenger, target, false);
    }

    public static boolean sendChallenge(ServerPlayer challenger, ServerPlayer target, boolean lethal) {
        if (challenger.getUUID().equals(target.getUUID())) {
            challenger.displayClientMessage(Component.translatable("avatar.agnikai.err.self").withStyle(ChatFormatting.RED), false);
            return false;
        }
        if (isInDuel(challenger.getUUID()) || isInDuel(target.getUUID())) {
            challenger.displayClientMessage(Component.translatable("avatar.agnikai.err.busy").withStyle(ChatFormatting.RED), false);
            return false;
        }
        if (!challenger.level().dimension().equals(target.level().dimension())
                || challenger.distanceTo(target) > MAX_CHALLENGE_DIST) {
            challenger.displayClientMessage(Component.translatable("avatar.agnikai.err.too_far").withStyle(ChatFormatting.RED), false);
            return false;
        }

        // If target already challenged challenger, accept immediately!
        PendingChallenge reverse = PENDING_BY_TARGET.get(challenger.getUUID());
        if (reverse != null && reverse.challengerId().equals(target.getUUID())) {
            return acceptChallenge(challenger);
        }

        long expiresAt = challenger.serverLevel().getGameTime() + INVITE_TIMEOUT_TICKS;
        PENDING_BY_TARGET.put(target.getUUID(), new PendingChallenge(challenger.getUUID(), target.getUUID(), expiresAt, lethal));

        String sentKey = lethal ? "avatar.agnikai.sent_real" : "avatar.agnikai.sent";
        challenger.displayClientMessage(
                Component.translatable(sentKey, target.getDisplayName()).withStyle(lethal ? ChatFormatting.RED : ChatFormatting.GOLD),
                false
        );

        MutableComponent acceptBtn = Component.literal(" [")
                .append(Component.translatable("avatar.agnikai.btn.accept"))
                .append("]")
                .withStyle(style -> style
                        .withColor(ChatFormatting.GREEN)
                        .withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/agnikai accept"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/agnikai accept"))));

        MutableComponent declineBtn = Component.literal(" [")
                .append(Component.translatable("avatar.agnikai.btn.decline"))
                .append("]")
                .withStyle(style -> style
                        .withColor(ChatFormatting.RED)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/agnikai decline"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/agnikai decline"))));

        String recvKey = lethal ? "avatar.agnikai.received_real" : "avatar.agnikai.received";
        target.displayClientMessage(
                Component.translatable(recvKey, challenger.getDisplayName())
                        .withStyle(lethal ? ChatFormatting.RED : ChatFormatting.GOLD)
                        .append(acceptBtn)
                        .append(declineBtn),
                false
        );
        target.level().playSound(null, target.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.85F, 0.9F);
        return true;
    }

    public static boolean acceptChallenge(ServerPlayer target) {
        PendingChallenge invite = PENDING_BY_TARGET.remove(target.getUUID());
        if (invite == null) {
            target.displayClientMessage(Component.translatable("avatar.agnikai.err.no_invite").withStyle(ChatFormatting.RED), false);
            return false;
        }
        MinecraftServer server = target.getServer();
        if (server == null) {
            return false;
        }
        ServerPlayer challenger = server.getPlayerList().getPlayer(invite.challengerId());
        if (challenger == null || !challenger.isAlive()) {
            target.displayClientMessage(Component.translatable("avatar.agnikai.err.offline").withStyle(ChatFormatting.RED), false);
            return false;
        }
        if (isInDuel(challenger.getUUID()) || isInDuel(target.getUUID())) {
            target.displayClientMessage(Component.translatable("avatar.agnikai.err.busy").withStyle(ChatFormatting.RED), false);
            return false;
        }
        if (!challenger.level().dimension().equals(target.level().dimension())
                || challenger.distanceTo(target) > MAX_CHALLENGE_DIST) {
            target.displayClientMessage(Component.translatable("avatar.agnikai.err.too_far").withStyle(ChatFormatting.RED), false);
            return false;
        }

        startDuel(challenger, target, invite.lethal());
        return true;
    }

    public static boolean declineChallenge(ServerPlayer target) {
        PendingChallenge invite = PENDING_BY_TARGET.remove(target.getUUID());
        if (invite == null) {
            target.displayClientMessage(Component.translatable("avatar.agnikai.err.no_invite").withStyle(ChatFormatting.RED), false);
            return false;
        }
        target.displayClientMessage(Component.translatable("avatar.agnikai.declined_self").withStyle(ChatFormatting.YELLOW), false);
        MinecraftServer server = target.getServer();
        if (server != null) {
            ServerPlayer challenger = server.getPlayerList().getPlayer(invite.challengerId());
            if (challenger != null) {
                challenger.displayClientMessage(
                        Component.translatable("avatar.agnikai.declined_other", target.getDisplayName()).withStyle(ChatFormatting.RED),
                        false
                );
            }
        }
        return true;
    }

    public static boolean forfeitOrCancel(ServerPlayer player) {
        ActiveDuel duel = ACTIVE_BY_PLAYER.get(player.getUUID());
        if (duel != null) {
            MinecraftServer server = player.getServer();
            ServerPlayer winner = server != null ? server.getPlayerList().getPlayer(duel.getOpponent(player.getUUID())) : null;
            finishDuel(duel, winner, player, true);
            return true;
        }
        // Cancel any outgoing invite
        boolean removed = PENDING_BY_TARGET.values().removeIf(c -> c.challengerId().equals(player.getUUID()));
        if (removed) {
            player.displayClientMessage(Component.translatable("avatar.agnikai.cancelled").withStyle(ChatFormatting.YELLOW), false);
            return true;
        }
        player.displayClientMessage(Component.translatable("avatar.agnikai.err.not_in_duel").withStyle(ChatFormatting.RED), false);
        return false;
    }

    private static void startDuel(ServerPlayer a, ServerPlayer b, boolean lethal) {
        Vec3 center = a.position().lerp(b.position(), 0.5);
        ActiveDuel duel = new ActiveDuel(a, b, center, lethal);
        ACTIVE_DUELS.add(duel);
        ACTIVE_BY_PLAYER.put(a.getUUID(), duel);
        ACTIVE_BY_PLAYER.put(b.getUUID(), duel);

        // Prepare both duelists fairly (full HP + full Chi + clear fire)
        prepareDuelist(a);
        prepareDuelist(b);

        ServerLevel level = a.serverLevel();
        level.playSound(null, center.x, center.y, center.z, AvatarSounds.EVENT_AGNI_KAI.get(), SoundSource.PLAYERS, 1.15F, 1.0F);
        broadcastNear(level, center, Component.translatable("avatar.agnikai.announced", a.getDisplayName(), b.getDisplayName())
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        String titleKey = lethal ? "avatar.agnikai.title_real" : "avatar.agnikai.title";
        ChatFormatting titleColor = lethal ? ChatFormatting.RED : ChatFormatting.GOLD;
        sendTitle(a, Component.translatable(titleKey).withStyle(titleColor, ChatFormatting.BOLD),
                Component.literal("3...").withStyle(ChatFormatting.YELLOW));
        sendTitle(b, Component.translatable(titleKey).withStyle(titleColor, ChatFormatting.BOLD),
                Component.literal("3...").withStyle(ChatFormatting.YELLOW));
    }

    private static void prepareDuelist(ServerPlayer player) {
        player.clearFire();
        player.setHealth(player.getMaxHealth());
        BendingData data = BendingData.get(player);
        if (data != null && data.chi() != null) {
            data.chi().setTotalChi(data.chi().getMaxChi());
            AvatarNetwork.sendToPlayer(player, PacketCPlayerData.full(player.getUUID(), data));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();

        // Expire old invites
        if (now % 20L == 0L && !PENDING_BY_TARGET.isEmpty()) {
            PENDING_BY_TARGET.entrySet().removeIf(e -> now > e.getValue().expiresAtTick());
        }

        if (ACTIVE_DUELS.isEmpty()) {
            return;
        }

        Iterator<ActiveDuel> it = ACTIVE_DUELS.iterator();
        while (it.hasNext()) {
            ActiveDuel duel = it.next();
            ServerLevel level = server.getLevel(duel.dimension);
            ServerPlayer a = server.getPlayerList().getPlayer(duel.playerA);
            ServerPlayer b = server.getPlayerList().getPlayer(duel.playerB);

            if (level == null || a == null || b == null || !a.isAlive() || !b.isAlive()
                    || !a.level().dimension().equals(duel.dimension)
                    || !b.level().dimension().equals(duel.dimension)) {
                it.remove();
                ACTIVE_BY_PLAYER.remove(duel.playerA);
                ACTIVE_BY_PLAYER.remove(duel.playerB);
                continue;
            }

            duel.ticksElapsed++;

            // Render ceremonial fire ring every 3 ticks
            if (duel.ticksElapsed % 3 == 0) {
                renderArenaRing(level, duel);
            }

            // Countdown phases
            if (!duel.fighting) {
                if (duel.ticksElapsed == 20) {
                    sendTitle(a, Component.literal("2...").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), Component.empty());
                    sendTitle(b, Component.literal("2...").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), Component.empty());
                    level.playSound(null, duel.center.x, duel.center.y, duel.center.z, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1.0F, 0.85F);
                } else if (duel.ticksElapsed == 40) {
                    sendTitle(a, Component.literal("1...").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), Component.empty());
                    sendTitle(b, Component.literal("1...").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), Component.empty());
                    level.playSound(null, duel.center.x, duel.center.y, duel.center.z, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1.0F, 1.15F);
                } else if (duel.ticksElapsed >= COUNTDOWN_TICKS) {
                    duel.fighting = true;
                    Component fightTitle = Component.translatable("avatar.agnikai.fight").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                    sendTitle(a, fightTitle, Component.empty());
                    sendTitle(b, fightTitle, Component.empty());
                    level.playSound(null, duel.center.x, duel.center.y, duel.center.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2F, 0.75F);
                }
            }

            // Soft boundary enforcement inside the 13-block ring
            enforceRingBoundary(level, a, duel.center);
            enforceRingBoundary(level, b, duel.center);

            // Safety timeout (3 min draw)
            if (duel.ticksElapsed >= MAX_DUEL_TICKS) {
                it.remove();
                ACTIVE_BY_PLAYER.remove(duel.playerA);
                ACTIVE_BY_PLAYER.remove(duel.playerB);
                restoreAfterDuel(a, duel.preHealthA);
                restoreAfterDuel(b, duel.preHealthB);
                broadcastNear(level, duel.center, Component.translatable("avatar.agnikai.draw", a.getDisplayName(), b.getDisplayName())
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    private static void enforceRingBoundary(ServerLevel level, ServerPlayer player, Vec3 center) {
        double dx = player.getX() - center.x;
        double dz = player.getZ() - center.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > ARENA_RADIUS - 0.35) {
            double inv = 1.0 / Math.max(dist, 0.001);
            Vec3 push = new Vec3(-dx * inv * 0.55, 0.14, -dz * inv * 0.55);
            player.setDeltaMovement(push);
            player.hurtMarked = true;
            level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.9, player.getZ(), 8, 0.3, 0.4, 0.3, 0.04);
        }
    }

    private static void renderArenaRing(ServerLevel level, ActiveDuel duel) {
        int points = 40;
        double spin = duel.ticksElapsed * 0.04;
        DustParticleOptions dustA = new DustParticleOptions(FireKarmaHandler.getFireRgb(duel.colorA), 1.35F);
        DustParticleOptions dustB = new DustParticleOptions(FireKarmaHandler.getFireRgb(duel.colorB), 1.35F);

        for (int i = 0; i < points; i++) {
            double ang = (i / (double) points) * Math.PI * 2.0 + spin;
            double x = duel.center.x + Math.cos(ang) * ARENA_RADIUS;
            double z = duel.center.z + Math.sin(ang) * ARENA_RADIUS;
            double y = duel.center.y + 0.25;
            boolean firstHalf = i < points / 2;
            FireColor fc = firstHalf ? duel.colorA : duel.colorB;
            DustParticleOptions dust = firstHalf ? dustA : dustB;

            level.sendParticles(dust, x, y + 0.35, z, 1, 0.05, 0.15, 0.05, 0.01);
            if (i % 4 == 0) {
                if (fc == FireColor.BLUE) {
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.15, z, 1, 0.04, 0.25, 0.04, 0.02);
                } else {
                    level.sendParticles(AvatarParticles.FIRE.get(), x, y + 0.15, z, 1, 0.04, 0.25, 0.04, 0.02);
                }
            }
        }
    }

    /**
     * Strict 1v1 isolation: block damage during countdown and block interference from outsiders.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        Entity attacker = source.getEntity();

        ActiveDuel victimDuel = victim instanceof ServerPlayer vp ? ACTIVE_BY_PLAYER.get(vp.getUUID()) : null;
        ActiveDuel attackerDuel = attacker instanceof ServerPlayer ap ? ACTIVE_BY_PLAYER.get(ap.getUUID()) : null;

        if (victimDuel != null) {
            if (!victimDuel.fighting) {
                event.setCanceled(true);
                return;
            }
            // Allow opponent attacks AND indirect/environmental duel damage (fire burn, fall, steam, explosions).
            // Only cancel third-party entity interference!
            if (attacker != null
                    && !attacker.getUUID().equals(victim.getUUID())
                    && !victimDuel.getOpponent(victim.getUUID()).equals(attacker.getUUID())) {
                event.setCanceled(true);
                return;
            }
        } else if (attackerDuel != null && victim instanceof ServerPlayer) {
            // Duelist cannot accidentally hurt bystander players
            event.setCanceled(true);
        }
    }

    /**
     * Fair 1 HP finish: intercept lethal damage before death so nobody loses items or dies.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPreDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer loser)) {
            return;
        }
        ActiveDuel duel = ACTIVE_BY_PLAYER.get(loser.getUUID());
        if (duel == null || !duel.fighting) {
            return;
        }
        // Ensure direct opponent hits in a duel always deal at least 1.5 damage so armored/fire duels can't stall
        Entity attacker = event.getSource().getEntity();
        if (attacker != null && duel.getOpponent(loser.getUUID()).equals(attacker.getUUID())
                && event.getNewDamage() > 0.0F && event.getNewDamage() < 1.5F) {
            event.setNewDamage(1.5F);
        }

        // In lethal (Real Fight) mode, allow actual death instead of stopping at 1 HP
        if (duel.lethal) {
            return;
        }

        float remaining = loser.getHealth() - event.getNewDamage();
        if (remaining <= 1.0F) {
            event.setNewDamage(0.0F);
            loser.setHealth(1.0F);
            MinecraftServer server = loser.getServer();
            ServerPlayer winner = server != null ? server.getPlayerList().getPlayer(duel.getOpponent(loser.getUUID())) : null;
            finishDuel(duel, winner, loser, false);
        }
    }

    /**
     * Backup safety net in case any mod/mechanic bypasses PreDamage.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeathSafetyNet(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer loser)) {
            return;
        }
        ActiveDuel duel = ACTIVE_BY_PLAYER.get(loser.getUUID());
        if (duel == null) {
            return;
        }
        if (!duel.lethal) {
            event.setCanceled(true);
            loser.setHealth(1.0F);
        }
        MinecraftServer server = loser.getServer();
        ServerPlayer winner = server != null ? server.getPlayerList().getPlayer(duel.getOpponent(loser.getUUID())) : null;
        finishDuel(duel, winner, loser, false);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer leaver)) {
            return;
        }
        PENDING_BY_TARGET.remove(leaver.getUUID());
        PENDING_BY_TARGET.values().removeIf(c -> c.challengerId().equals(leaver.getUUID()));
        ActiveDuel duel = ACTIVE_BY_PLAYER.get(leaver.getUUID());
        if (duel != null) {
            MinecraftServer server = leaver.getServer();
            ServerPlayer winner = server != null ? server.getPlayerList().getPlayer(duel.getOpponent(leaver.getUUID())) : null;
            finishDuel(duel, winner, leaver, true);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_DUELS.clear();
        ACTIVE_BY_PLAYER.clear();
        PENDING_BY_TARGET.clear();
    }

    private static void finishDuel(ActiveDuel duel, @Nullable ServerPlayer winner, @Nullable ServerPlayer loser, boolean forfeited) {
        ACTIVE_DUELS.remove(duel);
        ACTIVE_BY_PLAYER.remove(duel.playerA);
        ACTIVE_BY_PLAYER.remove(duel.playerB);

        if (winner != null) {
            restoreAfterDuel(winner, winner.getUUID().equals(duel.playerA) ? duel.preHealthA : duel.preHealthB);
            awardDuelXp(winner, 35.0F);
        }
        if (loser != null) {
            if (!duel.lethal || forfeited) {
                restoreAfterDuel(loser, loser.getUUID().equals(duel.playerA) ? duel.preHealthA : duel.preHealthB);
            }
            if (!forfeited) {
                awardDuelXp(loser, 10.0F);
            }
        }

        ServerLevel level = winner != null ? winner.serverLevel() : (loser != null ? loser.serverLevel() : null);
        if (level != null && winner != null && loser != null) {
            level.playSound(null, duel.center.x, duel.center.y, duel.center.z, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.1F, 1.0F);
            level.sendParticles(ParticleTypes.FLAME, winner.getX(), winner.getY() + 1.2, winner.getZ(), 32, 0.8, 1.0, 0.8, 0.12);
            level.sendParticles(ParticleTypes.END_ROD, winner.getX(), winner.getY() + 1.4, winner.getZ(), 20, 0.7, 0.9, 0.7, 0.08);

            Component msg = forfeited
                    ? Component.translatable("avatar.agnikai.win_forfeit", winner.getDisplayName(), loser.getDisplayName())
                    : Component.translatable("avatar.agnikai.win", winner.getDisplayName(), loser.getDisplayName());
            broadcastNear(level, duel.center, msg.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

            sendTitle(winner, Component.translatable("avatar.agnikai.victory").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("avatar.agnikai.xp_reward", 35).withStyle(ChatFormatting.YELLOW));
            sendTitle(loser, Component.translatable("avatar.agnikai.defeat").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    forfeited ? Component.empty() : Component.translatable("avatar.agnikai.xp_reward", 10).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void restoreAfterDuel(ServerPlayer player, float preHealth) {
        player.clearFire();
        player.setHealth(Math.max(player.getMaxHealth(), preHealth));
        player.removeAllEffects();
        BendingData data = BendingData.get(player);
        if (data != null && data.chi() != null) {
            data.chi().setTotalChi(data.chi().getMaxChi());
            AvatarNetwork.sendToPlayer(player, PacketCPlayerData.full(player.getUUID(), data));
        }
    }

    private static void awardDuelXp(ServerPlayer player, float xpAmount) {
        BendingData data = BendingData.get(player);
        if (data == null) {
            return;
        }
        int awarded = 0;
        for (AbilityData ad : data.getAllAbilityData()) {
            if (!ad.isLocked()) {
                ad.addXp(xpAmount);
                awarded++;
                if (awarded >= 4) {
                    break;
                }
            }
        }
        AvatarNetwork.sendToPlayer(player, PacketCPlayerData.full(player.getUUID(), data));
    }

    private static void sendTitle(ServerPlayer player, Component title, Component subtitle) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 30, 10));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
    }

    private static void broadcastNear(ServerLevel level, Vec3 center, Component msg) {
        for (ServerPlayer sp : level.players()) {
            if (sp.position().distanceToSqr(center) <= 48.0 * 48.0) {
                sp.displayClientMessage(msg, false);
            }
        }
    }
}
