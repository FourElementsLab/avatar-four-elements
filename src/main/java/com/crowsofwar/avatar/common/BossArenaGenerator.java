package com.crowsofwar.avatar.common;

import com.crowsofwar.avatar.entity.mob.EntityAzula;
import com.crowsofwar.avatar.entity.mob.EntityCombustionMan;
import com.crowsofwar.avatar.entity.mob.EntityHama;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Handles boss spawn anti-duplication, proximity-based BossBar updates,
 * arrival visual cues, and spacious canonical arenas for Azula, Hama, and Combustion Man.
 */
public final class BossArenaGenerator {
    public static final double DUPLICATE_BOSS_RADIUS = 148.0;
    public static final double BOSS_BAR_SHOW_RADIUS = 40.0;
    public static final double BOSS_BAR_HIDE_RADIUS = 44.0;
    private static final double MIN_PLAYER_DIST_FOR_ARENA = 18.0;
    private static final int GLOW_CUE_TICKS = 90; // 4.5 seconds

    public enum ArenaType {
        AZULA,
        HAMA,
        COMBUSTION_MAN
    }

    private BossArenaGenerator() {
    }

    /**
     * Returns true if any alive Avatar boss (Azula, Hama, or Combustion Man) exists within radius.
     */
    public static boolean hasNearbyBoss(ServerLevelAccessor level, BlockPos pos, double radius) {
        AABB box = new AABB(pos).inflate(radius);
        List<Mob> existing = level.getEntitiesOfClass(
                Mob.class,
                box,
                e -> e.isAlive() && (e instanceof EntityAzula || e instanceof EntityHama || e instanceof EntityCombustionMan)
        );
        return !existing.isEmpty();
    }

    /**
     * Updates a boss's ServerBossEvent so only players within ~40 blocks see the BossBar.
     * Adds a brief Glowing & elemental pillar cue when a player enters range for the first time.
     */
    public static void updateBossBarProximity(ServerLevel level, LivingEntity boss, ServerBossEvent bossEvent, ParticleOptions pillarParticle, SoundEvent cueSound) {
        double showSqr = BOSS_BAR_SHOW_RADIUS * BOSS_BAR_SHOW_RADIUS;
        double hideSqr = BOSS_BAR_HIDE_RADIUS * BOSS_BAR_HIDE_RADIUS;

        for (ServerPlayer player : level.players()) {
            boolean has = bossEvent.getPlayers().contains(player);
            double dSqr = player.distanceToSqr(boss);
            if (!has && dSqr <= showSqr && !player.isSpectator()) {
                bossEvent.addPlayer(player);
                if (!boss.hasEffect(MobEffects.GLOWING)) {
                    boss.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_CUE_TICKS, 0, false, false));
                }
                spawnParticlePillar(level, boss.getX(), boss.getY(), boss.getZ(), pillarParticle);
                level.playSound(null, boss.blockPosition(), cueSound, SoundSource.HOSTILE, 0.75F, 1.0F);
            } else if (has && (dSqr > hideSqr || player.isSpectator())) {
                bossEvent.removePlayer(player);
            }
        }
    }

    public static void spawnParticlePillar(ServerLevel level, double x, double y, double z, ParticleOptions particle) {
        for (int i = 0; i < 12; i++) {
            double py = y + 0.5 + i * 0.85;
            level.sendParticles(particle, x, py, z, 3, 0.25, 0.2, 0.25, 0.02);
        }
    }

    /**
     * Safely generates a spacious canonical arena around a natural boss spawn point.
     * Skips generation if a player is too close or if obvious player-built utility blocks are nearby.
     */
    public static void tryGenerateArena(ServerLevel level, LivingEntity boss, ArenaType type) {
        BlockPos raw = boss.blockPosition();
        if (!canBuildArenaSafely(level, raw, 13)) {
            return;
        }
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, raw.getX(), raw.getZ()) - 1;
        if (groundY < level.getMinBuildHeight() + 8) {
            return;
        }
        BlockPos center = new BlockPos(raw.getX(), groundY, raw.getZ());

        switch (type) {
            case AZULA -> buildAzulaArena(level, center);
            case HAMA -> buildHamaArena(level, center);
            case COMBUSTION_MAN -> buildCombustionArena(level, center);
        }

        // Lift boss cleanly onto the center surface of the generated arena
        boss.moveTo(center.getX() + 0.5, center.getY() + 1.05, center.getZ() + 0.5, boss.getYRot(), boss.getXRot());
        boss.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_CUE_TICKS, 0, false, false));

        ParticleOptions particle = switch (type) {
            case AZULA -> ParticleTypes.SOUL_FIRE_FLAME;
            case HAMA -> ParticleTypes.SPLASH;
            case COMBUSTION_MAN -> ParticleTypes.FLAME;
        };
        SoundEvent sound = switch (type) {
            case AZULA -> SoundEvents.BLAZE_AMBIENT;
            case HAMA -> SoundEvents.WITCH_AMBIENT;
            case COMBUSTION_MAN -> SoundEvents.GENERIC_EXPLODE.value();
        };
        spawnParticlePillar(level, boss.getX(), boss.getY(), boss.getZ(), particle);
        level.playSound(null, center, sound, SoundSource.HOSTILE, 0.85F, 0.9F);
    }

    private static boolean canBuildArenaSafely(ServerLevel level, BlockPos center, int radius) {
        for (Player p : level.players()) {
            if (p.distanceToSqr(center.getX() + 0.5, center.getY(), center.getZ() + 0.5) < MIN_PLAYER_DIST_FOR_ARENA * MIN_PLAYER_DIST_FOR_ARENA) {
                return false;
            }
        }
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.getX() + dx, center.getZ() + dz) - 1;
                for (int dy = -1; dy <= 3; dy++) {
                    BlockPos p = new BlockPos(center.getX() + dx, y + dy, center.getZ() + dz);
                    BlockState st = level.getBlockState(p);
                    if (isProtectedBlock(st)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean isProtectedBlock(BlockState st) {
        Block b = st.getBlock();
        return st.is(BlockTags.BEDS)
                || st.is(BlockTags.SHULKER_BOXES)
                || b == Blocks.CHEST
                || b == Blocks.TRAPPED_CHEST
                || b == Blocks.BARREL
                || b == Blocks.ENDER_CHEST
                || b == Blocks.CRAFTING_TABLE
                || b == Blocks.FURNACE
                || b == Blocks.BLAST_FURNACE
                || b == Blocks.SMOKER
                || b == Blocks.ANVIL
                || b == Blocks.ENCHANTING_TABLE;
    }

    private static void flattenFoundation(ServerLevel level, BlockPos p, BlockState floor, BlockState sub) {
        level.setBlock(p, floor, 2);
        for (int dy = -1; dy >= -10; dy--) {
            BlockPos below = p.offset(0, dy, 0);
            if (dy >= -2 || !level.getBlockState(below).isSolid()) {
                level.setBlock(below, sub, 2);
            } else {
                break;
            }
        }
        for (int dy = 1; dy <= 8; dy++) {
            BlockPos above = p.offset(0, dy, 0);
            if (!level.getBlockState(above).isAir()) {
                level.setBlock(above, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private static void buildAzulaArena(ServerLevel level, BlockPos center) {
        int r = 13;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > r + 0.35) {
                    continue;
                }
                BlockPos p = center.offset(dx, 0, dz);
                BlockState floor;
                if (dist <= 2.1) {
                    floor = (Math.abs(dx) + Math.abs(dz) <= 1)
                            ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                            : Blocks.RED_NETHER_BRICKS.defaultBlockState();
                } else if (dist > r - 0.9) {
                    floor = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                } else if (dist >= r - 2.0 && dist <= r - 0.9) {
                    floor = Blocks.RED_NETHER_BRICKS.defaultBlockState();
                } else if ((Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && dist <= r - 2.0) {
                    floor = (dx == 0 || dz == 0)
                            ? Blocks.RED_TERRACOTTA.defaultBlockState()
                            : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                } else if (((dx + dz) & 1) == 0) {
                    floor = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
                } else {
                    floor = Blocks.BLACKSTONE.defaultBlockState();
                }
                flattenFoundation(level, p, floor, Blocks.BLACKSTONE.defaultBlockState());
            }
        }

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist >= r - 0.65 && dist <= r + 0.35) {
                    boolean isEntrance = Math.abs(dx) <= 2 || Math.abs(dz) <= 2;
                    BlockPos rim = center.offset(dx, 1, dz);
                    if (isEntrance) {
                        level.setBlock(rim, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState(), 2);
                    } else if (((dx + dz) & 1) == 0) {
                        level.setBlock(rim, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState(), 2);
                    }
                }
            }
        }

        int[][] braziers = {{-8, -8}, {8, -8}, {-8, 8}, {8, 8}};
        for (int[] c : braziers) {
            int cx = c[0];
            int cz = c[1];
            level.setBlock(center.offset(cx, 1, cz), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(center.offset(cx, 2, cz), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), 2);
            level.setBlock(center.offset(cx, 3, cz), Blocks.NETHERRACK.defaultBlockState(), 2);
            level.setBlock(center.offset(cx, 4, cz), Blocks.FIRE.defaultBlockState(), 2);
            int ix = cx > 0 ? cx - 1 : cx + 1;
            int iz = cz > 0 ? cz - 1 : cz + 1;
            level.setBlock(center.offset(ix, 1, cz), Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState(), 2);
            level.setBlock(center.offset(cx, 1, iz), Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState(), 2);
            level.setBlock(center.offset(ix, 2, iz), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }

        for (int dy = 1; dy <= 4; dy++) {
            BlockState col = (dy == 1 || dy == 4)
                    ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                    : Blocks.RED_NETHER_BRICKS.defaultBlockState();
            level.setBlock(center.offset(-3, dy, -11), col, 2);
            level.setBlock(center.offset(3, dy, -11), col, 2);
        }
        for (int dx = -4; dx <= 4; dx++) {
            level.setBlock(center.offset(dx, 5, -11), Blocks.RED_NETHER_BRICKS.defaultBlockState(), 2);
            if (Math.abs(dx) <= 3) {
                level.setBlock(center.offset(dx, 6, -11), Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState(), 2);
            }
        }
        level.setBlock(center.offset(0, 6, -11), Blocks.GILDED_BLACKSTONE.defaultBlockState(), 2);
        level.setBlock(center.offset(-2, 4, -11), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        level.setBlock(center.offset(2, 4, -11), Blocks.SOUL_LANTERN.defaultBlockState(), 2);

        int[][] coverWalls = {{-5, 0, 0, 1}, {5, 0, 0, 1}, {0, 6, 1, 0}, {0, -6, 1, 0}};
        for (int[] w : coverWalls) {
            int wx = w[0];
            int wz = w[1];
            int stepX = w[2];
            int stepZ = w[3];
            for (int k = -1; k <= 1; k++) {
                int bx = wx + k * stepX;
                int bz = wz + k * stepZ;
                level.setBlock(center.offset(bx, 1, bz), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 2);
                level.setBlock(center.offset(bx, 2, bz),
                        k == 0 ? Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState(), 2);
            }
        }
    }

    private static void buildHamaArena(ServerLevel level, BlockPos center) {
        int r = 12;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > r + 0.35) {
                    continue;
                }
                BlockPos p = center.offset(dx, 0, dz);
                BlockState floor;
                if (dist >= 8.8 && dist <= 10.2 && (Math.abs(dx) > 2 && Math.abs(dz) > 2)) {
                    floor = ((dx + dz) & 1) == 0 ? Blocks.WATER.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
                } else if (dist > 10.2) {
                    floor = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
                } else if (Math.abs(dx) <= 6 && Math.abs(dz) <= 6) {
                    floor = ((dx + dz) & 1) == 0 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState();
                } else {
                    floor = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                }
                flattenFoundation(level, p, floor, Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            }
        }

        for (int dy = 1; dy <= 4; dy++) {
            level.setBlock(center.offset(-3, dy, -8), Blocks.DARK_OAK_LOG.defaultBlockState(), 2);
            level.setBlock(center.offset(3, dy, -8), Blocks.DARK_OAK_LOG.defaultBlockState(), 2);
        }
        for (int dx = -4; dx <= 4; dx++) {
            level.setBlock(center.offset(dx, 5, -8), Blocks.DARK_OAK_SLAB.defaultBlockState(), 2);
        }
        level.setBlock(center.offset(-2, 4, -8), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        level.setBlock(center.offset(2, 4, -8), Blocks.SOUL_LANTERN.defaultBlockState(), 2);

        int[][] posts = {{-6, 6}, {6, 6}, {-6, -6}, {6, -6}};
        for (int[] c : posts) {
            BlockPos p = center.offset(c[0], 1, c[1]);
            level.setBlock(p, Blocks.DARK_OAK_FENCE.defaultBlockState(), 2);
            level.setBlock(p.above(), Blocks.DARK_OAK_FENCE.defaultBlockState(), 2);
            level.setBlock(p.above(2), Blocks.LANTERN.defaultBlockState(), 2);
        }

        int[][] boulders = {{-5, 0}, {5, 0}, {0, 6}, {0, -5}};
        for (int[] b : boulders) {
            level.setBlock(center.offset(b[0], 1, b[1]), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
            level.setBlock(center.offset(b[0], 2, b[1]), Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState(), 2);
        }
    }

    private static void buildCombustionArena(ServerLevel level, BlockPos center) {
        int r = 13;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > r + 0.35) {
                    continue;
                }
                BlockPos p = center.offset(dx, 0, dz);
                int h = Math.abs((dx * 31 + dz * 17) % 5);
                BlockState floor;
                if (dist > r - 1.1) {
                    floor = Blocks.COBBLESTONE.defaultBlockState();
                } else if (h == 0) {
                    floor = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
                } else if (h == 1) {
                    floor = Blocks.ANDESITE.defaultBlockState();
                } else {
                    floor = Blocks.STONE_BRICKS.defaultBlockState();
                }
                flattenFoundation(level, p, floor, Blocks.COBBLESTONE.defaultBlockState());
            }
        }

        int[][] pillars = {{-7, -6, 4}, {7, -6, 5}, {-7, 6, 5}, {7, 6, 3}, {-9, 0, 4}, {9, 0, 4}};
        for (int[] pInfo : pillars) {
            int cx = pInfo[0];
            int cz = pInfo[1];
            int height = pInfo[2];
            for (int dy = 1; dy <= height; dy++) {
                BlockState st = (dy == height)
                        ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                        : (dy == 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                level.setBlock(center.offset(cx, dy, cz), st, 2);
            }
            int rx = cx > 0 ? cx - 1 : cx + 1;
            level.setBlock(center.offset(rx, 1, cz), Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
        }

        for (int dx = -2; dx <= 2; dx++) {
            level.setBlock(center.offset(dx, 1, -7), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(center.offset(dx, 1, 7), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 2);
            if (Math.abs(dx) <= 1) {
                level.setBlock(center.offset(dx, 2, -7), Blocks.STONE_BRICK_WALL.defaultBlockState(), 2);
                level.setBlock(center.offset(dx, 2, 7), Blocks.STONE_BRICK_WALL.defaultBlockState(), 2);
            }
        }

        level.setBlock(center.offset(0, 1, -10), Blocks.CAMPFIRE.defaultBlockState(), 2);
        level.setBlock(center.offset(0, 1, 10), Blocks.CAMPFIRE.defaultBlockState(), 2);
        level.setBlock(center.offset(-10, 1, 0), Blocks.CAMPFIRE.defaultBlockState(), 2);
        level.setBlock(center.offset(10, 1, 0), Blocks.CAMPFIRE.defaultBlockState(), 2);
    }
}
