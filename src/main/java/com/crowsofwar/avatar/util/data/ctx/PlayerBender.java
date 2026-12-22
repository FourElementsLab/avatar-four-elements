package com.crowsofwar.avatar.util.data.ctx;

import com.crowsofwar.avatar.common.ElementalArmorHandler;
import com.crowsofwar.avatar.item.ItemWaterPouch;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCErrorMessage;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.BenderInfo;
import com.crowsofwar.avatar.util.data.BenderInfoPlayer;
import com.crowsofwar.avatar.util.data.BendingData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class PlayerBender extends Bender {
    private final Player player;

    public PlayerBender(Player player) {
        this.player = player;
    }

    public Player getPlayer() {
        return this.player;
    }

    @Override
    public LivingEntity getEntity() {
        return this.player;
    }

    @Override
    public BendingData getData() {
        return BendingData.get(this.player);
    }

    @Override
    public boolean isCreativeMode() {
        return this.player.isCreative();
    }

    @Override
    public boolean isFlying() {
        return this.player.getAbilities().flying;
    }

    @Override
    public boolean consumeWaterLevel(int amount) {
        if (amount <= 0) {
            return true;
        }
        int total = 0;
        Inventory inv = this.player.getInventory();
        int mainSlots = inv.items.size();
        int offhandSlots = inv.offhand.size();

        for (int i = 0; i < mainSlots; i++) {
            ItemStack stack = inv.items.get(i);
            if (stack.is(AvatarItems.WATER_POUCH.get())) {
                total += ItemWaterPouch.getWaterLevel(stack);
            }
        }
        for (int i = 0; i < offhandSlots; i++) {
            ItemStack stack = inv.offhand.get(i);
            if (stack.is(AvatarItems.WATER_POUCH.get())) {
                total += ItemWaterPouch.getWaterLevel(stack);
            }
        }

        if (total < amount) {
            return false;
        }

        if (!this.isCreativeMode()) {
            int remaining = amount;
            for (int i = 0; i < mainSlots && remaining > 0; i++) {
                ItemStack stack = inv.items.get(i);
                if (stack.is(AvatarItems.WATER_POUCH.get())) {
                    int oldLevel = ItemWaterPouch.getWaterLevel(stack);
                    int newLevel = Math.max(0, oldLevel - remaining);
                    remaining -= (oldLevel - newLevel);
                    ItemWaterPouch.setWaterLevel(stack, newLevel);
                }
            }
            for (int i = 0; i < offhandSlots && remaining > 0; i++) {
                ItemStack stack = inv.offhand.get(i);
                if (stack.is(AvatarItems.WATER_POUCH.get())) {
                    int oldLevel = ItemWaterPouch.getWaterLevel(stack);
                    int newLevel = Math.max(0, oldLevel - remaining);
                    remaining -= (oldLevel - newLevel);
                    ItemWaterPouch.setWaterLevel(stack, newLevel);
                }
            }
            inv.setChanged();
        }

        return true;
    }

    @Override
    public boolean consumeChi(float amount) {
        if (this.getLevel().isClientSide) {
            return true;
        }
        if (this.isCreativeMode()) {
            return true;
        }
        float armorMult = ElementalArmorHandler.getChiCostMultiplier(this.player, this.getData().getActiveBendingId());
        boolean result = this.getData().chi().consumeChi(amount * armorMult);
        if (!result) {
            this.sendMessage("avatar.noChi");
        }
        return result;
    }

    @Override
    public void sendMessage(String messageKey) {
        if (this.player instanceof ServerPlayer serverPlayer) {
            AvatarNetwork.sendToPlayer(serverPlayer, new PacketCErrorMessage(messageKey));
        } else {
            this.player.displayClientMessage(Component.translatable(messageKey), true);
        }
    }

    @Override
    public BenderInfo getInfo() {
        return new BenderInfoPlayer(this.player.getUUID());
    }
}
