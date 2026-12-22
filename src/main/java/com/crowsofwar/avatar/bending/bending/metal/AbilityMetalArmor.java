package com.crowsofwar.avatar.bending.bending.metal;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AbilityMetalArmor extends Ability {
    public AbilityMetalArmor() {
        super(Metalbending.ID, "metal_armor");
        this.setBaseTier(2);
        this.setBuff(true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        LivingEntity entity = ctx.getBenderEntity();
        if (entity.level().isClientSide) {
            return;
        }
        if (entity instanceof Player player && !player.isCreative()) {
            if (!consumeMetalFromInventory(player.getInventory())) {
                return;
            }
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        int duration = this.getIntProperty(DURATION, ctx, 200);
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 1));
        entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration, 1));
        entity.level().playSound(null, entity.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
        if (entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY() + 1.0, entity.getZ(), 16, 0.45, 0.6, 0.45, 0.05);
        }
    }

    private static boolean consumeMetalFromInventory(Inventory inv) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(Items.IRON_INGOT)) {
                stack.shrink(1);
                return true;
            }
        }
        int nuggets = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(Items.IRON_NUGGET)) {
                nuggets += stack.getCount();
            }
        }
        if (nuggets >= 3) {
            int remaining = 3;
            for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
                ItemStack stack = inv.getItem(i);
                if (stack.is(Items.IRON_NUGGET)) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    remaining -= take;
                }
            }
            return true;
        }
        return false;
    }
}
