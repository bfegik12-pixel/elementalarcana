package com.elementalarcana.network;

import com.elementalarcana.skill.AbilityExecutor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CastPacket {
    public final int slot;

    public CastPacket(int slot) { this.slot = slot; }

    public static void encode(CastPacket m, FriendlyByteBuf b) { b.writeVarInt(m.slot); }
    public static CastPacket decode(FriendlyByteBuf b) { return new CastPacket(b.readVarInt()); }

    public static void handle(CastPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) AbilityExecutor.cast(p, m.slot);
        });
        ctx.get().setPacketHandled(true);
    }
}
