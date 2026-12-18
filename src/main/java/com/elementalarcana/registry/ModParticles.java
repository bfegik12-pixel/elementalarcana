package com.elementalarcana.registry;

import com.elementalarcana.ElementalArcana;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Собственные частицы огня (текстуры — assets/elementalarcana/textures/particle). */
public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ElementalArcana.MODID);

    public static final RegistryObject<SimpleParticleType> FIRE_TONGUE = PARTICLES.register("fire_tongue", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FIRE_BLOB = PARTICLES.register("fire_blob", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FIRE_CORE = PARTICLES.register("fire_core", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FIRE_SHARD = PARTICLES.register("fire_shard", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FIRE_EMBER = PARTICLES.register("fire_ember", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
