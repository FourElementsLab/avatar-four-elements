package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCEnergyUnlockAnim;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

/**
 * Generates rare Lion Turtle Ancient Energy Altars in Overworld ocean / high mountain peak chunks
 * and handles canonical Energybending unlock when a player with all 4 base elements (or Avatar State)
 * interacts with or meditates beside the altar core.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class LionTurtleAltarGenerator {
    private static final DustParticleOptions ENERGY_CYAN = new DustParticleOptions(new Vector3f(0.35F, 0.92F, 1.0F), 1.4F);
    private static final DustParticleOptions ENERGY_GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.86F, 0.30F), 1.4F);

    private static final Map<UUID, Integer> MEDITATION_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, EnergyCeremony> ACTIVE_CEREMONIES = new ConcurrentHashMap<>();
    private static final int CEREMONY_DURATION_TICKS = 100; // 5.0 seconds

    private static final class EnergyCeremony {
        final double anchorX;
        final double baseY;
        final double anchorZ;
        final BlockPos altarPos;
        int tick = 0;
        boolean granted = false;

        EnergyCeremony(double anchorX, double baseY, double anchorZ, BlockPos altarPos) {
            this.anchorX = anchorX;
            this.baseY = baseY;
            this.anchorZ = anchorZ;
            this.altarPos = altarPos;
        }
    }

    private LionTurtleAltarGenerator() {
    }

    /**
     * Spawns the Lion Turtle Ancient Energy Altar structure centered at the given BlockPos.
     */
    public static BlockPos spawnAltarAt(ServerLevel level, BlockPos origin) {
        int baseY = Math.max(level.getSeaLevel(), origin.getY());
        BlockPos center = new BlockPos(origin.getX(), baseY, origin.getZ());

        // 1. Stone & Mossy Turtle-Shell Island Platform (radius 5)
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist <= 5.2) {
                    // Top platform surface
                    BlockState top = (dist > 4.1) ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                            : (dx == 0 || dz == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState());
                    level.setBlock(center.offset(dx, 0, dz), top, 2);
                    // Extend foundation cleanly down mountain slopes until hitting solid terrain (up to 12 blocks)
                    for (int dy = -1; dy >= -12; dy--) {
                        BlockPos below = center.offset(dx, dy, dz);
                        if (dy >= -2 || !level.getBlockState(below).isSolid()) {
                            BlockState support = (dy >= -3)
                                    ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                                    : Blocks.COBBLESTONE.defaultBlockState();
                            level.setBlock(below, support, 2);
                        } else {
                            break;
                        }
                    }
                    // Clear air above altar
                    for (int dy = 1; dy <= 6; dy++) {
                        level.setBlock(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }

        // 2. Four ancient carved rune pillars at cardinal/diagonal corners
        int[][] corners = {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        for (int[] c : corners) {
            level.setBlock(center.offset(c[0], 1, c[1]), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(center.offset(c[0], 2, c[1]), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(center.offset(c[0], 3, c[1]), Blocks.SEA_LANTERN.defaultBlockState(), 2);
            level.setBlock(center.offset(c[0], 4, c[1]), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }

        // 3. Carved Lion Turtle stone head crest on the north rim (dz = -4)
        for (int dx = -2; dx <= 2; dx++) {
            level.setBlock(center.offset(dx, 1, -4), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(center.offset(dx, 2, -4), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 2);
        }
        level.setBlock(center.offset(-1, 3, -4), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(center.offset(1, 3, -4), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(center.offset(0, 3, -4), Blocks.SEA_LANTERN.defaultBlockState(), 2);

        // 4. Central Ancient Energy Rune Core (Gold base + Sea Lantern ring + Lodestone core)
        level.setBlock(center.offset(0, 0, 0), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(center.offset(1, 0, 0), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        level.setBlock(center.offset(-1, 0, 0), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        level.setBlock(center.offset(0, 0, 1), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        level.setBlock(center.offset(0, 0, -1), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        BlockPos corePos = center.above();
        level.setBlock(corePos, Blocks.LODESTONE.defaultBlockState(), 2);

        level.sendParticles(ParticleTypes.FLASH, corePos.getX() + 0.5, corePos.getY() + 1.2, corePos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.0);
        level.sendParticles(ParticleTypes.END_ROD, corePos.getX() + 0.5, corePos.getY() + 1.0, corePos.getZ() + 0.5, 30, 1.5, 1.2, 1.5, 0.08);
        return corePos;
    }

    public static boolean isAltarCore(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.LODESTONE) && !state.is(Blocks.BEACON)) {
            return false;
        }
        BlockPos under = pos.below();
        if (!level.getBlockState(under).is(Blocks.GOLD_BLOCK)) {
            return false;
        }
        int lanterns = 0;
        if (level.getBlockState(under.north()).is(Blocks.SEA_LANTERN)) lanterns++;
        if (level.getBlockState(under.south()).is(Blocks.SEA_LANTERN)) lanterns++;
        if (level.getBlockState(under.east()).is(Blocks.SEA_LANTERN)) lanterns++;
        if (level.getBlockState(under.west()).is(Blocks.SEA_LANTERN)) lanterns++;
        return lanterns >= 3;
    }

    @SubscribeEvent
    public static void onInteractAltar(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!isAltarCore(player.level(), event.getPos())) {
            return;
        }
        AvatarStateHandler.markAltarMeditated(player);
        tryUnlockEnergybending(player, event.getPos());
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    @SubscribeEvent
    public static void onPlayerMeditateNearAltar(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) {
            return;
        }
        BendingData data = BendingData.get(player);
        boolean alreadyHasEnergy = data.hasBendingId(BendingStyleIds.ENERGY);
        boolean needsAltarTrial = !data.getMiscData().isAvatarAltarMeditated()
                || data.getMiscData().getAvatarStress() > 0.0F;
        if (alreadyHasEnergy && !needsAltarTrial) {
            return;
        }
        if (!player.isShiftKeyDown()) {
            MEDITATION_TICKS.remove(player.getUUID());
            return;
        }
        BlockPos nearbyCore = findNearbyAltarCore(player);
        if (nearbyCore == null) {
            MEDITATION_TICKS.remove(player.getUUID());
            return;
        }
        ServerLevel level = player.serverLevel();
        level.sendParticles(ENERGY_CYAN, nearbyCore.getX() + 0.5, nearbyCore.getY() + 1.1, nearbyCore.getZ() + 0.5, 4, 0.35, 0.35, 0.35, 0.02);
        level.sendParticles(ENERGY_GOLD, player.getX(), player.getY() + 1.0, player.getZ(), 4, 0.4, 0.4, 0.4, 0.02);

        int ticks = MEDITATION_TICKS.getOrDefault(player.getUUID(), 0) + 10;
        if (ticks >= 60) { // 3 seconds of meditation
            MEDITATION_TICKS.remove(player.getUUID());
            AvatarStateHandler.markAltarMeditated(player);
            if (!alreadyHasEnergy) {
                tryUnlockEnergybending(player, nearbyCore);
            } else {
                player.displayClientMessage(Component.translatable("avatar.state.altar_calmed"), true);
            }
            if (!ACTIVE_CEREMONIES.containsKey(player.getUUID()) && !SpiritCutsceneHandler.isInCutscene(player)) {
                SpiritCutsceneHandler.startCutscene(player, SpiritCutsceneHandler.STAGE_ALTAR_MEDITATION, false);
            }
        } else {
            MEDITATION_TICKS.put(player.getUUID(), ticks);
            AvatarAdvancements.onLionTurtleAltarFound(player);
        }
    }

    private static BlockPos findNearbyAltarCore(ServerPlayer player) {
        BlockPos base = player.blockPosition();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    if (isAltarCore(player.level(), p)) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    public static void tryUnlockEnergybending(ServerPlayer player, BlockPos altarPos) {
        BendingData data = BendingData.get(player);
        if (data.hasBendingId(BendingStyleIds.ENERGY)) {
            player.displayClientMessage(Component.translatable("avatar.energy.altar.already"), true);
            return;
        }
        boolean eligible = player.isCreative()
                || AvatarStateHandler.isInAvatarState(player)
                || AvatarStateHandler.hasAllFourElements(data);
        if (!eligible) {
            player.displayClientMessage(Component.translatable("avatar.energy.altar.need_avatar"), true);
            player.level().playSound(null, altarPos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.8F, 0.7F);
            return;
        }

        if (ACTIVE_CEREMONIES.containsKey(player.getUUID())) {
            return;
        }
        startEnergyUnlockCeremony(player, altarPos);
    }

    public static void startEnergyUnlockCeremony(ServerPlayer player, BlockPos altarPos) {
        ServerLevel level = player.serverLevel();
        EnergyCeremony ceremony = new EnergyCeremony(player.getX(), player.getY(), player.getZ(), altarPos);
        ACTIVE_CEREMONIES.put(player.getUUID(), ceremony);
        player.setNoGravity(true);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        player.hurtMarked = true;

        // Broadcast synchronized cinematic packet to everyone within 32 blocks
        PacketCEnergyUnlockAnim animPacket = new PacketCEnergyUnlockAnim(
                player.getId(),
                altarPos.getX() + 0.5,
                altarPos.getY() + 1.0,
                altarPos.getZ() + 0.5,
                CEREMONY_DURATION_TICKS
        );
        AvatarNetwork.sendToAllNear(level, player.getX(), player.getY(), player.getZ(), 32.0, animPacket);

        // Phase 1 audio: deep sacred resonant hum
        level.playSound(null, altarPos, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.0F, 0.72F);
        level.playSound(null, altarPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 0.65F);
    }

    @SubscribeEvent
    public static void onCeremonyTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        EnergyCeremony c = ACTIVE_CEREMONIES.get(player.getUUID());
        if (c == null) {
            return;
        }
        if (!player.isAlive() || player.isRemoved()) {
            player.setNoGravity(false);
            ACTIVE_CEREMONIES.remove(player.getUUID());
            return;
        }
        ServerLevel level = player.serverLevel();
        c.tick++;

        // Smooth vertical levitation profile (+0.45 blocks during peak, gentle settle in Phase 4)
        double lift;
        if (c.tick <= 24) {
            lift = 0.45 * (c.tick / 24.0);
        } else if (c.tick <= 84) {
            lift = 0.45 + Math.sin((c.tick - 24) * 0.14) * 0.05;
        } else {
            double down = Math.max(0.0, (CEREMONY_DURATION_TICKS - c.tick) / 16.0);
            lift = 0.45 * down;
        }
        player.setNoGravity(true);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        player.connection.teleport(c.anchorX, c.baseY + lift, c.anchorZ, player.getYRot(), player.getXRot());

        // Phase 1 (0.0-1.2s): Touch points at forehead & chest
        if (c.tick <= 24 && c.tick % 4 == 0) {
            level.sendParticles(ENERGY_CYAN, c.anchorX, player.getEyeY() + 0.05, c.anchorZ, 3, 0.08, 0.08, 0.08, 0.01);
            level.sendParticles(ENERGY_GOLD, c.anchorX, player.getY() + 1.15, c.anchorZ, 3, 0.10, 0.10, 0.10, 0.01);
        }
        // Phase 2 (1.2-3.0s): Rising spiritual resonance sounds
        if (c.tick == 24) {
            level.playSound(null, c.altarPos, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.1F, 0.95F);
        } else if (c.tick == 44) {
            level.playSound(null, c.altarPos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.1F, 1.15F);
        }
        // Phase 3 (3.0-4.2s): Climax pillar of light & resonant chord
        if (c.tick == 60) {
            level.sendParticles(ParticleTypes.FLASH, c.anchorX, player.getY() + 1.5, c.anchorZ, 3, 0.2, 0.2, 0.2, 0.0);
            level.sendParticles(ENERGY_CYAN, c.anchorX, player.getY() + 1.2, c.anchorZ, 36, 1.0, 1.4, 1.0, 0.14);
            level.sendParticles(ENERGY_GOLD, c.anchorX, player.getY() + 1.2, c.anchorZ, 36, 1.0, 1.4, 1.0, 0.14);
            level.playSound(null, c.altarPos, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.95F, 0.85F);
            level.playSound(null, c.altarPos, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.25F, 1.2F);
            level.playSound(null, c.altarPos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.1F, 1.0F);
        }
        // Phase 4 (4.2-5.0s): Officially grant Energybending & display clean Title/Subtitle
        if (c.tick == 84 && !c.granted) {
            c.granted = true;
            BendingData data = BendingData.get(player);
            if (!data.hasBendingId(BendingStyleIds.ENERGY)) {
                data.addBendingId(BendingStyleIds.ENERGY);
                AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.full(player.getUUID(), data));
                AvatarAdvancements.onElementUnlocked(player, BendingStyleIds.ENERGY, data);
            }
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("avatar.energy.unlock.title")));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("avatar.energy.unlock.subtitle")));
            player.sendSystemMessage(Component.translatable("avatar.energy.altar.unlocked"));
        }

        if (c.tick >= CEREMONY_DURATION_TICKS) {
            player.setNoGravity(false);
            player.fallDistance = 0.0F;
            ACTIVE_CEREMONIES.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onCeremonyDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ACTIVE_CEREMONIES.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }
}
