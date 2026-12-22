package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, Avatar.MODID);

    public static final Supplier<SimpleParticleType> FLAMES = registerSimple("flames");
    public static final Supplier<SimpleParticleType> FIRE = registerSimple("fire");
    public static final Supplier<SimpleParticleType> BIG_FLAME = registerSimple("big_flame");
    public static final Supplier<SimpleParticleType> AIR = registerSimple("air");
    public static final Supplier<SimpleParticleType> RESTORE = registerSimple("restore");
    public static final Supplier<SimpleParticleType> ELECTRICITY = registerSimple("electricity");

    private AvatarParticles() {
    }

    private static Supplier<SimpleParticleType> registerSimple(String name) {
        return PARTICLE_TYPES.register(name, () -> new SimpleParticleType(true));
    }

    public static void register(IEventBus modEventBus) {
        PARTICLE_TYPES.register(modEventBus);
    }
}
