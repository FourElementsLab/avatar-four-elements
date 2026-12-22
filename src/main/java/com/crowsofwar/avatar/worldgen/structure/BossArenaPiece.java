package com.crowsofwar.avatar.worldgen.structure;

import com.crowsofwar.avatar.common.BossArenaGenerator;
import com.crowsofwar.avatar.common.BossArenaGenerator.ArenaType;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * StructurePiece that builds spacious, canonical Azula, Hama, and Combustion Man boss arenas
 * safely within chunk generation bounds and spawns the resident boss on the central pedestal.
 */
public class BossArenaPiece extends StructurePiece {
    private final ArenaType arenaType;
    private final int centerX;
    private final int baseY;
    private final int centerZ;

    public BossArenaPiece(ArenaType arenaType, int centerX, int baseY, int centerZ) {
        super(
                AvatarStructures.BOSS_ARENA_PIECE.get(),
                0,
                new BoundingBox(centerX - 15, baseY - 12, centerZ - 15, centerX + 15, baseY + 10, centerZ + 15)
        );
        this.arenaType = arenaType;
        this.centerX = centerX;
        this.baseY = baseY;
        this.centerZ = centerZ;
    }

    public BossArenaPiece(CompoundTag tag) {
        super(AvatarStructures.BOSS_ARENA_PIECE.get(), tag);
        ArenaType parsed = ArenaType.AZULA;
        try {
            parsed = ArenaType.valueOf(tag.getString("ArenaType"));
        } catch (IllegalArgumentException ignored) {
        }
        this.arenaType = parsed;
        this.centerX = tag.getInt("CenterX");
        this.baseY = tag.getInt("BaseY");
        this.centerZ = tag.getInt("CenterZ");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("ArenaType", this.arenaType.name());
        tag.putInt("CenterX", this.centerX);
        tag.putInt("BaseY", this.baseY);
        tag.putInt("CenterZ", this.centerZ);
    }

    @Override
    public void postProcess(
            WorldGenLevel level,
            StructureManager structureManager,
            ChunkGenerator generator,
            RandomSource random,
            BoundingBox box,
            ChunkPos chunkPos,
            BlockPos pos
    ) {
        BlockPos center = new BlockPos(this.centerX, this.baseY, this.centerZ);
        switch (this.arenaType) {
            case AZULA -> buildAzulaArena(level, box, center);
            case HAMA -> buildHamaArena(level, box, center);
            case COMBUSTION_MAN -> buildCombustionArena(level, box, center);
        }

        // Spawn the resident boss once when the center block is inside this chunk's bounding box
        BlockPos spawnPos = center.above();
        if (box.isInside(spawnPos) && !BossArenaGenerator.hasNearbyBoss(level, center, BossArenaGenerator.DUPLICATE_BOSS_RADIUS)) {
            Mob boss = switch (this.arenaType) {
                case AZULA -> AvatarEntities.AZULA.get().create(level.getLevel());
                case HAMA -> AvatarEntities.HAMA.get().create(level.getLevel());
                case COMBUSTION_MAN -> AvatarEntities.COMBUSTION_MAN.get().create(level.getLevel());
            };
            if (boss != null) {
                boss.moveTo(spawnPos.getX() + 0.5, spawnPos.getY() + 0.05, spawnPos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                boss.setPersistenceRequired();
                level.addFreshEntityWithPassengers(boss);
            }
        }
    }

    private static void setSafe(WorldGenLevel level, BoundingBox box, BlockPos p, BlockState state) {
        if (box.isInside(p)) {
            level.setBlock(p, state, 2);
        }
    }

    private static void flattenFoundation(WorldGenLevel level, BoundingBox box, BlockPos p, BlockState floor, BlockState sub) {
        if (!box.isInside(p)) {
            return;
        }
        level.setBlock(p, floor, 2);
        for (int dy = -1; dy >= -10; dy--) {
            BlockPos below = p.offset(0, dy, 0);
            if (!box.isInside(below)) {
                break;
            }
            if (dy >= -2 || !level.getBlockState(below).isSolid()) {
                level.setBlock(below, sub, 2);
            } else {
                break;
            }
        }
        for (int dy = 1; dy <= 8; dy++) {
            BlockPos above = p.offset(0, dy, 0);
            if (box.isInside(above) && !level.getBlockState(above).isAir()) {
                level.setBlock(above, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    /**
     * Azula: Spacious Fire Nation Imperial Courtyard (radius 13) with blackstone/red-nether-brick tiles,
     * gilded center emblem, 4 corner brazier towers, north royal archway gate, cardinal entry curbs,
     * and 4 low tactical cover walls against lightning.
     */
    private static void buildAzulaArena(WorldGenLevel level, BoundingBox box, BlockPos center) {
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
                flattenFoundation(level, box, p, floor, Blocks.BLACKSTONE.defaultBlockState());
            }
        }

        // Low outer rim curb with wide cardinal entrance steps (N/S/E/W)
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist >= r - 0.65 && dist <= r + 0.35) {
                    boolean isEntrance = Math.abs(dx) <= 2 || Math.abs(dz) <= 2;
                    BlockPos rim = center.offset(dx, 1, dz);
                    if (isEntrance) {
                        setSafe(level, box, rim, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
                    } else if (((dx + dz) & 1) == 0) {
                        setSafe(level, box, rim, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
                    }
                }
            }
        }

        // Four Fire Nation corner brazier towers
        int[][] braziers = {{-8, -8}, {8, -8}, {-8, 8}, {8, 8}};
        for (int[] c : braziers) {
            int cx = c[0];
            int cz = c[1];
            setSafe(level, box, center.offset(cx, 1, cz), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            setSafe(level, box, center.offset(cx, 2, cz), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
            setSafe(level, box, center.offset(cx, 3, cz), Blocks.NETHERRACK.defaultBlockState());
            setSafe(level, box, center.offset(cx, 4, cz), Blocks.FIRE.defaultBlockState());
            // Side trim slabs + soul lantern accent
            int ix = cx > 0 ? cx - 1 : cx + 1;
            int iz = cz > 0 ? cz - 1 : cz + 1;
            setSafe(level, box, center.offset(ix, 1, cz), Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState());
            setSafe(level, box, center.offset(cx, 1, iz), Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState());
            setSafe(level, box, center.offset(ix, 2, iz), Blocks.SOUL_LANTERN.defaultBlockState());
        }

        // North Royal Fire Nation Gate / Archway (dz = -11)
        for (int dy = 1; dy <= 4; dy++) {
            BlockState col = (dy == 1 || dy == 4)
                    ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                    : Blocks.RED_NETHER_BRICKS.defaultBlockState();
            setSafe(level, box, center.offset(-3, dy, -11), col);
            setSafe(level, box, center.offset(3, dy, -11), col);
        }
        for (int dx = -4; dx <= 4; dx++) {
            setSafe(level, box, center.offset(dx, 5, -11), Blocks.RED_NETHER_BRICKS.defaultBlockState());
            if (Math.abs(dx) <= 3) {
                setSafe(level, box, center.offset(dx, 6, -11), Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
            }
        }
        setSafe(level, box, center.offset(0, 6, -11), Blocks.GILDED_BLACKSTONE.defaultBlockState());
        setSafe(level, box, center.offset(-2, 4, -11), Blocks.SOUL_LANTERN.defaultBlockState());
        setSafe(level, box, center.offset(2, 4, -11), Blocks.SOUL_LANTERN.defaultBlockState());

        // Four low tactical cover walls (2 blocks tall, 3 wide) for taking cover from Azula's lightning
        int[][] coverWalls = {{-5, 0, 0, 1}, {5, 0, 0, 1}, {0, 6, 1, 0}, {0, -6, 1, 0}};
        for (int[] w : coverWalls) {
            int wx = w[0];
            int wz = w[1];
            int stepX = w[2];
            int stepZ = w[3];
            for (int k = -1; k <= 1; k++) {
                int bx = wx + k * stepX;
                int bz = wz + k * stepZ;
                setSafe(level, box, center.offset(bx, 1, bz), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                setSafe(level, box, center.offset(bx, 2, bz),
                        k == 0 ? Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
            }
        }
    }

    /**
     * Hama: Spacious Moonlit Clearing Courtyard (radius 12) with wooden duel deck, perimeter water/ice ring,
     * north wooden shrine gate with hanging soul lanterns, corner lantern posts, and mossy cover boulders.
     */
    private static void buildHamaArena(WorldGenLevel level, BoundingBox box, BlockPos center) {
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
                flattenFoundation(level, box, p, floor, Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            }
        }

        // North wooden torii-style gate shrine
        for (int dy = 1; dy <= 4; dy++) {
            setSafe(level, box, center.offset(-3, dy, -8), Blocks.DARK_OAK_LOG.defaultBlockState());
            setSafe(level, box, center.offset(3, dy, -8), Blocks.DARK_OAK_LOG.defaultBlockState());
        }
        for (int dx = -4; dx <= 4; dx++) {
            setSafe(level, box, center.offset(dx, 5, -8), Blocks.DARK_OAK_SLAB.defaultBlockState());
        }
        setSafe(level, box, center.offset(-2, 4, -8), Blocks.SOUL_LANTERN.defaultBlockState());
        setSafe(level, box, center.offset(2, 4, -8), Blocks.SOUL_LANTERN.defaultBlockState());

        // Corner fence-post lanterns around the deck
        int[][] posts = {{-6, 6}, {6, 6}, {-6, -6}, {6, -6}};
        for (int[] c : posts) {
            BlockPos p = center.offset(c[0], 1, c[1]);
            setSafe(level, box, p, Blocks.DARK_OAK_FENCE.defaultBlockState());
            setSafe(level, box, p.above(), Blocks.DARK_OAK_FENCE.defaultBlockState());
            setSafe(level, box, p.above(2), Blocks.LANTERN.defaultBlockState());
        }

        // Four mossy stone boulders for light cover
        int[][] boulders = {{-5, 0}, {5, 0}, {0, 6}, {0, -5}};
        for (int[] b : boulders) {
            setSafe(level, box, center.offset(b[0], 1, b[1]), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            setSafe(level, box, center.offset(b[0], 2, b[1]), Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState());
        }
    }

    /**
     * Combustion Man: Spacious Ancient Canyon Stone Ruins (radius 13) with 6 tall broken cover pillars,
     * low ruined wall segments to block Combustion Beams, and 4 cardinal campfires.
     */
    private static void buildCombustionArena(WorldGenLevel level, BoundingBox box, BlockPos center) {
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
                flattenFoundation(level, box, p, floor, Blocks.COBBLESTONE.defaultBlockState());
            }
        }

        // Six broken cover pillars spaced around radius 6-9 for hiding from Combustion Beam
        int[][] pillars = {{-7, -6, 4}, {7, -6, 5}, {-7, 6, 5}, {7, 6, 3}, {-9, 0, 4}, {9, 0, 4}};
        for (int[] pInfo : pillars) {
            int cx = pInfo[0];
            int cz = pInfo[1];
            int height = pInfo[2];
            for (int dy = 1; dy <= height; dy++) {
                BlockState st = (dy == height)
                        ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                        : (dy == 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                setSafe(level, box, center.offset(cx, dy, cz), st);
            }
            int rx = cx > 0 ? cx - 1 : cx + 1;
            setSafe(level, box, center.offset(rx, 1, cz), Blocks.STONE_BRICK_SLAB.defaultBlockState());
        }

        // Two low ruined stone walls (north/south) for tactical cover
        for (int dx = -2; dx <= 2; dx++) {
            setSafe(level, box, center.offset(dx, 1, -7), Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
            setSafe(level, box, center.offset(dx, 1, 7), Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
            if (Math.abs(dx) <= 1) {
                setSafe(level, box, center.offset(dx, 2, -7), Blocks.STONE_BRICK_WALL.defaultBlockState());
                setSafe(level, box, center.offset(dx, 2, 7), Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }

        // Four cardinal campfires for atmosphere
        setSafe(level, box, center.offset(0, 1, -10), Blocks.CAMPFIRE.defaultBlockState());
        setSafe(level, box, center.offset(0, 1, 10), Blocks.CAMPFIRE.defaultBlockState());
        setSafe(level, box, center.offset(-10, 1, 0), Blocks.CAMPFIRE.defaultBlockState());
        setSafe(level, box, center.offset(10, 1, 0), Blocks.CAMPFIRE.defaultBlockState());
    }
}
