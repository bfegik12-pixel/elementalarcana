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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Магия Молнии: Z — цепь, X — разряд, C — кара, V — туча, F — скачок, B — ультимейт. */
public final class StormAbilities {
    private static final DustColorTransitionOptions VOLT = Fx.dustT(1f, 0.95f, 0.35f, 0.7f, 0.45f, 1f, 1.6f);
    private static final DustParticleOptions YEL = Fx.dust(1f, 0.95f, 0.3f, 1.3f);
    private static final DustParticleOptions VIO = Fx.dust(0.65f, 0.4f, 1f, 1.5f);
    private static final DustParticleOptions CLOUD_D = Fx.dust(0.17f, 0.17f, 0.25f, 3.2f);
    private static final DustParticleOptions CLOUD_L = Fx.dust(0.45f, 0.45f, 0.6f, 2.6f);

    private StormAbilities() {}

    public static void cast(ServerPlayer p, int slot) {
        switch (slot) {
            case 0 -> chain(p);
            case 1 -> orbs(p);
            case 2 -> skyWrath(p);
            case 3 -> stormCloud(p);
            case 4 -> blink(p);
            case 5 -> thunderGod(p);
            default -> { }
        }
    }

    private static void zap(ServerLevel l, ServerPlayer p, LivingEntity e, float dmg) {
        Fx.hurt(l, p, e, dmg);
        Fx.stun(e, 25);
        Vec3 c = e.getBoundingBox().getCenter();
        Fx.part(l, ParticleTypes.ELECTRIC_SPARK, c, 40, 0.4, 0.5, 0.4, 0.5);
        Fx.part(l, VOLT, c, 12, 0.4, 0.5, 0.4, 0);
        Fx.sound(l, c, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6f, 1.6f + Fx.R.nextFloat() * 0.4f);
    }

    // ======================= Z: Цепная молния =======================
    private static void chain(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 hand = eye.add(look.scale(0.8)).add(0, -0.3, 0);
        Fx.sound(l, hand, SoundEvents.TRIDENT_THUNDER, 1.0f, 1.6f);
        Fx.sound(l, hand, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.0f, 1.8f);

        LivingEntity first = null;
        double best = 1e9;
        for (LivingEntity e : Fx.targets(l, p, p.getBoundingBox().expandTowards(look.scale(30)).inflate(2))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            if (d > 30 || d < 0.5) continue;
            if (to.normalize().dot(look) < 0.96) continue;
            if (d < best) { best = d; first = e; }
        }
        if (first == null) {
            Vec3 end = Fx.aim(p, 28);
            Fx.bolt(l, hand, end, 0.7, 10);
            Fx.part(l, ParticleTypes.ELECTRIC_SPARK, end, 60, 0.5, 0.4, 0.5, 0.6);
            Fx.part(l, VOLT, end, 20, 0.5, 0.4, 0.5, 0);
            for (LivingEntity e : Fx.targets(l, p, new AABB(end, end).inflate(3))) zap(l, p, e, 8f);
            return;
        }
        List<LivingEntity> chain = new ArrayList<>();
        chain.add(first);
        for (int i = 0; i < 5; i++) {
            LivingEntity last = chain.get(chain.size() - 1);
            LivingEntity next = null;
            double nd = 1e9;
            for (LivingEntity e : Fx.targets(l, p, last.getBoundingBox().inflate(8))) {
                if (chain.contains(e)) continue;
                double d = e.distanceToSqr(last);
                if (d < nd) { nd = d; next = e; }
            }
            if (next == null) break;
            chain.add(next);
        }
        for (int i = 0; i < chain.size(); i++) {
            final int idx = i;
            final LivingEntity tgt = chain.get(i);
            final Vec3 a = i == 0 ? hand : chain.get(i - 1).getBoundingBox().getCenter();
            Fx.later(i * 3, () -> {
                if (!tgt.isAlive()) return;
                Fx.bolt(l, a, tgt.getBoundingBox().getCenter(), 0.5, 8);
                zap(l, p, tgt, Math.max(4f, 10f - idx * 1.5f));
            });
        }
    }

    // ======================= X: Грозовой разряд =======================
    private static void discharge(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 0.15, 0);
        Fx.sound(l, c, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.4f, 1.2f);
        Fx.sound(l, c, SoundEvents.TRIDENT_THUNDER, 1.2f, 1.2f);
        Fx.screen(l, c, 24, 0.4f, 10, 0xFFF08A, 3);
        Fx.part(l, ParticleTypes.ELECTRIC_SPARK, c.add(0, 1, 0), 100, 0.3, 0.5, 0.3, 0.7);
        Tasks.add(Fx.shock(l, p, c, 9, 9, 9f, 0.6, 0.3, e -> Fx.stun(e, 30)));
        int[] t = {0};
        Tasks.add(() -> {
            double r = 1 + t[0] * 0.9;
            Fx.ring(l, ParticleTypes.ELECTRIC_SPARK, c, r, 60);
            Fx.ring(l, VOLT, c.add(0, 0.2, 0), r, 40);
            for (int i = 0; i < 5; i++) {
                double a = Fx.R.nextDouble() * Math.PI * 2;
                Fx.bolt(l, c.add(0, 0.9, 0), c.add(Math.cos(a) * r, 0.1, Math.sin(a) * r), 0.5, 6);
            }
            for (int i = 0; i < 10; i++) {
                double a = Fx.R.nextDouble() * Math.PI * 2;
                Fx.stream(l, ParticleTypes.ELECTRIC_SPARK, c.add(Math.cos(a) * r, 0, Math.sin(a) * r), new Vec3(0, 1, 0), 0.35);
            }
            return ++t[0] >= 9;
        });
    }

    // ======================= X: Грозовые сферы =======================
    private static void orbs(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        final int dur = 140;
        Fx.sound(l, p.position(), SoundEvents.BEACON_ACTIVATE, 1.5f, 1.9f);
        Fx.sound(l, p.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2f, 1.5f);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, dur, 1, false, false, true));
        int[] t = {0};
        Tasks.add(() -> {
            if (!p.isAlive() || p.isRemoved()) return true;
            int a = t[0];
            Vec3 c = p.position().add(0, 1.1, 0);
            double rad = 2.4 + Math.sin(a * 0.1) * 0.3;
            Vec3[] orb = new Vec3[3];
            for (int i = 0; i < 3; i++) {
                double ang = a * 0.22 + i * 2.094;
                double y = Math.sin(a * 0.13 + i * 2) * 0.6;
                orb[i] = c.add(Math.cos(ang) * rad, y, Math.sin(ang) * rad);
                Fx.sphere(l, VOLT, orb[i], 0.45, 10, a * 0.4);
                Fx.part(l, ParticleTypes.ELECTRIC_SPARK, orb[i], 3, 0.25, 0.25, 0.25, 0.1);
                Fx.dot(l, ParticleTypes.END_ROD, orb[i]);
                for (int k = 1; k <= 4; k++) {
                    Vec3 tp = c.add(Math.cos(ang - k * 0.18) * rad, Math.sin(a * 0.13 - k * 0.04 + i * 2) * 0.6, Math.sin(ang - k * 0.18) * rad);
                    Fx.dot(l, YEL, tp);
                }
            }
            if (a % 4 == 0) {
                Fx.bolt(l, orb[0], orb[1], 0.25, 3);
                Fx.bolt(l, orb[1], orb[2], 0.25, 3);
                Fx.bolt(l, orb[2], orb[0], 0.25, 3);
            }
            for (int i = 0; i < 3; i++) {
                if ((a + i * 3) % 8 != 0) continue;
                LivingEntity near = null;
                double bd = 81;
                for (LivingEntity e : Fx.targets(l, p, new AABB(orb[i], orb[i]).inflate(9))) {
                    double d = e.distanceToSqr(orb[i]);
                    if (d < bd) { bd = d; near = e; }
                }
                if (near != null) {
                    Fx.bolt(l, orb[i], near.getBoundingBox().getCenter(), 0.4, 6);
                    zap(l, p, near, 5f);
                }
            }
            if (a % 20 == 0) Fx.sound(l, c, SoundEvents.BEACON_AMBIENT, 0.6f, 2.0f);
            if (a == dur - 1) {
                Fx.sound(l, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 1.2f);
                Fx.screen(l, c, 30, 0.5f, 8, 0xFFF08A, 4);
                for (int i = 0; i < 3; i++) {
                    for (int k = 0; k < 6; k++) {
                        double ang = k * Math.PI / 3 + i * 0.3;
                        Fx.bolt(l, orb[i], orb[i].add(Math.cos(ang) * 8, (Fx.R.nextDouble() - 0.5) * 3, Math.sin(ang) * 8), 0.8, 8);
                    }
                }
                Fx.part(l, ParticleTypes.ELECTRIC_SPARK, c, 150, 0.5, 0.5, 0.5, 0.9);
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(8))) {
                    if (e.position().distanceTo(c) > 8) continue;
                    Fx.hurt(l, p, e, 8f);
                    Fx.stun(e, 40);
                    Fx.knock(e, c, 0.7, 0.3);
                }
            }
            return ++t[0] >= dur;
        });
    }

    // ======================= C: Небесная кара =======================
    private static void skyStrike(ServerLevel l, ServerPlayer p, Vec3 g, double radius, float dmg, int warn, boolean real) {
        int[] a = {0};
        Tasks.add(() -> {
            if (a[0] < warn) {
                Fx.ring(l, VIO, g.add(0, 0.15, 0), Math.max(0.5, radius * (1 - a[0] / (double) (warn + 2))), 20);
                a[0]++;
                return false;
            }
            if (real) Fx.realBolt(l, g);
            Fx.bolt(l, g.add((Fx.R.nextDouble() - 0.5) * 4, 26, (Fx.R.nextDouble() - 0.5) * 4), g, 1.2, 14);
            for (int i = 0; i < 20; i++) Fx.dot(l, ParticleTypes.END_ROD, g.add((Fx.R.nextDouble() - 0.5) * 0.6, i * 1.1, (Fx.R.nextDouble() - 0.5) * 0.6));
            Fx.part(l, ParticleTypes.ELECTRIC_SPARK, g.add(0, 0.5, 0), 70, 0.5, 0.4, 0.5, 0.7);
            Fx.part(l, YEL, g.add(0, 0.8, 0), 20, 0.6, 0.6, 0.6, 0);
            Fx.part(l, ParticleTypes.FLASH, g.add(0, 1, 0), 1, 0, 0, 0, 0);
            int[] rr = {0};
            Tasks.add(() -> {
                Fx.ring(l, VOLT, g.add(0, 0.2, 0), radius * (rr[0] + 1) / 4.0, 40);
                return ++rr[0] >= 4;
            });
            Fx.sound(l, g, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.0f, 1.2f + Fx.R.nextFloat() * 0.3f);
            for (LivingEntity e : Fx.targets(l, p, new AABB(g, g).inflate(radius, radius, radius))) {
                if (e.position().distanceTo(g) > radius + e.getBbWidth()) continue;
                Fx.hurt(l, p, e, dmg);
                Fx.stun(e, 40);
                Fx.knock(e, g, 0.6, 0.3);
            }
            Fx.screen(l, g, 24, 0.35f, 6, 0, 0);
            return true;
        });
    }

    private static void skyWrath(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = Fx.ground(l, Fx.aim(p, 30));
        Fx.sound(l, target, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f, 0.7f);
        Fx.sound(l, p.position(), SoundEvents.TRIDENT_THUNDER, 1.2f, 0.8f);
        skyStrike(l, p, target, 3.5, 12f, 10, true);
        for (int i = 0; i < 6; i++) {
            final int k = i;
            double ang = i * 1.1;
            double dist = 3.5 + i * 1.3;
            Vec3 g = Fx.ground(l, target.add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist));
            Fx.later(6 + k * 5, () -> skyStrike(l, p, g, 3.0, 11f, 6, k % 2 == 0));
        }
    }

    // ======================= V: Грозовая туча =======================
    private static void stormCloud(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = Fx.ground(l, Fx.aim(p, 28));
        Vec3 cloud = target.add(0, 13, 0);
        final int dur = 110;
        Fx.sound(l, target, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.6f, 0.6f);
        Fx.sound(l, target, SoundEvents.ENDER_DRAGON_FLAP, 1.2f, 0.5f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 15.0);
            for (int i = 0; i < 40; i++) {
                double ang = Fx.R.nextDouble() * Math.PI * 2, rr = Math.sqrt(Fx.R.nextDouble()) * 7 * grow;
                Fx.dot(l, i % 3 == 0 ? CLOUD_L : CLOUD_D,
                        cloud.add(Math.cos(ang + a * 0.02) * rr, (Fx.R.nextDouble() - 0.5) * 1.6, Math.sin(ang + a * 0.02) * rr));
            }
            Fx.part(l, ParticleTypes.LARGE_SMOKE, cloud, 3, 4 * grow, 0.5, 4 * grow, 0.0);
            if (a % 4 == 0) {
                Vec3 v1 = cloud.add((Fx.R.nextDouble() - 0.5) * 10 * grow, 0, (Fx.R.nextDouble() - 0.5) * 10 * grow);
                Vec3 v2 = cloud.add((Fx.R.nextDouble() - 0.5) * 10 * grow, 0.3, (Fx.R.nextDouble() - 0.5) * 10 * grow);
                Fx.bolt(l, v1, v2, 0.8, 6);
            }
            Fx.part(l, ParticleTypes.RAIN, target.x, target.y + 7, target.z, 30, 7, 5, 7, 0.0);
            if (a >= 15 && a % 6 == 0) {
                double ang = Fx.R.nextDouble() * Math.PI * 2, rr = Math.sqrt(Fx.R.nextDouble()) * 6.5;
                Vec3 g = Fx.ground(l, target.add(Math.cos(ang) * rr, 0, Math.sin(ang) * rr));
                Fx.bolt(l, cloud.add((Fx.R.nextDouble() - 0.5) * 4, -0.5, (Fx.R.nextDouble() - 0.5) * 4), g, 1.0, 12);
                Fx.part(l, ParticleTypes.ELECTRIC_SPARK, g.add(0, 0.4, 0), 40, 0.4, 0.3, 0.4, 0.6);
                Fx.part(l, YEL, g.add(0, 0.5, 0), 10, 0.4, 0.3, 0.4, 0);
                Fx.sound(l, g, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.9f, 1.2f);
                if ((a / 6) % 3 == 0) Fx.realBolt(l, g);
                for (LivingEntity e : Fx.targets(l, p, new AABB(g, g).inflate(2.6, 2, 2.6))) {
                    if (e.position().distanceTo(g) > 2.6 + e.getBbWidth()) continue;
                    Fx.hurt(l, p, e, 8f);
                    Fx.stun(e, 30);
                }
            }
            if (a % 25 == 0) Fx.sound(l, target, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 0.5f + Fx.R.nextFloat() * 0.3f);
            return ++t[0] >= dur;
        });
    }

    // ======================= F: Громовой скачок =======================
    private static void blink(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 start = p.position();
        Vec3 dir = p.getLookAngle();
        Vec3 dest = Fx.aim(p, 14).subtract(dir.scale(0.9)).subtract(0, p.getEyeHeight(), 0);
        for (int i = 0; i < 10; i++) {
            AABB box = p.getBoundingBox().move(dest.subtract(start));
            if (l.noCollision(p, box)) break;
            dest = dest.subtract(dir.scale(0.8));
        }
        Vec3 end = dest;
        Vec3 a = start.add(0, 1, 0), b = end.add(0, 1, 0);
        Fx.sound(l, start, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2f, 1.6f);
        Fx.sound(l, start, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.8f);
        Fx.bolt(l, a, b, 0.7, Math.max(4, (int) a.distanceTo(b)));
        Fx.bolt(l, a.add(0, 0.4, 0), b.add(0, 0.4, 0), 0.9, Math.max(4, (int) a.distanceTo(b)));
        Fx.part(l, ParticleTypes.ELECTRIC_SPARK, a, 80, 0.4, 0.8, 0.4, 0.8);
        Fx.part(l, VOLT, a, 20, 0.4, 0.8, 0.4, 0);
        Fx.part(l, ParticleTypes.FLASH, a, 1, 0, 0, 0, 0);
        for (LivingEntity e : Fx.targets(l, p, new AABB(start, end).inflate(2.5))) {
            if (Fx.segDist(e.getBoundingBox().getCenter(), a, b) <= 2.4) {
                Fx.hurt(l, p, e, 8f);
                Fx.stun(e, 30);
                Fx.part(l, ParticleTypes.ELECTRIC_SPARK, e.getBoundingBox().getCenter(), 30, 0.3, 0.4, 0.3, 0.5);
            }
        }
        p.connection.teleport(end.x, end.y, end.z, p.getYRot(), p.getXRot());
        p.fallDistance = 0;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 2, false, false, true));
        Fx.realBolt(l, end);
        Fx.part(l, ParticleTypes.ELECTRIC_SPARK, b, 80, 0.4, 0.8, 0.4, 0.8);
        Fx.part(l, ParticleTypes.FLASH, b, 1, 0, 0, 0, 0);
        // послеобраз на месте старта
        int[] t = {0};
        Tasks.add(() -> {
            double h = 2.0 * (1 - t[0] / 14.0);
            for (int i = 0; i < 8; i++) Fx.dot(l, i % 2 == 0 ? ParticleTypes.ELECTRIC_SPARK : VOLT, start.add((Fx.R.nextDouble() - 0.5) * 0.7, Fx.R.nextDouble() * h, (Fx.R.nextDouble() - 0.5) * 0.7));
            Fx.ring(l, VOLT, start.add(0, 0.1, 0), 0.6 + t[0] * 0.25, 20);
            return ++t[0] >= 14;
        });
        Fx.screen(l, end, 24, 0.3f, 6, 0xFFF08A, 3);
    }

    // ======================= B: Гнев Громовержца (УЛЬТИМЕЙТ) =======================
    private static void thunderGod(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 base = p.position();
        Vec3 cloud = base.add(0, 24, 0);
        final double R = 22;
        final int CHARGE = 50, END = CHARGE + 130;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, END + 60, 3, false, false, true));
        Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.5f);
        Fx.sound(l, base, SoundEvents.WITHER_SPAWN, 1.5f, 0.8f);
        Fx.sound(l, base, SoundEvents.BEACON_ACTIVATE, 2f, 1.8f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 30.0);
            // гигантская грозовая туча
            for (int i = 0; i < 70; i++) {
                double rr = Math.sqrt(Fx.R.nextDouble()) * R * grow;
                double ang = Fx.R.nextDouble() * Math.PI * 2 + a * 0.03 * (1.4 - rr / R);
                Fx.dot(l, i % 3 == 0 ? CLOUD_L : CLOUD_D, cloud.add(Math.cos(ang) * rr, (Fx.R.nextDouble() - 0.5) * 2.5, Math.sin(ang) * rr));
            }
            Fx.ring(l, VOLT, cloud, 4 + Math.sin(a * 0.2), 24);
            if (a % 3 == 0) {
                for (int i = 0; i < 2; i++) {
                    double a1 = Fx.R.nextDouble() * Math.PI * 2, a2 = Fx.R.nextDouble() * Math.PI * 2;
                    double r1 = Fx.R.nextDouble() * R * grow, r2 = Fx.R.nextDouble() * R * grow;
                    Fx.bolt(l, cloud.add(Math.cos(a1) * r1, 0, Math.sin(a1) * r1), cloud.add(Math.cos(a2) * r2, 0.5, Math.sin(a2) * r2), 1.5, 8);
                }
            }
            if (a < CHARGE) {
                // энергия стекается к центру бури
                for (int arm = 0; arm < 3; arm++) {
                    for (int k = 0; k < 8; k++) {
                        double u = ((a * 0.05) + k / 8.0) % 1.0;
                        double rr = 10 * (1 - u) + 1;
                        double ang = arm * 2.094 + u * 5 - a * 0.1;
                        Fx.dot(l, k % 2 == 0 ? VIO : YEL, base.add(Math.cos(ang) * rr, u * 22, Math.sin(ang) * rr));
                    }
                }
            }
            if (a < END && a % 2 == 0) {
                Fx.ring(l, VOLT, base.add(0, 0.2, 0), 9, 40);
                for (int k = 0; k < 8; k++) {
                    double ang = a * 0.03 + k * Math.PI / 4;
                    for (int d = 2; d <= 9; d += 2) Fx.dot(l, ParticleTypes.ELECTRIC_SPARK, base.add(Math.cos(ang) * d, 0.2, Math.sin(ang) * d));
                }
            }
            if (a % 8 == 0 && a < END) Fx.screen(l, base, 40, a < CHARGE ? 0.2f : 0.55f, 12, 0, 0);
            if (a == CHARGE) {
                Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.6f);
                Fx.screen(l, base, 50, 1.0f, 20, 0xFFF08A, 8);
            }
            // шквал молний
            if (a >= CHARGE && a < END) {
                if (a % 2 == 0) {
                    double ang = Fx.R.nextDouble() * Math.PI * 2, d = 3 + Math.sqrt(Fx.R.nextDouble()) * (R - 5);
                    Vec3 g = Fx.ground(l, base.add(Math.cos(ang) * d, 0, Math.sin(ang) * d));
                    skyStrike(l, p, g, 3.5, 14f, 5, (a / 2) % 4 == 0);
                }
                if (a % 7 == 0) {
                    double a1 = Fx.R.nextDouble() * Math.PI * 2, r1 = Fx.R.nextDouble() * R;
                    Vec3 g = Fx.ground(l, base.add(Math.cos(a1) * r1, 0, Math.sin(a1) * r1));
                    Fx.bolt(l, cloud.add((Fx.R.nextDouble() - 0.5) * 10, -1, (Fx.R.nextDouble() - 0.5) * 10), g, 1.5, 16);
                    Fx.part(l, ParticleTypes.ELECTRIC_SPARK, g.add(0, 0.5, 0), 40, 0.5, 0.3, 0.5, 0.6);
                }
                if (a % 12 == 0) Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.5f + Fx.R.nextFloat() * 0.4f);
            }
            if (a == END) {
                finale(l, p, base, cloud);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    private static void finale(ServerLevel l, ServerPlayer p, Vec3 base, Vec3 cloud) {
        Fx.sound(l, base, SoundEvents.GENERIC_EXPLODE, 4f, 0.6f);
        Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 4f, 0.8f);
        Fx.sound(l, base, SoundEvents.ENDER_DRAGON_GROWL, 2f, 0.6f);
        Fx.screen(l, base, 64, 1.8f, 40, 0xFFF3A0, 16);
        Fx.part(l, ParticleTypes.FLASH, base.add(0, 2, 0), 1, 0, 0, 0, 0);
        Fx.part(l, ParticleTypes.FLASH, cloud, 1, 0, 0, 0, 0);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4 + Fx.R.nextDouble() * 0.4;
            Fx.realBolt(l, Fx.ground(l, base.add(Math.cos(ang) * 7, 0, Math.sin(ang) * 7)));
        }
        Fx.realBolt(l, base);
        Tasks.add(Fx.shock(l, p, base, 26, 10, 32f, 2.0, 0.9, e -> Fx.stun(e, 100)));
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            // центральный столб молнии
            for (int h = 0; h < 26; h++) {
                double rad = 2.8 * (1 - h / 40.0) * (1 - a / 14.0);
                Fx.ring(l, h % 2 == 0 ? VOLT : ParticleTypes.END_ROD, base.add(0, h, 0), Math.max(0.3, rad), 8);
            }
            double r = 3.0 * (a + 1);
            Fx.ring(l, ParticleTypes.ELECTRIC_SPARK, base.add(0, 0.3, 0), r, 120);
            Fx.ring(l, VOLT, base.add(0, 0.6, 0), r * 0.93, 70);
            if (a < 5) {
                for (int i = 0; i < 12; i++) {
                    double ang = Fx.R.nextDouble() * Math.PI * 2;
                    Fx.bolt(l, base.add(0, 1, 0), base.add(Math.cos(ang) * 24, 1.0, Math.sin(ang) * 24), 1.6, 14);
                }
            }
            return ++t[0] >= 10;
        });
    }
}
