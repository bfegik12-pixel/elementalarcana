package com.elementalarcana.network;

import com.elementalarcana.data.MagicData;
import com.elementalarcana.effect.Fx;
import com.elementalarcana.skill.Skills;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class UnlockPacket {
    public final int index;

    public UnlockPacket(int index) { this.index = index; }

    public static void encode(UnlockPacket m, FriendlyByteBuf b) { b.writeVarInt(m.index); }
    public static UnlockPacket decode(FriendlyByteBuf b) { return new UnlockPacket(b.readVarInt()); }

    public static void handle(UnlockPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null) return;
            int el = MagicData.getElement(p);
            int idx = m.index;
            if (el == 0 || idx < 0 || idx >= Skills.COUNT || idx != MagicData.getUnlocked(p)) return;
            int cost = Skills.COST[idx];
            if (MagicData.getPoints(p) < cost) {
                p.displayClientMessage(Component.literal("§cНедостаточно эссенции: нужно " + cost), true);
                return;
            }
            MagicData.setPoints(p, MagicData.getPoints(p) - cost);
            MagicData.setUnlocked(p, idx + 1);
            Fx.unlockFx(p, el, idx == Skills.COUNT - 1);
            p.displayClientMessage(Component.literal("§6Открыта способность: §f" + Skills.name(el, idx)
                    + " §7[" + Skills.KEYS[idx] + "]"), true);
            MagicData.sync(p, 0);
        });
        ctx.get().setPacketHandled(true);
    }
}
