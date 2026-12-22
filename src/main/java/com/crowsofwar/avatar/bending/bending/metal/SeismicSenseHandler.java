package com.crowsofwar.avatar.bending.bending.metal;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.BendingData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class SeismicSenseHandler {
    private SeismicSenseHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 10 != 0 || !player.onGround()) {
            return;
        }
        BendingData data = BendingData.getFromEntity(player);
        if (data == null || !data.hasBendingId(Metalbending.ID)) {
            return;
        }
        BlockPos below = player.blockPosition().below();
        BlockState state = player.level().getBlockState(below);
        if (!isConductiveGround(state)) {
            return;
        }
        List<LivingEntity> nearby = player.level().getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(18.0),
                e -> e != player && e.isAlive()
        );
        for (LivingEntity target : nearby) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 25, 0, true, false, false));
        }
    }

    private static boolean isConductiveGround(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.DIRT)
                || state.is(BlockTags.SAND)
                || state.is(BlockTags.TERRACOTTA)
                || state.is(BlockTags.STONE_ORE_REPLACEABLES)
                || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.STONE_BRICKS)
                || state.is(Blocks.IRON_BLOCK)
                || state.is(Blocks.RAW_IRON_BLOCK)
                || state.is(Blocks.GOLD_BLOCK)
                || state.is(Blocks.COPPER_BLOCK)
                || state.is(Blocks.NETHERITE_BLOCK)
                || state.is(Blocks.ANVIL)
                || state.is(Blocks.IRON_BARS);
    }
}
