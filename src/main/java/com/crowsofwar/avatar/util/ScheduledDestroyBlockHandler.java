package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.AvatarWorldData;
import com.crowsofwar.avatar.util.data.ScheduledDestroyBlock;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Ticks AvatarWorldData.getScheduledDestroyBlocks() every server tick so AbilityMining
 * reliably breaks queued stone, dirt, and ore blocks with proper pickaxe & Fortune drops.
 */
@EventBusSubscriber(modid = Avatar.MODID)
public final class ScheduledDestroyBlockHandler {
    private ScheduledDestroyBlockHandler() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        AvatarWorldData worldData = AvatarWorldData.get(serverLevel);
        List<ScheduledDestroyBlock> list = worldData.getScheduledDestroyBlocks();
        if (list.isEmpty()) {
            return;
        }

        Iterator<ScheduledDestroyBlock> it = list.iterator();
        while (it.hasNext()) {
            ScheduledDestroyBlock sdb = it.next();
            if (sdb.getTicks() > 0) {
                sdb.decrementTicks();
                continue;
            }
            it.remove();
            worldData.setDirty();

            BlockPos pos = sdb.getPos();
            if (!serverLevel.isLoaded(pos)) {
                continue;
            }
            BlockState state = serverLevel.getBlockState(pos);
            if (state.isAir() || state.getDestroySpeed(serverLevel, pos) < 0.0F) {
                continue;
            }

            if (sdb.isDrop()) {
                ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
                if (sdb.getFortune() > 0) {
                    serverLevel.registryAccess()
                            .lookup(Registries.ENCHANTMENT)
                            .flatMap(reg -> reg.get(Enchantments.FORTUNE))
                            .ifPresent(holder -> tool.enchant(holder, Math.min(3, sdb.getFortune())));
                }
                Block.dropResources(state, serverLevel, pos, serverLevel.getBlockEntity(pos), null, tool);
            }
            serverLevel.levelEvent(2001, pos, Block.getId(state));
            serverLevel.removeBlock(pos, false);
        }
    }
}
