package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers the 4 thematic elemental armor materials (durability between Iron and Diamond).
 */
public final class AvatarArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, Avatar.MODID);

    public static final int ELEMENTAL_DURABILITY_MULTIPLIER = 24;

    public static final Holder<ArmorMaterial> FIRE_ARMOR = register(
            "fire_armor",
            Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                map.put(ArmorItem.Type.BOOTS, 3);
                map.put(ArmorItem.Type.LEGGINGS, 6);
                map.put(ArmorItem.Type.CHESTPLATE, 7);
                map.put(ArmorItem.Type.HELMET, 3);
                map.put(ArmorItem.Type.BODY, 7);
            }),
            14,
            SoundEvents.ARMOR_EQUIP_IRON,
            1.5F,
            0.0F,
            () -> Ingredient.of(Items.IRON_INGOT, Items.BLAZE_POWDER)
    );

    public static final Holder<ArmorMaterial> WATER_ARMOR = register(
            "water_armor",
            Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                map.put(ArmorItem.Type.BOOTS, 3);
                map.put(ArmorItem.Type.LEGGINGS, 5);
                map.put(ArmorItem.Type.CHESTPLATE, 7);
                map.put(ArmorItem.Type.HELMET, 3);
                map.put(ArmorItem.Type.BODY, 7);
            }),
            15,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            1.2F,
            0.0F,
            () -> Ingredient.of(Items.IRON_INGOT, Items.PRISMARINE_SHARD)
    );

    public static final Holder<ArmorMaterial> EARTH_ARMOR = register(
            "earth_armor",
            Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                map.put(ArmorItem.Type.BOOTS, 3);
                map.put(ArmorItem.Type.LEGGINGS, 6);
                map.put(ArmorItem.Type.CHESTPLATE, 8);
                map.put(ArmorItem.Type.HELMET, 3);
                map.put(ArmorItem.Type.BODY, 8);
            }),
            12,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            2.0F,
            0.15F,
            () -> Ingredient.of(Items.IRON_INGOT, Items.EMERALD)
    );

    public static final Holder<ArmorMaterial> AIR_ARMOR = register(
            "air_armor",
            Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                map.put(ArmorItem.Type.BOOTS, 2);
                map.put(ArmorItem.Type.LEGGINGS, 5);
                map.put(ArmorItem.Type.CHESTPLATE, 6);
                map.put(ArmorItem.Type.HELMET, 2);
                map.put(ArmorItem.Type.BODY, 6);
            }),
            18,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            0.5F,
            0.0F,
            () -> Ingredient.of(Items.LEATHER, Items.FEATHER)
    );

    private AvatarArmorMaterials() {
    }

    private static Holder<ArmorMaterial> register(
            String name,
            EnumMap<ArmorItem.Type, Integer> defense,
            int enchantmentValue,
            Holder<SoundEvent> equipSound,
            float toughness,
            float knockbackResistance,
            Supplier<Ingredient> repairIngredient
    ) {
        List<ArmorMaterial.Layer> layers = List.of(
                new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(Avatar.MODID, name))
        );
        return ARMOR_MATERIALS.register(
                name,
                () -> new ArmorMaterial(defense, enchantmentValue, equipSound, repairIngredient, layers, toughness, knockbackResistance)
        );
    }

    public static void register(IEventBus modEventBus) {
        ARMOR_MATERIALS.register(modEventBus);
    }
}
