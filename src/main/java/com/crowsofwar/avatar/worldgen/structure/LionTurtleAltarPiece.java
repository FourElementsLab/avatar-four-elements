package com.crowsofwar.avatar.worldgen.structure;

import com.crowsofwar.avatar.registry.AvatarStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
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
 * StructurePiece that builds the Lion Turtle Ancient Energy Altar safely inside chunk generation bounds,
 * extending its stone foundation downward on steep mountain slopes so it never floats in midair.
 */
public class LionTurtleAltarPiece extends StructurePiece {
    private final int centerX;
    private final int baseY;
    private final int centerZ;

    public LionTurtleAltarPiece(int centerX, int baseY, int centerZ) {
        super(
                AvatarStructures.LION_TURTLE_ALTAR_PIECE.get(),
                0,
                new BoundingBox(centerX - 6, baseY - 13, centerZ - 6, centerX + 6, baseY + 7, centerZ + 6)
        );
        this.centerX = centerX;
        this.baseY = baseY;
        this.centerZ = centerZ;
    }

    public LionTurtleAltarPiece(CompoundTag tag) {
        super(AvatarStructures.LION_TURTLE_ALTAR_PIECE.get(), tag);
        this.centerX = tag.getInt("CenterX");
        this.baseY = tag.getInt("BaseY");
        this.centerZ = tag.getInt("CenterZ");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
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

        // 1. Stone & Mossy Turtle-Shell Mountain Platform (radius 5) with deep slope foundation
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist <= 5.2) {
                    BlockPos topPos = center.offset(dx, 0, dz);
                    BlockState top = (dist > 4.1) ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                            : (dx == 0 || dz == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState());
                    setSafe(level, box, topPos, top);

                    // Extend foundation cleanly down mountain slopes until hitting solid terrain (up to 12 blocks)
                    for (int dy = -1; dy >= -12; dy--) {
                        BlockPos below = center.offset(dx, dy, dz);
                        if (!box.isInside(below)) {
                            break;
                        }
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
                        setSafe(level, box, center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        // 2. Four ancient carved rune pillars at diagonal corners
        int[][] corners = {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        for (int[] c : corners) {
            setSafe(level, box, center.offset(c[0], 1, c[1]), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            setSafe(level, box, center.offset(c[0], 2, c[1]), Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            setSafe(level, box, center.offset(c[0], 3, c[1]), Blocks.SEA_LANTERN.defaultBlockState());
            setSafe(level, box, center.offset(c[0], 4, c[1]), Blocks.SOUL_LANTERN.defaultBlockState());
        }

        // 3. Carved Lion Turtle stone head crest on the north rim (dz = -4)
        for (int dx = -2; dx <= 2; dx++) {
            setSafe(level, box, center.offset(dx, 1, -4), Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
            setSafe(level, box, center.offset(dx, 2, -4), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        }
        setSafe(level, box, center.offset(-1, 3, -4), Blocks.GOLD_BLOCK.defaultBlockState());
        setSafe(level, box, center.offset(1, 3, -4), Blocks.GOLD_BLOCK.defaultBlockState());
        setSafe(level, box, center.offset(0, 3, -4), Blocks.SEA_LANTERN.defaultBlockState());

        // 4. Central Ancient Energy Rune Core (Gold base + Sea Lantern ring + Lodestone core)
        setSafe(level, box, center.offset(0, 0, 0), Blocks.GOLD_BLOCK.defaultBlockState());
        setSafe(level, box, center.offset(1, 0, 0), Blocks.SEA_LANTERN.defaultBlockState());
        setSafe(level, box, center.offset(-1, 0, 0), Blocks.SEA_LANTERN.defaultBlockState());
        setSafe(level, box, center.offset(0, 0, 1), Blocks.SEA_LANTERN.defaultBlockState());
        setSafe(level, box, center.offset(0, 0, -1), Blocks.SEA_LANTERN.defaultBlockState());
        setSafe(level, box, center.above(), Blocks.LODESTONE.defaultBlockState());
    }

    private static void setSafe(WorldGenLevel level, BoundingBox box, BlockPos p, BlockState state) {
        if (box.isInside(p)) {
            level.setBlock(p, state, 2);
        }
    }
}
