package com.elementalarcana.data;

import com.elementalarcana.network.Net;
import com.elementalarcana.network.SyncPacket;
import com.elementalarcana.skill.Skills;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Данные магии игрока хранятся в persistent data (переживают смерть и перезаход). */
public final class MagicData {
    private static final String ROOT = "ElementalArcana";
    private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> LOCK = new HashMap<>();

    private MagicData() {}

    private static CompoundTag tag(Player p) {
        CompoundTag pd = p.getPersistentData();
        if (!pd.contains(ROOT, Tag.TAG_COMPOUND)) pd.put(ROOT, new CompoundTag());
        return pd.getCompound(ROOT);
    }

    public static int getElement(Player p) { return tag(p).getInt("element"); }
    public static void setElement(Player p, int el) { tag(p).putInt("element", el); }
    public static int getPoints(Player p) { return tag(p).getInt("points"); }
    public static void setPoints(Player p, int v) { tag(p).putInt("points", Math.max(0, v)); }
    public static void addPoints(Player p, int v) { setPoints(p, getPoints(p) + v); }
    public static int getUnlocked(Player p) { return tag(p).getInt("unlocked"); }
    public static void setUnlocked(Player p, int v) { tag(p).putInt("unlocked", Math.max(0, Math.min(Skills.COUNT, v))); }

    public static void copy(Player from, Player to) {
        to.getPersistentData().put(ROOT, tag(from).copy());
    }

    public static long[] cooldowns(Player p) {
        return COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new long[Skills.COUNT]);
    }

    public static long lock(Player p) { return LOCK.getOrDefault(p.getUUID(), 0L); }
    public static void setLock(Player p, long until) { LOCK.put(p.getUUID(), until); }
    public static void clearCooldowns(Player p) { COOLDOWNS.remove(p.getUUID()); LOCK.remove(p.getUUID()); }
    public static void clearAll() { COOLDOWNS.clear(); LOCK.clear(); }

    public static void sync(ServerPlayer p, int gain) {
        long now = p.level().getGameTime();
        long[] cd = cooldowns(p);
        int[] rem = new int[Skills.COUNT];
        for (int i = 0; i < Skills.COUNT; i++) rem[i] = (int) Math.max(0, cd[i] - now);
        int lockRem = (int) Math.max(0, lock(p) - now);
        Net.toPlayer(p, new SyncPacket(getElement(p), getPoints(p), getUnlocked(p), gain, rem, lockRem));
    }
}
