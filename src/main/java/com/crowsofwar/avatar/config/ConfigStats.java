package com.crowsofwar.avatar.config;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ConfigStats {
    public static final ModConfigSpec SPEC;
    public static final ConfigStats INSTANCE;

    public final ModConfigSpec.DoubleValue wallWaitTime;
    public final ModConfigSpec.DoubleValue wallMomentum;
    public final ModConfigSpec.IntValue wallJumpDelay;
    public final ModConfigSpec.DoubleValue waterArcTicks;
    public final ModConfigSpec.DoubleValue sleepChiRegen;
    public final ModConfigSpec.BooleanValue allowMultiAirbendingWalljump;
    public final ModConfigSpec.BooleanValue allowAirBubbleWater;
    public final ModConfigSpec.BooleanValue preventPickupBlockGriefing;
    public final ModConfigSpec.BooleanValue addDungeonLoot;
    public final ModConfigSpec.BooleanValue enableElementalResonance;
    public final ModConfigSpec.BooleanValue enableElementAsymmetry;

    public final ModConfigSpec.ConfigValue<List<? extends String>> sandBlocks;
    public final ModConfigSpec.ConfigValue<List<? extends String>> earthBlocks;
    public final ModConfigSpec.ConfigValue<List<? extends String>> waterBendableBlocks;
    public final ModConfigSpec.ConfigValue<List<? extends String>> plantBendableBlocks;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        INSTANCE = new ConfigStats(builder);
        SPEC = builder.build();
    }

    private ConfigStats(ModConfigSpec.Builder builder) {
        builder.comment("Combat, block bending, and ability balance statistics").push("stats");
        this.wallWaitTime = builder.defineInRange("wallWaitTime", 10.0, 0.0, 600.0);
        this.wallMomentum = builder.defineInRange("wallMomentum", 10.0, 0.0, 100.0);
        this.wallJumpDelay = builder.defineInRange("wallJumpDelay", 10, 0, 200);
        this.waterArcTicks = builder.defineInRange("waterArcTicks", 120.0, 1.0, 2400.0);
        this.sleepChiRegen = builder.defineInRange("sleepChiRegen", 999.0, 0.0, 10000.0);
        this.allowMultiAirbendingWalljump = builder.define("allowMultiAirbendingWalljump", true);
        this.allowAirBubbleWater = builder.define("allowAirBubbleWater", true);
        this.preventPickupBlockGriefing = builder.define("preventPickupBlockGriefing", false);
        this.addDungeonLoot = builder.define("addDungeonLoot", true);
        this.enableElementalResonance = builder.comment("Unlock 2nd-4th base elements organically via gameplay resonance (ignored in Hardcore Canon Unlock mode)").define("enableElementalResonance", true);
        this.enableElementAsymmetry = builder.comment("Canonical opposite element resonates slower (0.65x) until unlocked").define("enableElementAsymmetry", true);

        builder.push("bendableBlocks");
        this.sandBlocks = builder.defineListAllowEmpty(
                "sandBlocks",
                List.of("minecraft:sand", "minecraft:red_sand", "minecraft:sandstone", "minecraft:red_sandstone", "minecraft:gravel"),
                () -> "",
                ConfigStats::isValidResourceLocation
        );
        this.earthBlocks = builder.defineListAllowEmpty(
                "earthBlocks",
                List.of(
                        "minecraft:dirt", "minecraft:grass_block", "minecraft:coarse_dirt", "minecraft:podzol",
                        "minecraft:rooted_dirt", "minecraft:mycelium", "minecraft:dirt_path", "minecraft:farmland",
                        "minecraft:mud", "minecraft:clay", "minecraft:gravel", "minecraft:sand", "minecraft:red_sand",
                        "minecraft:sandstone", "minecraft:red_sandstone", "minecraft:stone", "minecraft:cobblestone",
                        "minecraft:mossy_cobblestone", "minecraft:granite", "minecraft:diorite", "minecraft:andesite",
                        "minecraft:deepslate", "minecraft:cobbled_deepslate", "minecraft:tuff", "minecraft:calcite",
                        "minecraft:dripstone_block", "minecraft:terracotta", "minecraft:moss_block",
                        "minecraft:netherrack", "minecraft:basalt", "minecraft:blackstone", "minecraft:soul_sand",
                        "minecraft:soul_soil", "minecraft:stone_bricks", "minecraft:bricks"
                ),
                () -> "",
                ConfigStats::isValidResourceLocation
        );
        this.waterBendableBlocks = builder.defineListAllowEmpty(
                "waterBendableBlocks",
                List.of("minecraft:water", "minecraft:ice", "minecraft:packed_ice", "minecraft:blue_ice", "minecraft:snow", "minecraft:snow_block"),
                () -> "",
                ConfigStats::isValidResourceLocation
        );
        this.plantBendableBlocks = builder.defineListAllowEmpty(
                "plantBendableBlocks",
                List.of("minecraft:short_grass", "minecraft:tall_grass", "minecraft:fern", "minecraft:vine", "minecraft:sugar_cane", "minecraft:kelp"),
                () -> "",
                ConfigStats::isValidResourceLocation
        );
        builder.pop();

        builder.pop();
    }

    private static boolean isValidResourceLocation(Object obj) {
        return obj instanceof String str && ResourceLocation.tryParse(str) != null;
    }

    public boolean isBlockInList(Block block, List<? extends String> idList) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        return key != null && idList.contains(key.toString());
    }
}
