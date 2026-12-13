package com.elementalarcana.skill;

import com.elementalarcana.data.MagicData;
import com.elementalarcana.effect.FireAbilities;
import com.elementalarcana.effect.IceAbilities;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class AbilityExecutor {
    private AbilityExecutor() {}

    public static void cast(ServerPlayer p, int slot) {
        if (slot < 0 || slot >= Skills.COUNT || p.isSpectator() || !p.isAlive()) return;
        int el = MagicData.getElement(p);
        if (el == 0) {
            p.displayClientMessage(Component.literal("§7У тебя нет магии. Найди Древнее святилище и книгу стихии."), true);
            return;
        }
        if (slot >= MagicData.getUnlocked(p)) {
            p.displayClientMessage(Component.literal("§cСпособность «" + Skills.name(el, slot) + "» ещё не открыта §7(клавиша N)"), true);
            return;
        }
        long now = p.level().getGameTime();
        long[] cd = MagicData.cooldowns(p);
        if (cd[slot] > now) {
            double sec = (cd[slot] - now) / 20.0;
            p.displayClientMessage(Component.literal(String.format("§e%s §7— перезарядка: §f%.1f с", Skills.name(el, slot), sec)), true);
            return;
        }
        cd[slot] = now + Skills.COOLDOWN[slot];
        p.displayClientMessage(Component.literal((el == 1 ? "§6" : "§b") + "✦ " + Skills.name(el, slot)), true);
        if (el == 1) FireAbilities.cast(p, slot);
        else IceAbilities.cast(p, slot);
        MagicData.sync(p, 0);
    }
}
