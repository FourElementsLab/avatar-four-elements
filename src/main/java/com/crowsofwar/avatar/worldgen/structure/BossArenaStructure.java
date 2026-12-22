package com.crowsofwar.avatar.worldgen.structure;

import com.crowsofwar.avatar.common.BossArenaGenerator.ArenaType;
import com.crowsofwar.avatar.registry.AvatarStructures;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Worldgen structure for Azula, Hama, and Combustion Man boss arenas, locatable via
 * /locate structure avatarmod:azula_arena | avatarmod:hama_arena | avatarmod:combustion_arena.
 */
public class BossArenaStructure extends Structure {
    public static final MapCodec<BossArenaStructure> AZULA_CODEC =
            simpleCodec(settings -> new BossArenaStructure(settings, ArenaType.AZULA));
    public static final MapCodec<BossArenaStructure> HAMA_CODEC =
            simpleCodec(settings -> new BossArenaStructure(settings, ArenaType.HAMA));
    public static final MapCodec<BossArenaStructure> COMBUSTION_CODEC =
            simpleCodec(settings -> new BossArenaStructure(settings, ArenaType.COMBUSTION_MAN));

    private final ArenaType arenaType;

    public BossArenaStructure(Structure.StructureSettings settings, ArenaType arenaType) {
        super(settings);
        this.arenaType = arenaType;
    }

    @Override
    protected Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int surfaceY = context.chunkGenerator().getFirstOccupiedHeight(
                x, z, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, context.heightAccessor(), context.randomState());
        // Never place land boss arenas underwater
        if (surfaceY < context.chunkGenerator().getSeaLevel()) {
            return Optional.empty();
        }
        return onTopOfChunkCenter(context, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                builder -> builder.addPiece(new BossArenaPiece(this.arenaType, x, surfaceY, z)));
    }

    @Override
    public StructureType<?> type() {
        return switch (this.arenaType) {
            case AZULA -> AvatarStructures.AZULA_ARENA_TYPE.get();
            case HAMA -> AvatarStructures.HAMA_ARENA_TYPE.get();
            case COMBUSTION_MAN -> AvatarStructures.COMBUSTION_ARENA_TYPE.get();
        };
    }
}
