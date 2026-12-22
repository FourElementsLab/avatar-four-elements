package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.item.ItemAgniKaiSeal;
import com.crowsofwar.avatar.item.ItemAvatarGuide;
import com.crowsofwar.avatar.item.ItemBisonWhistle;
import com.crowsofwar.avatar.item.ItemElementalArmor;
import com.crowsofwar.avatar.item.ItemGlider;
import com.crowsofwar.avatar.item.ItemScroll;
import com.crowsofwar.avatar.item.ItemWaterPouch;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Avatar.MODID);

    // Base items
    public static final DeferredItem<Item> WATER_POUCH = ITEMS.register(
            "water_pouch",
            () -> new ItemWaterPouch(new Item.Properties()
                    .stacksTo(1)
                    .component(AvatarDataComponents.WATER_LEVEL.get(), 0))
    );

    public static final DeferredItem<Item> AVATAR_GUIDE = ITEMS.register(
            "avatar_guide",
            () -> new ItemAvatarGuide(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))
    );

    public static final DeferredItem<Item> AGNI_KAI_SEAL = ITEMS.register(
            "agni_kai_seal",
            () -> new ItemAgniKaiSeal(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))
    );

    public static final DeferredItem<Item> BISON_WHISTLE = ITEMS.register(
            "bison_whistle",
            () -> new ItemBisonWhistle(new Item.Properties().stacksTo(1))
    );

    public static final DeferredItem<Item> EMPTY_EXPERIENCE_BOTTLE = ITEMS.registerSimpleItem(
            "empty_experience_bottle",
            new Item.Properties()
    );

    // Bison armor variants (4 tiers)
    public static final DeferredItem<Item> BISON_ARMOR_WOVEN = ITEMS.registerSimpleItem(
            "bison_armor_woven",
            new Item.Properties().stacksTo(1)
    );
    public static final DeferredItem<Item> BISON_ARMOR_CHAIN = ITEMS.registerSimpleItem(
            "bison_armor_chain",
            new Item.Properties().stacksTo(1)
    );
    public static final DeferredItem<Item> BISON_ARMOR_WROUGHT = ITEMS.registerSimpleItem(
            "bison_armor_wrought",
            new Item.Properties().stacksTo(1)
    );
    public static final DeferredItem<Item> BISON_ARMOR_LEGENDARY = ITEMS.registerSimpleItem(
            "bison_armor_legendary",
            new Item.Properties().stacksTo(1)
    );

    // Bison saddle variants (4 tiers)
    public static final DeferredItem<Item> BISON_SADDLE_BASIC = ITEMS.registerSimpleItem(
            "bison_saddle_basic",
            new Item.Properties().stacksTo(1)
    );
    public static final DeferredItem<Item> BISON_SADDLE_STURDY = ITEMS.registerSimpleItem(
            "bison_saddle_sturdy",
            new Item.Properties().stacksTo(1)
    );
    public static final DeferredItem<Item> BISON_SADDLE_STUDDED = ITEMS.registerSimpleItem(
            "bison_saddle_studded",
            new Item.Properties().stacksTo(1)
    );
    public static final DeferredItem<Item> BISON_SADDLE_MAJESTIC = ITEMS.registerSimpleItem(
            "bison_saddle_majestic",
            new Item.Properties().stacksTo(1)
    );

    // Ostrich equipment variants (3 tiers)
    public static final DeferredItem<Item> OSTRICH_EQUIP_WOVEN = ITEMS.registerSimpleItem(
            "ostrich_equip_woven",
            new Item.Properties().stacksTo(1)
    );
    public static final DeferredItem<Item> OSTRICH_EQUIP_CHAIN = ITEMS.registerSimpleItem(
            "ostrich_equip_chain",
            new Item.Properties().stacksTo(1)
    );
    public static final DeferredItem<Item> OSTRICH_EQUIP_PLATE = ITEMS.registerSimpleItem(
            "ostrich_equip_plate",
            new Item.Properties().stacksTo(1)
    );

    // Gliders & glider parts
    public static final DeferredItem<Item> BASIC_GLIDER = ITEMS.register(
            "basic_glider",
            () -> new ItemGlider(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.RARE)
                    .durability(384)
                    .component(AvatarDataComponents.GLIDER_DEPLOYED.get(), false)
                    .component(AvatarDataComponents.GLIDER_UPGRADED.get(), false), false)
    );

    public static final DeferredItem<Item> MASTER_GLIDER = ITEMS.register(
            "master_glider",
            () -> new ItemGlider(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .durability(768)
                    .component(AvatarDataComponents.GLIDER_DEPLOYED.get(), false)
                    .component(AvatarDataComponents.GLIDER_UPGRADED.get(), false), true)
    );

    public static final DeferredItem<Item> WING_LEFT = ITEMS.registerSimpleItem("wing_left");
    public static final DeferredItem<Item> WING_RIGHT = ITEMS.registerSimpleItem("wing_right");
    public static final DeferredItem<Item> SCAFFOLDING = ITEMS.registerSimpleItem("scaffolding");

    // 9 Elemental scrolls
    public static final DeferredItem<Item> SCROLL_ALL = registerScroll("scroll_all", "all");
    public static final DeferredItem<Item> SCROLL_AIR = registerScroll("scroll_air", "air");
    public static final DeferredItem<Item> SCROLL_EARTH = registerScroll("scroll_earth", "earth");
    public static final DeferredItem<Item> SCROLL_FIRE = registerScroll("scroll_fire", "fire");
    public static final DeferredItem<Item> SCROLL_WATER = registerScroll("scroll_water", "water");
    public static final DeferredItem<Item> SCROLL_COMBUSTION = registerScroll("scroll_combustion", "combustion");
    public static final DeferredItem<Item> SCROLL_SAND = registerScroll("scroll_sand", "sand");
    public static final DeferredItem<Item> SCROLL_ICE = registerScroll("scroll_ice", "ice");
    public static final DeferredItem<Item> SCROLL_LIGHTNING = registerScroll("scroll_lightning", "lightning");
    public static final DeferredItem<Item> SCROLL_LAVA = registerScroll("scroll_lava", "lava");
    public static final DeferredItem<Item> SCROLL_METAL = registerScroll("scroll_metal", "metal");
    public static final DeferredItem<Item> SCROLL_BLOOD = registerScroll("scroll_blood", "blood");
    public static final DeferredItem<Item> SCROLL_SPIRIT = registerScroll("scroll_spirit", "spirit");
    public static final DeferredItem<Item> SCROLL_ENERGY = registerScroll("scroll_energy", "energy");
    // Reserved for v3.1: public static final DeferredItem<Item> SCROLL_PLANT = registerScroll("scroll_plant", "plant");

    public static final List<DeferredItem<Item>> ALL_SCROLLS = List.of(
            SCROLL_ALL,
            SCROLL_AIR,
            SCROLL_EARTH,
            SCROLL_FIRE,
            SCROLL_WATER,
            SCROLL_COMBUSTION,
            SCROLL_SAND,
            SCROLL_ICE,
            SCROLL_LIGHTNING,
            SCROLL_LAVA,
            SCROLL_METAL,
            SCROLL_BLOOD,
            SCROLL_SPIRIT,
            SCROLL_ENERGY
    );

    // Block items
    public static final Map<DyeColor, DeferredItem<BlockItem>> CLOUD_BLOCK_ITEMS = registerCloudBlockItems();

    // Spawn eggs (DeferredSpawnEggItem)
    public static final DeferredItem<DeferredSpawnEggItem> FIREBENDER_SPAWN_EGG = ITEMS.register(
            "firebender_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.FIREBENDER, 0xB0171F, 0xFFFF00, new Item.Properties())
    );
    public static final DeferredItem<DeferredSpawnEggItem> AIRBENDER_SPAWN_EGG = ITEMS.register(
            "airbender_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.AIRBENDER, 0xFFFFFF, 0xDDA0DD, new Item.Properties())
    );
    public static final DeferredItem<DeferredSpawnEggItem> WATERBENDER_SPAWN_EGG = ITEMS.register(
            "waterbender_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.WATERBENDER, 0x1E90FF, 0x87CEFA, new Item.Properties())
    );
    public static final DeferredItem<DeferredSpawnEggItem> EARTHBENDER_SPAWN_EGG = ITEMS.register(
            "earthbender_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.EARTHBENDER, 0x2E7D32, 0x8D6E63, new Item.Properties())
    );
    public static final DeferredItem<DeferredSpawnEggItem> SKY_BISON_SPAWN_EGG = ITEMS.register(
            "sky_bison_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.SKY_BISON, 0xFFFFFF, 0x8B5A00, new Item.Properties())
    );
    public static final DeferredItem<DeferredSpawnEggItem> OTTER_PENGUIN_SPAWN_EGG = ITEMS.register(
            "otter_penguin_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.OTTER_PENGUIN, 0xFFFFFF, 0x104E8B, new Item.Properties())
    );
    public static final DeferredItem<DeferredSpawnEggItem> OSTRICH_HORSE_SPAWN_EGG = ITEMS.register(
            "ostrich_horse_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.OSTRICH_HORSE, 0x5C5B56, 0x0F1108, new Item.Properties())
    );
    // Elemental Armor Sets (4 full sets = 16 items)
    public static final DeferredItem<ItemElementalArmor> FIRE_ARMOR_HELMET = registerArmor("fire_armor_helmet", ItemElementalArmor.ElementalSet.FIRE, AvatarArmorMaterials.FIRE_ARMOR, ArmorItem.Type.HELMET);
    public static final DeferredItem<ItemElementalArmor> FIRE_ARMOR_CHESTPLATE = registerArmor("fire_armor_chestplate", ItemElementalArmor.ElementalSet.FIRE, AvatarArmorMaterials.FIRE_ARMOR, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ItemElementalArmor> FIRE_ARMOR_LEGGINGS = registerArmor("fire_armor_leggings", ItemElementalArmor.ElementalSet.FIRE, AvatarArmorMaterials.FIRE_ARMOR, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ItemElementalArmor> FIRE_ARMOR_BOOTS = registerArmor("fire_armor_boots", ItemElementalArmor.ElementalSet.FIRE, AvatarArmorMaterials.FIRE_ARMOR, ArmorItem.Type.BOOTS);

    public static final DeferredItem<ItemElementalArmor> WATER_ARMOR_HELMET = registerArmor("water_armor_helmet", ItemElementalArmor.ElementalSet.WATER, AvatarArmorMaterials.WATER_ARMOR, ArmorItem.Type.HELMET);
    public static final DeferredItem<ItemElementalArmor> WATER_ARMOR_CHESTPLATE = registerArmor("water_armor_chestplate", ItemElementalArmor.ElementalSet.WATER, AvatarArmorMaterials.WATER_ARMOR, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ItemElementalArmor> WATER_ARMOR_LEGGINGS = registerArmor("water_armor_leggings", ItemElementalArmor.ElementalSet.WATER, AvatarArmorMaterials.WATER_ARMOR, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ItemElementalArmor> WATER_ARMOR_BOOTS = registerArmor("water_armor_boots", ItemElementalArmor.ElementalSet.WATER, AvatarArmorMaterials.WATER_ARMOR, ArmorItem.Type.BOOTS);

    public static final DeferredItem<ItemElementalArmor> EARTH_ARMOR_HELMET = registerArmor("earth_armor_helmet", ItemElementalArmor.ElementalSet.EARTH, AvatarArmorMaterials.EARTH_ARMOR, ArmorItem.Type.HELMET);
    public static final DeferredItem<ItemElementalArmor> EARTH_ARMOR_CHESTPLATE = registerArmor("earth_armor_chestplate", ItemElementalArmor.ElementalSet.EARTH, AvatarArmorMaterials.EARTH_ARMOR, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ItemElementalArmor> EARTH_ARMOR_LEGGINGS = registerArmor("earth_armor_leggings", ItemElementalArmor.ElementalSet.EARTH, AvatarArmorMaterials.EARTH_ARMOR, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ItemElementalArmor> EARTH_ARMOR_BOOTS = registerArmor("earth_armor_boots", ItemElementalArmor.ElementalSet.EARTH, AvatarArmorMaterials.EARTH_ARMOR, ArmorItem.Type.BOOTS);

    public static final DeferredItem<ItemElementalArmor> AIR_ARMOR_HELMET = registerArmor("air_armor_helmet", ItemElementalArmor.ElementalSet.AIR, AvatarArmorMaterials.AIR_ARMOR, ArmorItem.Type.HELMET);
    public static final DeferredItem<ItemElementalArmor> AIR_ARMOR_CHESTPLATE = registerArmor("air_armor_chestplate", ItemElementalArmor.ElementalSet.AIR, AvatarArmorMaterials.AIR_ARMOR, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ItemElementalArmor> AIR_ARMOR_LEGGINGS = registerArmor("air_armor_leggings", ItemElementalArmor.ElementalSet.AIR, AvatarArmorMaterials.AIR_ARMOR, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ItemElementalArmor> AIR_ARMOR_BOOTS = registerArmor("air_armor_boots", ItemElementalArmor.ElementalSet.AIR, AvatarArmorMaterials.AIR_ARMOR, ArmorItem.Type.BOOTS);

    public static final List<DeferredItem<ItemElementalArmor>> ALL_ELEMENTAL_ARMOR = List.of(
            FIRE_ARMOR_HELMET, FIRE_ARMOR_CHESTPLATE, FIRE_ARMOR_LEGGINGS, FIRE_ARMOR_BOOTS,
            WATER_ARMOR_HELMET, WATER_ARMOR_CHESTPLATE, WATER_ARMOR_LEGGINGS, WATER_ARMOR_BOOTS,
            EARTH_ARMOR_HELMET, EARTH_ARMOR_CHESTPLATE, EARTH_ARMOR_LEGGINGS, EARTH_ARMOR_BOOTS,
            AIR_ARMOR_HELMET, AIR_ARMOR_CHESTPLATE, AIR_ARMOR_LEGGINGS, AIR_ARMOR_BOOTS
    );

    public static final DeferredItem<DeferredSpawnEggItem> COMBUSTION_MAN_SPAWN_EGG = ITEMS.register(
            "combustion_man_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.COMBUSTION_MAN, 0x3B1014, 0xFF7B1C, new Item.Properties())
    );
    public static final DeferredItem<DeferredSpawnEggItem> AZULA_SPAWN_EGG = ITEMS.register(
            "azula_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.AZULA, 0x1A0B14, 0x33C8FF, new Item.Properties())
    );
    public static final DeferredItem<DeferredSpawnEggItem> HAMA_SPAWN_EGG = ITEMS.register(
            "hama_spawn_egg",
            () -> new DeferredSpawnEggItem(AvatarEntities.HAMA, 0x261B2E, 0xA8182C, new Item.Properties())
    );


    private AvatarItems() {
    }


    private static DeferredItem<ItemElementalArmor> registerArmor(
            String name,
            ItemElementalArmor.ElementalSet set,
            net.minecraft.core.Holder<net.minecraft.world.item.ArmorMaterial> material,
            ArmorItem.Type type
    ) {
        return ITEMS.register(
                name,
                () -> new ItemElementalArmor(set, material, type, new Item.Properties()
                        .durability(type.getDurability(AvatarArmorMaterials.ELEMENTAL_DURABILITY_MULTIPLIER)))
        );
    }

    private static DeferredItem<Item> registerScroll(String name, String scrollType) {
        return ITEMS.register(
                name,
                () -> new ItemScroll(new Item.Properties()
                        .stacksTo(1)
                        .component(AvatarDataComponents.SCROLL_TIER.get(), 1), scrollType)
        );
    }

    private static Map<DyeColor, DeferredItem<BlockItem>> registerCloudBlockItems() {
        EnumMap<DyeColor, DeferredItem<BlockItem>> map = new EnumMap<>(DyeColor.class);
        for (DyeColor color : DyeColor.values()) {
            String name = color.getSerializedName() + "_cloudblock";
            DeferredItem<BlockItem> blockItem = ITEMS.registerSimpleBlockItem(name, AvatarBlocks.getCloudBlock(color));
            map.put(color, blockItem);
        }
        return Collections.unmodifiableMap(map);
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
