package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.config.ConfigStats;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class Earthbending extends BendingStyle {
    public static final UUID ID = BendingStyleIds.EARTH;

    public static boolean isBendable(BlockState state) {
        if (state == null || state.isAir() || state.getBlock() instanceof LiquidBlock) {
            return false;
        }
        if (ConfigStats.INSTANCE.isBlockInList(state.getBlock(), ConfigStats.INSTANCE.earthBlocks.get())) {
            return true;
        }
        if (ConfigStats.INSTANCE.isBlockInList(state.getBlock(), ConfigStats.INSTANCE.sandBlocks.get())) {
            return true;
        }
        return state.is(BlockTags.DIRT)
                || state.is(BlockTags.SAND)
                || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.TERRACOTTA)
                || state.is(BlockTags.STONE_ORE_REPLACEABLES)
                || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
                || state.is(BlockTags.COAL_ORES)
                || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.REDSTONE_ORES)
                || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.DIAMOND_ORES)
                || state.is(BlockTags.EMERALD_ORES);
    }

    public static boolean isBendable(Level level, BlockPos pos, BlockState state, int maxHardness) {
        if (!isBendable(state)) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0.0F && (maxHardness <= 0 || hardness <= maxHardness + 3.5F);
    }

    @Nullable
    public static BlockPos getClosestEarthbendableBlock(LivingEntity entity, AbilityContext ctx, String property, Ability ability, int maxHardness) {
        Level level = entity.level();
        int range = Math.max(2, Math.min(10, Math.round(ability.getProperty(property, ctx, 4.0F))));
        BlockPos origin = entity.blockPosition();
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (int dx = -range; dx <= range; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -range; dz <= range; dz++) {
                    BlockPos candidate = origin.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(candidate);
                    if (isBendable(level, candidate, state, maxHardness)) {
                        double dSq = candidate.distToCenterSqr(entity.getX(), entity.getY(), entity.getZ());
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            best = candidate;
                        }
                    }
                }
            }
        }
        return best;
    }

    @Override
    public String getName() {
        return "earthbending";
    }

    @Override
    public UUID getId() {
        return ID;
    }

    @Override
    public int getTextColour() {
        return 0x663300;
    }

    @Override
    public ChatFormatting getTextFormattingColour() {
        return ChatFormatting.DARK_GREEN;
    }

    @Override
    public SoundEvent getRadialMenuSound() {
        return SoundEvents.STONE_BREAK;
    }
}
