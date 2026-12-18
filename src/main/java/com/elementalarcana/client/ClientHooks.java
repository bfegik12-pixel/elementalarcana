package com.elementalarcana.client;

import net.minecraft.client.Minecraft;

/** Вызовы, доступные только на клиенте. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openTree() {
        Minecraft.getInstance().setScreen(new SkillTreeScreen());
    }
}
