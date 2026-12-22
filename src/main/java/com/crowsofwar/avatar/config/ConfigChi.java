package com.crowsofwar.avatar.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ConfigChi {
    public static final ModConfigSpec SPEC;
    public static final ConfigChi INSTANCE;

    public final ModConfigSpec.DoubleValue regenPerSecond;
    public final ModConfigSpec.DoubleValue regenInCombat;
    public final ModConfigSpec.DoubleValue availablePerSecond;
    public final ModConfigSpec.DoubleValue maxAvailableChi;
    public final ModConfigSpec.DoubleValue regenInBed;
    public final ModConfigSpec.DoubleValue regenInWater;
    public final ModConfigSpec.DoubleValue regenOnEarth;
    public final ModConfigSpec.DoubleValue bonusLearnedBending;
    public final ModConfigSpec.DoubleValue bonusAbility;
    public final ModConfigSpec.DoubleValue bonusAbilityLevel;
    public final ModConfigSpec.DoubleValue maxChiCap;
    public final ModConfigSpec.BooleanValue infiniteInCreative;
    public final ModConfigSpec.BooleanValue lowChiDebuffs;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        INSTANCE = new ConfigChi(builder);
        SPEC = builder.build();
    }

    private ConfigChi(ModConfigSpec.Builder builder) {
        builder.comment("Chi regeneration and capacity settings").push("chi");
        this.regenPerSecond = builder.defineInRange("regenPerSecond", 0.25, 0.0, 100.0);
        this.regenInCombat = builder.defineInRange("regenInCombat", 0.5, 0.0, 100.0);
        this.availablePerSecond = builder.defineInRange("availablePerSecond", 1.0, 0.0, 100.0);
        this.maxAvailableChi = builder.defineInRange("maxAvailableChi", 12.0, 1.0, 1000.0);
        this.regenInBed = builder.defineInRange("regenInBed", 2.0, 0.0, 100.0);
        this.regenInWater = builder.defineInRange("regenInWater", 1.0, 0.0, 100.0);
        this.regenOnEarth = builder.defineInRange("regenOnEarth", 1.0, 0.0, 100.0);
        this.bonusLearnedBending = builder.defineInRange("bonusLearnedBending", 16.0, 0.0, 1000.0);
        this.bonusAbility = builder.defineInRange("bonusAbility", 6.0, 0.0, 1000.0);
        this.bonusAbilityLevel = builder.defineInRange("bonusAbilityLevel", 3.0, 0.0, 1000.0);
        this.maxChiCap = builder.defineInRange("maxChiCap", 100.0, 1.0, 10000.0);
        this.infiniteInCreative = builder.define("infiniteInCreative", true);
        this.lowChiDebuffs = builder.define("lowChiDebuffs", false);
        builder.pop();
    }
}
