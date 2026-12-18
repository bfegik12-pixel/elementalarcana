package com.elementalarcana.client;

import com.elementalarcana.network.SyncPacket;
import com.elementalarcana.skill.Skills;

/** Синхронизированные с сервером данные игрока (клиентская копия). */
public final class ClientData {
    public static int element, points, unlocked, gain, gainTimer;
    public static int tick;
    public static int lockEnd, lockTotal = 1;
    public static final int[] cdEnd = new int[Skills.COUNT];

    private ClientData() {}

    public static void apply(SyncPacket m) {
        element = m.element;
        points = m.points;
        unlocked = m.unlocked;
        if (m.gain > 0) {
            gain = m.gain;
            gainTimer = 50;
        }
        for (int i = 0; i < Skills.COUNT; i++) cdEnd[i] = tick + m.cd[i];
        lockEnd = tick + m.lock;
        if (m.lock > 0) lockTotal = m.lock;
    }

    public static void reset() {
        element = 0; points = 0; unlocked = 0; gain = 0; gainTimer = 0;
        for (int i = 0; i < Skills.COUNT; i++) cdEnd[i] = 0;
        lockEnd = 0;
    }
}
