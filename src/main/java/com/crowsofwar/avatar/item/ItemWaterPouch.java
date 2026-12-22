package com.crowsofwar.avatar.item;

import com.crowsofwar.avatar.registry.AvatarDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Waterbending / Icebending Water Pouch:
 * - Right-click water, water cauldron, ice/snow, or use while standing in water/rain to refill (up to 5 charges).
 * - Automatically consumed by Waterbending and Icebending abilities when no natural water/ice is nearby.
 * - Shows a clear aqua fill bar and localized water charge tooltip.
 */
public class ItemWaterPouch extends Item {
    public static final int MAX_WATER = 5;

    public ItemWaterPouch(Properties properties) {
        super(properties);
    }

    public static int getWaterLevel(ItemStack stack) {
        return Mth.clamp(stack.getOrDefault(AvatarDataComponents.WATER_LEVEL.get(), 0), 0, MAX_WATER);
    }

    public static void setWaterLevel(ItemStack stack, int level) {
        stack.set(AvatarDataComponents.WATER_LEVEL.get(), Mth.clamp(level, 0, MAX_WATER));
    }

    public static boolean isWaterOrIceSource(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        FluidState fluid = level.getFluidState(pos);
        if (fluid.is(FluidTags.WATER) || state.is(Blocks.WATER)) {
            return true;
        }
        if (state.is(Blocks.WATER_CAULDRON) && state.getValue(LayeredCauldronBlock.LEVEL) > 0) {
            return true;
        }
        return state.is(Blocks.ICE)
                || state.is(Blocks.PACKED_ICE)
                || state.is(Blocks.BLUE_ICE)
                || state.is(Blocks.FROSTED_ICE)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.POWDER_SNOW);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int current = getWaterLevel(stack);

        if (current >= MAX_WATER) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("avatar.water_pouch.full"), true);
            }
            return InteractionResultHolder.pass(stack);
        }

        boolean canFill = false;
        BlockPos fillPos = player.blockPosition();
        BlockPos cauldronPos = null;

        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            if (isWaterOrIceSource(level, pos)) {
                canFill = true;
                fillPos = pos;
                if (level.getBlockState(pos).is(Blocks.WATER_CAULDRON)) {
                    cauldronPos = pos;
                }
            }
        }

        if (!canFill && (player.isInWater() || level.isRainingAt(player.blockPosition()))) {
            canFill = true;
            fillPos = player.blockPosition();
        }

        if (!canFill) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("avatar.water_pouch.no_source"), true);
            }
            return InteractionResultHolder.pass(stack);
        }

        if (!level.isClientSide) {
            setWaterLevel(stack, MAX_WATER);
            if (cauldronPos != null && !player.isCreative()) {
                BlockState cauldronState = level.getBlockState(cauldronPos);
                if (cauldronState.is(Blocks.WATER_CAULDRON)) {
                    LayeredCauldronBlock.lowerFillLevel(cauldronState, level, cauldronPos);
                }
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.9F, 1.05F);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(
                        ParticleTypes.SPLASH,
                        fillPos.getX() + 0.5,
                        fillPos.getY() + 0.85,
                        fillPos.getZ() + 0.5,
                        10, 0.25, 0.2, 0.25, 0.05
                );
            }
            player.displayClientMessage(Component.translatable("avatar.water_pouch.filled", MAX_WATER), true);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getWaterLevel(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getWaterLevel(stack) / (float) MAX_WATER);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x38B6FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int water = getWaterLevel(stack);
        if (water <= 0) {
            tooltip.add(Component.translatable("avatar.tooltip.water_pouch.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("avatar.tooltip.water_pouch", water).withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("avatar.tooltip.water_pouch.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
