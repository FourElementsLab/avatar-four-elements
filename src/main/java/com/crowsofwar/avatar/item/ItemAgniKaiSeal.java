package com.crowsofwar.avatar.item;

import com.crowsofwar.avatar.common.AgniKaiDuelManager;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Ceremonial Fire Nation Agni Kai Challenge Seal.
 * - Right-click another player to challenge them to an Agni Kai 1v1 duel.
 * - Right-click in the air while having a pending invite to accept immediately.
 */
public class ItemAgniKaiSeal extends Item {
    public ItemAgniKaiSeal(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player targetPlayer)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide && player instanceof ServerPlayer challenger && targetPlayer instanceof ServerPlayer opponent) {
            AgniKaiDuelManager.sendChallenge(challenger, opponent, challenger.isShiftKeyDown());
            player.getCooldowns().addCooldown(this, 40);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (AgniKaiDuelManager.hasPendingInvite(sp.getUUID())) {
                AgniKaiDuelManager.acceptChallenge(sp);
                player.getCooldowns().addCooldown(this, 40);
                return InteractionResultHolder.success(stack);
            }
            sp.displayClientMessage(Component.translatable("avatar.agnikai.seal.hint").withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarmod.agni_kai_seal.tooltip").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.avatarmod.agni_kai_seal.tooltip2").withStyle(ChatFormatting.GRAY));
    }
}
