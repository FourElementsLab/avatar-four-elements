package com.crowsofwar.avatar.client.particles.newparticles.behaviour;

import com.crowsofwar.avatar.client.particles.newparticles.ParticleAvatar;

public abstract class ParticleBehaviour<T extends ParticleAvatar> {
    public abstract void onUpdate(T particle);
}
