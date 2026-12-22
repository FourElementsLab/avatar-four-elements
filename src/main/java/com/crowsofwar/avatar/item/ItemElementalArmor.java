package com.crowsofwar.avatar.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Thematic elemental armor piece with full-set bonus tooltip.
 */
public class ItemElementalArmor extends ArmorItem {
    public enum ElementalSet {
        FIRE("fire", ChatFormatting.RED),
        WATER("water", ChatFormatting.AQUA),
        EARTH("earth", ChatFormatting.GREEN),
        AIR("air", ChatFormatting.GOLD);

        private final String key;
        private final ChatFormatting color;

        ElementalSet(String key, ChatFormatting color) {
            this.key = key;
            this.color = color;
        }

        public String getKey() {
            return this.key;
        }

        public ChatFormatting getColor() {
            return this.color;
        }
    }

    private final ElementalSet elementalSet;

    public ItemElementalArmor(ElementalSet elementalSet, Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
        this.elementalSet = elementalSet;
    }

    public ElementalSet getElementalSet() {
        return this.elementalSet;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("avatar.armor.set_bonus." + this.elementalSet.getKey())
                .withStyle(this.elementalSet.getColor()));
    }
}
