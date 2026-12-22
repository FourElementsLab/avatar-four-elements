package com.crowsofwar.avatar.config;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ConfigMobs {
    public static final ModConfigSpec SPEC;
    public static final ConfigMobs INSTANCE;

    public final ModConfigSpec.BooleanValue airBisonSpawnNaturally;
    public final ModConfigSpec.IntValue bisonOwnableLimit;
    public final ModConfigSpec.DoubleValue bisonLeashDistance;
    public final ModConfigSpec.BooleanValue enableScrollDrops;
    public final ModConfigSpec.DoubleValue scrollDropChanceMultiplier;
    public final ModConfigSpec.ConfigValue<List<? extends String>> bisonFoods;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        INSTANCE = new ConfigMobs(builder);
        SPEC = builder.build();
    }

    private ConfigMobs(ModConfigSpec.Builder builder) {
        builder.comment("Mob spawning, taming, and scroll drop settings").push("mobs");

        builder.push("bison");
        this.airBisonSpawnNaturally = builder.define("airBisonSpawnNaturally", true);
        this.bisonOwnableLimit = builder.defineInRange("bisonOwnableLimit", 3, 1, 100);
        this.bisonLeashDistance = builder.defineInRange("bisonLeashDistance", 12.0, 2.0, 128.0);
        this.bisonFoods = builder.defineListAllowEmpty(
                "bisonFoods",
                List.of("minecraft:apple", "minecraft:wheat", "minecraft:hay_block", "minecraft:carrot", "minecraft:melon_slice"),
                () -> "",
                obj -> obj instanceof String
        );
        builder.pop();

        builder.push("scrollDrops");
        this.enableScrollDrops = builder.define("enableScrollDrops", true);
        this.scrollDropChanceMultiplier = builder.defineInRange("scrollDropChanceMultiplier", 1.0, 0.0, 100.0);
        builder.pop();

        builder.pop();
    }
}
