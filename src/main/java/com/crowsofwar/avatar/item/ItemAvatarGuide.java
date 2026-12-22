package com.crowsofwar.avatar.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * In-game Avatar Guide Book ("Сувій Аватара"):
 * Given on first world entry and craftable from Paper + Leather + Stick.
 * Opens the parchment AvatarGuideScreen on right-click.
 */
public class ItemAvatarGuide extends Item {
    private static Runnable openGuideHook = () -> {
    };

    public ItemAvatarGuide(Properties properties) {
        super(properties);
    }

    public static void setOpenGuideHook(Runnable hook) {
        openGuideHook = hook != null ? hook : () -> {
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            openGuideHook.run();
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarmod.avatar_guide.tooltip").withStyle(ChatFormatting.GOLD));
    }
}
