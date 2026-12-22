package com.crowsofwar.avatar.client.uitools;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

public final class ScreenInfo {
    private static int screenWidth;
    private static int screenHeight;
    private static int scaleFactor;

    private ScreenInfo() {
    }

    public static void refreshDimensions() {
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        screenWidth = window.getWidth();
        screenHeight = window.getHeight();
        scaleFactor = Math.max(1, (int) window.getGuiScale());
    }

    public static int screenWidth() {
        if (screenWidth <= 0) refreshDimensions();
        return screenWidth;
    }

    public static int screenHeight() {
        if (screenHeight <= 0) refreshDimensions();
        return screenHeight;
    }

    public static int scaleFactor() {
        if (scaleFactor <= 0) refreshDimensions();
        return scaleFactor;
    }

    public static int guiWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public static int guiHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }
}
