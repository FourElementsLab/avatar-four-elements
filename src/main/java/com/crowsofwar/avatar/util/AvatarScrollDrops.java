package com.crowsofwar.avatar.util;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.config.ConfigMobs;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class AvatarScrollDrops {
    private AvatarScrollDrops() {
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!ConfigMobs.INSTANCE.enableScrollDrops.get()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(event.getSource().getEntity() instanceof Player)) {
            return;
        }

        double chanceMult = ConfigMobs.INSTANCE.scrollDropChanceMultiplier.get();
        Item scrollItem = null;
        double baseChance = 0.0;
        int tier = 1;

        if (entity instanceof Blaze) {
            scrollItem = AvatarItems.SCROLL_FIRE.get();
            baseChance = 0.12;
            tier = 2;
        } else if (entity instanceof Guardian || entity instanceof Drowned) {
            scrollItem = AvatarItems.SCROLL_WATER.get();
            baseChance = entity instanceof ElderGuardian ? 0.50 : 0.08;
            tier = entity instanceof ElderGuardian ? 3 : 1;
        } else if (entity instanceof Stray) {
            scrollItem = AvatarItems.SCROLL_ICE.get();
            baseChance = 0.10;
            tier = 2;
        } else if (entity instanceof Husk) {
            scrollItem = AvatarItems.SCROLL_SAND.get();
            baseChance = 0.10;
            tier = 2;
        } else if (entity instanceof Phantom) {
            scrollItem = AvatarItems.SCROLL_AIR.get();
            baseChance = 0.12;
            tier = 2;
        } else if (entity instanceof CaveSpider || entity instanceof Silverfish) {
            scrollItem = AvatarItems.SCROLL_EARTH.get();
            baseChance = 0.10;
            tier = 2;
        } else if (entity instanceof PiglinBrute) {
            scrollItem = AvatarItems.SCROLL_LAVA.get();
            baseChance = 0.22;
            tier = 3;
        } else if (entity instanceof MagmaCube) {
            scrollItem = AvatarItems.SCROLL_LAVA.get();
            baseChance = 0.10;
            tier = 2;
        } else if (entity instanceof Vindicator) {
            scrollItem = AvatarItems.SCROLL_METAL.get();
            baseChance = 0.12;
            tier = 2;
        } else if (entity instanceof IronGolem) {
            scrollItem = AvatarItems.SCROLL_METAL.get();
            baseChance = 0.15;
            tier = 2;
        } else if (entity instanceof Evoker) {
            scrollItem = AvatarItems.SCROLL_SPIRIT.get();
            baseChance = 0.22;
            tier = 3;
        } else if (entity instanceof Vex) {
            scrollItem = AvatarItems.SCROLL_SPIRIT.get();
            baseChance = 0.10;
            tier = 2;
        } else if (entity instanceof Warden) {
            scrollItem = AvatarItems.SCROLL_ENERGY.get();
            baseChance = 0.50;
            tier = 4;
        } else if (entity instanceof WitherBoss) {
            scrollItem = AvatarItems.SCROLL_ENERGY.get();
            baseChance = 0.60;
            tier = 4;
        }

        if (scrollItem != null && entity.getRandom().nextDouble() < baseChance * chanceMult) {
            ItemStack stack = new ItemStack(scrollItem);
            stack.set(AvatarDataComponents.SCROLL_TIER.get(), tier);
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), stack));
        }
    }
}
