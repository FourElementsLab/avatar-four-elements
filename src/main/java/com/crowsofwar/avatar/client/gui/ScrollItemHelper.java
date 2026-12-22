package com.crowsofwar.avatar.client.gui;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.registry.AvatarItems;
import java.util.UUID;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Helper mapping the 9 registered scroll items in 1.21.1 to their bending style UUIDs
 * and compatibility rules (replacing 1.12.2 Scrolls.ScrollType).
 */
public final class ScrollItemHelper {
    private ScrollItemHelper() {
    }

    public static boolean isScroll(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == AvatarItems.SCROLL_ALL.get()
                || item == AvatarItems.SCROLL_AIR.get()
                || item == AvatarItems.SCROLL_EARTH.get()
                || item == AvatarItems.SCROLL_FIRE.get()
                || item == AvatarItems.SCROLL_WATER.get()
                || item == AvatarItems.SCROLL_COMBUSTION.get()
                || item == AvatarItems.SCROLL_SAND.get()
                || item == AvatarItems.SCROLL_ICE.get()
                || item == AvatarItems.SCROLL_LIGHTNING.get()
                || item == AvatarItems.SCROLL_LAVA.get()
                || item == AvatarItems.SCROLL_METAL.get()
                || item == AvatarItems.SCROLL_BLOOD.get()
                || item == AvatarItems.SCROLL_SPIRIT.get()
                || item == AvatarItems.SCROLL_ENERGY.get();
    }

    @Nullable
    public static UUID getBendingId(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        if (item == AvatarItems.SCROLL_AIR.get()) return BendingStyleIds.AIR;
        if (item == AvatarItems.SCROLL_EARTH.get()) return BendingStyleIds.EARTH;
        if (item == AvatarItems.SCROLL_FIRE.get()) return BendingStyleIds.FIRE;
        if (item == AvatarItems.SCROLL_WATER.get()) return BendingStyleIds.WATER;
        if (item == AvatarItems.SCROLL_COMBUSTION.get()) return BendingStyleIds.COMBUSTION;
        if (item == AvatarItems.SCROLL_SAND.get()) return BendingStyleIds.SAND;
        if (item == AvatarItems.SCROLL_ICE.get()) return BendingStyleIds.ICE;
        if (item == AvatarItems.SCROLL_LIGHTNING.get()) return BendingStyleIds.LIGHTNING;
        if (item == AvatarItems.SCROLL_LAVA.get()) return BendingStyleIds.LAVA;
        if (item == AvatarItems.SCROLL_METAL.get()) return BendingStyleIds.METAL;
        if (item == AvatarItems.SCROLL_BLOOD.get()) return BendingStyleIds.BLOOD;
        if (item == AvatarItems.SCROLL_SPIRIT.get()) return BendingStyleIds.SPIRIT;
        if (item == AvatarItems.SCROLL_ENERGY.get()) return BendingStyleIds.ENERGY;
        return null; // SCROLL_ALL is universal
    }

    public static boolean accepts(ItemStack stack, @Nullable UUID targetBendingId) {
        if (!isScroll(stack)) {
            return false;
        }
        if (stack.getItem() == AvatarItems.SCROLL_ALL.get()) {
            return true;
        }
        UUID scrollId = getBendingId(stack);
        return scrollId != null && scrollId.equals(targetBendingId);
    }

    public static boolean isCompatible(ItemStack first, ItemStack second) {
        if (!isScroll(first) || !isScroll(second)) {
            return false;
        }
        UUID id1 = getBendingId(first);
        UUID id2 = getBendingId(second);
        return id1 == null || id2 == null || id1.equals(id2);
    }

    public static boolean isBisonSaddle(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item == AvatarItems.BISON_SADDLE_BASIC.get()
                || item == AvatarItems.BISON_SADDLE_STURDY.get()
                || item == AvatarItems.BISON_SADDLE_STUDDED.get()
                || item == AvatarItems.BISON_SADDLE_MAJESTIC.get();
    }

    public static boolean isBisonArmor(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item == AvatarItems.BISON_ARMOR_WOVEN.get()
                || item == AvatarItems.BISON_ARMOR_CHAIN.get()
                || item == AvatarItems.BISON_ARMOR_WROUGHT.get()
                || item == AvatarItems.BISON_ARMOR_LEGENDARY.get();
    }
}
