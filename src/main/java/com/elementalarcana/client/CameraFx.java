package com.elementalarcana.client;

import com.elementalarcana.network.FxPacket;

/** Состояние тряски камеры и вспышки экрана. */
public final class CameraFx {
    public static float shakePower;
    public static int shakeTime, shakeMax;
    public static int flashRgb, flashTime, flashMax;

    private CameraFx() {}

    public static void apply(FxPacket m) {
        if (m.shake > 0 && m.shakeTicks > 0) {
            if (m.shake >= shakePower * ((float) shakeTime / Math.max(1, shakeMax)) || shakeTime <= 0) {
                shakePower = m.shake;
                shakeTime = m.shakeTicks;
                shakeMax = m.shakeTicks;
            }
        }
        if (m.flashTicks > 0) {
            flashRgb = m.flashRgb;
            flashTime = m.flashTicks;
            flashMax = m.flashTicks;
        }
    }

    public static void tick() {
        if (shakeTime > 0) shakeTime--;
        if (flashTime > 0) flashTime--;
    }
}
