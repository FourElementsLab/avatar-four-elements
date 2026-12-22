package com.crowsofwar.avatar.compat.jei;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.registry.AvatarItems;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Optional JEI integration plugin for Avatar: Four Elements.
 * Loaded only when JEI is present at runtime (compileOnly API dependency in build.gradle).
 */
@JeiPlugin
public class AvatarJeiPlugin implements IModPlugin {
    private static final ResourceLocation PLUGIN_UID = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "jei_plugin");

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        registration.addIngredientInfo(
                new ItemStack(AvatarItems.AVATAR_GUIDE.get()),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.avatar_guide")
        );

        registration.addIngredientInfo(
                new ItemStack(AvatarItems.BISON_WHISTLE.get()),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.bison_whistle")
        );

        registration.addIngredientInfo(
                new ItemStack(AvatarItems.WATER_POUCH.get()),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.water_pouch")
        );

        registration.addIngredientInfo(
                List.of(
                        new ItemStack(AvatarItems.BASIC_GLIDER.get()),
                        new ItemStack(AvatarItems.MASTER_GLIDER.get())
                ),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.glider")
        );

        registration.addIngredientInfo(
                List.of(
                        new ItemStack(AvatarItems.SCROLL_ALL.get()),
                        new ItemStack(AvatarItems.SCROLL_AIR.get()),
                        new ItemStack(AvatarItems.SCROLL_WATER.get()),
                        new ItemStack(AvatarItems.SCROLL_EARTH.get()),
                        new ItemStack(AvatarItems.SCROLL_FIRE.get())
                ),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.scrolls")
        );

        registration.addIngredientInfo(
                List.of(
                        new ItemStack(AvatarItems.SCROLL_ICE.get()),
                        new ItemStack(AvatarItems.SCROLL_SAND.get()),
                        new ItemStack(AvatarItems.SCROLL_LIGHTNING.get()),
                        new ItemStack(AvatarItems.SCROLL_COMBUSTION.get()),
                        new ItemStack(AvatarItems.SCROLL_LAVA.get()),
                        new ItemStack(AvatarItems.SCROLL_METAL.get()),
                        new ItemStack(AvatarItems.SCROLL_BLOOD.get()),
                        new ItemStack(AvatarItems.SCROLL_SPIRIT.get()),
                        new ItemStack(AvatarItems.SCROLL_ENERGY.get())
                ),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.sub_scrolls")
        );

        registration.addIngredientInfo(
                List.of(
                        new ItemStack(AvatarItems.BISON_SADDLE_BASIC.get()),
                        new ItemStack(AvatarItems.BISON_SADDLE_STURDY.get()),
                        new ItemStack(AvatarItems.BISON_SADDLE_STUDDED.get()),
                        new ItemStack(AvatarItems.BISON_SADDLE_MAJESTIC.get())
                ),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.bison_saddle")
        );

        registration.addIngredientInfo(
                List.of(
                        new ItemStack(AvatarItems.BISON_ARMOR_WOVEN.get()),
                        new ItemStack(AvatarItems.BISON_ARMOR_CHAIN.get()),
                        new ItemStack(AvatarItems.BISON_ARMOR_WROUGHT.get()),
                        new ItemStack(AvatarItems.BISON_ARMOR_LEGENDARY.get())
                ),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.bison_armor")
        );

        registration.addIngredientInfo(
                List.of(
                        new ItemStack(AvatarItems.OSTRICH_EQUIP_WOVEN.get()),
                        new ItemStack(AvatarItems.OSTRICH_EQUIP_CHAIN.get()),
                        new ItemStack(AvatarItems.OSTRICH_EQUIP_PLATE.get())
                ),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.ostrich_equip")
        );

        registration.addIngredientInfo(
                AvatarItems.ALL_ELEMENTAL_ARMOR.stream().map(item -> new ItemStack(item.get())).toList(),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.avatarmod.elemental_armor")
        );
    }
}
