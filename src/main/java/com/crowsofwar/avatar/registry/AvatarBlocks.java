package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.blocks.CloudBlock;
import com.crowsofwar.avatar.blocks.TempBlock;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Avatar.MODID);

    public static final DeferredBlock<TempBlock> TEMP_BLOCK = BLOCKS.register(
            "temp_block",
            () -> new TempBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .noOcclusion()
                    .noLootTable())
    );

    public static final Map<DyeColor, DeferredBlock<CloudBlock>> CLOUD_BLOCKS = registerCloudBlocks();

    private AvatarBlocks() {
    }

    private static Map<DyeColor, DeferredBlock<CloudBlock>> registerCloudBlocks() {
        EnumMap<DyeColor, DeferredBlock<CloudBlock>> map = new EnumMap<>(DyeColor.class);
        for (DyeColor color : DyeColor.values()) {
            String name = color.getSerializedName() + "_cloudblock";
            DeferredBlock<CloudBlock> block = BLOCKS.register(
                    name,
                    () -> new CloudBlock(
                            color,
                            BlockBehaviour.Properties.of()
                                    .mapColor(color.getMapColor())
                                    .sound(SoundType.WOOL)
                                    .strength(0.2F)
                                    .noOcclusion()
                                    .isSuffocating((state, level, pos) -> false)
                                    .isViewBlocking((state, level, pos) -> false)
                    )
            );
            map.put(color, block);
        }
        return Collections.unmodifiableMap(map);
    }

    public static DeferredBlock<CloudBlock> getCloudBlock(DyeColor color) {
        return CLOUD_BLOCKS.get(color);
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
