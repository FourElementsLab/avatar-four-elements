package com.crowsofwar.avatar.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ConfigSkills {
    public static final ModConfigSpec SPEC;
    public static final ConfigSkills INSTANCE;

    public final ModConfigSpec.BooleanValue startWithRandomBending;
    public final ModConfigSpec.BooleanValue multipleElements;
    public final ModConfigSpec.BooleanValue setKeepInventory;
    public static final boolean HARDCORE_CANON_UNLOCK = false;
    public final ModConfigSpec.BooleanValue hardcoreCanonUnlock;
    public final ModConfigSpec.BooleanValue enableTemporaryBattleScars;

    public final ModConfigSpec.DoubleValue blockPlaced;
    public final ModConfigSpec.DoubleValue airBurstHit;
    public final ModConfigSpec.DoubleValue airBladeHit;
    public final ModConfigSpec.DoubleValue airGustHit;
    public final ModConfigSpec.DoubleValue airJump;
    public final ModConfigSpec.DoubleValue blockThrowHit;
    public final ModConfigSpec.DoubleValue blockKill;
    public final ModConfigSpec.DoubleValue buffUsed;
    public final ModConfigSpec.DoubleValue earthspikeHit;
    public final ModConfigSpec.DoubleValue ravineHit;
    public final ModConfigSpec.DoubleValue waveHit;
    public final ModConfigSpec.DoubleValue waterHit;
    public final ModConfigSpec.DoubleValue fireballHit;
    public final ModConfigSpec.DoubleValue fireShotHit;
    public final ModConfigSpec.DoubleValue flamethrowerHit;
    public final ModConfigSpec.DoubleValue flameStrikeHit;
    public final ModConfigSpec.DoubleValue cloudburstHit;
    public final ModConfigSpec.DoubleValue lightningspearHit;
    public final ModConfigSpec.DoubleValue miningUse;
    public final ModConfigSpec.DoubleValue miningBreakOre;
    public final ModConfigSpec.DoubleValue waterSkateOneSecond;
    public final ModConfigSpec.DoubleValue wallRaised;
    public final ModConfigSpec.DoubleValue wallReach;
    public final ModConfigSpec.DoubleValue wallBlockedAttack;
    public final ModConfigSpec.DoubleValue airbubbleProtect;
    public final ModConfigSpec.DoubleValue createBubble;
    public final ModConfigSpec.DoubleValue madeLightning;
    public final ModConfigSpec.DoubleValue struckWithLightning;
    public final ModConfigSpec.DoubleValue sandPrisoned;
    public final ModConfigSpec.DoubleValue iceShieldCreated;
    public final ModConfigSpec.DoubleValue iceShieldProtected;
    public final ModConfigSpec.DoubleValue icePrisoned;
    public final ModConfigSpec.DoubleValue sandstormPickedUp;
    public final ModConfigSpec.DoubleValue fireJump;

    public final ModConfigSpec.BooleanValue overrideAbilities;
    public final ModConfigSpec.BooleanValue generateAbilities;
    public final ModConfigSpec.BooleanValue useRadialMouse;
    public final ModConfigSpec.BooleanValue useRadialNumbers;
    public final ModConfigSpec.BooleanValue infiniteScaling;
    public final ModConfigSpec.DoubleValue maxScaleLevel;
    public final ModConfigSpec.DoubleValue powerLevel;
    public final ModConfigSpec.DoubleValue damageMult;
    public final ModConfigSpec.DoubleValue speedMult;
    public final ModConfigSpec.DoubleValue chiMult;
    public final ModConfigSpec.DoubleValue chiHitMult;
    public final ModConfigSpec.DoubleValue cooldownMult;
    public final ModConfigSpec.DoubleValue exhaustionMult;
    public final ModConfigSpec.DoubleValue burnoutMult;
    public final ModConfigSpec.DoubleValue burnoutRecoverMult;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        INSTANCE = new ConfigSkills(builder);
        SPEC = builder.build();
    }

    private ConfigSkills(ModConfigSpec.Builder builder) {
        builder.comment("Progression and skill settings").push("skills");
        this.startWithRandomBending = builder.define("startWithRandomBendingOnJoin", false);
        this.multipleElements = builder.define("multipleElements", true);
        this.setKeepInventory = builder.define("setKeepInventory", true);
        this.hardcoreCanonUnlock = builder
                .comment("Enable canonical hardcore unlock progression for bending elements, sub-elements, and master abilities")
                .define("hardcoreCanonUnlockMode", false);
        this.enableTemporaryBattleScars = builder
                .comment("Enable temporary auto-restoring elemental battle scars (scorch, cracks, frost) without world griefing")
                .define("enableTemporaryBattleScars", false);

        builder.push("xpRewards");
        this.blockPlaced = builder.defineInRange("blockPlaced", 5.0, 0.0, 100.0);
        this.airBurstHit = builder.defineInRange("airBurstHit", 4.0, 0.0, 100.0);
        this.airBladeHit = builder.defineInRange("airBladeHit", 3.0, 0.0, 100.0);
        this.airGustHit = builder.defineInRange("airGustHit", 3.0, 0.0, 100.0);
        this.airJump = builder.defineInRange("airJump", 2.0, 0.0, 100.0);
        this.blockThrowHit = builder.defineInRange("blockThrowHit", 6.5, 0.0, 100.0);
        this.blockKill = builder.defineInRange("blockKill", 4.0, 0.0, 100.0);
        this.buffUsed = builder.defineInRange("buffUsed", 4.0, 0.0, 100.0);
        this.earthspikeHit = builder.defineInRange("earthspikeHit", 3.0, 0.0, 100.0);
        this.ravineHit = builder.defineInRange("ravineHit", 3.0, 0.0, 100.0);
        this.waveHit = builder.defineInRange("waveHit", 4.0, 0.0, 100.0);
        this.waterHit = builder.defineInRange("waterHit", 3.0, 0.0, 100.0);
        this.fireballHit = builder.defineInRange("fireballHit", 4.5, 0.0, 100.0);
        this.fireShotHit = builder.defineInRange("fireShotHit", 3.0, 0.0, 100.0);
        this.flamethrowerHit = builder.defineInRange("flamethrowerHit", 0.75, 0.0, 100.0);
        this.flameStrikeHit = builder.defineInRange("flameStrikeHit", 3.0, 0.0, 100.0);
        this.cloudburstHit = builder.defineInRange("cloudburstHit", 5.0, 0.0, 100.0);
        this.lightningspearHit = builder.defineInRange("lightningspearHit", 6.0, 0.0, 100.0);
        this.miningUse = builder.defineInRange("miningUse", 2.5, 0.0, 100.0);
        this.miningBreakOre = builder.defineInRange("miningBreakOre", 3.5, 0.0, 100.0);
        this.waterSkateOneSecond = builder.defineInRange("waterSkateOneSecond", 1.5, 0.0, 100.0);
        this.wallRaised = builder.defineInRange("wallRaised", 1.0, 0.0, 100.0);
        this.wallReach = builder.defineInRange("wallReach", 2.0, 0.0, 100.0);
        this.wallBlockedAttack = builder.defineInRange("wallBlockedAttack", 3.0, 0.0, 100.0);
        this.airbubbleProtect = builder.defineInRange("airbubbleProtect", 6.0, 0.0, 100.0);
        this.createBubble = builder.defineInRange("createBubble", 15.0, 0.0, 100.0);
        this.madeLightning = builder.defineInRange("madeLightning", 3.0, 0.0, 100.0);
        this.struckWithLightning = builder.defineInRange("struckWithLightning", 5.0, 0.0, 100.0);
        this.sandPrisoned = builder.defineInRange("sandPrisoned", 9.0, 0.0, 100.0);
        this.iceShieldCreated = builder.defineInRange("iceShieldCreated", 2.0, 0.0, 100.0);
        this.iceShieldProtected = builder.defineInRange("iceShieldProtected", 6.0, 0.0, 100.0);
        this.icePrisoned = builder.defineInRange("icePrisoned", 10.0, 0.0, 100.0);
        this.sandstormPickedUp = builder.defineInRange("sandstormPickedUp", 5.0, 0.0, 100.0);
        this.fireJump = builder.defineInRange("fireJump", 5.0, 0.0, 100.0);
        builder.pop();

        builder.push("abilitySettings");
        this.overrideAbilities = builder.define("overrideAbilities", true);
        this.generateAbilities = builder.define("generateAbilities", true);
        this.useRadialMouse = builder.define("useRadialMouse", true);
        this.useRadialNumbers = builder.define("useRadialNumbers", true);
        this.infiniteScaling = builder.define("infiniteScaling", false);
        this.maxScaleLevel = builder.defineInRange("maxScaleLevel", 1.0, 1.0, 100.0);
        this.powerLevel = builder.defineInRange("powerLevel", 1.0, 0.01, 100.0);
        this.damageMult = builder.defineInRange("damageMult", 1.0, 0.0, 100.0);
        this.speedMult = builder.defineInRange("speedMult", 1.0, 0.0, 100.0);
        this.chiMult = builder.defineInRange("chiMult", 0.5875, 0.0, 100.0);
        this.chiHitMult = builder.defineInRange("chiHitMult", 1.5, 0.0, 100.0);
        this.cooldownMult = builder.defineInRange("cooldownMult", 0.4, 0.0, 100.0);
        this.exhaustionMult = builder.defineInRange("exhaustionMult", 0.675, 0.0, 100.0);
        this.burnoutMult = builder.defineInRange("burnoutMult", 1.5, 0.0, 100.0);
        this.burnoutRecoverMult = builder.defineInRange("burnoutRecoverMult", 1.0, 0.0, 100.0);
        builder.pop();

        builder.pop();
    }

    public static boolean isHardcoreCanonUnlock() {
        try {
            return INSTANCE.hardcoreCanonUnlock.get();
        } catch (IllegalStateException ignored) {
            return false;
        }
    }
}
