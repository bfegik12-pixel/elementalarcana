package com.elementalarcana.effect;

import com.elementalarcana.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class FireFx {

    public static void ignite(ServerLevel l, LivingEntity target, float scale) {
        Vec3 c = target.position();
        double h = target.getBbHeight();
        double r = target.getBbWidth() * 0.6 * scale;
        embers(l, c.x, c.y + h * 0.5, c.z, (int) (14 * scale), r, h * 0.4, r);
        tongues(l, c.x, c.y + h * 0.2, c.z, (int) (8 * scale), r * 0.8, 0.15, r * 0.8);
    }

    public static void burnTick(ServerLevel l, LivingEntity target) {
        Vec3 c = target.position();
        double h = target.getBbHeight();
        double r = target.getBbWidth() * 0.5;
        embers(l, c.x, c.y + h * 0.5, c.z, 3, r, h * 0.3, r);
    }

    public static void burst(ServerLevel l, Vec3 pos, double power) {
        double r = 0.6 * power;
        cores(l, pos.x, pos.y, pos.z, 1, 0, 0, 0);
        embers(l, pos.x, pos.y, pos.z, (int) (24 * power), r, r, r);
        tongues(l, pos.x, pos.y, pos.z, (int) (12 * power), r * 0.8, 0.2, r * 0.8);
        blobs(l, pos.x, pos.y, pos.z, (int) (8 * power), r * 0.6, r * 0.6, r * 0.6);
        shards(l, pos.x, pos.y, pos.z, (int) (10 * power), r, r, r, 0.12);
    }

    public static void trail(ServerLevel l, Vec3 pos, float scale) {
        double r = 0.25 * scale;
        embers(l, pos.x, pos.y, pos.z, (int) (4 * scale), r, r, r);
        blobs(l, pos.x, pos.y, pos.z, 1, r * 0.5, r * 0.5, r * 0.5);
    }

    public static void ring(ServerLevel l, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double a = (Math.PI * 2 * i) / count;
            double x = center.x + Math.cos(a) * radius;
            double z = center.z + Math.sin(a) * radius;
            tongues(l, x, center.y + 0.1, z, 1, 0.15, 0.1, 0.15);
            embers(l, x, center.y + 0.2, z, 2, 0.2, 0.2, 0.2);
        }
    }

    public static void aura(ServerLevel l, LivingEntity target, float k) {
        Vec3 c = target.position();
        double h = target.getBbHeight();
        double r = target.getBbWidth() * 0.7 * k;
        embers(l, c.x, c.y + h * 0.6, c.z, (int) (10 * k), r, h * 0.4, r);
    }

    public static void column(ServerLevel l, Vec3 base, double radius, double height, double density) {
        int steps = Math.max(4, (int) (height * 2 * density));
        for (int i = 0; i < steps; i++) {
            double y = base.y + (height * i) / steps;
            double a = i * 0.9;
            double x = base.x + Math.cos(a) * radius * 0.5;
            double z = base.z + Math.sin(a) * radius * 0.5;
            tongues(l, x, y, z, 2, radius * 0.4, 0.2, radius * 0.4);
            if (i % 2 == 0) blobs(l, base.x, y, base.z, 2, radius * 0.5, 0.2, radius * 0.5);
            embers(l, base.x, y, base.z, 2, radius * 0.6, 0.2, radius * 0.6);
        }
    }

    public static void sun(ServerLevel l, Vec3 center, double radius, int tick) {
        cores(l, center.x, center.y, center.z, 2, radius * 0.2, radius * 0.2, radius * 0.2);
        blobs(l, center.x, center.y, center.z, 6, radius * 0.45, radius * 0.45, radius * 0.45);
        tongues(l, center.x, center.y, center.z, 6, radius * 0.55, radius * 0.55, radius * 0.55);
        if (tick % 2 == 0) {
            embers(l, center.x, center.y, center.z, 5, radius * 0.7, radius * 0.7, radius * 0.7);
        }
    }

    public static void carpet(ServerLevel l, Vec3 center, double radius) {
        int count = (int) (radius * 3);
        for (int i = 0; i < count; i++) {
            double a = (Math.PI * 2 * i) / count;
            double r = radius * (0.3 + 0.7 * ((i % 5) / 4.0));
            double x = center.x + Math.cos(a) * r;
            double z = center.z + Math.sin(a) * r;
            tongues(l, x, center.y + 0.15, z, 1, 0.25, 0.08, 0.25);
            if (i % 3 == 0) embers(l, x, center.y + 0.25, z, 1, 0.3, 0.15, 0.3);
        }
    }

    public static void cores(ServerLevel l, double x, double y, double z, int count, double dx, double dy, double dz) {
        l.sendParticles((ParticleOptions) ModParticles.FIRE_CORE.get(), x, y, z, count, dx, dy, dz, 0.01);
    }

    public static void blobs(ServerLevel l, double x, double y, double z, int count, double dx, double dy, double dz) {
        l.sendParticles((ParticleOptions) ModParticles.FIRE_BLOB.get(), x, y, z, count, dx, dy, dz, 0.02);
    }

    public static void embers(ServerLevel l, double x, double y, double z, int count, double dx, double dy, double dz) {
        l.sendParticles((ParticleOptions) ModParticles.FIRE_EMBER.get(), x, y, z, count, dx, dy, dz, 0.03);
    }

    public static void tongues(ServerLevel l, double x, double y, double z, int count, double dx, double dy, double dz) {
        l.sendParticles((ParticleOptions) ModParticles.FIRE_TONGUE.get(), x, y, z, count, dx, dy, dz, 0.02);
    }

    public static void shards(ServerLevel l, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        l.sendParticles((ParticleOptions) ModParticles.FIRE_SHARD.get(), x, y, z, count, dx, dy, dz, speed);
    }
}
