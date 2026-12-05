package com.praporvito.thebrokenscriptremaked;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, TheBrokenScriptRemaked.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ERR2 = PARTICLE_TYPES.register("err2",
            () -> new SimpleParticleType(true) // true означает, что частица будет работать на сервере
    );
}