package com.elementalarcana.client;

import com.elementalarcana.ElementalArcana;
import com.elementalarcana.item.FocusItem;
import com.elementalarcana.network.CastPacket;
import com.elementalarcana.network.Net;
import com.elementalarcana.skill.Skills;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

@Mod.EventBusSubscriber(modid = ElementalArcana.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private static boolean rebound = false;
    private static final boolean[] WAS_COOLING = new boolean[Skills.COUNT];
    private static final Random RNG = new Random();

    private ClientForgeEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ClientData.tick++;
        CameraFx.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (ClientData.gainTimer > 0) ClientData.gainTimer--;

        // Ванильная смена рук по умолчанию на F — освобождаем F для способности «Передвижение».
        if (!rebound) {
            rebound = true;
            Options o = mc.options;
            InputConstants.Key k = o.keySwapOffhand.getKey();
            if (k.getType() == InputConstants.Type.KEYSYM && k.getValue() == GLFW.GLFW_KEY_F) {
                o.keySwapOffhand.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R));
                KeyMapping.resetMapping();
                o.save();
            }
        }

        for (int i = 0; i < Skills.COUNT; i++) {
            boolean cooling = ClientData.cdEnd[i] - ClientData.tick > 0;
            if (WAS_COOLING[i] && !cooling && i < ClientData.unlocked) {
                boolean ult = i == Skills.COUNT - 1;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, ult ? 0.8f : 1.8f, ult ? 1.0f : 0.35f));
            }
            WAS_COOLING[i] = cooling;
        }
        for (int i = 0; i < Skills.COUNT; i++) {
            while (ClientModEvents.SKILL[i].consumeClick()) {
                if (mc.screen == null) Net.toServer(new CastPacket(i));
            }
        }
        while (ClientModEvents.OPEN_TREE.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new SkillTreeScreen());
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientData.reset();
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        if (CameraFx.shakeTime <= 0) return;
        float f = CameraFx.shakeTime / (float) Math.max(1, CameraFx.shakeMax);
        float amp = CameraFx.shakePower * f * 2.2f;
        e.setPitch(e.getPitch() + (RNG.nextFloat() - 0.5f) * amp);
        e.setYaw(e.getYaw() + (RNG.nextFloat() - 0.5f) * amp);
        e.setRoll(e.getRoll() + (RNG.nextFloat() - 0.5f) * amp * 0.6f);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post e) {
        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();
        if (CameraFx.flashTime > 0) {
            float a = CameraFx.flashTime / (float) Math.max(1, CameraFx.flashMax);
            g.fill(0, 0, w, h, Gfx.argb((int) (a * a * 210), CameraFx.flashRgb));
        }
        drawHud(g, w, h);
    }

    private static boolean focusMatch(ItemStack s, int el) {
        return s.getItem() instanceof FocusItem f && f.getElement() == el;
    }

    private static boolean isHoldingFocus(Minecraft mc, int el) {
        return mc.player != null && (focusMatch(mc.player.getMainHandItem(), el) || focusMatch(mc.player.getOffhandItem(), el));
    }

    private static void drawHud(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || ClientData.element == 0) return;
        Font font = mc.font;
        int el = ClientData.element;
        int main = Skills.primary(el), sec = Skills.secondary(el), dark = Skills.dark(el);
        int size = 24, gap = 4;
        int total = Skills.COUNT * size + (Skills.COUNT - 1) * gap;
        int x0 = w - total - 12, y0 = h - size - 12;
        float time = (System.currentTimeMillis() % 100000L) / 1000f;
        float pulse = 0.5f + 0.5f * Mth.sin(time * 5f);

        for (int i = 0; i < Skills.COUNT; i++) {
            int x = x0 + i * (size + gap);
            boolean unlocked = i < ClientData.unlocked;
            int rem = ClientData.cdEnd[i] - ClientData.tick;
            boolean ready = unlocked && rem <= 0;
            boolean ult = i == Skills.COUNT - 1;

            if (ready) g.fill(x - 3, y0 - 3, x + size + 3, y0 + size + 3, Gfx.argb((int) (35 + 60 * pulse), main));
            int border = !unlocked ? 0xFF3A3A48 : ready ? Gfx.lerp(main, sec, pulse) : Gfx.lerp(main, dark, 0.5f);
            g.fill(x - 1, y0 - 1, x + size + 1, y0 + size + 1, border);
            if (ult && unlocked) g.fill(x - 2, y0 - 2, x + size + 2, y0 + size + 2, Gfx.argb(120, sec));
            g.fillGradient(x, y0, x + size, y0 + size,
                    unlocked ? Gfx.argb(235, Gfx.lerp(dark, main, 0.4f)) : 0xE0101018,
                    unlocked ? Gfx.argb(235, dark) : 0xE0181822);

            String key = Skills.KEYS[i];
            g.drawString(font, key, x + (size - font.width(key)) / 2, y0 + (size - 8) / 2,
                    unlocked ? 0xFFFFFFFF : 0xFF5A5A6A, true);

            if (unlocked && rem > 0) {
                int ch = (int) Math.ceil(size * Math.min(1f, rem / (float) Skills.COOLDOWN[i]));
                g.fill(x, y0, x + size, y0 + ch, 0xB8000000);
                String s = Integer.toString((rem + 19) / 20);
                g.drawString(font, s, x + (size - font.width(s)) / 2, y0 + (size - 8) / 2, 0xFFFFE066, true);
            }
        }

        boolean holding = isHoldingFocus(mc, el);
        if (!holding) {
            for (int i = 0; i < Skills.COUNT; i++) {
                int bx = x0 + i * (size + gap);
                g.fill(bx, y0, bx + size, y0 + size, 0xA0000000);
            }
            if ((System.currentTimeMillis() / 600) % 2 == 0) {
                String need = "Возьми в руки: " + Skills.focusName(el);
                g.drawString(font, need, x0 + total - font.width(need), y0 - 48, 0xFFFF6666, true);
            }
        } else {
            int lockRem = ClientData.lockEnd - ClientData.tick;
            if (lockRem > 0) {
                int wLock = (int) (total * Math.min(1f, lockRem / (float) Math.max(1, ClientData.lockTotal)));
                g.fill(x0, y0 + size + 3, x0 + total, y0 + size + 5, 0x80000000);
                g.fill(x0, y0 + size + 3, x0 + wLock, y0 + size + 5, Gfx.argb(255, sec));
            }
        }
        String pts = "Эссенция: " + ClientData.points;
        g.drawString(font, pts, x0 + total - font.width(pts), y0 - 12, Gfx.argb(255, sec), true);
        if (ClientData.unlocked < Skills.COUNT && ClientData.points >= Skills.COST[ClientData.unlocked]
                && (System.currentTimeMillis() / 500) % 2 == 0) {
            String hint = "[N] Доступна новая способность!";
            g.drawString(font, hint, x0 + total - font.width(hint), y0 - 24, 0xFFFFFF55, true);
        }
        if (ClientData.gainTimer > 0) {
            int a = Math.max(8, Math.min(255, ClientData.gainTimer * 8));
            String s = "+" + ClientData.gain + " эссенции";
            g.drawString(font, s, x0 + total - font.width(s), y0 - 36 - (50 - ClientData.gainTimer) / 6, Gfx.argb(a, sec), true);
        }
    }
}
