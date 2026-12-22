package com.crowsofwar.avatar.client;

import com.crowsofwar.avatar.Avatar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Controls fullscreen PostChain post-processing effects (adrenaline, fisheye, radial_deconverge,
 * immolate, slipstream, restore, cleanse) using Minecraft 1.21.1 {@link GameRenderer}.
 */
public final class AvatarShaderUtils {
    private AvatarShaderUtils() {
    }

    private static GameRenderer getGameRenderer() {
        return Minecraft.getInstance().gameRenderer;
    }

    @Nullable
    public static String getCurrentShader() {
        PostChain effect = getGameRenderer().currentEffect();
        return effect == null ? null : effect.getName();
    }

    public static boolean isUsingAvatarShader() {
        String current = getCurrentShader();
        return current != null && current.startsWith(Avatar.MODID + ":");
    }

    public static void useShader(ResourceLocation shader) {
        if (shader == null) {
            return;
        }
        String current = getCurrentShader();
        if (current == null || !current.equals(shader.toString())) {
            getGameRenderer().loadEffect(shader);
        }
    }

    public static void stopUsingShader() {
        getGameRenderer().shutdownEffect();
    }
}
