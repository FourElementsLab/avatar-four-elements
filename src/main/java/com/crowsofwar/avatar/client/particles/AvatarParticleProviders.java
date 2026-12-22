package com.crowsofwar.avatar.client.particles;

import com.crowsofwar.avatar.client.particles.oldsystem.AvatarParticleAir;
import com.crowsofwar.avatar.client.particles.oldsystem.AvatarParticleBigFlame;
import com.crowsofwar.avatar.client.particles.oldsystem.AvatarParticleElectricity;
import com.crowsofwar.avatar.client.particles.oldsystem.AvatarParticleFlame;
import com.crowsofwar.avatar.client.particles.oldsystem.AvatarParticleFlames;
import com.crowsofwar.avatar.client.particles.oldsystem.AvatarParticleRestore;
import com.crowsofwar.avatar.registry.AvatarParticles;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

public final class AvatarParticleProviders {
    private AvatarParticleProviders() {
    }

    public static void registerProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(AvatarParticles.FLAMES.get(), AvatarParticleFlames.Provider::new);
        event.registerSpriteSet(AvatarParticles.FIRE.get(), AvatarParticleFlame.Provider::new);
        event.registerSpriteSet(AvatarParticles.BIG_FLAME.get(), AvatarParticleBigFlame.Provider::new);
        event.registerSpriteSet(AvatarParticles.AIR.get(), AvatarParticleAir.Provider::new);
        event.registerSpriteSet(AvatarParticles.RESTORE.get(), AvatarParticleRestore.Provider::new);
        event.registerSpriteSet(AvatarParticles.ELECTRICITY.get(), AvatarParticleElectricity.Provider::new);
    }
}
