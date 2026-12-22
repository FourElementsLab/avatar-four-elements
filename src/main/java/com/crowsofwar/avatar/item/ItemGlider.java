package com.crowsofwar.avatar.item;

import com.crowsofwar.avatar.config.ConfigGlider;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.glider.PacketCSyncGliderDataToClient;
import com.crowsofwar.avatar.network.packets.glider.PacketCUpdateClientTarget;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.common.AvatarAdvancements;
import com.crowsofwar.avatar.util.data.GliderData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Functional Airbender Glider staff (Basic & Master) ported from src_decompiled ItemGliderBase.
 * Right-click toggles glider deployment; gliding physics are handled in GliderPhysicsHandler.
 */
public class ItemGlider extends Item {
    private final boolean master;

    public ItemGlider(Properties properties, boolean master) {
        super(properties);
        this.master = master;
    }

    public boolean isMaster() {
        return this.master;
    }

    public boolean isBroken(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    public float getMinSpeed() {
        return (this.master ? ConfigGlider.INSTANCE.advancedGliderMinSpeed : ConfigGlider.INSTANCE.basicGliderMinSpeed).get().floatValue();
    }

    public float getMaxSpeed() {
        return (this.master ? ConfigGlider.INSTANCE.advancedGliderMaxSpeed : ConfigGlider.INSTANCE.basicGliderMaxSpeed).get().floatValue();
    }

    public float getPitchOffset() {
        return (this.master ? ConfigGlider.INSTANCE.advancedGliderPitchOffset : ConfigGlider.INSTANCE.basicGliderPitchOffset).get().floatValue();
    }

    public float getYBoost() {
        return (this.master ? ConfigGlider.INSTANCE.advancedGliderYBoost : ConfigGlider.INSTANCE.basicGliderYBoost).get().floatValue();
    }

    public float getFallReduction() {
        return (this.master ? ConfigGlider.INSTANCE.advancedGliderFallReduction : ConfigGlider.INSTANCE.basicGliderFallReduction).get().floatValue();
    }

    public double getAirResistance() {
        return (this.master ? ConfigGlider.INSTANCE.advancedGliderAirResistance : ConfigGlider.INSTANCE.basicGliderAirResistance).get();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || isBroken(stack)) {
            return InteractionResultHolder.pass(stack);
        }

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(Items.ELYTRA)) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.translatable("avatar.gliderElytra"), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        GliderData data = GliderData.get(player);
        boolean nextDeployed = !data.isGliderDeployed();
        data.setGliderDeployed(nextDeployed);
        if (nextDeployed && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            AvatarAdvancements.onGliderDeployed(sp);
        }
        if (!nextDeployed) {
            data.setPlayerGliding(false);
        }
        stack.set(AvatarDataComponents.GLIDER_DEPLOYED.get(), nextDeployed);

        level.playSound(
                player,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                SoundSource.PLAYERS,
                0.8F,
                nextDeployed ? 1.2F : 0.85F
        );

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            AvatarNetwork.sendToPlayer(serverPlayer, PacketCSyncGliderDataToClient.fromGliderData(data));
            AvatarNetwork.sendToPlayersTrackingEntityAndSelf(serverPlayer, new PacketCUpdateClientTarget(serverPlayer, nextDeployed));
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            boolean held = isSelected || living.getOffhandItem() == stack;
            if (held && entity.tickCount % 40 == 0) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 0, false, false, false));
                living.addEffect(new MobEffectInstance(MobEffects.JUMP, 50, 0, false, false, false));
            }
        }
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!(attacker instanceof Player p && p.isCreative())) {
            stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        }
        Vec3 look = attacker.getLookAngle().scale(1.1);
        target.push(look.x, look.y > 0.0 ? look.y + 0.2 : 0.3, look.z);
        return true;
    }
}
