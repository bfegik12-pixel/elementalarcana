package com.elementalarcana.client;

import com.elementalarcana.ElementalArcana;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ElementalArcana.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private static final String CAT = "key.categories.elementalarcana";

    public static final KeyMapping[] SKILL = {
            new KeyMapping("key.elementalarcana.skill_z", GLFW.GLFW_KEY_Z, CAT),
            new KeyMapping("key.elementalarcana.skill_x", GLFW.GLFW_KEY_X, CAT),
            new KeyMapping("key.elementalarcana.skill_c", GLFW.GLFW_KEY_C, CAT),
            new KeyMapping("key.elementalarcana.skill_v", GLFW.GLFW_KEY_V, CAT),
            new KeyMapping("key.elementalarcana.skill_f", GLFW.GLFW_KEY_F, CAT),
            new KeyMapping("key.elementalarcana.skill_b", GLFW.GLFW_KEY_B, CAT),
    };
    public static final KeyMapping OPEN_TREE = new KeyMapping("key.elementalarcana.open_tree", GLFW.GLFW_KEY_N, CAT);

    private ClientModEvents() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {
        for (KeyMapping k : SKILL) e.register(k);
        e.register(OPEN_TREE);
    }
}
