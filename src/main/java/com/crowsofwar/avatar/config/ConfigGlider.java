package com.crowsofwar.avatar.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ConfigGlider {
    public static final ModConfigSpec SPEC;
    public static final ConfigGlider INSTANCE;

    public final ModConfigSpec.BooleanValue heatUpdraftEnabled;
    public final ModConfigSpec.DoubleValue basicGliderMinSpeed;
    public final ModConfigSpec.DoubleValue basicGliderMaxSpeed;
    public final ModConfigSpec.DoubleValue basicGliderPitchOffset;
    public final ModConfigSpec.DoubleValue basicGliderYBoost;
    public final ModConfigSpec.DoubleValue basicGliderFallReduction;
    public final ModConfigSpec.DoubleValue basicGliderWindModifier;
    public final ModConfigSpec.DoubleValue basicGliderAirResistance;
    public final ModConfigSpec.IntValue basicGliderTotalDurability;

    public final ModConfigSpec.DoubleValue advancedGliderMinSpeed;
    public final ModConfigSpec.DoubleValue advancedGliderMaxSpeed;
    public final ModConfigSpec.DoubleValue advancedGliderPitchOffset;
    public final ModConfigSpec.DoubleValue advancedGliderYBoost;
    public final ModConfigSpec.DoubleValue advancedGliderFallReduction;
    public final ModConfigSpec.DoubleValue advancedGliderWindModifier;
    public final ModConfigSpec.DoubleValue advancedGliderAirResistance;
    public final ModConfigSpec.IntValue advancedGliderTotalDurability;

    public final ModConfigSpec.BooleanValue airResistanceEnabled;
    public final ModConfigSpec.BooleanValue windEnabled;
    public final ModConfigSpec.DoubleValue windOverallPower;
    public final ModConfigSpec.DoubleValue windGustSize;
    public final ModConfigSpec.DoubleValue windFrequency;
    public final ModConfigSpec.DoubleValue windRainingMultiplier;
    public final ModConfigSpec.DoubleValue windSpeedMultiplier;
    public final ModConfigSpec.DoubleValue windHeightMultiplier;
    public final ModConfigSpec.DoubleValue windDurabilityMultiplier;
    public final ModConfigSpec.BooleanValue durabilityEnabled;
    public final ModConfigSpec.IntValue durabilityPerUse;
    public final ModConfigSpec.IntValue durabilityTimeframe;
    public final ModConfigSpec.DoubleValue airbenderHeightGain;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        INSTANCE = new ConfigGlider(builder);
        SPEC = builder.build();
    }

    private ConfigGlider(ModConfigSpec.Builder builder) {
        builder.comment("Airbender glider physics and durability settings").push("glider");
        this.heatUpdraftEnabled = builder.define("heatUpdraftEnabled", false);
        this.airbenderHeightGain = builder.defineInRange("airbenderHeightGain", 0.5, 0.0, 10.0);

        builder.push("basic");
        this.basicGliderMinSpeed = builder.defineInRange("minSpeed", 0.03, 0.0, 5.0);
        this.basicGliderMaxSpeed = builder.defineInRange("maxSpeed", 0.0615, 0.0, 5.0);
        this.basicGliderPitchOffset = builder.defineInRange("pitchOffset", 20.0, -90.0, 90.0);
        this.basicGliderYBoost = builder.defineInRange("yBoost", 0.0025, 0.0, 5.0);
        this.basicGliderFallReduction = builder.defineInRange("fallReduction", 0.7, 0.0, 1.0);
        this.basicGliderWindModifier = builder.defineInRange("windModifier", 1.4, 0.0, 10.0);
        this.basicGliderAirResistance = builder.defineInRange("airResistance", 0.985, 0.0, 1.0);
        this.basicGliderTotalDurability = builder.defineInRange("totalDurability", 512, 1, 100000);
        builder.pop();

        builder.push("advanced");
        this.advancedGliderMinSpeed = builder.defineInRange("minSpeed", 0.03, 0.0, 5.0);
        this.advancedGliderMaxSpeed = builder.defineInRange("maxSpeed", 0.0715, 0.0, 5.0);
        this.advancedGliderPitchOffset = builder.defineInRange("pitchOffset", 20.0, -90.0, 90.0);
        this.advancedGliderYBoost = builder.defineInRange("yBoost", 0.025, 0.0, 5.0);
        this.advancedGliderFallReduction = builder.defineInRange("fallReduction", 0.9, 0.0, 1.0);
        this.advancedGliderWindModifier = builder.defineInRange("windModifier", 0.75, 0.0, 10.0);
        this.advancedGliderAirResistance = builder.defineInRange("airResistance", 0.99, 0.0, 1.0);
        this.advancedGliderTotalDurability = builder.defineInRange("totalDurability", 2048, 1, 100000);
        builder.pop();

        builder.push("windAndDurability");
        this.airResistanceEnabled = builder.define("airResistanceEnabled", true);
        this.windEnabled = builder.define("windEnabled", true);
        this.windOverallPower = builder.defineInRange("windOverallPower", 3.0, 0.0, 50.0);
        this.windGustSize = builder.defineInRange("windGustSize", 19.0, 1.0, 200.0);
        this.windFrequency = builder.defineInRange("windFrequency", 0.15, 0.0, 10.0);
        this.windRainingMultiplier = builder.defineInRange("windRainingMultiplier", 3.0, 0.0, 20.0);
        this.windSpeedMultiplier = builder.defineInRange("windSpeedMultiplier", 0.4, 0.0, 20.0);
        this.windHeightMultiplier = builder.defineInRange("windHeightMultiplier", 1.5, 0.0, 20.0);
        this.windDurabilityMultiplier = builder.defineInRange("windDurabilityMultiplier", 0.7, 0.0, 20.0);
        this.durabilityEnabled = builder.define("durabilityEnabled", true);
        this.durabilityPerUse = builder.defineInRange("durabilityPerUse", 1, 0, 100);
        this.durabilityTimeframe = builder.defineInRange("durabilityTimeframe", 200, 1, 10000);
        builder.pop();

        builder.pop();
    }
}
