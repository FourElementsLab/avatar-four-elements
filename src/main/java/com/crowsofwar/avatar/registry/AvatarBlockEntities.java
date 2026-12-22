package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.blocks.tiles.TempBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Avatar.MODID);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<TempBlockEntity>> TEMP_BLOCK = BLOCK_ENTITIES.register(
            "temp_block",
            () -> BlockEntityType.Builder.of(TempBlockEntity::new, AvatarBlocks.TEMP_BLOCK.get()).build(null)
    );

    private AvatarBlockEntities() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
