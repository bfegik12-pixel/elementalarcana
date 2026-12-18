package com.elementalarcana.effect;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Магия Воды: Z — пузырь, X — приливная волна, C — морской змей, V — сфера пучины, F — гребень волны, B — цунами. */
public final class WaterAbilities {
    private static final DustParticleOptions WATER = Fx.dust(0.25f, 0.6f, 1f, 1.5f);
    private static final DustParticleOptions DEEP = Fx.dust(0.08f, 0.3f, 0.8f, 1.8f);
    private static final DustParticleOptions FOAM = Fx.dust(0.9f, 0.97f, 1f, 1.2f);
    private static final DustParticleOptions AQUA = Fx.dust(0.3f, 0.95f, 0.95f, 1.2f);

    private WaterAbilities() {}

    public static void cast(ServerPlayer p, int slot) {
        switch (slot) {
            case 0 -> bubbleShot(p);
            case 1 -> tidalWave(p);
            case 2 -> serpent(p);
            case 3 -> abyss(p);
            case 4 -> surf(p);
            case 5 -> tsunami(p);
            default -> { }
        }
    }

    private static void wet(LivingEntity e, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amp, false, true, true));
    }

    private static void splashBurst(ServerLevel l, Vec3 c, int n, double spread) {
        Fx.part(l, ParticleTypes.SPLASH, c, n, spread, spread * 0.6, spread, 0.3);
        Fx.part(l, ParticleTypes.BUBBLE_POP, c, n / 3, spread, spread, spread, 0);
        Fx.part(l, WATER, c, n / 3, spread, spread * 0.6, spread, 0);
        Fx.part(l, FOAM, c, n / 4, spread, spread * 0.6, spread, 0);
    }

    // ======================= Z: Пузырь Узника =======================
    private static void popBubble(ServerLevel l, ServerPlayer p, Vec3 c, double radius, float dmg) {
        Fx.sound(l, c, SoundEvents.GENERIC_SPLASH, 1.6f, 1.2f);
        splashBurst(l, c, 90, 0.6);
        int[] t = {0};
        Tasks.add(() -> {
            Fx.ring(l, FOAM, c.add(0, 0.2, 0), 0.8 + t[0] * (radius / 4.0), 36);
            return ++t[0] >= 4;
        });
        for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(radius))) {
            if (e.position().distanceTo(c) > radius + e.getBbWidth()) continue;
            Fx.hurt(l, p, e, dmg);
            wet(e, 50, 1);
            Fx.knock(e, c, 0.7, 0.3);
        }
    }

    private static void trap(ServerLevel l, ServerPlayer p, LivingEntity e) {
        final int dur = 56;
        double r = Math.max(e.getBbWidth(), e.getBbHeight()) * 0.65 + 0.6;
        Fx.sound(l, e.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4f, 1.5f);
        e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, dur, 0, false, false, false));
        int[] t = {0};
        Tasks.add(() -> {
            if (!e.isAlive()) return true;
            int a = t[0];
            Vec3 c = e.getBoundingBox().getCenter();
            Fx.sphere(l, a % 2 == 0 ? WATER : FOAM, c, r, 26, a * 0.3);
            Fx.part(l, ParticleTypes.BUBBLE_POP, c, 2, r * 0.5, r * 0.5, r * 0.5, 0);
            Fx.part(l, ParticleTypes.SPLASH, c.add(0, -r, 0), 2, r * 0.4, 0.1, r * 0.4, 0.05);
            Vec3 m = e.getDeltaMovement();
            e.setDeltaMovement(m.x * 0.2, m.y, m.z * 0.2);
            e.hurtMarked = true;
            wet(e, 8, 6);
            if (e instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
            if (a % 16 == 8) Fx.hurt(l, p, e, 2f);
            if (++t[0] >= dur) {
                e.removeEffect(MobEffects.LEVITATION);
                e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, false));
                popBubble(l, p, c, 3.2, 8f);
                return true;
            }
            return false;
        });
    }

    private static void bubbleShot(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 dir = p.getLookAngle();
        Vec3[] pos = {p.getEyePosition().add(dir.scale(1.0)).add(0, -0.3, 0)};
        int[] age = {0};
        Fx.sound(l, pos[0], SoundEvents.PLAYER_SPLASH, 1.4f, 1.3f);
        Fx.sound(l, pos[0], SoundEvents.DOLPHIN_JUMP, 1.2f, 1.2f);
        Tasks.add(() -> {
            for (int s = 0; s < 2; s++) {
                Vec3 next = pos[0].add(dir.scale(0.8));
                BlockHitResult br = l.clip(new ClipContext(pos[0], next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                List<LivingEntity> hits = Fx.targets(l, p, new AABB(pos[0], next).inflate(0.9));
                if (!hits.isEmpty()) {
                    trap(l, p, hits.get(0));
                    return true;
                }
                if (br.getType() != HitResult.Type.MISS) {
                    popBubble(l, p, br.getLocation(), 2.6, 5f);
                    return true;
                }
                pos[0] = next;
                Vec3 c = pos[0];
                Fx.sphere(l, FOAM, c, 0.75, 12, age[0] * 0.5);
                Fx.sphere(l, WATER, c, 0.55, 8, -age[0] * 0.4);
                Fx.part(l, ParticleTypes.SPLASH, c.subtract(dir.scale(0.6)), 3, 0.2, 0.2, 0.2, 0.05);
                Fx.part(l, ParticleTypes.BUBBLE_POP, c, 1, 0.3, 0.3, 0.3, 0);
            }
            if (++age[0] > 22) {
                popBubble(l, p, pos[0], 2.6, 5f);
                return true;
            }
            return false;
        });
    }

    // ======================= X: Приливная волна =======================
    private static void tidalWave(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 d0 = new Vec3(look.x, 0, look.z);
        Vec3 fd = d0.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : d0.normalize();
        Vec3 side = new Vec3(-fd.z, 0, fd.x);
        Vec3 start = p.position().add(fd.scale(2));
        Fx.sound(l, start, SoundEvents.GENERIC_SPLASH, 2f, 0.6f);
        Fx.sound(l, start, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, 0.6f);
        Fx.screen(l, start, 30, 0.4f, 10, 0, 0);
        Set<UUID> hit = new HashSet<>();
        final int dur = 22;
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            Vec3 c = start.add(fd.scale(a * 1.1));
            for (int i = -9; i <= 9; i++) {
                double sd = i * 0.5;
                Vec3 g = Fx.ground(l, c.add(side.scale(sd)));
                double hgt = 3.6 * (1 - 0.35 * (sd / 4.5) * (sd / 4.5));
                for (int j = 0; j <= 8; j++) {
                    double tt = j / 8.0;
                    Vec3 pt = g.add(0, tt * hgt, 0).add(fd.scale(0.9 * tt * tt * tt));
                    Fx.dot(l, j >= 7 ? FOAM : (j % 2 == 0 ? WATER : DEEP), pt);
                }
            }
            Fx.part(l, ParticleTypes.SPLASH, c.add(0, 3, 0), 14, 4.5, 0.8, 0.5, 0.2);
            if (a % 4 == 0) Fx.sound(l, c, SoundEvents.GENERIC_SPLASH, 1.0f, 0.7f);
            for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(5.5, 3.5, 5.5))) {
                Vec3 rel = e.position().subtract(c);
                double along = rel.dot(fd), lat = rel.dot(side);
                if (Math.abs(lat) > 5 || Math.abs(along) > 1.8) continue;
                if (hit.add(e.getUUID())) {
                    Fx.hurt(l, p, e, 7f);
                    wet(e, 60, 2);
                    Fx.part(l, ParticleTypes.SPLASH, e.getBoundingBox().getCenter(), 20, 0.4, 0.5, 0.4, 0.3);
                }
                e.setDeltaMovement(fd.x * 1.1, 0.25, fd.z * 1.1);
                e.hurtMarked = true;
                e.fallDistance = 0;
            }
            if (++t[0] >= dur) {
                splashBurst(l, c.add(0, 1.5, 0), 150, 3.0);
                Fx.sound(l, c, SoundEvents.GENERIC_SPLASH, 2f, 0.5f);
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(5.5, 3.5, 5.5))) {
                    if (hit.contains(e.getUUID())) {
                        e.setDeltaMovement(fd.x * 1.0, 0.6, fd.z * 1.0);
                        e.hurtMarked = true;
                    }
                }
                return true;
            }
            return false;
        });
    }

    // ======================= C: Морской змей =======================
    private static void serpent(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, Mth.clamp(look.y, -0.25, 0.35), look.z).normalize();
        Vec3 origin = p.getEyePosition().add(0, -0.6, 0).add(dir.scale(1.2));
        Vec3[] bs = Fx.basis(dir);
        List<Vec3> hist = new ArrayList<>();
        Set<UUID> hit = new HashSet<>();
        Fx.sound(l, origin, SoundEvents.DOLPHIN_JUMP, 1.6f, 0.6f);
        Fx.sound(l, origin, SoundEvents.GUARDIAN_ATTACK, 1.0f, 0.8f);
        Fx.sound(l, origin, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, 0.7f);
        final int dur = 34;
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            Vec3 head = origin.add(dir.scale(a * 1.15))
                    .add(bs[0].scale(Math.sin(a * 0.55) * 1.8))
                    .add(bs[1].scale(Math.cos(a * 0.4) * 0.7));
            if (!hist.isEmpty()) {
                BlockHitResult br = l.clip(new ClipContext(hist.get(hist.size() - 1), head, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                if (br.getType() != HitResult.Type.MISS) {
                    splashBurst(l, br.getLocation(), 120, 1.2);
                    return true;
                }
            }
            hist.add(head);
            Fx.sphere(l, DEEP, head, 0.7, 10, a * 0.4);
            Fx.dot(l, ParticleTypes.END_ROD, head.add(bs[0].scale(0.3)).add(dir.scale(0.45)).add(bs[1].scale(0.2)));
            Fx.dot(l, ParticleTypes.END_ROD, head.add(bs[0].scale(-0.3)).add(dir.scale(0.45)).add(bs[1].scale(0.2)));
            for (int k = 1; k <= 16; k++) {
                int idx = hist.size() - 1 - k * 2;
                if (idx < 0) break;
                Vec3 c = hist.get(idx);
                double r = 0.65 * (1 - k / 20.0) + 0.1;
                for (int q = 0; q < 6; q++) {
                    double ang = q * Math.PI / 3 + k * 0.7;
                    Vec3 off = bs[0].scale(Math.cos(ang) * r).add(bs[1].scale(Math.sin(ang) * r));
                    Fx.dot(l, (q + k) % 3 == 0 ? FOAM : (k % 2 == 0 ? WATER : DEEP), c.add(off));
                }
                if (k % 3 == 0) Fx.dot(l, AQUA, c.add(bs[1].scale(r + 0.45)));
            }
            Fx.part(l, ParticleTypes.SPLASH, head, 6, 0.4, 0.3, 0.4, 0.1);
            for (LivingEntity e : Fx.targets(l, p, new AABB(head, head).inflate(1.9))) {
                if (hit.add(e.getUUID())) {
                    Fx.hurt(l, p, e, 10f);
                    e.setDeltaMovement(e.getDeltaMovement().add(dir.x * 0.7, 0.55, dir.z * 0.7));
                    e.hurtMarked = true;
                    wet(e, 50, 1);
                    Fx.sound(l, head, SoundEvents.GENERIC_SPLASH, 1.0f, 1.2f);
                }
            }
            if (++t[0] >= dur) {
                splashBurst(l, head, 120, 1.2);
                return true;
            }
            return false;
        });
    }

    // ======================= V: Сфера Пучины =======================
    private static void abyss(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = Fx.ground(l, Fx.aim(p, 22)).add(0, 4.5, 0);
        final double R = 6;
        final int dur = 90;
        Fx.sound(l, c, SoundEvents.PLAYER_SPLASH, 2f, 0.6f);
        Fx.sound(l, c, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 2f, 0.6f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 10.0);
            Fx.sphere(l, WATER, c, R * grow, 50, a * 0.1);
            Fx.sphere(l, DEEP, c, R * grow * 0.93, 24, -a * 0.07);
            Fx.ring(l, FOAM, c, R * grow, 40);
            for (int arm = 0; arm < 3; arm++) {
                for (int k = 0; k < 9; k++) {
                    double u = ((a * 0.05) + k / 9.0) % 1.0;
                    double ang = arm * 2.094 + u * 6 + a * 0.15;
                    double rr = R * 0.8 * Math.sin(u * Math.PI);
                    Fx.dot(l, k % 2 == 0 ? AQUA : WATER, c.add(Math.cos(ang) * rr, (u - 0.5) * R * 1.6, Math.sin(ang) * rr));
                }
            }
            Fx.part(l, ParticleTypes.BUBBLE_POP, c, 4, R * 0.5, R * 0.5, R * 0.5, 0);
            Fx.part(l, ParticleTypes.DOLPHIN, c, 2, R * 0.5, R * 0.5, R * 0.5, 0.1);
            for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(R))) {
                Vec3 to = c.subtract(e.getBoundingBox().getCenter());
                double d = to.length();
                if (d > R) continue;
                Vec3 tan = new Vec3(-to.z, 0, to.x);
                tan = tan.lengthSqr() > 1.0E-4 ? tan.normalize().scale(0.1) : Vec3.ZERO;
                Vec3 pull = d > 0.5 ? to.normalize().scale(0.06) : Vec3.ZERO;
                e.setDeltaMovement(e.getDeltaMovement().scale(0.7).add(pull).add(tan));
                e.hurtMarked = true;
                e.fallDistance = 0;
                wet(e, 10, 1);
                if (a % 20 == 10) Fx.hurt(l, p, e, 3f);
            }
            if (a % 15 == 0) Fx.sound(l, c, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 1.5f, 0.7f);
            if (a == dur - 1) {
                Fx.sound(l, c, SoundEvents.GENERIC_SPLASH, 3f, 0.5f);
                Fx.sound(l, c, SoundEvents.GENERIC_EXPLODE, 1.2f, 1.2f);
                splashBurst(l, c, 300, R * 0.5);
                Fx.screen(l, c, 30, 0.6f, 10, 0x6FC8FF, 4);
                Tasks.add(Fx.shock(l, p, c, 9, 8, 9f, 1.4, 0.4, e -> wet(e, 60, 2)));
                int[] rr = {0};
                Tasks.add(() -> {
                    Fx.ring(l, WATER, c, 1.2 * (rr[0] + 1), 50);
                    Fx.ring(l, FOAM, c, 1.1 * (rr[0] + 1), 40);
                    return ++rr[0] >= 8;
                });
            }
            return ++t[0] >= dur;
        });
    }

    // ======================= F: Гребень Волны =======================
    private static void surf(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0.12, look.z).normalize();
        Vec3 h0 = new Vec3(dir.x, 0, dir.z);
        Vec3 hd = h0.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : h0.normalize();
        Vec3 side = new Vec3(-hd.z, 0, hd.x);
        p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 80, 0, false, false, true));
        Fx.sound(l, p.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, 0.8f);
        Fx.sound(l, p.position(), SoundEvents.DOLPHIN_JUMP, 1.4f, 1.0f);
        List<LivingEntity> carried = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        final int ticks = 16;
        int[] t = {0};
        Tasks.add(() -> {
            if (!p.isAlive() || p.isRemoved()) return true;
            int a = t[0];
            double sp = 1.7 * (1 - 0.3 * a / (double) ticks);
            p.setDeltaMovement(dir.scale(sp));
            p.hurtMarked = true;
            p.fallDistance = 0;
            Vec3 pos = p.position();
            for (int i = -6; i <= 6; i++) {
                double s = i * 0.28;
                Vec3 base = pos.add(hd.scale(1.1 + Math.abs(s) * 0.4)).add(side.scale(s));
                double h = 1.9 - Math.abs(i) * 0.18;
                for (int j = 0; j <= 4; j++) {
                    double tt = j / 4.0;
                    Fx.dot(l, j == 4 ? FOAM : (j % 2 == 0 ? WATER : DEEP), base.add(0, tt * h, 0).add(hd.scale(0.5 * tt * tt)));
                }
            }
            for (int i = -4; i <= 4; i++) Fx.dot(l, FOAM, pos.add(hd.scale(i * 0.35)).add(0, 0.1, 0));
            Fx.part(l, ParticleTypes.SPLASH, pos.subtract(hd.scale(1.2)).add(0, 0.4, 0), 10, 0.5, 0.2, 0.5, 0.15);
            Fx.part(l, ParticleTypes.DOLPHIN, pos.subtract(hd.scale(0.8)).add(0, 0.5, 0), 2, 0.4, 0.3, 0.4, 0.05);
            for (LivingEntity e : Fx.targets(l, p, p.getBoundingBox().inflate(2.0))) {
                if (seen.add(e.getUUID())) {
                    carried.add(e);
                    Fx.hurt(l, p, e, 6f);
                    Fx.sound(l, e.position(), SoundEvents.GENERIC_SPLASH, 1.0f, 1.2f);
                }
            }
            for (LivingEntity e : carried) {
                if (!e.isAlive()) continue;
                e.setDeltaMovement(dir.scale(sp * 0.95).add(0, 0.12, 0));
                e.hurtMarked = true;
                e.fallDistance = 0;
            }
            if (++t[0] >= ticks) {
                for (LivingEntity e : carried) {
                    if (!e.isAlive()) continue;
                    e.setDeltaMovement(hd.x * 1.2, 0.55, hd.z * 1.2);
                    e.hurtMarked = true;
                    wet(e, 50, 1);
                    Fx.part(l, ParticleTypes.SPLASH, e.getBoundingBox().getCenter(), 20, 0.4, 0.5, 0.4, 0.3);
                }
                p.setDeltaMovement(dir.scale(0.4));
                p.hurtMarked = true;
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false, false));
                splashBurst(l, p.position().add(0, 1, 0), 100, 1.5);
                return true;
            }
            return false;
        });
    }

    // ======================= B: Цунами (УЛЬТИМЕЙТ) =======================
    private static void tsunami(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 base = p.position();
        final double R = 24;
        final int RISE = 40, WAVE = 30, BACK = 50, END = RISE + WAVE + BACK;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, END + 60, 3, false, false, true));
        Fx.sound(l, base, SoundEvents.PLAYER_SPLASH, 2f, 0.5f);
        Fx.sound(l, base, SoundEvents.BEACON_ACTIVATE, 2f, 1.2f);
        Fx.sound(l, base, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 3f, 0.5f);
        Set<UUID> hit = new HashSet<>();
        int[] t = {0};
        Tasks.add(() -> {
            if (!p.isAlive() || p.isRemoved()) return true;
            int a = t[0];
            if (a >= END) {
                finaleGeyser(l, p, base);
                return true;
            }
            if (a < RISE) {
                double grow = a / (double) RISE;
                for (int ri = 1; ri <= 4; ri++) {
                    Fx.ring(l, ri % 2 == 0 ? WATER : AQUA, base.add(0, 0.9 + Math.sin(a * 0.25 + ri) * 0.25, 0), ri * 3.2 * grow + 0.5, 40);
                }
                for (int sp = 0; sp < 5; sp++) {
                    double ang = sp * 1.2566 + a * 0.08;
                    for (int k = 0; k < 8; k++) {
                        Fx.dot(l, k % 2 == 0 ? FOAM : WATER, base.add(Math.cos(ang + k * 0.3) * 8, k * 1.5 * grow, Math.sin(ang + k * 0.3) * 8));
                    }
                }
                if (a % 8 == 0) Fx.screen(l, base, 40, 0.2f + 0.4f * (float) grow, 12, 0, 0);
                if (a % 10 == 0) Fx.sound(l, base, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 2f, 0.6f);
            } else if (a < RISE + WAVE) {
                int w = a - RISE;
                if (w == 0) {
                    Fx.sound(l, base, SoundEvents.GENERIC_SPLASH, 4f, 0.5f);
                    Fx.sound(l, base, SoundEvents.GUARDIAN_ATTACK, 2f, 0.6f);
                    Fx.screen(l, base, 64, 1.2f, 30, 0x6FC8FF, 10);
                }
                double rw = 3 + w * (R - 3) / WAVE;
                for (int k = 0; k < 48; k++) {
                    double ang = k * Math.PI * 2 / 48 + w * 0.02;
                    Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));
                    Vec3 g = Fx.ground(l, new Vec3(base.x + out.x * rw, base.y, base.z + out.z * rw));
                    for (int j = 0; j <= 6; j++) {
                        double tt = j / 6.0;
                        Fx.dot(l, j >= 5 ? FOAM : (j % 2 == 0 ? WATER : DEEP), g.add(0, tt * 9, 0).add(out.scale(1.4 * tt * tt * tt)));
                    }
                }
                for (int i = 0; i < 20; i++) {
                    double ang = Fx.R.nextDouble() * Math.PI * 2;
                    Fx.part(l, ParticleTypes.SPLASH, base.add(Math.cos(ang) * rw, 5, Math.sin(ang) * rw), 5, 0.5, 2, 0.5, 0.2);
                }
                for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(R + 2, 10, R + 2))) {
                    double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (Math.abs(d - rw) > 2.4 || d < 0.1) continue;
                    if (hit.add(e.getUUID())) {
                        Fx.hurt(l, p, e, 20f);
                        wet(e, 80, 3);
                    }
                    e.setDeltaMovement(dx / d * 1.9, 0.7, dz / d * 1.9);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                }
                if (w % 5 == 0) Fx.screen(l, base, 64, 0.8f, 8, 0, 0);
            } else {
                int b = a - RISE - WAVE;
                for (int arm = 0; arm < 4; arm++) {
                    for (int k = 0; k < 12; k++) {
                        double u = (k / 12.0 + b * 0.03) % 1.0;
                        double rr = R * 0.7 * (1 - u) + 1;
                        double ang = arm * Math.PI / 2 + u * 5 - b * 0.12;
                        Fx.dot(l, k % 2 == 0 ? WATER : FOAM, base.add(Math.cos(ang) * rr, 0.3, Math.sin(ang) * rr));
                    }
                }
                Fx.ring(l, FOAM, base.add(0, 0.3, 0), R * 0.7 * (1 - (b % 20) / 20.0) + 1, 50);
                Fx.part(l, ParticleTypes.SPLASH, base.add(0, 0.5, 0), 6, 1.5, 0.3, 1.5, 0.2);
                for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(R, 6, R))) {
                    double dx = base.x - e.getX(), dz = base.z - e.getZ();
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > R || d < 0.4) continue;
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.8).add(dx / d * 0.16, 0, dz / d * 0.16).add(-dz / d * 0.14, 0, dx / d * 0.14));
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (b % 10 == 5) Fx.hurt(l, p, e, 3f);
                }
                if (b % 15 == 0) Fx.sound(l, base, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 3f, 0.6f);
                if (b % 8 == 0) Fx.screen(l, base, 40, 0.4f, 10, 0, 0);
            }
            t[0]++;
            return false;
        });
    }

    private static void finaleGeyser(ServerLevel l, ServerPlayer p, Vec3 base) {
        Fx.sound(l, base, SoundEvents.GENERIC_SPLASH, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.GENERIC_EXPLODE, 3f, 0.6f);
        Fx.sound(l, base, SoundEvents.GUARDIAN_ATTACK, 2f, 0.5f);
        Fx.screen(l, base, 64, 1.6f, 36, 0x6FC8FF, 14);
        Fx.part(l, ParticleTypes.FLASH, base.add(0, 3, 0), 1, 0, 0, 0, 0);
        for (int h = 0; h < 30; h++) {
            Fx.part(l, ParticleTypes.SPLASH, base.add(0, h, 0), 30, 1.4 * (1 - h / 40.0) + 0.4, 0.5, 1.4 * (1 - h / 40.0) + 0.4, 0.3);
            if (h % 2 == 0) Fx.part(l, FOAM, base.add(0, h, 0), 8, 1.0, 0.5, 1.0, 0);
        }
        Tasks.add(Fx.shock(l, p, base, 12, 8, 16f, 0.6, 1.9, e -> wet(e, 80, 2)));
        int[] t = {0};
        Tasks.add(() -> {
            double r = 3.0 * (t[0] + 1);
            Fx.ring(l, WATER, base.add(0, 0.3, 0), r, Math.min(140, 50 + t[0] * 10));
            Fx.ring(l, FOAM, base.add(0, 0.6, 0), r * 0.9, 80);
            Fx.ring(l, ParticleTypes.SPLASH, base.add(0, 0.9, 0), r * 0.8, 60);
            return ++t[0] >= 8;
        });
    }
}
