package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.worldgen.structure.BossArenaPiece;
import com.crowsofwar.avatar.worldgen.structure.BossArenaStructure;
import com.crowsofwar.avatar.worldgen.structure.LionTurtleAltarPiece;
import com.crowsofwar.avatar.worldgen.structure.LionTurtleAltarStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers real NeoForge 1.21.1 worldgen structures and structure pieces for
 * the Lion Turtle Ancient Energy Altar and the Azula, Hama, and Combustion Man boss arenas.
 */
public final class AvatarStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Avatar.MODID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Avatar.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<LionTurtleAltarStructure>> LION_TURTLE_ALTAR_TYPE =
            STRUCTURE_TYPES.register("lion_turtle_altar", () -> () -> LionTurtleAltarStructure.CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<BossArenaStructure>> AZULA_ARENA_TYPE =
            STRUCTURE_TYPES.register("azula_arena", () -> () -> BossArenaStructure.AZULA_CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<BossArenaStructure>> HAMA_ARENA_TYPE =
            STRUCTURE_TYPES.register("hama_arena", () -> () -> BossArenaStructure.HAMA_CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<BossArenaStructure>> COMBUSTION_ARENA_TYPE =
            STRUCTURE_TYPES.register("combustion_arena", () -> () -> BossArenaStructure.COMBUSTION_CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> LION_TURTLE_ALTAR_PIECE =
            STRUCTURE_PIECES.register("lion_turtle_altar_piece",
                    () -> (StructurePieceType.ContextlessType) LionTurtleAltarPiece::new);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> BOSS_ARENA_PIECE =
            STRUCTURE_PIECES.register("boss_arena_piece",
                    () -> (StructurePieceType.ContextlessType) BossArenaPiece::new);

    private AvatarStructures() {
    }

    public static void register(IEventBus modEventBus) {
        STRUCTURE_TYPES.register(modEventBus);
        STRUCTURE_PIECES.register(modEventBus);
    }
}
