package com.elementalarcana.effect;

import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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

/** Магия Тьмы: Z — клинки, X — сингулярность, C — щупальца, V — затмение, F — шаг сквозь тень, B — Бездна. */
public final class DarkAbilities {
    private static final DustColorTransitionOptions DARK = Fx.dustT(0.05f, 0f, 0.1f, 0.8f, 0.1f, 0.6f, 2.0f);
    private static final DustColorTransitionOptions DARK_S = Fx.dustT(0.05f, 0f, 0.1f, 0.8f, 0.1f, 0.6f, 1.0f);
    private static final DustParticleOptions BLACK = Fx.dust(0.02f, 0f, 0.04f, 3.2f);
    private static final DustParticleOptions MAG = Fx.dust(0.85f, 0.15f, 0.65f, 1.4f);
    private static final DustParticleOptions PALE = Fx.dust(0.9f, 0.8f, 1f, 1.0f);

    private DarkAbilities() {}

    public static void cast(ServerPlayer p, int slot) {
        switch (slot) {
            case 0 -> shadowBlades(p);
            case 1 -> singularity(p);
            case 2 -> tentacles(p);
            case 3 -> eclipse(p);
            case 4 -> shadowStep(p);
            case 5 -> voidDevourer(p);
            default -> { }
        }
    }

    private static void curse(ServerLevel l, ServerPlayer p, LivingEntity e, float dmg, int blind) {
        if (dmg > 0) Fx.hurt(l, p, e, dmg);
        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blind, 0, false, true, true));
        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, blind + 40, 0, false, true, true));
        Fx.part(l, ParticleTypes.PORTAL, e.getBoundingBox().getCenter(), 12, 0.3, 0.5, 0.3, 0.6);
    }

    private static void tiltRing(ServerLevel l, net.minecraft.core.particles.ParticleOptions t, Vec3 c, double r, int n,
                                 double tilt, double yaw, double phase) {
        for (int i = 0; i < n; i++) {
            double ang = phase + i * Math.PI * 2 / n;
            Vec3 v = new Vec3(Math.cos(ang) * r, 0, Math.sin(ang) * r);
            v = Fx.rotY(Fx.rotX(v, tilt), yaw);
            Fx.dot(l, t, c.add(v));
        }
    }

    // ======================= Z: Теневые клинки =======================
    private static void shadowBlades(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 origin = p.getEyePosition().add(look.scale(0.8)).add(0, -0.3, 0);
        Fx.sound(l, origin, SoundEvents.WITHER_SHOOT, 1.0f, 1.5f);
        Fx.sound(l, origin, SoundEvents.PHANTOM_SWOOP, 1.4f, 0.6f);
        Fx.part(l, ParticleTypes.PORTAL, origin, 40, 0.3, 0.3, 0.3, 0.8);
        int n = 5;
        for (int i = 0; i < n; i++) {
            double off = i - (n - 1) / 2.0;
            Vec3 dir = Fx.rotY(look, off * 0.16).normalize();
            Vec3[] bb = Fx.basis(dir);
            double tilt = off * 0.5;
            Vec3 u = bb[0].scale(Math.cos(tilt)).add(bb[1].scale(Math.sin(tilt)));
            int delay = i * 2;
            Vec3[] pos = {origin};
            Set<UUID> hit = new HashSet<>();
            int[] age = {0};
            Tasks.add(() -> {
                int a = age[0]++;
                if (a < delay) return false;
                Vec3 next = pos[0].add(dir.scale(1.5));
                BlockHitResult br = l.clip(new ClipContext(pos[0], next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                if (br.getType() != HitResult.Type.MISS) {
                    Vec3 c = br.getLocation();
                    Fx.part(l, ParticleTypes.PORTAL, c, 40, 0.3, 0.3, 0.3, 0.8);
                    Fx.part(l, DARK, c, 14, 0.4, 0.4, 0.4, 0);
                    return true;
                }
                pos[0] = next;
                for (int k = -8; k <= 8; k++) {
                    double ang = k * 0.13;
                    Vec3 pt = pos[0].add(u.scale(Math.sin(ang) * 1.6)).add(dir.scale(-(1 - Math.cos(ang)) * 1.8 + 0.4));
                    Fx.dot(l, Math.abs(k) >= 7 ? PALE : k % 2 == 0 ? DARK_S : ParticleTypes.SMOKE, pt);
                }
                Fx.part(l, ParticleTypes.PORTAL, pos[0], 4, 0.6, 0.1, 0.6, 0.3);
                Fx.part(l, ParticleTypes.SMOKE, pos[0].subtract(dir.scale(0.8)), 3, 0.3, 0.3, 0.3, 0.01);
                for (LivingEntity e : Fx.targets(l, p, new AABB(pos[0].subtract(1.8, 1.8, 1.8), pos[0].add(1.8, 1.8, 1.8)))) {
                    if (hit.add(e.getUUID())) curse(l, p, e, 7f, 50);
                }
                return a - delay >= 11;
            });
        }
    }

    // ======================= X: Сингулярность (чёрная дыра) =======================
    private static void singularity(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 ctr = Fx.ground(l, Fx.aim(p, 22)).add(0, 3.2, 0);
        final int dur = 90;
        Fx.sound(l, ctr, SoundEvents.WARDEN_HEARTBEAT, 2f, 0.6f);
        Fx.sound(l, ctr, SoundEvents.BEACON_ACTIVATE, 1.5f, 0.5f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 10.0);
            double r = 1.3 * grow;
            Fx.sphere(l, BLACK, ctr, r, 26, a * 0.2);
            Fx.part(l, ParticleTypes.SQUID_INK, ctr, 2, r * 0.5, r * 0.5, r * 0.5, 0.02);
            for (int j = 0; j < 3; j++) {
                double rr = (2.6 + j * 1.2) * grow;
                tiltRing(l, j == 0 ? PALE : j == 1 ? MAG : DARK_S, ctr, rr, 36, 0.35, 0, a * 0.25 / (1 + j * 0.4));
            }
            tiltRing(l, ParticleTypes.END_ROD, ctr, r * 1.8, 24, Math.PI / 2, a * 0.1, 0);
            for (int arm = 0; arm < 3; arm++) {
                for (int k = 0; k < 10; k++) {
                    double u = ((a * 0.05) + k / 10.0) % 1.0;
                    double rr = 9 * (1 - u) + 1.5;
                    double ang = arm * 2.094 + u * 4 + a * 0.1;
                    Fx.dot(l, k % 2 == 0 ? MAG : ParticleTypes.PORTAL, ctr.add(Math.cos(ang) * rr, Math.sin(ang * 2) * 0.3 * (1 - u), Math.sin(ang) * rr));
                }
            }
            for (LivingEntity e : Fx.targets(l, p, new AABB(ctr, ctr).inflate(9))) {
                Vec3 to = ctr.subtract(e.getBoundingBox().getCenter());
                double d = to.length();
                if (d > 9 || d < 0.3) continue;
                double f = 0.22 * (1 - d / 9) + 0.05;
                e.setDeltaMovement(e.getDeltaMovement().scale(0.9).add(to.normalize().scale(f)));
                e.hurtMarked = true;
                e.fallDistance = 0;
                if (d < 2.5 && a % 6 == 0) curse(l, p, e, 3f, 40);
            }
            if (a % 15 == 0) Fx.sound(l, ctr, SoundEvents.WARDEN_HEARTBEAT, 1.5f, 0.5f);
            if (a == dur - 1) {
                Fx.sound(l, ctr, SoundEvents.GENERIC_EXPLODE, 3f, 0.5f);
                Fx.sound(l, ctr, SoundEvents.WARDEN_SONIC_BOOM, 2f, 1.0f);
                Fx.part(l, ParticleTypes.SONIC_BOOM, ctr, 1, 0, 0, 0, 0);
                Fx.part(l, ParticleTypes.FLASH, ctr, 1, 0, 0, 0, 0);
                Fx.part(l, ParticleTypes.PORTAL, ctr, 300, 0.5, 0.5, 0.5, 1.2);
                Fx.part(l, ParticleTypes.REVERSE_PORTAL, ctr, 100, 0.5, 0.5, 0.5, 0.4);
                Fx.screen(l, ctr, 40, 0.9f, 20, 0x9A2BD0, 6);
                Tasks.add(Fx.shock(l, p, ctr, 10, 8, 16f, 1.6, 0.6, e -> curse(l, p, e, 0f, 60)));
                int[] rr = {0};
                Tasks.add(() -> {
                    Fx.ring(l, MAG, ctr, 1.4 * (rr[0] + 1), 50);
                    Fx.ring(l, ParticleTypes.PORTAL, ctr, 1.2 * (rr[0] + 1), 40);
                    return ++rr[0] >= 8;
                });
            }
            return ++t[0] >= dur;
        });
    }

    // ======================= C: Теневые щупальца =======================
    private static void tentacles(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = Fx.ground(l, Fx.aim(p, 22));
        Fx.sound(l, target, SoundEvents.WARDEN_EMERGE, 1.5f, 0.8f);
        Fx.sound(l, target, SoundEvents.WARDEN_TENDRIL_CLICKS, 2f, 0.7f);
        Vec3[] bases = new Vec3[7];
        double[] hs = new double[7];
        bases[0] = target;
        hs[0] = 7;
        for (int i = 1; i < 7; i++) {
            double ang = i * Math.PI / 3 + 0.4;
            bases[i] = Fx.ground(l, target.add(Math.cos(ang) * 3.4, 0, Math.sin(ang) * 3.4));
            hs[i] = 5;
        }
        final int dur = 80;
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 10.0);
            if (a < 14 || a % 10 == 0) Fx.ring(l, DARK, target.add(0, 0.15, 0), 4.5, 40);
            for (int i = 0; i < 7; i++) {
                double phase = i * 1.3;
                for (int k = 0; k <= 14; k++) {
                    double s = k / 14.0;
                    double hgt = hs[i] * s * grow;
                    double sx = Math.sin(a * 0.18 + phase + s * 3.0) * 0.9 * s + (target.x - bases[i].x) * 0.25 * s * s;
                    double sz = Math.cos(a * 0.15 + phase * 1.7 + s * 2.6) * 0.9 * s + (target.z - bases[i].z) * 0.25 * s * s;
                    Vec3 pt = bases[i].add(sx, hgt, sz);
                    Fx.dot(l, k % 3 == 0 ? MAG : DARK_S, pt);
                    Fx.dot(l, ParticleTypes.SMOKE, pt.add(0.15, 0, 0.15));
                    if (k == 14) {
                        Fx.dot(l, PALE, pt);
                        Fx.part(l, ParticleTypes.PORTAL, pt, 2, 0.2, 0.2, 0.2, 0.3);
                    }
                }
            }
            for (LivingEntity e : Fx.targets(l, p, new AABB(target, target).inflate(7, 7, 7))) {
                boolean grabbed = false;
                for (Vec3 b : bases) {
                    double dx = e.getX() - b.x, dz = e.getZ() - b.z;
                    if (dx * dx + dz * dz < 5.5) { grabbed = true; break; }
                }
                if (!grabbed) continue;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 6, false, false, false));
                double lift = e.getY() < target.y + 2.5 ? 0.06 : 0;
                Vec3 m = e.getDeltaMovement();
                e.setDeltaMovement(m.x * 0.4, m.y + lift, m.z * 0.4);
                e.hurtMarked = true;
                if (a % 15 == 0) curse(l, p, e, 4f, 40);
            }
            if (a % 20 == 0) Fx.sound(l, target, SoundEvents.WARDEN_TENDRIL_CLICKS, 1.2f, 0.8f);
            if (a == dur - 1) {
                Fx.part(l, ParticleTypes.PORTAL, target.add(0, 3, 0), 200, 2, 3, 2, 0.8);
                Fx.part(l, DARK, target.add(0, 3, 0), 40, 2, 3, 2, 0);
                Fx.sound(l, target, SoundEvents.GENERIC_EXPLODE, 1.2f, 0.7f);
            }
            return ++t[0] >= dur;
        });
    }

    // ======================= V: Затмение =======================
    private static void eclipse(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = Fx.ground(l, Fx.aim(p, 26));
        Vec3 moon = target.add(0, 13, 0);
        final double R = 10;
        final int dur = 110;
        Fx.sound(l, target, SoundEvents.WARDEN_ROAR, 1.2f, 0.7f);
        Fx.sound(l, target, SoundEvents.BEACON_ACTIVATE, 1.5f, 0.5f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 15.0);
            Fx.sphere(l, BLACK, moon, 2.8 * grow, 40, a * 0.1);
            Fx.ring(l, PALE, moon, 3.3 * grow, 40);
            Fx.ring(l, MAG, moon, 3.9 * grow, 36);
            if (a % 2 == 0) {
                for (int j = 0; j < 24; j++) {
                    double ang = j * Math.PI / 12 + a * 0.02;
                    for (int m = 0; m < 4; m++) {
                        double rr = (3.2 + m * 0.9) * grow;
                        Fx.dot(l, m % 2 == 0 ? PALE : MAG, moon.add(Math.cos(ang) * rr, 0, Math.sin(ang) * rr));
                    }
                }
            }
            Fx.part(l, ParticleTypes.SMOKE, target.x, target.y + 1, target.z, 6, R * 0.6, 0.4, R * 0.6, 0.01);
            Fx.part(l, ParticleTypes.PORTAL, target.x, target.y + 1, target.z, 20, R * 0.6, 1, R * 0.6, 0.5);
            if (a % 8 == 0) Fx.ring(l, DARK, target.add(0, 0.2, 0), R, 60);
            if (a % 10 == 5) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(target, target).inflate(R, 8, R))) {
                    double dx = e.getX() - target.x, dz = e.getZ() - target.z;
                    if (dx * dx + dz * dz > R * R) continue;
                    curse(l, p, e, 2.5f, 60);
                    if (e instanceof Player) e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false, false));
                }
            }
            if (a >= 15 && a % 20 == 10) {
                List<LivingEntity> in = new ArrayList<>();
                for (LivingEntity e : Fx.targets(l, p, new AABB(target, target).inflate(R, 8, R))) {
                    double dx = e.getX() - target.x, dz = e.getZ() - target.z;
                    if (dx * dx + dz * dz <= R * R) in.add(e);
                }
                if (!in.isEmpty()) {
                    LivingEntity v = in.get(Fx.R.nextInt(in.size()));
                    Vec3 end = v.getBoundingBox().getCenter();
                    for (int i = 0; i <= 16; i++) Fx.dot(l, i % 2 == 0 ? MAG : PALE, moon.lerp(end, i / 16.0));
                    curse(l, p, v, 7f, 60);
                    Fx.part(l, ParticleTypes.SONIC_BOOM, end, 1, 0, 0, 0, 0);
                    Fx.sound(l, end, SoundEvents.WARDEN_SONIC_BOOM, 0.8f, 1.4f);
                }
            }
            if (a % 30 == 0) Fx.sound(l, target, SoundEvents.WARDEN_HEARTBEAT, 1.2f, 0.6f);
            return ++t[0] >= dur;
        });
    }

    // ======================= F: Шаг сквозь тень =======================
    private static void silhouette(ServerLevel l, Vec3 f) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            Fx.dot(l, DARK_S, f.add(Math.cos(a) * 0.25, 1.7, Math.sin(a) * 0.25));
        }
        for (int i = 0; i < 5; i++) Fx.dot(l, DARK_S, f.add(0, 0.9 + i * 0.15, 0));
        for (int i = 0; i < 4; i++) {
            Fx.dot(l, DARK_S, f.add(0.15, 0.1 + i * 0.2, 0));
            Fx.dot(l, DARK_S, f.add(-0.15, 0.1 + i * 0.2, 0));
        }
        for (int i = 0; i < 3; i++) {
            Fx.dot(l, DARK_S, f.add(0.3 + i * 0.12, 1.4 - i * 0.15, 0));
            Fx.dot(l, DARK_S, f.add(-0.3 - i * 0.12, 1.4 - i * 0.15, 0));
        }
    }

    private static void shadowStep(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Fx.sound(l, p.position(), SoundEvents.ENDERMAN_TELEPORT, 1.5f, 0.5f);
        Fx.sound(l, p.position(), SoundEvents.PHANTOM_SWOOP, 1.5f, 0.5f);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 50, 0, false, false, false));
        Fx.part(l, ParticleTypes.PORTAL, p.position().add(0, 1, 0), 80, 0.4, 0.8, 0.4, 0.8);
        Fx.dash(p, 2.2, 10, 7f, e -> curse(l, p, e, 0f, 50), (lv, pl, dir, age) -> {
            Vec3 center = pl.position().add(0, 1.0, 0);
            Fx.part(lv, ParticleTypes.SMOKE, center, 8, 0.3, 0.5, 0.3, 0.02);
            Fx.part(lv, ParticleTypes.PORTAL, center, 10, 0.4, 0.6, 0.4, 0.6);
            Fx.part(lv, DARK, center.subtract(dir.scale(0.8)), 4, 0.3, 0.5, 0.3, 0);
            if (age % 2 == 0) silhouette(lv, pl.position());
        }, () -> {
            p.removeEffect(MobEffects.INVISIBILITY);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false, true));
            Vec3 c = p.position().add(0, 1, 0);
            Fx.ring(l, MAG, c, 1.8, 30);
            Fx.part(l, ParticleTypes.REVERSE_PORTAL, c, 80, 0.3, 0.6, 0.3, 0.5);
            Fx.part(l, ParticleTypes.PORTAL, c, 60, 0.3, 0.6, 0.3, 0.8);
            Fx.sound(l, c, SoundEvents.ENDERMAN_TELEPORT, 1.2f, 1.2f);
        });
    }

    // ======================= B: Пожирающая Бездна (УЛЬТИМЕЙТ) =======================
    private static void voidDevourer(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 base = p.position();
        Vec3 moon = base.add(0, 24, 0);
        final double R = 16;
        final int CHARGE = 50, END = CHARGE + 120;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, END + 80, 3, false, false, true));
        Fx.sound(l, base, SoundEvents.WARDEN_ROAR, 2f, 0.5f);
        Fx.sound(l, base, SoundEvents.WITHER_SPAWN, 1.5f, 0.5f);
        Fx.sound(l, base, SoundEvents.BEACON_ACTIVATE, 2f, 0.5f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 40.0);
            // чёрная луна
            Fx.sphere(l, BLACK, moon, 6 * grow, 60, a * 0.1);
            Fx.ring(l, PALE, moon, 6.8 * grow, 50);
            Fx.ring(l, MAG, moon, 7.6 * grow, 40);
            Fx.part(l, ParticleTypes.PORTAL, moon, 10, 5 * grow, 5 * grow, 5 * grow, 0.4);
            // воронка на земле — спиральная галактика
            for (int arm = 0; arm < 4; arm++) {
                for (int k = 0; k < 16; k++) {
                    double u = k / 16.0;
                    double rr = R * grow * (0.1 + 0.9 * u);
                    double ang = arm * Math.PI / 2 + u * 4.5 + a * 0.12 * (1.3 - u);
                    Fx.dot(l, u < 0.4 ? PALE : u < 0.7 ? MAG : DARK_S, base.add(Math.cos(ang) * rr, 0.15, Math.sin(ang) * rr));
                }
            }
            Fx.part(l, BLACK, base.add(0, 0.3, 0), 6, 1.5, 0.1, 1.5, 0);
            if (a % 3 == 0) Fx.ring(l, DARK, base.add(0, 0.2, 0), R * grow, 70);
            for (int i = 0; i < 6; i++) {
                double ang = Fx.R.nextDouble() * Math.PI * 2, rr = Fx.R.nextDouble() * R * grow;
                Fx.stream(l, ParticleTypes.SCULK_SOUL, base.add(Math.cos(ang) * rr, 0.3, Math.sin(ang) * rr), new Vec3(0, 1, 0), 0.15);
            }
            if (a < CHARGE && a % 3 == 0) {
                double ang = Fx.R.nextDouble() * Math.PI * 2;
                Vec3 from = base.add(Math.cos(ang) * R * 0.8, 0.3, Math.sin(ang) * R * 0.8);
                for (int i = 0; i <= 20; i++) Fx.dot(l, i % 2 == 0 ? MAG : PALE, from.lerp(moon, i / 20.0));
            }
            if (a == CHARGE) {
                Fx.sound(l, base, SoundEvents.WARDEN_ROAR, 3f, 0.5f);
                Fx.screen(l, base, 50, 1.0f, 20, 0x9A2BD0, 8);
            }
            if (a % 8 == 0 && a < END) Fx.screen(l, base, 40, a < CHARGE ? 0.2f : 0.5f, 12, 0, 0);
            // затягивание и подъём
            if (a >= CHARGE && a < END) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(R, 14, R))) {
                    double dx = base.x - e.getX(), dz = base.z - e.getZ();
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > R) continue;
                    Vec3 pull = d > 0.3 ? new Vec3(dx / d, 0, dz / d).scale(0.12 * (0.5 + (1 - d / R))) : Vec3.ZERO;
                    Vec3 tan = d > 0.3 ? new Vec3(-dz / d, 0, dx / d).scale(0.18) : Vec3.ZERO;
                    double up = e.getY() < base.y + 6 ? 0.07 : -0.02;
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.85).add(pull).add(tan).add(0, up, 0));
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (a % 12 == 0) curse(l, p, e, 4f, 60);
                    if (a % 4 == 0) Fx.part(l, ParticleTypes.PORTAL, e.getBoundingBox().getCenter(), 6, 0.3, 0.5, 0.3, 0.5);
                }
                if (a % 15 == 0) Fx.sound(l, base, SoundEvents.WARDEN_HEARTBEAT, 2f, 0.5f);
            }
            if (a == END) {
                finale(l, p, base, moon);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    private static void finale(ServerLevel l, ServerPlayer p, Vec3 base, Vec3 moon) {
        Fx.sound(l, base, SoundEvents.GENERIC_EXPLODE, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.6f);
        Fx.sound(l, base, SoundEvents.WARDEN_ROAR, 3f, 0.6f);
        Fx.screen(l, base, 64, 1.8f, 40, 0x9A2BD0, 16);
        Fx.part(l, ParticleTypes.SONIC_BOOM, base.add(0, 2, 0), 1, 0, 0, 0, 0);
        Fx.part(l, ParticleTypes.SONIC_BOOM, moon, 1, 0, 0, 0, 0);
        Fx.part(l, ParticleTypes.FLASH, base.add(0, 2, 0), 1, 0, 0, 0, 0);
        Fx.part(l, ParticleTypes.PORTAL, base.add(0, 3, 0), 400, 6, 4, 6, 1.0);
        Fx.part(l, ParticleTypes.REVERSE_PORTAL, base.add(0, 3, 0), 150, 4, 3, 4, 0.5);
        Fx.part(l, ParticleTypes.SCULK_SOUL, base.add(0, 2, 0), 200, 5, 3, 5, 0.3);
        for (int h = 0; h < 26; h++) Fx.part(l, ParticleTypes.PORTAL, base.add(0, h, 0), 12, 0.8, 0.3, 0.8, 0.5);
        Tasks.add(Fx.shock(l, p, base, 26, 10, 34f, 2.0, 1.0, e -> curse(l, p, e, 0f, 100)));
        int[] t = {0};
        Tasks.add(() -> {
            double r = 3.0 * (t[0] + 1);
            Fx.ring(l, MAG, base.add(0, 0.3, 0), r, Math.min(140, 50 + t[0] * 10));
            Fx.ring(l, ParticleTypes.PORTAL, base.add(0, 0.6, 0), r * 0.93, 80);
            Fx.ring(l, DARK, base.add(0, 0.9, 0), r * 0.85, 60);
            return ++t[0] >= 10;
        });
    }
}
