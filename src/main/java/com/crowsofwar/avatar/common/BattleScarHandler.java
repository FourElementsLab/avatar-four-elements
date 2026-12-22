package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.common.FireKarmaHandler.FireColor;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityEarthspike;
import com.crowsofwar.avatar.entity.EntityFireball;
import com.crowsofwar.avatar.entity.EntityFlames;
import com.crowsofwar.avatar.entity.EntityFloatingBlock;
import com.crowsofwar.avatar.entity.EntityIcePrison;
import com.crowsofwar.avatar.entity.EntityIceShard;
import com.crowsofwar.avatar.entity.EntityIceShield;
import com.crowsofwar.avatar.entity.EntityRavine;
import com.crowsofwar.avatar.entity.EntityWaterCannon;
import com.crowsofwar.avatar.entity.EntityWave;
import com.crowsofwar.avatar.entity.data.IFireEntity;
import com.crowsofwar.avatar.util.damageutils.AvatarDamageSource;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Temporary battle scars ("visual juice without world griefing"):
 * - Fire/Explosion attacks scorch natural ground into coarse dirt / basalt / soul soil.
 * - Earth/Combustion attacks crack stone & brick surfaces temporarily.
 * - Water/Ice attacks leave frost layers / frosted ice patches.
 * - Water+Earth Mud Trap temporarily turns natural ground into mud.
 *
 * All scarred blocks automatically restore to their exact original BlockState after 5-10 seconds.
 * Safety guarantees:
 * 1. Strict whitelist of natural/safe blocks; never modifies BlockEntities, ores, or player furniture.
 * 2. Anti-dupe: breaking a scarred block restores the original block cleanly instead of dropping the scar block.
 * 3. Automatic rollback on ChunkEvent.Unload and ServerStoppingEvent so no permanent scars remain.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class BattleScarHandler {
    private static final int MAX_SCARS_PER_LEVEL = 600;

    public enum ScarType {
        SCORCH,
        CRACK,
        FROST,
        MUD
    }

    private record ScarEntry(BlockState originalState, BlockState scarState, long restoreTick, ScarType type) {
    }

    private static final Map<ResourceKey<Level>, Map<BlockPos, ScarEntry>> ACTIVE_SCARS = new ConcurrentHashMap<>();

    private BattleScarHandler() {
    }

    private static boolean isEnabled() {
        try {
            return ConfigSkills.INSTANCE.enableTemporaryBattleScars.get();
        } catch (Exception ignored) {
            return true;
        }
    }

    private static Map<BlockPos, ScarEntry> getLevelScars(ServerLevel level) {
        return ACTIVE_SCARS.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
    }

    /**
     * Applies a temporary scorch patch on natural ground blocks around center.
     */
    public static void applyScorchPatch(ServerLevel level, Vec3 center, double radius, FireColor fireColor) {
        if (!isEnabled()) {
            return;
        }
        int r = (int) Math.ceil(radius);
        BlockPos origin = BlockPos.containing(center);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > radius * radius || level.random.nextFloat() > 0.62F) {
                    continue;
                }
                BlockPos ground = findSurfaceBlock(level, origin.offset(dx, 0, dz), 2);
                if (ground == null) {
                    continue;
                }
                BlockState orig = level.getBlockState(ground);
                BlockState scar = getScorchReplacement(orig, fireColor, level.random.nextFloat());
                if (scar != null) {
                    int duration = 110 + level.random.nextInt(80); // 5.5 - 9.5 seconds
                    placeTemporaryScar(level, ground, orig, scar, duration, ScarType.SCORCH);
                }
            }
        }
    }

    /**
     * Applies temporary cracks to stone/brick surfaces around center.
     */
    public static void applyCrackPatch(ServerLevel level, Vec3 center, double radius) {
        if (!isEnabled()) {
            return;
        }
        int r = (int) Math.ceil(radius);
        BlockPos origin = BlockPos.containing(center);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > radius * radius || level.random.nextFloat() > 0.60F) {
                    continue;
                }
                BlockPos ground = findSurfaceBlock(level, origin.offset(dx, 0, dz), 2);
                if (ground == null) {
                    continue;
                }
                BlockState orig = level.getBlockState(ground);
                BlockState scar = getCrackReplacement(orig);
                if (scar != null) {
                    int duration = 110 + level.random.nextInt(85); // 5.5 - 9.75 seconds
                    placeTemporaryScar(level, ground, orig, scar, duration, ScarType.CRACK);
                }
            }
        }
    }

    /**
     * Applies temporary frost (frosted ice on still water, or thin snow layer on solid natural ground).
     */
    public static void applyFrostPatch(ServerLevel level, Vec3 center, double radius) {
        if (!isEnabled()) {
            return;
        }
        int r = (int) Math.ceil(radius);
        BlockPos origin = BlockPos.containing(center);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > radius * radius || level.random.nextFloat() > 0.55F) {
                    continue;
                }
                BlockPos ground = findSurfaceBlock(level, origin.offset(dx, 0, dz), 2);
                if (ground == null) {
                    continue;
                }
                BlockState orig = level.getBlockState(ground);
                int duration = 100 + level.random.nextInt(70); // 5.0 - 8.5 seconds
                if (orig.is(Blocks.WATER) && orig.getFluidState().isSource()) {
                    placeTemporaryScar(level, ground, orig, Blocks.FROSTED_ICE.defaultBlockState(), duration, ScarType.FROST);
                } else if (isNaturalFrostableGround(orig)) {
                    BlockPos above = ground.above();
                    if (level.getBlockState(above).isAir() && level.getBlockEntity(above) == null) {
                        placeTemporaryScar(level, above, Blocks.AIR.defaultBlockState(), Blocks.SNOW.defaultBlockState(), duration, ScarType.FROST);
                    }
                }
            }
        }
    }

    /**
     * Applies a temporary Mud Trap patch (used by Water + Earth combo).
     */
    public static void applyMudTrapPatch(ServerLevel level, Vec3 center, double radius, int baseTicks) {
        int r = (int) Math.ceil(radius);
        BlockPos origin = BlockPos.containing(center);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > radius * radius || level.random.nextFloat() > 0.78F) {
                    continue;
                }
                BlockPos ground = findSurfaceBlock(level, origin.offset(dx, 0, dz), 2);
                if (ground == null) {
                    continue;
                }
                BlockState orig = level.getBlockState(ground);
                if (isNaturalMudTransformable(orig)) {
                    int duration = baseTicks + level.random.nextInt(45);
                    placeTemporaryScar(level, ground, orig, Blocks.MUD.defaultBlockState(), duration, ScarType.MUD);
                }
            }
        }
    }

    private static BlockPos findSurfaceBlock(ServerLevel level, BlockPos base, int verticalSearch) {
        for (int dy = verticalSearch; dy >= -verticalSearch; dy--) {
            BlockPos candidate = base.offset(0, dy, 0);
            BlockState state = level.getBlockState(candidate);
            if (state.isAir()) {
                continue;
            }
            BlockState above = level.getBlockState(candidate.above());
            if (above.isAir() || above.canBeReplaced()) {
                return candidate;
            }
        }
        return null;
    }

    private static BlockState getScorchReplacement(BlockState orig, FireColor fireColor, float roll) {
        Block b = orig.getBlock();
        if (b == Blocks.GRASS_BLOCK || b == Blocks.PODZOL || b == Blocks.MYCELIUM || b == Blocks.MOSS_BLOCK) {
            if (fireColor == FireColor.BLUE && roll < 0.45F) {
                return Blocks.SOUL_SOIL.defaultBlockState();
            }
            return roll < 0.55F ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
        }
        if (b == Blocks.DIRT || b == Blocks.ROOTED_DIRT || b == Blocks.MUD) {
            return fireColor == FireColor.BLUE ? Blocks.SOUL_SOIL.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
        }
        if (b == Blocks.SAND) {
            return Blocks.RED_SAND.defaultBlockState();
        }
        if (b == Blocks.SNOW) {
            return Blocks.AIR.defaultBlockState();
        }
        return null;
    }

    private static BlockState getCrackReplacement(BlockState orig) {
        Block b = orig.getBlock();
        if (b == Blocks.STONE) {
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        if (b == Blocks.STONE_BRICKS) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }
        if (b == Blocks.DEEPSLATE) {
            return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        }
        if (b == Blocks.DEEPSLATE_BRICKS) {
            return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        }
        if (b == Blocks.NETHER_BRICKS) {
            return Blocks.CRACKED_NETHER_BRICKS.defaultBlockState();
        }
        if (b == Blocks.POLISHED_BLACKSTONE_BRICKS) {
            return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        if (b == Blocks.GRASS_BLOCK) {
            return Blocks.COARSE_DIRT.defaultBlockState();
        }
        return null;
    }

    private static boolean isNaturalFrostableGround(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.GRASS_BLOCK
                || b == Blocks.DIRT
                || b == Blocks.COARSE_DIRT
                || b == Blocks.STONE
                || b == Blocks.COBBLESTONE
                || b == Blocks.SAND
                || b == Blocks.GRAVEL
                || b == Blocks.STONE_BRICKS;
    }

    private static boolean isNaturalMudTransformable(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.GRASS_BLOCK
                || b == Blocks.DIRT
                || b == Blocks.COARSE_DIRT
                || b == Blocks.PODZOL
                || b == Blocks.ROOTED_DIRT
                || b == Blocks.SAND
                || b == Blocks.GRAVEL
                || b == Blocks.CLAY;
    }

    private static void placeTemporaryScar(
            ServerLevel level,
            BlockPos pos,
            BlockState orig,
            BlockState scar,
            int durationTicks,
            ScarType type
    ) {
        if (orig.equals(scar) || !level.isLoaded(pos)) {
            return;
        }
        if (level.getBlockEntity(pos) != null || orig.getDestroySpeed(level, pos) < 0.0F) {
            return;
        }
        Map<BlockPos, ScarEntry> scars = getLevelScars(level);
        BlockPos immutablePos = pos.immutable();
        ScarEntry existing = scars.get(immutablePos);
        if (existing != null) {
            // Refresh duration while strictly preserving the true original block
            scars.put(immutablePos, new ScarEntry(existing.originalState(), existing.scarState(), level.getGameTime() + durationTicks, existing.type()));
            return;
        }
        if (scars.size() >= MAX_SCARS_PER_LEVEL) {
            return;
        }
        if (level.setBlock(immutablePos, scar, 2)) {
            scars.put(immutablePos, new ScarEntry(orig, scar, level.getGameTime() + durationTicks, type));
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!isEnabled() || !(event.getEntity() instanceof AvatarEntity entity) || entity.level().isClientSide || !entity.isAlive()) {
            return;
        }
        if (entity.tickCount % 6 != 0 || !(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity instanceof IFireEntity || entity instanceof EntityFireball || entity instanceof EntityFlames) {
            FireColor fc = FireKarmaHandler.getFireColor(entity.getOwner());
            applyScorchPatch(serverLevel, entity.position(), 1.6, fc);
        } else if (entity instanceof EntityEarthspike || entity instanceof EntityRavine) {
            applyCrackPatch(serverLevel, entity.position(), 1.8);
        } else if (entity instanceof EntityIceShard || entity instanceof EntityIcePrison || entity instanceof EntityIceShield) {
            applyFrostPatch(serverLevel, entity.position(), 1.6);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!isEnabled() || !(event.getEntity().level() instanceof ServerLevel serverLevel)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!AvatarDamageSource.isAvatarDamageSource(source)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        LivingEntity attacker = source.getEntity() instanceof LivingEntity l ? l : null;
        Vec3 pos = victim.position();

        if (AvatarDamageSource.isFireDamage(source)) {
            applyScorchPatch(serverLevel, pos, 2.0, FireKarmaHandler.getFireColor(attacker));
        } else if (AvatarDamageSource.isCombustionDamage(source)) {
            applyScorchPatch(serverLevel, pos, 2.6, FireKarmaHandler.getFireColor(attacker));
            applyCrackPatch(serverLevel, pos, 2.6);
        } else if (AvatarDamageSource.isEarthDamage(source)) {
            applyCrackPatch(serverLevel, pos, 2.1);
        } else if (AvatarDamageSource.isIceDamage(source)) {
            applyFrostPatch(serverLevel, pos, 2.0);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        Map<BlockPos, ScarEntry> scars = ACTIVE_SCARS.get(serverLevel.dimension());
        if (scars == null || scars.isEmpty()) {
            return;
        }
        long now = serverLevel.getGameTime();
        Iterator<Map.Entry<BlockPos, ScarEntry>> it = scars.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, ScarEntry> entry = it.next();
            BlockPos pos = entry.getKey();
            ScarEntry scar = entry.getValue();

            if (!serverLevel.isLoaded(pos)) {
                continue;
            }
            if (now >= scar.restoreTick()) {
                it.remove();
                restoreScar(serverLevel, pos, scar, true);
            } else if (now % 15L == 0L && serverLevel.random.nextFloat() < 0.16F) {
                spawnAmbientScarParticle(serverLevel, pos, scar.type());
            }
        }
    }

    private static void spawnAmbientScarParticle(ServerLevel level, BlockPos pos, ScarType type) {
        double x = pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.6;
        double y = pos.getY() + 1.05;
        double z = pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.6;
        switch (type) {
            case SCORCH -> level.sendParticles(ParticleTypes.SMOKE, x, y, z, 1, 0.05, 0.05, 0.05, 0.01);
            case FROST -> level.sendParticles(ParticleTypes.SNOWFLAKE, x, y, z, 1, 0.08, 0.04, 0.08, 0.01);
            case MUD -> level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), x, y, z, 1, 0.1, 0.02, 0.1, 0.02);
            case CRACK -> {
                // Cracked stone stays subtle without particle spam
            }
        }
    }

    private static void restoreScar(ServerLevel level, BlockPos pos, ScarEntry scar, boolean withParticles) {
        BlockState current = level.getBlockState(pos);
        if (current.equals(scar.scarState())) {
            level.setBlock(pos, scar.originalState(), 2);
            if (withParticles) {
                BlockState particleState = scar.originalState().isAir() ? scar.scarState() : scar.originalState();
                level.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, particleState),
                        pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                        3, 0.25, 0.12, 0.25, 0.04
                );
            }
        }
    }

    /**
     * Anti-dupe protection: if a player mines a temporarily scarred block, immediately restore
     * the original block instead of letting them farm free blackstone, soul soil, mud, or cracked bricks.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        Map<BlockPos, ScarEntry> scars = ACTIVE_SCARS.get(serverLevel.dimension());
        if (scars == null || scars.isEmpty()) {
            return;
        }
        BlockPos pos = event.getPos();
        ScarEntry scar = scars.remove(pos);
        if (scar != null) {
            event.setCanceled(true);
            restoreScar(serverLevel, pos, scar, true);
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        Map<BlockPos, ScarEntry> scars = ACTIVE_SCARS.get(serverLevel.dimension());
        if (scars == null || scars.isEmpty()) {
            return;
        }
        ChunkPos unloaded = event.getChunk().getPos();
        Iterator<Map.Entry<BlockPos, ScarEntry>> it = scars.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, ScarEntry> entry = it.next();
            if (ChunkPos.asLong(entry.getKey()) == unloaded.toLong()) {
                it.remove();
                restoreScar(serverLevel, entry.getKey(), entry.getValue(), false);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            Map<BlockPos, ScarEntry> scars = ACTIVE_SCARS.remove(level.dimension());
            if (scars == null) {
                continue;
            }
            for (Map.Entry<BlockPos, ScarEntry> entry : scars.entrySet()) {
                if (level.isLoaded(entry.getKey())) {
                    restoreScar(level, entry.getKey(), entry.getValue(), false);
                }
            }
        }
        ACTIVE_SCARS.clear();
    }
}
