package com.elementalarcana.network;

import com.elementalarcana.client.CameraFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Тряска камеры и вспышка экрана. */
public class FxPacket {
    public final float shake;
    public final int shakeTicks, flashRgb, flashTicks;

    public FxPacket(float shake, int shakeTicks, int flashRgb, int flashTicks) {
        this.shake = shake; this.shakeTicks = shakeTicks; this.flashRgb = flashRgb; this.flashTicks = flashTicks;
    }

    public static void encode(FxPacket m, FriendlyByteBuf b) {
        b.writeFloat(m.shake); b.writeVarInt(m.shakeTicks); b.writeInt(m.flashRgb); b.writeVarInt(m.flashTicks);
    }

    public static FxPacket decode(FriendlyByteBuf b) {
        return new FxPacket(b.readFloat(), b.readVarInt(), b.readInt(), b.readVarInt());
    }

    public static void handle(FxPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CameraFx.apply(m)));
        ctx.get().setPacketHandled(true);
    }
}
