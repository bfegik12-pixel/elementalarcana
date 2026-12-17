package com.elementalarcana.client;

import com.elementalarcana.network.Net;
import com.elementalarcana.network.UnlockPacket;
import com.elementalarcana.skill.Skills;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** Древо способностей (клавиша N). */
public class SkillTreeScreen extends Screen {
    private final int[] nx = new int[Skills.COUNT];
    private final int[] ny = new int[Skills.COUNT];

    public SkillTreeScreen() {
        super(Component.literal("Древо способностей"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private int half(int i) { return i == Skills.COUNT - 1 ? 24 : 18; }

    private void layout() {
        int cx = width / 2, cy = height / 2 + 14;
        int spacing = Math.max(36, Math.min(66, (width - 130) / 5));
        for (int i = 0; i < Skills.COUNT; i++) {
            nx[i] = cx + (int) ((i - 2.5) * spacing);
            ny[i] = cy + ((i % 2 == 0) ? -32 : 32);
        }
        ny[Skills.COUNT - 1] = cy;
    }

    private int nodeAt(double mx, double my) {
        for (int i = 0; i < Skills.COUNT; i++) {
            int hs = half(i);
            if (mx >= nx[i] - hs && mx <= nx[i] + hs && my >= ny[i] - hs && my <= ny[i] + hs) return i;
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        layout();
        float time = (System.currentTimeMillis() % 1000000L) / 1000f;
        int el = ClientData.element;
        int main = Skills.primary(el), sec = Skills.secondary(el), dark = Skills.dark(el);

        int top = el == 1 ? 0xF0140603 : el == 2 ? 0xF0030A18 : el == 3 ? 0xF0100622 : el == 4 ? 0xF0050208 : el == 5 ? 0xF0221405 : el == 6 ? 0xF0020A22 : el == 7 ? 0xF0041006 : 0xF0080812;
        int bot = el == 1 ? 0xF0381006 : el == 2 ? 0xF00A2140 : el == 3 ? 0xF02A1260 : el == 4 ? 0xF020061A : el == 5 ? 0xF05A3A10 : el == 6 ? 0xF00A2A66 : el == 7 ? 0xF0123A16 : 0xF0121224;
        g.fillGradient(0, 0, width, height, top, bot);

        // парящие искры / снежинки
        for (int i = 0; i < 80; i++) {
            float sp = 10 + (i % 5) * 6;
            float x = (i * 131f) % Math.max(1, width) + Mth.sin(time * 0.6f + i) * 10f;
            float travel = (i * 57f + time * sp) % Math.max(1, height);
            float y = (el == 2 || el == 5) ? travel : height - travel;
            int sz = 1 + (i % 3 == 0 ? 1 : 0);
            int a = (int) (60 + 80 * (0.5 + 0.5 * Mth.sin(time * 2f + i)));
            g.fill((int) x, (int) y, (int) x + sz, (int) y + sz, Gfx.argb(a, el == 0 ? 0x8888AA : (i % 4 == 0 ? sec : main)));
        }

        if (el == 0) {
            g.drawCenteredString(font, "Ты ещё не овладел стихией", width / 2, height / 2 - 16, 0xFFFFFFFF);
            g.drawCenteredString(font, "Найди Древнее святилище и прочти фолиант Огня или Льда.", width / 2, height / 2 + 2, 0xFFAAAAAA);
            super.render(g, mx, my, pt);
            return;
        }

        // заголовок
        String title = el == 1 ? "ДРЕВО ОГНЯ" : el == 2 ? "ДРЕВО ЛЬДА" : el == 3 ? "ДРЕВО МОЛНИИ" : el == 4 ? "ДРЕВО ТЬМЫ" : el == 5 ? "ДРЕВО ПЕСКА" : el == 6 ? "ДРЕВО ВОДЫ" : "ДРЕВО ПРИРОДЫ";
        g.pose().pushPose();
        g.pose().scale(2f, 2f, 1f);
        g.drawCenteredString(font, title, width / 4, 12, Gfx.lerp(main, sec, 0.5f + 0.5f * Mth.sin(time * 2f)));
        g.pose().popPose();
        g.drawCenteredString(font, "Эссенция: " + ClientData.points, width / 2, 50, Gfx.argb(255, sec));
        if (ClientData.unlocked < Skills.COUNT) {
            int need = Skills.COST[ClientData.unlocked] - ClientData.points;
            String s = need <= 0 ? "Можно открыть следующую способность — нажми на неё!" : "До следующей способности: " + need;
            g.drawCenteredString(font, s, width / 2, 62, need <= 0 ? 0xFFFFFF55 : 0xFF999999);
        } else {
            g.drawCenteredString(font, "Ты постиг все способности стихии!", width / 2, 62, 0xFF77FF77);
        }

        // связи между узлами
        for (int i = 1; i < Skills.COUNT; i++) {
            boolean lit = ClientData.unlocked >= i;
            int steps = 26;
            for (int s = 0; s <= steps; s++) {
                float f = s / (float) steps;
                int x = (int) Mth.lerp(f, nx[i - 1], nx[i]);
                int y = (int) Mth.lerp(f, ny[i - 1], ny[i]);
                if (lit) {
                    float flow = 0.5f + 0.5f * Mth.sin(time * 5f - s * 0.6f);
                    g.fill(x - 1, y - 1, x + 1, y + 1, Gfx.argb((int) (110 + 140 * flow), Gfx.lerp(main, sec, flow)));
                } else {
                    g.fill(x, y, x + 1, y + 1, 0x66444455);
                }
            }
        }

        // узлы
        int hover = nodeAt(mx, my);
        for (int i = 0; i < Skills.COUNT; i++) {
            int hs = half(i);
            boolean owned = i < ClientData.unlocked;
            boolean next = i == ClientData.unlocked;
            boolean afford = next && ClientData.points >= Skills.COST[i];
            float pulse = 0.5f + 0.5f * Mth.sin(time * 4f + i);

            if (owned) {
                for (int gl = 3; gl >= 1; gl--) {
                    g.fill(nx[i] - hs - gl * 3, ny[i] - hs - gl * 3, nx[i] + hs + gl * 3, ny[i] + hs + gl * 3,
                            Gfx.argb((int) (14 + 10 * pulse), main));
                }
            } else if (afford) {
                for (int gl = 3; gl >= 1; gl--) {
                    g.fill(nx[i] - hs - gl * 2, ny[i] - hs - gl * 2, nx[i] + hs + gl * 2, ny[i] + hs + gl * 2,
                            Gfx.argb((int) (18 + 30 * pulse), sec));
                }
            }
            int border = owned ? Gfx.lerp(main, sec, pulse)
                    : afford ? Gfx.lerp(main, sec, pulse)
                    : next ? 0xFF886655 : 0xFF333344;
            if (hover == i) border = 0xFFFFFFFF;
            g.fill(nx[i] - hs - 2, ny[i] - hs - 2, nx[i] + hs + 2, ny[i] + hs + 2, border);
            g.fillGradient(nx[i] - hs, ny[i] - hs, nx[i] + hs, ny[i] + hs,
                    owned ? Gfx.argb(255, Gfx.lerp(dark, main, 0.55f)) : next ? Gfx.argb(255, Gfx.lerp(dark, main, 0.15f)) : 0xFF14141C,
                    owned ? Gfx.argb(255, dark) : next ? Gfx.argb(255, dark) : 0xFF0C0C12);
            if (i == Skills.COUNT - 1) {
                g.fill(nx[i] - hs + 3, ny[i] - hs + 3, nx[i] + hs - 3, ny[i] - hs + 4, Gfx.argb(owned ? 200 : 70, sec));
                g.fill(nx[i] - hs + 3, ny[i] + hs - 4, nx[i] + hs - 3, ny[i] + hs - 3, Gfx.argb(owned ? 200 : 70, sec));
            }

            // буква клавиши
            g.pose().pushPose();
            g.pose().translate(nx[i], ny[i], 0);
            float sc = i == Skills.COUNT - 1 ? 3f : 2.4f;
            g.pose().scale(sc, sc, 1f);
            String k = Skills.KEYS[i];
            g.drawString(font, k, -font.width(k) / 2, -4, owned ? 0xFFFFFFFF : next ? Gfx.argb(255, sec) : 0xFF55556A, true);
            g.pose().popPose();

            // подпись
            String name = Skills.name(el, i);
            int nameColor = owned ? 0xFFFFFFFF : next ? 0xFFDDDDDD : 0xFF666677;
            g.drawCenteredString(font, name, nx[i], ny[i] + hs + 7, nameColor);
            if (next) {
                String cost = "Цена: " + Skills.COST[i];
                g.drawCenteredString(font, cost, nx[i], ny[i] + hs + 18, afford ? 0xFF77FF77 : 0xFFFF6666);
            } else if (!owned) {
                g.drawCenteredString(font, "Закрыто", nx[i], ny[i] + hs + 18, 0xFF555566);
            }
        }

        g.drawCenteredString(font, "Способности открываются по порядку  •  Убивай мобов, чтобы копить эссенцию  •  Чем сильнее моб — тем больше эссенции",
                width / 2, height - 16, 0xFF777788);

        super.render(g, mx, my, pt);

        // подсказка
        if (hover >= 0) {
            int i = hover;
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(Skills.name(el, i)).withStyle(Style.EMPTY.withColor(main).withBold(true)));
            for (String line : Skills.desc(el, i)) tip.add(Component.literal(line).withStyle(Style.EMPTY.withColor(0xBBBBBB)));
            tip.add(Component.literal(""));
            tip.add(Component.literal("Клавиша: [" + Skills.KEYS[i] + "]").withStyle(Style.EMPTY.withColor(0xFFE066)));
            tip.add(Component.literal(String.format("Перезарядка: %.1f с", Skills.COOLDOWN[i] / 20.0)).withStyle(Style.EMPTY.withColor(0x88CCFF)));
            if (i < ClientData.unlocked) tip.add(Component.literal("✔ Открыто").withStyle(Style.EMPTY.withColor(0x55FF55)));
            else if (i == ClientData.unlocked) tip.add(Component.literal("Цена: " + Skills.COST[i] + " эссенции  (ЛКМ — открыть)")
                    .withStyle(Style.EMPTY.withColor(ClientData.points >= Skills.COST[i] ? 0x55FF55 : 0xFF5555)));
            else tip.add(Component.literal("Сначала открой предыдущую способность").withStyle(Style.EMPTY.withColor(0x888888)));
            g.renderComponentTooltip(font, tip, mx, my);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && ClientData.element != 0) {
            int i = nodeAt(mx, my);
            if (i >= 0) {
                Minecraft mc = Minecraft.getInstance();
                if (i == ClientData.unlocked && ClientData.points >= Skills.COST[i]) {
                    Net.toServer(new UnlockPacket(i));
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                } else {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientModEvents.OPEN_TREE.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
