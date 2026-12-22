package com.crowsofwar.avatar.client.particles.newparticles.renderlayers;

import com.crowsofwar.avatar.client.particles.newparticles.ParticleAvatar;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Blaze3D batched renderer for custom Avatar particles (replacing legacy GL11 immediate-mode batching).
 */
public class ParticleBatchRenderer {
    public static final ParticleBatchRenderer INSTANCE = new ParticleBatchRenderer();

    private final Map<RenderLayer, List<ParticleAvatar>> batches = new LinkedHashMap<>();

    public void addParticle(ParticleAvatar particle) {
        if (particle == null) {
            return;
        }
        this.batches.computeIfAbsent(particle.getAvatarRenderLayer(), k -> new ArrayList<>()).add(particle);
    }

    public void clear() {
        this.batches.clear();
    }

    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null) {
            return;
        }
        for (List<ParticleAvatar> list : this.batches.values()) {
            list.removeIf(p -> {
                p.tick();
                return !p.isAlive();
            });
        }
    }

    public void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        if (this.batches.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Camera camera = event.getCamera();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Tesselator tesselator = Tesselator.getInstance();

        for (Map.Entry<RenderLayer, List<ParticleAvatar>> entry : this.batches.entrySet()) {
            List<ParticleAvatar> list = entry.getValue();
            if (list.isEmpty()) {
                continue;
            }
            BufferBuilder builder = entry.getKey().begin(tesselator, mc.getTextureManager());
            if (builder == null) {
                continue;
            }
            for (ParticleAvatar particle : list) {
                if (particle.isAlive()) {
                    particle.render(builder, camera, partialTick);
                }
            }
            MeshData mesh = builder.build();
            if (mesh != null) {
                BufferUploader.drawWithShader(mesh);
            }
        }
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }
}
