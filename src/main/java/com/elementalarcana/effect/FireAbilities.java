package com.elementalarcana.effect;

import com.elementalarcana.registry.ModParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Магия Огня: Z — шар, X — волна, C — столп, V — падающее солнце, F — рывок, B — ультимейт. */
public final class FireAbilities {
    private FireAbilities() {}

    public static void cast(ServerPlayer p, int slot) {
        switch (slot) {
            case 0 -> fireball(p);
            case 1 -> flameWave(p);
            case 2 -> pillar(p);
            case 3 -> sunfall(p);
            case 4 -> dash(p);
            case 5 -> sunWrath(p);
            default -> { }
        }
    }

    private static void ringOf(ServerLevel l, Vec3 c, double r, int n) {
        Fx.ring(l, ModParticles.FIRE_BLOB.get(), c, r, n);
        Fx.ring(l, ModParticles.FIRE_TONGUE.get(), c, r * 0.9, n);
    }

    // ======================= Z: Огненный шар =======================
    private static void fireball(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 dir = p.getLookAngle();
        Vec3[] pos = {p.getEyePosition().add(dir.scale(1.5)).add(0, -0.3, 0)};
        int[] age = {0};
        Fx.sound(l, pos[0], SoundEvents.BLAZE_SHOOT, 1.6f, 0.6f);
        Fx.sound(l, pos[0], SoundEvents.FIRECHARGE_USE, 1.4f, 0.7f);
        Fx.sound(l, pos[0], SoundEvents.GHAST_SHOOT, 0.8f, 1.2f);
        Tasks.add(() -> {
            for (int s = 0; s < 2; s++) {
                Vec3 next = pos[0].add(dir.scale(0.75));
                BlockHitResult br = l.clip(new ClipContext(pos[0], next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                boolean hitE = !Fx.targets(l, p, new AABB(pos[0], next).inflate(1.3)).isEmpty();
                if (br.getType() != HitResult.Type.MISS || hitE) {
                    fireballBoom(l, p, br.getType() != HitResult.Type.MISS ? br.getLocation() : next);
                    return true;
                }
                pos[0] = next;
                Vec3 c = pos[0];
                FireFx.cores(l, c.x, c.y, c.z, 2, 0.15, 0.15, 0.15);
                FireFx.blobs(l, c.x, c.y, c.z, 8, 0.5, 0.5, 0.5);
                FireFx.tongues(l, c.x, c.y, c.z, 6, 0.5, 0.45, 0.5);
                FireFx.embers(l, c.x - dir.x * 0.8, c.y - dir.y * 0.8, c.z - dir.z * 0.8, 3, 0.3, 0.3, 0.3);
            }
            if (age[0] % 2 == 0) {
                Vec3 c = pos[0];
                FireFx.shards(l, c.x, c.y, c.z, 2, 0.4, 0.4, 0.4, 0.12);
            }
            if (++age[0] > 28) {
                fireballBoom(l, p, pos[0]);
                return true;
            }
            return false;
        });
    }

    private static void fireballBoom(ServerLevel l, ServerPlayer p, Vec3 c) {
        FireFx.burst(l, c, 1.5);
        Fx.sound(l, c, SoundEvents.GENERIC_EXPLODE, 1.8f, 0.75f);
        Fx.sound(l, c, SoundEvents.BLAZE_SHOOT, 1.2f, 0.5f);
        Fx.screen(l, c, 28, 0.5f, 8, 0, 0);
        int[] t = {0};
        Tasks.add(() -> {
            ringOf(l, c.add(0, 0.3, 0), 1.2 + t[0] * 1.0, 16);
            return ++t[0] >= 5;
        });
        for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(4.8))) {
            if (e.position().distanceTo(c) > 4.8 + e.getBbWidth()) continue;
            Fx.hurt(l, p, e, 12f);
            e.setSecondsOnFire(6);
            Fx.knock(e, c, 0.9, 0.45);
        }
        Fx.patch(l, p, Fx.ground(l, c), 3.8, 70, 2f, 1);
    }

    // ======================= X: Огненная волна =======================
    private static void flameWave(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 d0 = new Vec3(look.x, 0, look.z);
        Vec3 fd = d0.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : d0.normalize();
        Vec3 side = new Vec3(-fd.z, 0, fd.x);
        Vec3 origin = p.position().add(fd.scale(1.2));
        Fx.sound(l, origin, SoundEvents.BLAZE_SHOOT, 1.6f, 0.5f);
        Fx.sound(l, origin, SoundEvents.FIRECHARGE_USE, 1.6f, 0.6f);
        Fx.screen(l, origin, 30, 0.4f, 8, 0, 0);
        Set<UUID> hit = new HashSet<>();
        final int dur = 18;
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double d = a * 1.25;
            double width = 1.5 + a * 0.55;
            for (int row = 0; row < 3; row++) {
                double dd = d - row * 1.2;
                if (dd < 0) continue;
                int cols = (int) (width * 2 / 1.4) + 1;
                for (int i = 0; i <= cols; i++) {
                    double s = -width + i * (2 * width / Math.max(1, cols));
                    Vec3 g = Fx.ground(l, origin.add(fd.scale(dd)).add(side.scale(s)));
                    FireFx.tongues(l, g.x, g.y + 0.2, g.z, 2, 0.35, 0.15, 0.35);
                    if (row == 0) FireFx.blobs(l, g.x, g.y + 0.35, g.z, 3, 0.4, 0.2, 0.4);
                    if (i % 3 == 0) FireFx.embers(l, g.x, g.y + 0.5, g.z, 2, 0.3, 0.3, 0.3);
                }
            }
            Vec3 fr = origin.add(fd.scale(d));
            FireFx.shards(l, fr.x, fr.y + 0.8, fr.z, 4, width * 0.3, 0.3, width * 0.3, 0.2);
            for (LivingEntity e : Fx.targets(l, p, new AABB(fr, fr).inflate(width + 2, 3, width + 2))) {
                Vec3 rel = e.position().subtract(origin);
                double along = rel.dot(fd), lat = rel.dot(side);
                if (along < 0 || along > d + 1.5 || along < d - 4 || Math.abs(lat) > width + 0.8) continue;
                if (hit.add(e.getUUID())) {
                    Fx.hurt(l, p, e, 9f);
                    e.setSecondsOnFire(5);
                    e.setDeltaMovement(e.getDeltaMovement().add(fd.x * 0.8, 0.3, fd.z * 0.8));
                    e.hurtMarked = true;
                    FireFx.burst(l, e.getBoundingBox().getCenter(), 0.5);
                }
            }
            if (a % 4 == 0) Fx.sound(l, fr, SoundEvents.FIRECHARGE_USE, 1.0f, 0.6f);
            return ++t[0] >= dur;
        });
    }

    // ======================= C: Столп Пламени =======================
    private static void pillar(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = Fx.ground(l, Fx.aim(p, 24));
        final int WARN = 12, UP = 6, HOLD = 20, DOWN = 6;
        Fx.sound(l, c, SoundEvents.BLAZE_AMBIENT, 1.8f, 0.5f);
        Fx.sound(l, c, SoundEvents.LAVA_POP, 1.6f, 0.6f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            if (a < WARN) {
                double rr = 3.4 - a * 0.05;
                for (int i = 0; i < 14; i++) {
                    double ang = i * Math.PI * 2 / 14 + a * 0.2;
                    FireFx.tongues(l, c.x + Math.cos(ang) * rr, c.y + 0.2, c.z + Math.sin(ang) * rr, 1, 0.1, 0.05, 0.1);
                }
                FireFx.blobs(l, c.x, c.y + 0.3, c.z, 5, 1.4, 0.1, 1.4);
                FireFx.embers(l, c.x, c.y + 0.4, c.z, 4, 1.8, 0.3, 1.8);
                t[0]++;
                return false;
            }
            int k = a - WARN;
            if (k == 0) {
                Fx.sound(l, c, SoundEvents.GENERIC_EXPLODE, 2f, 0.7f);
                Fx.sound(l, c, SoundEvents.LAVA_POP, 2f, 0.5f);
                FireFx.burst(l, c.add(0, 1, 0), 1.8);
                Fx.screen(l, c, 40, 0.8f, 14, 0xFFB040, 3);
                for (LivingEntity e : Fx.targets(l, p, new AABB(c.x - 4.2, c.y - 1, c.z - 4.2, c.x + 4.2, c.y + 14, c.z + 4.2))) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz > 4.2 * 4.2) continue;
                    Fx.hurt(l, p, e, 16f);
                    e.setSecondsOnFire(6);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.1, 0));
                    e.hurtMarked = true;
                }
            }
            double h;
            if (k < UP) h = 14.0 * (k + 1) / UP;
            else if (k < UP + HOLD) h = 14.0;
            else h = Math.max(1.5, 14.0 * (1 - (k - UP - HOLD) / (double) DOWN));
            double r = k < UP + HOLD ? 3.0 : 3.0 * (0.4 + 0.6 * (h / 14.0));
            FireFx.column(l, c, r, h, 1.0);
            if (k % 3 == 0) Fx.ring(l, ModParticles.FIRE_BLOB.get(), c.add(0, 0.3, 0), 3.2 + (k % 12) * 0.5, 14);
            if (k % 6 == 3) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(3.4, 8, 3.4))) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz > 3.4 * 3.4) continue;
                    Fx.hurt(l, p, e, 4f);
                    e.setSecondsOnFire(4);
                }
            }
            if (k % 8 == 0) Fx.screen(l, c, 30, 0.4f, 6, 0, 0);
            return ++t[0] >= WARN + UP + HOLD + DOWN;
        });
    }

    // ======================= V: Падающее Солнце =======================
    private static void spike(ServerLevel l, Vec3 g) {
        FireFx.tongues(l, g.x, g.y + 2.5, g.z, 16, 0.3, 2.0, 0.3);
        FireFx.shards(l, g.x, g.y + 2.0, g.z, 2, 0.2, 0.5, 0.2, 0.25);
        FireFx.cores(l, g.x, g.y + 0.8, g.z, 1, 0.2, 0.3, 0.2);
    }

    private static void sunfall(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = Fx.ground(l, Fx.aim(p, 30));
        final int FORM = 26, FALL = 10, FIELD = 100;
        final double TOP = 24, R = 4.2;
        Fx.sound(l, c, SoundEvents.ENDER_DRAGON_GROWL, 1.2f, 0.7f);
        Fx.sound(l, p.position(), SoundEvents.BLAZE_SHOOT, 1.3f, 0.4f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            if (a < FORM) {
                double g = (a + 1) / (double) FORM;
                FireFx.sun(l, c.add(0, TOP, 0), R * g, a);
                if (a % 2 == 0) {
                    for (int i = 0; i < 18; i++) {
                        double ang = i * Math.PI * 2 / 18 + a * 0.1;
                        FireFx.tongues(l, c.x + Math.cos(ang) * 9, c.y + 0.2, c.z + Math.sin(ang) * 9, 1, 0.15, 0.05, 0.15);
                    }
                }
                FireFx.embers(l, c.x, c.y + 0.5, c.z, 8, 4, 0.5, 4);
            } else if (a < FORM + FALL) {
                double f = (a - FORM + 1) / (double) FALL;
                Vec3 sp = c.add(0, TOP * (1 - f * f) + 2.0, 0);
                FireFx.sun(l, sp, R, a);
                FireFx.tongues(l, sp.x, sp.y + 3, sp.z, 14, 1.2, 3.0, 1.2);
            } else if (a == FORM + FALL) {
                Vec3 ic = c.add(0, 1.5, 0);
                Fx.sound(l, c, SoundEvents.GENERIC_EXPLODE, 4f, 0.5f);
                Fx.sound(l, c, SoundEvents.BLAZE_SHOOT, 2f, 0.4f);
                FireFx.burst(l, ic, 3.0);
                FireFx.column(l, c, 4, 18, 1.6);
                Fx.screen(l, c, 64, 1.4f, 30, 0xFFB040, 10);
                Tasks.add(Fx.shock(l, p, c, 12, 8, 20f, 1.4, 0.7, e -> e.setSecondsOnFire(8)));
                int[] rr = {0};
                Tasks.add(() -> {
                    ringOf(l, c.add(0, 0.4, 0), 1.6 * (rr[0] + 1), 28);
                    return ++rr[0] >= 8;
                });
            } else {
                int k = a - (FORM + FALL);
                if (k > FIELD) return true;
                FireFx.carpet(l, c, 9);
                if (k % 6 == 0) {
                    for (int i = 0; i < 4; i++) {
                        double ang = Fx.R.nextDouble() * Math.PI * 2, rr = Math.sqrt(Fx.R.nextDouble()) * 8.5;
                        spike(l, Fx.ground(l, c.add(Math.cos(ang) * rr, 0, Math.sin(ang) * rr)));
                    }
                }
                if (k % 10 == 5) {
                    for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(9, 3, 9))) {
                        double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                        if (dx * dx + dz * dz > 81) continue;
                        Fx.hurt(l, p, e, 3f);
                        e.setSecondsOnFire(3);
                    }
                }
            }
            t[0]++;
            return false;
        });
    }

    // ======================= F: Пламенный рывок =======================
    private static void dash(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Fx.sound(l, p.position(), SoundEvents.BLAZE_SHOOT, 1.5f, 0.5f);
        Fx.sound(l, p.position(), SoundEvents.FIRECHARGE_USE, 1.4f, 0.7f);
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, false, false, true));
        FireFx.burst(l, p.position().add(0, 0.6, 0), 0.8);
        Fx.dash(p, 1.9, 12, 9f, e -> e.setSecondsOnFire(6), (lv, pl, dir, age) -> {
            Vec3 c = pl.position().add(0, 1.0, 0);
            FireFx.tongues(lv, c.x, c.y, c.z, 14, 0.5, 0.8, 0.5);
            FireFx.blobs(lv, c.x, c.y, c.z, 10, 0.45, 0.7, 0.45);
            FireFx.cores(lv, c.x, c.y, c.z, 2, 0.2, 0.4, 0.2);
            Vec3 back = c.subtract(dir.scale(1.6));
            FireFx.shards(lv, back.x, back.y, back.z, 4, 0.3, 0.4, 0.3, 0.15);
            FireFx.embers(lv, back.x, back.y, back.z, 6, 0.4, 0.5, 0.4);
            if (age % 2 == 0) Fx.patch(lv, pl, pl.position(), 1.8, 40, 2f, 1);
        }, () -> {
            Vec3 c = p.position().add(0, 1, 0);
            FireFx.burst(l, c, 1.2);
            Fx.sound(l, c, SoundEvents.GENERIC_EXPLODE, 1.0f, 1.2f);
        });
    }

    // ======================= B: Гнев Солнца (УЛЬТИМЕЙТ) =======================
    private static void columnStrike(ServerLevel l, ServerPlayer p, Vec3 base) {
        double ang = Fx.R.nextDouble() * Math.PI * 2, d = 3 + Math.sqrt(Fx.R.nextDouble()) * 14;
        Vec3 g = Fx.ground(l, base.add(Math.cos(ang) * d, 0, Math.sin(ang) * d));
        int[] a = {0};
        Tasks.add(() -> {
            if (a[0] < 8) {
                for (int i = 0; i < 8; i++) {
                    double an = i * Math.PI / 4 + a[0] * 0.3;
                    FireFx.tongues(l, g.x + Math.cos(an) * 2.6, g.y + 0.2, g.z + Math.sin(an) * 2.6, 1, 0.1, 0.05, 0.1);
                }
                FireFx.blobs(l, g.x, g.y + 0.3, g.z, 3, 1.0, 0.1, 1.0);
                a[0]++;
                return false;
            }
            int k = a[0] - 8;
            if (k == 0) {
                Fx.sound(l, g, SoundEvents.GENERIC_EXPLODE, 1.3f, 0.8f);
                FireFx.burst(l, g.add(0, 1, 0), 1.0);
                for (LivingEntity e : Fx.targets(l, p, new AABB(g, g).inflate(3.2, 8, 3.2))) {
                    double dx = e.getX() - g.x, dz = e.getZ() - g.z;
                    if (dx * dx + dz * dz > 3.2 * 3.2) continue;
                    Fx.hurt(l, p, e, 15f);
                    e.setSecondsOnFire(5);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.9, 0));
                    e.hurtMarked = true;
                }
            }
            FireFx.column(l, g, 2.0, 9.0, 0.8);
            a[0]++;
            return k >= 10;
        });
    }

    private static void sunWrath(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 base = p.position();
        Vec3 sun = base.add(0, 18, 0);
        final int CHARGE = 60, END = CHARGE + 150, COLLAPSE = END + 14;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, COLLAPSE + 60, 3, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, COLLAPSE + 60, 0, false, false, true));
        Fx.sound(l, base, SoundEvents.WITHER_SPAWN, 1.5f, 0.6f);
        Fx.sound(l, base, SoundEvents.ENDER_DRAGON_GROWL, 1.5f, 0.5f);
        Fx.sound(l, base, SoundEvents.BEACON_ACTIVATE, 2.0f, 0.5f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double radius;
            if (a < CHARGE) radius = 0.8 + 6.0 * Math.pow(a / (double) CHARGE, 0.7);
            else if (a < END) radius = 6.8 + Math.sin(a * 0.4) * 0.4;
            else radius = Math.max(0.6, 6.8 * (1 - (a - END) / (double) (COLLAPSE - END)));
            FireFx.sun(l, sun, radius, a);
            if (a % 2 == 0) FireFx.carpet(l, base, Math.min(18.0, 3 + a * 0.2));
            if (a % 8 == 0 && a < END) Fx.screen(l, base, 40, a < CHARGE ? 0.2f + 0.5f * a / CHARGE : 0.7f, 12, 0, 0);
            if (a == CHARGE) {
                Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.5f);
                Fx.screen(l, base, 50, 1.0f, 20, 0xFFAA33, 10);
            }
            if (a >= CHARGE && a < END) {
                if (a % 4 == 0) columnStrike(l, p, base);
                if (a % 12 == 0) Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.6f + Fx.R.nextFloat() * 0.3f);
                if (a % 20 == 10) {
                    for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(18, 8, 18))) {
                        double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                        if (dx * dx + dz * dz > 18 * 18) continue;
                        Fx.hurt(l, p, e, 4f);
                        e.setSecondsOnFire(3);
                    }
                }
            }
            if (a == COLLAPSE) {
                detonate(l, p, base, sun);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    private static void detonate(ServerLevel l, ServerPlayer p, Vec3 base, Vec3 sun) {
        Fx.sound(l, base, SoundEvents.GENERIC_EXPLODE, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.ENDER_DRAGON_GROWL, 2f, 0.6f);
        Fx.screen(l, base, 64, 1.6f, 40, 0xFFCC66, 14);
        FireFx.burst(l, base.add(0, 2, 0), 5.0);
        FireFx.burst(l, sun, 4.0);
        Tasks.add(Fx.shock(l, p, base, 28, 10, 30f, 2.2, 0.9, e -> e.setSecondsOnFire(10)));
        int[] t = {0};
        Tasks.add(() -> {
            FireFx.column(l, base, 6.0, 34, 1.4);
            if (t[0] % 2 == 0) FireFx.carpet(l, base, 18);
            if (t[0] < 10) {
                Fx.ring(l, ModParticles.FIRE_BLOB.get(), base.add(0, 0.4, 0), 2.8 * (t[0] + 1), Math.min(100, 30 + t[0] * 10));
                Fx.ring(l, ParticleTypes.FLAME, base.add(0, 0.6, 0), 2.6 * (t[0] + 1), Math.min(100, 30 + t[0] * 10));
            }
            return ++t[0] >= 24;
        });
    }
}
