package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.AvatarWorldData;
import com.crowsofwar.avatar.util.data.TemporaryWaterLocation;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class TemporaryWaterHandler {
    private TemporaryWaterHandler() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        AvatarWorldData worldData = AvatarWorldData.get(level);
        List<TemporaryWaterLocation> locations = worldData.getTemporaryWaterLocations();
        ResourceLocation dimId = level.dimension().location();

        Iterator<TemporaryWaterLocation> iterator = locations.iterator();
        while (iterator.hasNext()) {
            TemporaryWaterLocation twl = iterator.next();
            if (twl.getDimension().equals(dimId)) {
                twl.decrementTicks();
                if (twl.getTicks() <= 0) {
                    BlockPos pos = twl.getPos();
                    BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.WATER)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                    iterator.remove();
                }
            }
        }
    }
}
