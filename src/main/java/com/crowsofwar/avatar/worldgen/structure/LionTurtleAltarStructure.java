package com.crowsofwar.avatar.worldgen.structure;

import com.crowsofwar.avatar.registry.AvatarStructures;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/**
 * Worldgen structure for the Lion Turtle Ancient Energy Altar, locatable via
 * /locate structure avatarmod:lion_turtle_altar.
 */
public class LionTurtleAltarStructure extends Structure {
    public static final MapCodec<LionTurtleAltarStructure> CODEC = simpleCodec(LionTurtleAltarStructure::new);

    public LionTurtleAltarStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        return onTopOfChunkCenter(context, Heightmap.Types.WORLD_SURFACE_WG, builder -> generatePieces(builder, context));
    }

    private static void generatePieces(StructurePiecesBuilder builder, Structure.GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int surfaceY = context.chunkGenerator().getFirstOccupiedHeight(
                x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        int baseY = Math.max(context.chunkGenerator().getSeaLevel(), surfaceY);
        builder.addPiece(new LionTurtleAltarPiece(x, baseY, z));
    }

    @Override
    public StructureType<?> type() {
        return AvatarStructures.LION_TURTLE_ALTAR_TYPE.get();
    }
}
