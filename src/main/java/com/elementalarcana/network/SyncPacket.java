package com.elementalarcana.network;

import com.elementalarcana.client.ClientData;
import com.elementalarcana.skill.Skills;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPacket {
    public final int element, points, unlocked, gain, lock;
    public final int[] cd;

    public SyncPacket(int element, int points, int unlocked, int gain, int[] cd, int lock) {
        this.element = element; this.points = points; this.unlocked = unlocked; this.gain = gain; this.cd = cd; this.lock = lock;
    }

    public static void encode(SyncPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.element); b.writeVarInt(m.points); b.writeVarInt(m.unlocked); b.writeVarInt(m.gain); b.writeVarInt(m.lock);
        for (int i = 0; i < Skills.COUNT; i++) b.writeVarInt(m.cd[i]);
    }

    public static SyncPacket decode(FriendlyByteBuf b) {
        int el = b.readVarInt(), pts = b.readVarInt(), unl = b.readVarInt(), gain = b.readVarInt(), lock = b.readVarInt();
        int[] cd = new int[Skills.COUNT];
        for (int i = 0; i < Skills.COUNT; i++) cd[i] = b.readVarInt();
        return new SyncPacket(el, pts, unl, gain, cd, lock);
    }

    public static void handle(SyncPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.apply(m)));
        ctx.get().setPacketHandled(true);
    }
}
