package com.crowsofwar.avatar.item;

import com.crowsofwar.avatar.common.ElementalResonanceHandler;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Elemental Bending Scroll supporting Tiers I..VII via AvatarDataComponents.SCROLL_TIER.
 * Uses the exact translation keys from lang files: item.avatarmod.scroll.<type>.<tier>.
 */
public class ItemScroll extends Item {
    private final String scrollType;

    public ItemScroll(Properties properties, String scrollType) {
        super(properties);
        this.scrollType = scrollType;
    }

    public String getScrollType() {
        return this.scrollType;
    }

    public static int getTier(ItemStack stack) {
        int t = stack.getOrDefault(AvatarDataComponents.SCROLL_TIER.get(), 1);
        return Math.max(1, Math.min(7, t));
    }

    @Override
    public Component getName(ItemStack stack) {
        int tier = getTier(stack);
        return Component.translatable("item.avatarmod.scroll." + this.scrollType + "." + tier);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && ElementalResonanceHandler.elementIndexForScrollType(this.scrollType) >= 0) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                if (ElementalResonanceHandler.applyScrollBoost(sp, this.scrollType)) {
                    if (!sp.isCreative()) {
                        stack.shrink(1);
                    }
                    level.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                            SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.85F, 1.15F);
                    sp.displayClientMessage(Component.translatable("avatar.resonance.scroll_boost"), true);
                    return InteractionResultHolder.sidedSuccess(stack, false);
                }
            } else if (level.isClientSide && ElementalResonanceHandler.isEnabled()) {
                return InteractionResultHolder.sidedSuccess(stack, true);
            }
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        int tier = getTier(stack);
        String roman = switch (tier) {
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            default -> "I";
        };
        tooltipComponents.add(Component.translatable("avatar.scroll.tier", roman).withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(Component.translatable("avatar.scroll.usage").withStyle(ChatFormatting.DARK_GRAY));
        if (ElementalResonanceHandler.elementIndexForScrollType(this.scrollType) >= 0) {
            tooltipComponents.add(Component.translatable("avatar.scroll.resonance_tip").withStyle(ChatFormatting.GOLD));
        }
    }
}
