package com.elementalarcana.effect;

import com.elementalarcana.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Плотные эффекты огня на собственных частицах: языки, клубы, ядро, серпы, искры. */
public final class FireFx {
    private FireFx() {}

    public static void tongues(ServerLevel l, double x, double y, double z, int n, double dx, double dy, double dz) {
        if (n > 0) l.sendParticles(ModParticles.FIRE_TONGUE.get(), x, y, z, n, dx, dy, dz, 0);
    }

    public static void blobs(ServerLevel l, double x, double y, double z, int n, double dx, double dy, double dz) {
        if (n > 0) l.sendParticles(ModParticles.FIRE_BLOB.get(), x, y, z, n, dx, dy, dz, 0);
    }

    public static void cores(ServerLevel l, double x, double y, double z, int n, double dx, double dy, double dz) {
        if (n > 0) l.sendParticles(ModParticles.FIRE_CORE.get(), x, y, z, n, dx, dy, dz, 0);
    }

    public static void embers(ServerLevel l, double x, double y, double z, int n, double dx, double dy, double dz) {
        if (n > 0) l.sendParticles(ModParticles.FIRE_EMBER.get(), x, y, z, n, dx, dy, dz, 0);
    }

    public static void shards(ServerLevel l, double x, double y, double z, int n, double dx, double dy, double dz, double speed) {
        if (n > 0) l.sendParticles(ModParticles.FIRE_SHARD.get(), x, y, z, n, dx, dy, dz, speed);
    }

    /** Огненный взрыв во все стороны. s — масштаб. */
    public static void burst(ServerLevel l, Vec3 c, double s) {
        cores(l, c.x, c.y, c.z, 4, 0.3 * s, 0.3 * s, 0.3 * s);
        blobs(l, c.x, c.y, c.z, (int) (40 * s), 1.2 * s, 1.0 * s, 1.2 * s);
        tongues(l, c.x, c.y, c.z, (int) (50 * s), 1.0 * s, 1.2 * s, 1.0 * s);
        shards(l, c.x, c.y, c.z, (int) (30 * s), 0.3 * s, 0.3 * s, 0.3 * s, 0.4);
        embers(l, c.x, c.y, c.z, (int) (40 * s), 1.0 * s, 1.0 * s, 1.0 * s);
    }

    /** Море огня на земле (радиус r), вызывать каждый тик. */
    public static void carpet(ServerLevel l, Vec3 c, double r) {
        int n = (int) (r * r * 0.45) + 4;
        tongues(l, c.x, c.y + 0.3, c.z, n, r * 0.5, 0.2, r * 0.5);
        blobs(l, c.x, c.y + 0.35, c.z, n / 2 + 1, r * 0.5, 0.15, r * 0.5);
        embers(l, c.x, c.y + 0.8, c.z, n / 2 + 1, r * 0.5, 0.6, r * 0.5);
    }

    /** Столп пламени: радиус r, высота h, плотность k. Вызывать каждый тик. */
    public static void column(ServerLevel l, Vec3 c, double r, double h, double k) {
        tongues(l, c.x, c.y + h * 0.5, c.z, (int) (26 * k), r * 0.45, h * 0.3, r * 0.45);
        blobs(l, c.x, c.y + h * 0.45, c.z, (int) (14 * k), r * 0.4, h * 0.28, r * 0.4);
        cores(l, c.x, c.y + 1.0, c.z, 2, r * 0.2, 0.5, r * 0.2);
        shards(l, c.x, c.y + h * 0.75, c.z, (int) (4 * k), r * 0.3, h * 0.1, r * 0.3, 0.3);
        embers(l, c.x, c.y + h * 0.6, c.z, (int) (10 * k), r, h * 0.4, r, 0);
    }

    /** Огненное солнце радиуса r (белое ядро, оранжевая оболочка, языки по краю). */
    public static void sun(ServerLevel l, Vec3 c, double r, int a) {
        cores(l, c.x, c.y, c.z, 3, r * 0.18, r * 0.18, r * 0.18);
        blobs(l, c.x, c.y, c.z, (int) (22 + r * 5), r * 0.42, r * 0.42, r * 0.42);
        tongues(l, c.x, c.y - r * 0.2, c.z, (int) (8 + r * 2), r * 0.5, r * 0.5, r * 0.5);
        for (int i = 0; i < 6; i++) {
            Vec3 d = c.add(Fx.randDir().scale(r * 0.95));
            tongues(l, d.x, d.y, d.z, 2, 0.25, 0.25, 0.25);
        }
        if (a % 3 == 0) shards(l, c.x, c.y, c.z, (int) (4 + r), r * 0.3, r * 0.3, r * 0.3, 0.3);
        embers(l, c.x, c.y, c.z, 6, r * 0.6, r * 0.6, r * 0.6);
    }
}
