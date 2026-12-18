package com.elementalarcana;

import com.elementalarcana.network.Net;
import com.elementalarcana.registry.ModItems;
import com.elementalarcana.registry.ModParticles;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(ElementalArcana.MODID)
public class ElementalArcana {
    public static final String MODID = "elementalarcana";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ElementalArcana() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(bus);
        ModItems.TABS.register(bus);
        ModParticles.PARTICLES.register(bus);
        Net.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
}
