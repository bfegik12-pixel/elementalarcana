package com.elementalarcana.skill;

import com.elementalarcana.data.MagicData;
import com.elementalarcana.item.FocusItem;
import com.elementalarcana.effect.DarkAbilities;
import com.elementalarcana.effect.FireAbilities;
import com.elementalarcana.effect.Fx;
import com.elementalarcana.effect.IceAbilities;
import com.elementalarcana.effect.NatureAbilities;
import com.elementalarcana.effect.SandAbilities;
import com.elementalarcana.effect.WaterAbilities;
import com.elementalarcana.effect.Stun;
import com.elementalarcana.effect.StormAbilities;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;

public final class AbilityExecutor {
    private AbilityExecutor() {}

    public static void cast(ServerPlayer p, int slot) {
        if (slot < 0 || slot >= Skills.COUNT || p.isSpectator() || !p.isAlive()) return;
        if (Stun.isStunned(p)) {
            p.displayClientMessage(Component.literal("§cТы оглушён!"), true);
            return;
        }
        int el = MagicData.getElement(p);
        if (el == 0) {
            p.displayClientMessage(Component.literal("§7У тебя нет магии. Найди Древнее святилище и книгу стихии."), true);
            return;
        }
        if (!FocusItem.isHolding(p, el)) {
            p.displayClientMessage(Component.literal("§cВозьми в руки §f«" + Skills.focusName(el) + "»§c, чтобы колдовать"), true);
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
        if (MagicData.lock(p) > now) {
            p.displayClientMessage(Component.literal("§7Подожди мгновение..."), true);
            return;
        }
        MagicData.setLock(p, now + Skills.ENDLAG[slot]);
        cd[slot] = now + Skills.COOLDOWN[slot];
        p.displayClientMessage(Component.literal(Skills.color(el) + "✦ " + Skills.name(el, slot)), true);
        Fx.castBurst(p, el);
        if (slot == Skills.COUNT - 1) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 35, 15));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§7" + Skills.elementName(el))));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(
                    Skills.color(el) + "§l" + Skills.name(el, slot).toUpperCase())));
        }
        if (el == 1) FireAbilities.cast(p, slot);
        else if (el == 2) IceAbilities.cast(p, slot);
        else if (el == 3) StormAbilities.cast(p, slot);
        else if (el == 4) DarkAbilities.cast(p, slot);
        else if (el == 5) SandAbilities.cast(p, slot);
        else if (el == 6) WaterAbilities.cast(p, slot);
        else NatureAbilities.cast(p, slot);
        MagicData.sync(p, 0);
    }
}
