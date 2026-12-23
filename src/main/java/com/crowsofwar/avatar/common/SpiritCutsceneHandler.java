package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.entity.mob.EntitySpiritBody;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCSpiritVoice;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.MiscData;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Manages temporary Spirit Realm cutscenes inside avatarmod:spirit_realm:
 * - Stage 1 (First Awakening): Roku alone in warm golden mist (1 spoken line, generous timing).
 * - Stage 2 (Altar Meditation): quiet golden mist meditation with no crowd of Avatars.
 * - Stage 3 (Controlled Mastery): 12 normal-sized (1.0x) Past Avatars in a tight diagonal
 *   perspective line receding into golden mist — zero overlap, every Avatar visible!
 * - Stage 4 (Cycle Shattered): 15 Past Avatars in the same tight diagonal line in cold slate-blue
 *   mist, dissolving one by one from the far end of the line forward to the player.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class SpiritCutsceneHandler {
    public static final ResourceKey<Level> SPIRIT_REALM = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "spirit_realm")
    );

    public static final int STAGE_FIRST_AWAKENING = 1;
    public static final int STAGE_ALTAR_MEDITATION = 2;
    public static final int STAGE_CONTROLLED_MASTERY = 3;
    public static final int STAGE_CYCLE_SHATTERED = 4;

    private static final int PLATFORM_Y = 64;
    private static final int SLOT_SPACING = 256;

    // 8 distinct Avatars cycled down the diagonal line: Aang, Roku, Kyoshi, Korra, Kuruk, Yangchen, Szeto, Wan
    private static final int[] DIAGONAL_ORDER = {1, 0, 3, 2, 4, 5, 6, 7};

    private static final class CutsceneSession {
        final int stage;
        final int durationTicks;
        final int slotCenterX;
        final List<EntitySpiritBody> ghosts = new ArrayList<>();
        int tick = 0;

        CutsceneSession(int stage, int durationTicks, int slotCenterX) {
            this.stage = stage;
            this.durationTicks = durationTicks;
            this.slotCenterX = slotCenterX;
        }
    }

    private static final Map<UUID, CutsceneSession> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> PENDING_RESPAWN_DELAY = new ConcurrentHashMap<>();

    private SpiritCutsceneHandler() {
    }

    public static boolean isInCutscene(Player player) {
        if (player == null) {
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            return true;
        }
        BendingData data = BendingData.get(player);
        return data != null && data.getMiscData().isInSpiritCutscene();
    }

    public static boolean startCutscene(ServerPlayer player, int stage, boolean forceReplay) {
        if (player == null || !player.isAlive() || ACTIVE.containsKey(player.getUUID())) {
            return false;
        }
        if (stage < STAGE_FIRST_AWAKENING || stage > STAGE_CYCLE_SHATTERED) {
            return false;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return false;
        }
        ServerLevel spiritLevel = server.getLevel(SPIRIT_REALM);
        if (spiritLevel == null) {
            Avatar.LOGGER.warn("[AvatarSpirit] Dimension {} is not loaded; skipping cutscene stage {}", SPIRIT_REALM.location(), stage);
            return false;
        }

        BendingData data = BendingData.get(player);
        if (data == null) {
            return false;
        }
        MiscData misc = data.getMiscData();
        int stageBit = 1 << (stage - 1);
        if (!forceReplay && stage != STAGE_CYCLE_SHATTERED && misc.hasSeenSpiritCutscene(stageBit)) {
            return false;
        }

        if (!misc.isInSpiritCutscene()) {
            misc.setCutsceneReturnState(
                    player.level().dimension().location().toString(),
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    player.getYRot(),
                    player.getXRot(),
                    player.gameMode.getGameModeForPlayer().getId()
            );
        }
        misc.setInSpiritCutscene(true);
        misc.markSpiritCutsceneSeen(stageBit);
        misc.markDirty();

        // Notify client of stage immediately so transition screen & fog use the right mood (golden vs cold)
        AvatarNetwork.sendToPlayer(player, new PacketCSpiritVoice("", stage));

        int slotIndex = Math.floorMod(player.getUUID().hashCode(), 256);
        int centerX = slotIndex * SLOT_SPACING;
        buildMistyPlain(spiritLevel, centerX, PLATFORM_Y, 0, stage == STAGE_CYCLE_SHATTERED);

        // Generous durations so every spoken voice line finishes cleanly with +3s breathing room
        int duration = switch (stage) {
            case STAGE_FIRST_AWAKENING -> 320;    // 16s (Roku's 9.7s line + margin)
            case STAGE_ALTAR_MEDITATION -> 540;   // 19s (13.6s altar line + margin)
            case STAGE_CONTROLLED_MASTERY -> 820; // 41s (all 4 Avatar voices with zero overlap)
            case STAGE_CYCLE_SHATTERED -> 560;    // 28s (short dramatic line + full 15-Avatar chain dissolve)
            default -> 380;
        };
        CutsceneSession session = new CutsceneSession(stage, duration, centerX);
        ACTIVE.put(player.getUUID(), session);

        if (player.gameMode.getGameModeForPlayer() != GameType.ADVENTURE) {
            player.setGameMode(GameType.ADVENTURE);
        }

        // Camera position: Stage 3 frames the golden sideways arc; Stage 4 stands dead-center facing the cold V-wedge
        double px = (stage == STAGE_CONTROLLED_MASTERY) ? centerX + 3.1 : centerX + 0.5;
        double pz = (stage == STAGE_CONTROLLED_MASTERY) ? 3.8 : (stage == STAGE_CYCLE_SHATTERED ? 3.4 : 2.6);
        float yaw = (stage == STAGE_CONTROLLED_MASTERY) ? 127.0F : 180.0F;
        player.teleportTo(spiritLevel, px, PLATFORM_Y + 1.0, pz, yaw, -2.0F);
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.fallDistance = 0.0F;

        clearSlotGhosts(spiritLevel, centerX);
        spawnStageLineup(spiritLevel, session);
        sendCutsceneOpening(player, stage);
        spiritLevel.playSound(null, BlockPos.containing(centerX + 0.5, PLATFORM_Y + 1.0, 1.0),
                stage == STAGE_CYCLE_SHATTERED ? SoundEvents.BELL_RESONATE : SoundEvents.BEACON_AMBIENT,
                SoundSource.AMBIENT, 0.70F, stage == STAGE_CYCLE_SHATTERED ? 0.55F : 0.85F);
        return true;
    }

    private static void buildMistyPlain(ServerLevel level, int cx, int cy, int cz, boolean coldMood) {
        BlockPos origin = new BlockPos(cx, cy, cz);
        BlockState mistFloor = coldMood
                ? Blocks.GRAY_CONCRETE.defaultBlockState()
                : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        for (int dx = -30; dx <= 24; dx++) {
            for (int dz = -30; dz <= 18; dz++) {
                level.setBlock(origin.offset(dx, 0, dz), mistFloor, 2);
                for (int dy = 1; dy <= 5; dy++) {
                    if (!level.getBlockState(origin.offset(dx, dy, dz)).isAir()) {
                        level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    /**
     * Spawns Past Avatars according to each stage's role:
     * - Stage 1: Roku alone in golden mist.
     * - Stage 2: No Avatar crowd (serene empty mist meditation).
     * - Stage 3 (12 Avatars) & Stage 4 (15 Avatars): Tight shoulder-to-shoulder diagonal line
     *   receding into the mist so ZERO Avatars block each other!
     *   Ordered FARTHEST -> CLOSEST so Stage 4 dissolves cleanly from the far end forward.
     */
    private static void clearSlotGhosts(ServerLevel level, int centerX) {
        clearStraySlotGhosts(level, centerX, null);
    }

    private static void clearStraySlotGhosts(ServerLevel level, int centerX, @Nullable CutsceneSession keepSession) {
        AABB box = new AABB(centerX - 44.0, PLATFORM_Y - 4.0, -44.0, centerX + 44.0, PLATFORM_Y + 12.0, 44.0);
        for (EntitySpiritBody oldGhost : level.getEntitiesOfClass(EntitySpiritBody.class, box)) {
            if (oldGhost != null && oldGhost.isAlive() && oldGhost.isCutsceneGhost()) {
                if (keepSession == null || !keepSession.ghosts.contains(oldGhost)) {
                    oldGhost.discard();
                }
            }
        }
    }

    private static void spawnStageLineup(ServerLevel level, CutsceneSession session) {
        double cx = session.slotCenterX + 0.5;
        double py = PLATFORM_Y + 1.0;

        if (session.stage == STAGE_FIRST_AWAKENING) {
            // Only Roku stands right in front of the player (no crowd)
            spawnAvatar(level, session, 3, cx, py, 0.4, 0.0F);
        } else if (session.stage == STAGE_ALTAR_MEDITATION) {
            // Quiet spiritual contact in golden mist — no crowd of Avatars
            return;
        } else if (session.stage == STAGE_CONTROLLED_MASTERY) {
            // Canon endless past-Avatar arc: 24 Avatars receding from 3.1 blocks out to ~20.3 blocks
            // (past the 16.5-block fog wall so the lineage disappears seamlessly into the golden mist!)
            int count = 24;
            double playerX = cx + 2.6;
            double playerZ = 3.8;
            double camRad = Math.toRadians(132.0);
            double fx = -Math.sin(camRad);
            double fz = Math.cos(camRad);
            double rx = -Math.cos(camRad);
            double rz = -Math.sin(camRad);

            double[] xs = new double[count];
            double[] zs = new double[count];
            float[] yaws = new float[count];
            double angDeg = 24.0;
            for (int i = 0; i < count; i++) {
                double dist = 3.10 + 0.75 * i;
                double halfW = Math.toDegrees(Math.atan2(0.24, dist));
                if (i > 0) {
                    double prevDist = 3.10 + 0.75 * (i - 1);
                    double prevHalfW = Math.toDegrees(Math.atan2(0.24, prevDist));
                    angDeg -= (prevHalfW + halfW) * 1.05;
                }
                double aRad = Math.toRadians(angDeg);
                double dirX = fx * Math.cos(aRad) + rx * Math.sin(aRad);
                double dirZ = fz * Math.cos(aRad) + rz * Math.sin(aRad);
                xs[i] = playerX + dist * dirX;
                zs[i] = playerZ + dist * dirZ;
                yaws[i] = (i == 0) ? -42.0F : (-62.0F - 0.85F * i);
            }
            for (int i = count - 1; i >= 0; i--) {
                int avatarIdx = DIAGONAL_ORDER[i % DIAGONAL_ORDER.length];
                spawnAvatar(level, session, avatarIdx, xs[i], py, zs[i], yaws[i]);
            }
        } else if (session.stage == STAGE_CYCLE_SHATTERED) {
            // Canon endless V-wedge phalanx of 37 Past Avatars across 7 receding rows (z = 0.4 back to z = -15.2,
            // reaching ~18.6+ blocks past the 16.5-block fog wall so the back rows vanish naturally into the mist!).
            // Spawned BACK-TO-FRONT so the shattering wave sweeps forward out of the mist, leaving Aang last!
            double[][] backRowsX = {
                {-10.2, -7.4, -4.6, -1.8, 1.8, 4.6, 7.4, 10.2},   // Row 6 (z = -15.2, deep in fog)
                {-8.8,  -6.2, -3.7, -1.3, 1.3, 3.7, 6.2,  8.8},   // Row 5 (z = -12.2, inside fog edge)
                {-7.6,  -5.3, -3.1, -1.0, 1.0, 3.1, 5.3,  7.6},   // Row 4 (z = -9.4, misty mid-back)
                {-6.0,  -3.9, -1.9,  1.9, 3.9, 6.0},              // Row 3 (z = -6.7)
                {-4.1,  -2.2, -0.75, 0.75, 2.2, 4.1},             // Row 2 (z = -4.2)
            };
            double[] backRowsZ = {-15.2, -12.2, -9.4, -6.7, -4.2};
            int[][] backRowsSkins = {
                {7, 6, 5, 4, 3, 2, 1, 7},
                {4, 7, 1, 6, 5, 4, 7, 6},
                {6, 5, 4, 7, 1, 6, 5, 4},
                {5, 7, 6, 4, 7, 5},
                {7, 4, 5, 6, 1, 7},
            };
            for (int r = 0; r < backRowsX.length; r++) {
                for (int k = 0; k < backRowsX[r].length; k++) {
                    spawnAvatar(level, session, backRowsSkins[r][k], cx + backRowsX[r][k], py, backRowsZ[r], 0.0F);
                }
            }
            // Canon front-line right before the player: Kuruk, Yangchen, Kyoshi, Roku, Aang!
            spawnAvatar(level, session, 4, cx - 2.15, py, -2.2, 0.0F);
            spawnAvatar(level, session, 5, cx + 2.15, py, -2.2, 0.0F);
            spawnAvatar(level, session, 2, cx - 0.92, py, -1.0, 0.0F);
            spawnAvatar(level, session, 3, cx + 0.92, py, -1.0, 0.0F);
            spawnAvatar(level, session, 0, cx, py, 0.4, 0.0F);
        }
    }

    private static void spawnAvatar(ServerLevel level, CutsceneSession session, int avatarIndex,
                                    double x, double y, double z, float yaw) {
        EntitySpiritBody ghost = AvatarEntities.SPIRIT_BODY.get().create(level);
        if (ghost == null) {
            return;
        }
        ghost.setCutsceneAvatarIndex(avatarIndex);
        ghost.setCutsceneAlpha(1.0F);
        ghost.moveTo(x, y, z, yaw, 0.0F);
        ghost.setYBodyRot(yaw);
        ghost.setYHeadRot(yaw);
        level.addFreshEntity(ghost);
        session.ghosts.add(ghost);
    }

    private static void sendTitle(ServerPlayer player, String titleKey, String subtitleKey, int fadeIn, int stay, int fadeOut) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(titleKey)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(subtitleKey)));
    }

    private static void sendCutsceneOpening(ServerPlayer player, int stage) {
        switch (stage) {
            case STAGE_FIRST_AWAKENING -> sendTitle(player,
                    "avatar.spirit_cutscene.stage1.title", "avatar.spirit_cutscene.stage1.subtitle", 8, 28, 12);
            case STAGE_ALTAR_MEDITATION -> sendTitle(player,
                    "avatar.spirit_cutscene.stage2.title", "avatar.spirit_cutscene.stage2.subtitle", 8, 28, 12);
            case STAGE_CONTROLLED_MASTERY -> sendTitle(player,
                    "avatar.spirit_cutscene.stage3.title", "avatar.spirit_cutscene.stage3.subtitle", 8, 28, 12);
            case STAGE_CYCLE_SHATTERED -> sendTitle(player,
                    "avatar.spirit_cutscene.stage4.title", "avatar.spirit_cutscene.stage4.subtitle", 8, 28, 12);
            default -> {
            }
        }
    }

    private static void playVoice(ServerPlayer player, String clipBase, int stage) {
        AvatarNetwork.sendToPlayer(player, new PacketCSpiritVoice(clipBase, stage));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        Integer delay = PENDING_RESPAWN_DELAY.get(player.getUUID());
        if (delay != null) {
            if (delay <= 1) {
                PENDING_RESPAWN_DELAY.remove(player.getUUID());
                if (player.isAlive() && !ACTIVE.containsKey(player.getUUID())) {
                    startCutscene(player, STAGE_CYCLE_SHATTERED, true);
                }
            } else {
                PENDING_RESPAWN_DELAY.put(player.getUUID(), delay - 1);
            }
        }

        CutsceneSession session = ACTIVE.get(player.getUUID());
        if (session == null) {
            return;
        }
        session.tick++;
        ServerLevel level = player.serverLevel();
        double cx = session.slotCenterX + 0.5;

        double anchorX = (session.stage == STAGE_CONTROLLED_MASTERY) ? cx + 2.6 : cx;
        double anchorZ = (session.stage == STAGE_CONTROLLED_MASTERY) ? 3.8 : (session.stage == STAGE_CYCLE_SHATTERED ? 3.4 : 2.6);
        double dx = player.getX() - anchorX;
        double dz = player.getZ() - anchorZ;
        if (player.getY() < PLATFORM_Y + 0.5 || (dx * dx + dz * dz) > 42.0) {
            player.teleportTo(level, anchorX, PLATFORM_Y + 1.0, anchorZ, player.getYRot(), player.getXRot());
            player.setDeltaMovement(0.0, 0.0, 0.0);
        }

        if (session.tick % 12 == 0) {
            if (session.stage == STAGE_CYCLE_SHATTERED) {
                level.sendParticles(ParticleTypes.ASH, cx, PLATFORM_Y + 2.2, -2.5, 6, 6.0, 1.6, 5.0, 0.01);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, PLATFORM_Y + 1.2, -3.0, 2, 5.0, 0.8, 4.0, 0.01);
            } else {
                level.sendParticles(ParticleTypes.WHITE_ASH, cx - 2.0, PLATFORM_Y + 2.0, -2.0, 3, 4.5, 1.4, 4.5, 0.005);
            }
        }

        if (session.tick <= 40 && session.tick % 4 == 0) {
            clearStraySlotGhosts(level, session.slotCenterX, session);
        }
        tickStageBeat(player, level, session);

        if (session.tick >= session.durationTicks) {
            endCutscene(player);
        }
    }

    private static void showCaption(ServerPlayer player, String translationKey) {
        // Clean single-line action bar caption at the bottom of the screen (chat HUD stays hidden!)
        player.displayClientMessage(Component.translatable(translationKey), true);
    }

    private static void tickStageBeat(ServerPlayer player, ServerLevel level, CutsceneSession session) {
        int t = session.tick;
        switch (session.stage) {
            case STAGE_FIRST_AWAKENING -> {
                if (t == 45) {
                    showCaption(player, "avatar.spirit_cutscene.stage1.line1");
                    playVoice(player, "spirit_stage1_roku", session.stage);
                } else if (t == 250) {
                    showCaption(player, "avatar.spirit_cutscene.stage1.line2");
                }
            }
            case STAGE_ALTAR_MEDITATION -> {
                if (t == 45) {
                    showCaption(player, "avatar.spirit_cutscene.stage2.line1");
                    playVoice(player, "spirit_stage2_altar", session.stage);
                } else if (t == 235) {
                    showCaption(player, "avatar.spirit_cutscene.stage2.line2");
                }
            }
            case STAGE_CONTROLLED_MASTERY -> {
                if (t == 45) {
                    showCaption(player, "avatar.spirit_cutscene.stage3.aang");
                    playVoice(player, "spirit_stage3_aang", session.stage);
                } else if (t == 200) {
                    showCaption(player, "avatar.spirit_cutscene.stage3.korra");
                    playVoice(player, "spirit_stage3_korra", session.stage);
                } else if (t == 330) {
                    showCaption(player, "avatar.spirit_cutscene.stage3.kyoshi");
                    playVoice(player, "spirit_stage3_kyoshi", session.stage);
                } else if (t == 530) {
                    showCaption(player, "avatar.spirit_cutscene.stage3.roku");
                    playVoice(player, "spirit_stage3_roku", session.stage);
                    level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.60F, 1.0F);
                }
            }
            case STAGE_CYCLE_SHATTERED -> {
                if (t == 40) {
                    showCaption(player, "avatar.spirit_cutscene.stage4.line1");
                    playVoice(player, "spirit_stage4_shattered", session.stage);
                } else if (t == 200) {
                    showCaption(player, "avatar.spirit_cutscene.stage4.line2");
                }
                // Wave-by-wave shattering from back row (0..3) -> Row 3 (4..7) -> Row 2 (8..11) -> Row 1 (12..13) -> Aang (14) alone last!
                int count = session.ghosts.size();
                for (int i = 0; i < count; i++) {
                    EntitySpiritBody ghost = session.ghosts.get(i);
                    if (ghost == null || !ghost.isAlive()) {
                        continue;
                    }
                    int startFade;
                    int fadeDur;
                    if (i == count - 1) {
                        startFade = 445;                  // Aang lingers alone, then shatters last!
                        fadeDur = 48;
                    } else if (i >= count - 3) {
                        startFade = 365 + (i - (count - 3)) * 18; // Kyoshi & Roku shatter second-to-last
                        fadeDur = 36;
                    } else {
                        // Smooth wave sweeping forward out of the mist from back row (0) -> front rows
                        float frac = i / (float) Math.max(1, count - 3);
                        startFade = 85 + (int) (frac * 255.0F);
                        fadeDur = 28;
                    }
                    if (t >= startFade) {
                        float progress = Mth.clamp((t - startFade) / (float) fadeDur, 0.0F, 1.0F);
                        float flicker = (progress < 0.85F && (t % 3 == 0)) ? 0.22F : 0.0F;
                        float alpha = Mth.clamp(1.0F - progress + flicker * (1.0F - progress), 0.0F, 1.0F);
                        ghost.setCutsceneAlpha(alpha);
                        if (t == startFade) {
                            level.playSound(null, ghost.blockPosition(),
                                    (i == count - 1) ? SoundEvents.GLASS_BREAK : SoundEvents.BEACON_DEACTIVATE,
                                    SoundSource.AMBIENT, (i == count - 1) ? 0.90F : 0.65F,
                                    (i == count - 1) ? 0.55F : Math.max(0.45F, 0.85F - i * 0.025F));
                        }
                        if (progress >= 1.0F) {
                            int burst = (i == count - 1) ? 24 : 10;
                            level.sendParticles(ParticleTypes.END_ROD, ghost.getX(), ghost.getY() + 1.0, ghost.getZ(), burst, 0.25, 0.6, 0.25, 0.06);
                            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, ghost.getX(), ghost.getY() + 0.9, ghost.getZ(), 6, 0.2, 0.4, 0.2, 0.03);
                            ghost.discard();
                        }
                    }
                }
            }
            default -> {
            }
        }
    }

    public static void endCutscene(ServerPlayer player) {
        if (player == null) {
            return;
        }
        CutsceneSession session = ACTIVE.remove(player.getUUID());
        if (session != null) {
            for (EntitySpiritBody ghost : session.ghosts) {
                if (ghost != null && ghost.isAlive()) {
                    ghost.discard();
                }
            }
            session.ghosts.clear();
        }
        int endedStage = session != null ? session.stage : 0;
        restorePlayerFromCutscene(player);
        if (endedStage == STAGE_CYCLE_SHATTERED && player.isAlive()) {
            player.sendSystemMessage(Component.translatable("avatar.spirit_cutscene.stage4.line3"));
        }
    }

    private static void restorePlayerFromCutscene(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        BendingData data = BendingData.get(player);
        MiscData misc = data != null ? data.getMiscData() : null;

        ServerLevel targetLevel = server != null ? server.overworld() : player.serverLevel();
        double x = targetLevel.getSharedSpawnPos().getX() + 0.5;
        double y = targetLevel.getSharedSpawnPos().getY() + 1.0;
        double z = targetLevel.getSharedSpawnPos().getZ() + 0.5;
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        GameType prevMode = GameType.SURVIVAL;

        if (misc != null && misc.isInSpiritCutscene()) {
            String dimStr = misc.getCutscenePrevDim();
            if (server != null && dimStr != null && !dimStr.isEmpty()) {
                ResourceLocation rl = ResourceLocation.tryParse(dimStr);
                if (rl != null) {
                    ServerLevel savedLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, rl));
                    if (savedLevel != null && !savedLevel.dimension().equals(SPIRIT_REALM)) {
                        targetLevel = savedLevel;
                    }
                }
            }
            x = misc.getCutscenePrevX();
            y = misc.getCutscenePrevY();
            z = misc.getCutscenePrevZ();
            yaw = misc.getCutscenePrevYaw();
            pitch = misc.getCutscenePrevPitch();
            prevMode = GameType.byId(misc.getCutscenePrevGameMode());

            misc.setInSpiritCutscene(false);
            misc.markDirty();
        }

        if (player.isAlive()) {
            player.teleportTo(targetLevel, x, y, z, yaw, pitch);
            player.setDeltaMovement(0.0, 0.0, 0.0);
            player.fallDistance = 0.0F;
            if (player.gameMode.getGameModeForPlayer() != prevMode) {
                player.setGameMode(prevMode);
            }
            targetLevel.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.65F, 1.25F);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BendingData data = BendingData.get(player);
        boolean flagged = data != null && data.getMiscData().isInSpiritCutscene();
        boolean strandedInSpiritRealm = player.level().dimension().equals(SPIRIT_REALM) && !ACTIVE.containsKey(player.getUUID());
        if (flagged || strandedInSpiritRealm) {
            restorePlayerFromCutscene(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PENDING_RESPAWN_DELAY.remove(player.getUUID());
            if (ACTIVE.containsKey(player.getUUID())) {
                endCutscene(player);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BendingData data = BendingData.get(player);
        if (data != null && data.getMiscData().isPendingDeathCutscene()) {
            data.getMiscData().setPendingDeathCutscene(false);
            data.getMiscData().markDirty();
            PENDING_RESPAWN_DELAY.put(player.getUUID(), 20);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ACTIVE.containsKey(player.getUUID())) {
            endCutscene(player);
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (isInCutscene(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (isInCutscene(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player && isInCutscene(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (isInCutscene(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isInCutscene(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isInCutscene(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isInCutscene(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player victim && isInCutscene(victim)) {
            event.setCanceled(true);
        } else if (event.getSource().getEntity() instanceof Player attacker && isInCutscene(attacker)) {
            event.setCanceled(true);
        }
    }
}
