package com.crowsofwar.avatar.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ConfigClient {
    public static final ModConfigSpec SPEC;
    public static final ConfigClient INSTANCE;

    public final ModConfigSpec.DoubleValue bendingCycleAlpha;
    public final ModConfigSpec.BooleanValue displayGetBendingMessage;
    public final ModConfigSpec.DoubleValue radialMenuAlpha;
    public final ModConfigSpec.DoubleValue chiBarAlpha;
    public final ModConfigSpec.BooleanValue useCustomParticles;
    public final ModConfigSpec.BooleanValue enableRendering3PP;
    public final ModConfigSpec.BooleanValue enableRenderingFPP;
    public final ModConfigSpec.BooleanValue shouldBendingMenuRender;
    public final ModConfigSpec.BooleanValue shouldBendingMenuDisappear;
    public final ModConfigSpec.IntValue bendingMenuDuration;

    public final ModConfigSpec.DoubleValue avatarEyesOffsetY;
    public final ModConfigSpec.DoubleValue avatarEyesSpacing;
    public final ModConfigSpec.DoubleValue avatarEyesWidth;
    public final ModConfigSpec.DoubleValue avatarEyesHeight;
    public final ModConfigSpec.BooleanValue avatarEyesEnabled;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        INSTANCE = new ConfigClient(builder);
        SPEC = builder.build();
    }

    private ConfigClient(ModConfigSpec.Builder builder) {
        builder.comment("Client HUD, particle, and visual cosmetic settings").push("client");
        this.bendingCycleAlpha = builder.defineInRange("bendingCycleAlpha", 0.75, 0.0, 1.0);
        this.displayGetBendingMessage = builder.define("displayGetBendingMessage", true);
        this.radialMenuAlpha = builder.defineInRange("radialMenuAlpha", 0.75, 0.0, 1.0);
        this.chiBarAlpha = builder.defineInRange("chiBarAlpha", 0.625, 0.0, 1.0);
        this.useCustomParticles = builder.define("useCustomParticles", true);
        this.enableRendering3PP = builder.define("enableRendering3PP", true);
        this.enableRenderingFPP = builder.define("enableRenderingFPP", true);

        builder.push("activeBendingHud");
        this.shouldBendingMenuRender = builder.define("shouldBendingMenuRender", true);
        this.shouldBendingMenuDisappear = builder.define("shouldBendingMenuDisappear", true);
        this.bendingMenuDuration = builder.defineInRange("bendingMenuDuration", 200, 20, 2400);
        builder.pop();

        builder.comment("Customizable Avatar State glowing eyes (in player head pixels) for compatibility with any skin").push("avatarEyes");
        this.avatarEyesEnabled = builder.define("avatarEyesEnabled", true);
        this.avatarEyesOffsetY = builder.defineInRange("avatarEyesOffsetY", 0.0, -4.0, 4.0);
        this.avatarEyesSpacing = builder.defineInRange("avatarEyesSpacing", 0.0, -2.0, 2.0);
        this.avatarEyesWidth = builder.defineInRange("avatarEyesWidth", 1.0, 0.5, 3.0);
        this.avatarEyesHeight = builder.defineInRange("avatarEyesHeight", 1.0, 0.5, 3.0);
        builder.pop();

        builder.pop();
    }
}
