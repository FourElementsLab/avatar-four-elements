package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Avatar.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> AVATAR_ITEMS = CREATIVE_MODE_TABS.register(
            "avatar_items",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.avatar.items"))
                    .icon(() -> new ItemStack(AvatarItems.SCROLL_ALL.get()))
                    .displayItems((parameters, output) -> {
                        for (DeferredItem<Item> scroll : AvatarItems.ALL_SCROLLS) {
                            for (int tier = 1; tier <= 7; tier++) {
                                ItemStack stack = new ItemStack(scroll.get());
                                stack.set(AvatarDataComponents.SCROLL_TIER.get(), tier);
                                output.accept(stack);
                            }
                        }

                        output.accept(AvatarItems.AVATAR_GUIDE.get());
                        output.accept(AvatarItems.AGNI_KAI_SEAL.get());
                        output.accept(AvatarItems.WATER_POUCH.get());
                        ItemStack fullPouch = new ItemStack(AvatarItems.WATER_POUCH.get());
                        fullPouch.set(AvatarDataComponents.WATER_LEVEL.get(), com.crowsofwar.avatar.item.ItemWaterPouch.MAX_WATER);
                        output.accept(fullPouch);
                        output.accept(AvatarItems.BISON_WHISTLE.get());
                        output.accept(AvatarItems.EMPTY_EXPERIENCE_BOTTLE.get());

                        output.accept(AvatarItems.BISON_ARMOR_WOVEN.get());
                        output.accept(AvatarItems.BISON_ARMOR_CHAIN.get());
                        output.accept(AvatarItems.BISON_ARMOR_WROUGHT.get());
                        output.accept(AvatarItems.BISON_ARMOR_LEGENDARY.get());

                        output.accept(AvatarItems.BISON_SADDLE_BASIC.get());
                        output.accept(AvatarItems.BISON_SADDLE_STURDY.get());
                        output.accept(AvatarItems.BISON_SADDLE_STUDDED.get());
                        output.accept(AvatarItems.BISON_SADDLE_MAJESTIC.get());

                        output.accept(AvatarItems.OSTRICH_EQUIP_WOVEN.get());
                        output.accept(AvatarItems.OSTRICH_EQUIP_CHAIN.get());
                        output.accept(AvatarItems.OSTRICH_EQUIP_PLATE.get());

                        output.accept(AvatarItems.BASIC_GLIDER.get());
                        output.accept(AvatarItems.MASTER_GLIDER.get());
                        output.accept(AvatarItems.WING_LEFT.get());
                        output.accept(AvatarItems.WING_RIGHT.get());
                        output.accept(AvatarItems.SCAFFOLDING.get());

                        for (DyeColor color : DyeColor.values()) {
                            output.accept(AvatarItems.CLOUD_BLOCK_ITEMS.get(color).get());
                        }

                        output.accept(AvatarItems.FIREBENDER_SPAWN_EGG.get());
                        output.accept(AvatarItems.AIRBENDER_SPAWN_EGG.get());
                        output.accept(AvatarItems.WATERBENDER_SPAWN_EGG.get());
                        output.accept(AvatarItems.EARTHBENDER_SPAWN_EGG.get());
                        output.accept(AvatarItems.SKY_BISON_SPAWN_EGG.get());
                        output.accept(AvatarItems.OTTER_PENGUIN_SPAWN_EGG.get());
                        for (var armor : AvatarItems.ALL_ELEMENTAL_ARMOR) {
                            output.accept(armor.get());
                        }
                        output.accept(AvatarItems.OSTRICH_HORSE_SPAWN_EGG.get());
                        output.accept(AvatarItems.COMBUSTION_MAN_SPAWN_EGG.get());
                        output.accept(AvatarItems.AZULA_SPAWN_EGG.get());
                        output.accept(AvatarItems.HAMA_SPAWN_EGG.get());
                    })
                    .build()
    );

    private AvatarCreativeTabs() {
    }

    public static void register(IEventBus modEventBus) {
        CREATIVE_MODE_TABS.register(modEventBus);
        modEventBus.addListener(AvatarCreativeTabs::addToVanillaTabs);
    }

    private static void addToVanillaTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(AvatarItems.FIREBENDER_SPAWN_EGG.get());
            event.accept(AvatarItems.AIRBENDER_SPAWN_EGG.get());
            event.accept(AvatarItems.WATERBENDER_SPAWN_EGG.get());
            event.accept(AvatarItems.EARTHBENDER_SPAWN_EGG.get());
            event.accept(AvatarItems.SKY_BISON_SPAWN_EGG.get());
            event.accept(AvatarItems.OTTER_PENGUIN_SPAWN_EGG.get());
            event.accept(AvatarItems.OSTRICH_HORSE_SPAWN_EGG.get());
            event.accept(AvatarItems.COMBUSTION_MAN_SPAWN_EGG.get());
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            for (var armor : AvatarItems.ALL_ELEMENTAL_ARMOR) {
                event.accept(armor.get());
            }
        }
    }
}
