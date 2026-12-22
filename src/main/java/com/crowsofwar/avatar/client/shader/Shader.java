package com.crowsofwar.avatar.client.shader;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;

/**
 * Blaze3D wrapper around {@link ShaderInstance} replacing legacy 1.12.2 GL20 shader programs.
 */
public class Shader {
    private final Supplier<ShaderInstance> shaderSupplier;

    public Shader(Supplier<ShaderInstance> shaderSupplier) {
        this.shaderSupplier = shaderSupplier;
    }

    @Nullable
    public ShaderInstance getInstance() {
        return this.shaderSupplier.get();
    }

    public boolean bind() {
        ShaderInstance instance = getInstance();
        if (instance == null) {
            return false;
        }
        RenderSystem.setShader(this.shaderSupplier);
        return true;
    }

    public void setUniform(String name, Consumer<Uniform> setter) {
        ShaderInstance instance = getInstance();
        if (instance != null) {
            Uniform uniform = instance.getUniform(name);
            if (uniform != null) {
                setter.accept(uniform);
            }
        }
    }

    @FunctionalInterface
    public interface UniformApplier {
        void apply(ShaderInstance shader);
    }
}
