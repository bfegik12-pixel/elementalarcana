package com.elementalarcana.client;

import com.elementalarcana.ElementalArcana;
import com.elementalarcana.registry.ModParticles;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ElementalArcana.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientParticles {
    private ClientParticles() {}

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModParticles.FIRE_TONGUE.get(), s -> new FireParticle.Provider(s, FireParticle.Kind.TONGUE));
        e.registerSpriteSet(ModParticles.FIRE_BLOB.get(), s -> new FireParticle.Provider(s, FireParticle.Kind.BLOB));
        e.registerSpriteSet(ModParticles.FIRE_CORE.get(), s -> new FireParticle.Provider(s, FireParticle.Kind.CORE));
        e.registerSpriteSet(ModParticles.FIRE_SHARD.get(), s -> new FireParticle.Provider(s, FireParticle.Kind.SHARD));
        e.registerSpriteSet(ModParticles.FIRE_EMBER.get(), s -> new FireParticle.Provider(s, FireParticle.Kind.EMBER));
    }
}
