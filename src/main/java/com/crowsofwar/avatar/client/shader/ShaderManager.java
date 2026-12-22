package com.crowsofwar.avatar.client.shader;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.AvatarLog;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Registers and holds Blaze3D {@link ShaderInstance}s for Avatar Mod via {@link RegisterShadersEvent}.
 */
public final class ShaderManager {
    public static final ResourceLocation BASE_VAO_ID =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "base_vao");

    @Nullable
    private static ShaderInstance baseVaoShader;
    public static final Shader BASE_VAO = new Shader(ShaderManager::getBaseVaoShader);

    private ShaderManager() {
    }

    public static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), BASE_VAO_ID, DefaultVertexFormat.POSITION),
                    shader -> baseVaoShader = shader
            );
        } catch (IOException ex) {
            AvatarLog.error("Failed to register Avatar Blaze3D shader: " + BASE_VAO_ID, ex);
        }
    }

    @Nullable
    public static ShaderInstance getBaseVaoShader() {
        return baseVaoShader;
    }
}
