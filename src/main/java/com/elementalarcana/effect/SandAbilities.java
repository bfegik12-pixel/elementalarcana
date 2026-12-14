package com.elementalarcana.effect;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Магия Песка: Z — бур, X — зыбучие пески, C — кулак, V — буря, F — прыжок скарабея, B — часы вечности. Главное — стан. */
public final class SandAbilities {
    private static final DustParticleOptions SAND = Fx.dust(0.93f, 0.82f, 0.55f, 1.6f);
    private static final DustParticleOptions DUNE = Fx.dust(0.72f, 0.52f, 0.27f, 2.0f);
    private static final DustParticleOptions GOLD = Fx.dust(1f, 0.78f, 0.2f, 1.3f);
    private static final DustParticleOptions PALE = Fx.dust(1f, 0.95f, 0.8f, 1.0f);
    private static final BlockParticleOption SANDB = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
    private static final BlockParticleOption RSAND = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_SAND.defaultBlockState());
    private static final BlockParticleOption GLASSB = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ORANGE_STAINED_GLASS.defaultBlockState());

    private SandAbilities() {}

    public static void cast(ServerPlayer p, int slot) {
        switch (slot) {
            case 0 -> sandBore(p);
            case 1 -> quicksand(p);
            case 2 -> fist(p);
            case 3 -> sandstorm(p);
            case 4 -> scarab(p);
            case 5 -> hourglass(p);
            default -> { }
        }
    }

    /** Песчаный взрыв: урон, ослепление и главное — стан. */
    private static void sandBlast(ServerLevel l, ServerPlayer p, Vec3 c, double radius, float dmg, int stun, int blind) {
        Fx.sound(l, c, SoundEvents.SAND_BREAK, 2f, 0.6f);
        Fx.sound(l, c, SoundEvents.GENERIC_EXPLODE, 0.9f, 1.4f);
        Fx.part(l, SANDB, c, 90, 0.3, 0.3, 0.3, 0.3);
        Fx.part(l, Fx.SAND_FALL, c, 60, 0.6, 0.6, 0.6, 0.15);
        Fx.part(l, SAND, c, 40, 0.8, 0.5, 0.8, 0);
        Fx.part(l, RSAND, c, 40, 0.5, 0.5, 0.5, 0.2);
        int[] t = {0};
        Tasks.add(() -> {
            double r = 0.8 + t[0] * (radius / 4.0);
            Fx.ring(l, SAND, c.add(0, 0.15, 0), r, Math.min(70, 24 + t[0] * 10));
            Fx.ring(l, GOLD, c.add(0, 0.3, 0), r * 0.8, 30);
            return ++t[0] >= 5;
        });
        for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(radius, radius * 0.8, radius))) {
            if (e.position().distanceTo(c) > radius + e.getBbWidth()) continue;
            Fx.hurt(l, p, e, dmg);
            if (blind > 0) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blind, 0, false, true, true));
            Fx.knock(e, c, 0.3, 0.25);
            Stun.apply(e, stun);
        }
        Fx.screen(l, c, 24, 0.3f + stun / 150f, 8, 0, 0);
    }

    // ======================= Z: Песчаный бур =======================
    private static void sandBore(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 dir = p.getLookAngle();
        Vec3[] b = Fx.basis(dir);
        Vec3[] pos = {p.getEyePosition().add(dir.scale(1.0)).add(0, -0.25, 0)};
        int[] age = {0};
        Fx.sound(l, pos[0], SoundEvents.SAND_BREAK, 1.5f, 0.7f);
        Fx.sound(l, pos[0], SoundEvents.PHANTOM_SWOOP, 1.2f, 0.8f);
        Tasks.add(() -> {
            for (int s = 0; s < 2; s++) {
                Vec3 next = pos[0].add(dir.scale(0.9));
                BlockHitResult br = l.clip(new ClipContext(pos[0], next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                boolean hitEntity = !Fx.targets(l, p, new AABB(pos[0], next).inflate(0.9)).isEmpty();
                if (br.getType() != HitResult.Type.MISS || hitEntity) {
                    sandBlast(l, p, br.getType() != HitResult.Type.MISS ? br.getLocation() : next, 3.4, 8f, 35, 40);
                    return true;
                }
                pos[0] = next;
                Vec3 c = pos[0];
                for (int i = 0; i < 6; i++) {
                    double back = i * 0.35, rad = 0.15 + i * 0.17;
                    double ang = age[0] * 1.2 + s * 0.6 + i * 0.9;
                    for (int k = 0; k < 2; k++) {
                        double a2 = ang + k * Math.PI;
                        Vec3 off = b[0].scale(Math.cos(a2) * rad).add(b[1].scale(Math.sin(a2) * rad));
                        Fx.dot(l, i % 2 == 0 ? SAND : DUNE, c.subtract(dir.scale(back)).add(off));
                    }
                }
                Fx.dot(l, GOLD, c);
                Fx.part(l, SANDB, c, 2, 0.2, 0.2, 0.2, 0.05);
                Fx.part(l, Fx.SAND_FALL, c.subtract(dir.scale(1.2)), 2, 0.2, 0.2, 0.2, 0);
            }
            if (++age[0] > 22) {
                sandBlast(l, p, pos[0], 3.4, 8f, 35, 40);
                return true;
            }
            return false;
        });
    }

    // ======================= X: Зыбучие пески =======================
    private static void quicksand(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = Fx.ground(l, Fx.aim(p, 22));
        final double R = 5.5;
        final int dur = 110;
        Fx.sound(l, c, SoundEvents.SAND_BREAK, 2f, 0.5f);
        Fx.sound(l, c, SoundEvents.WARDEN_TENDRIL_CLICKS, 1.0f, 0.6f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 8.0);
            double r = R * grow;
            for (int arm = 0; arm < 3; arm++) {
                for (int k = 0; k < 14; k++) {
                    double u = k / 14.0;
                    double rr = r * (0.15 + 0.85 * u);
                    double ang = arm * 2.094 + u * 4.0 - a * 0.25;
                    Fx.dot(l, u < 0.5 ? DUNE : SAND, c.add(Math.cos(ang) * rr, 0.1, Math.sin(ang) * rr));
                }
            }
            if (a % 2 == 0) Fx.ring(l, GOLD, c.add(0, 0.12, 0), r, 40);
            for (int i = 0; i < 5; i++) {
                double ang = Fx.R.nextDouble() * Math.PI * 2, rr = Fx.R.nextDouble() * R;
                Fx.stream(l, SANDB, c.add(Math.cos(ang) * rr, 0.4, Math.sin(ang) * rr), new Vec3(-Math.cos(ang), -0.2, -Math.sin(ang)), 0.2);
            }
            Fx.part(l, SANDB, c.x, c.y + 0.2, c.z, 6, 0.3, 0.1, 0.3, 0.05);
            for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(R, 3, R))) {
                double dx = c.x - e.getX(), dz = c.z - e.getZ();
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > R) continue;
                if (d > 0.4) {
                    Vec3 m = e.getDeltaMovement();
                    e.setDeltaMovement(m.x * 0.8 + dx / d * 0.09, Math.min(m.y, 0), m.z * 0.8 + dz / d * 0.09);
                    e.hurtMarked = true;
                }
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 3, false, false, false));
                if (a % 40 == 5) Stun.apply(e, 30);
                if (a % 20 == 10) Fx.hurt(l, p, e, 3f);
            }
            if (a % 20 == 0) Fx.sound(l, c, SoundEvents.SAND_BREAK, 0.8f, 0.5f);
            if (a == dur - 1) {
                for (int h = 0; h < 10; h++) Fx.part(l, SANDB, c.add(0, h, 0), 15, 0.5, 0.3, 0.5, 0.1);
                sandBlast(l, p, c.add(0, 1, 0), R, 10f, 50, 40);
            }
            return ++t[0] >= dur;
        });
    }

    // ======================= C: Кулак Пустыни =======================
    private static void drawFist(ServerLevel l, Vec3 c, int a, double density) {
        int n = (int) (40 * density) + 4;
        Fx.sphere(l, SAND, c, 2.1, n, a * 0.15);
        Fx.sphere(l, DUNE, c, 1.6, n / 2 + 2, a * 0.2);
        for (int i = 0; i < 4; i++) Fx.sphere(l, i % 2 == 0 ? SAND : DUNE, c.add((i - 1.5) * 0.95, -1.7, 0.9), 0.75, n / 6 + 2, a * 0.3);
        Fx.sphere(l, SAND, c.add(1.9, -0.6, -0.4), 0.7, n / 6 + 2, a * 0.3);
    }

    private static void fist(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 g = Fx.ground(l, Fx.aim(p, 22));
        final int FALL = 16;
        Fx.sound(l, g, SoundEvents.ENDER_DRAGON_GROWL, 1.2f, 0.6f);
        Fx.sound(l, g, SoundEvents.SAND_BREAK, 2f, 0.5f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            if (a < FALL) {
                Fx.ring(l, DUNE, g.add(0, 0.15, 0), 5.5 * (1 - a / (double) (FALL + 4)) + 0.8, 36);
                if (a % 3 == 0) Fx.ring(l, GOLD, g.add(0, 0.15, 0), 5.8, 30);
                double f = (a + 1) / (double) FALL;
                f = f * f;
                Vec3 fc = g.add(0, 2.4 + (1 - f) * 18, 0);
                drawFist(l, fc, a, 1.0);
                for (int k = 0; k < 10; k++) {
                    Fx.dot(l, k % 2 == 0 ? SAND : DUNE, fc.add((Fx.R.nextDouble() - 0.5) * 1.6, 2.2 + k * 1.2, (Fx.R.nextDouble() - 0.5) * 1.6));
                }
                Fx.part(l, Fx.SAND_FALL, fc.add(0, -1.5, 0), 6, 1.5, 0.5, 1.5, 0);
                t[0]++;
                return false;
            }
            if (a == FALL) {
                Fx.sound(l, g, SoundEvents.GENERIC_EXPLODE, 3f, 0.5f);
                Fx.sound(l, g, SoundEvents.SAND_BREAK, 3f, 0.4f);
                Fx.part(l, ParticleTypes.EXPLOSION_EMITTER, g.add(0, 1, 0), 1, 0, 0, 0, 0);
                Fx.part(l, SANDB, g.add(0, 0.5, 0), 220, 1.0, 0.4, 1.0, 0.45);
                Fx.part(l, Fx.SAND_FALL, g.add(0, 1.5, 0), 120, 2.0, 1.0, 2.0, 0.1);
                Fx.part(l, SAND, g.add(0, 1.0, 0), 100, 3.0, 0.8, 3.0, 0);
                sandBlast(l, p, g.add(0, 0.5, 0), 5.8, 14f, 60, 60);
                Fx.screen(l, g, 40, 0.9f, 16, 0xFFD060, 4);
                int[] rr = {0};
                Tasks.add(() -> {
                    double r = 1.5 * (rr[0] + 1);
                    Fx.ring(l, DUNE, g.add(0, 0.2, 0), r, 70);
                    Fx.ring(l, SANDB, g.add(0, 0.4, 0), r * 0.9, 50);
                    return ++rr[0] >= 8;
                });
                t[0]++;
                return false;
            }
            int ca = a - FALL;
            double dens = Math.max(0.1, 1 - ca / 20.0);
            Vec3 fc = g.add(0, 2.4, 0);
            drawFist(l, fc, ca, dens);
            Fx.part(l, Fx.SAND_FALL, fc, 12, 1.2, 1.2, 1.2, 0);
            return ++t[0] >= FALL + 20;
        });
    }

    // ======================= V: Песчаная буря =======================
    private static void sandstorm(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = Fx.ground(l, Fx.aim(p, 26));
        final double R = 11;
        final int dur = 130;
        Fx.sound(l, c, SoundEvents.ENDER_DRAGON_FLAP, 2f, 0.5f);
        Fx.sound(l, c, SoundEvents.SAND_BREAK, 2f, 0.4f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 15.0);
            if (a % 2 == 0) {
                for (int hi = 0; hi < 8; hi++) {
                    double h = hi * 1.2, rr = R * grow * (1.0 - 0.03 * hi);
                    for (int k = 0; k < 22; k++) {
                        double ang = k * Math.PI * 2 / 22 + a * 0.16 + hi * 0.5;
                        Fx.dot(l, (k + hi) % 3 == 0 ? DUNE : SAND, c.add(Math.cos(ang) * rr, h + Math.sin(ang * 3) * 0.3, Math.sin(ang) * rr));
                    }
                }
            }
            Fx.part(l, SAND, c.x, c.y + 2.5, c.z, 25, R * 0.55, 2.5, R * 0.55, 0);
            Fx.part(l, Fx.SAND_FALL, c.x, c.y + 5, c.z, 15, R * 0.6, 3, R * 0.6, 0);
            for (int i = 0; i < 8; i++) {
                double ang = Fx.R.nextDouble() * Math.PI * 2, rr = Fx.R.nextDouble() * R;
                Vec3 v = c.add(Math.cos(ang) * rr, 0.4 + Fx.R.nextDouble() * 3, Math.sin(ang) * rr);
                Fx.stream(l, SANDB, v, new Vec3(-Math.sin(ang), 0.05, Math.cos(ang)), 0.6);
            }
            if (a % 10 == 0) Fx.ring(l, GOLD, c.add(0, 0.12, 0), R, 60);
            if (a % 10 == 5) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(R, 6, R))) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz > R * R) continue;
                    Fx.hurt(l, p, e, 2.5f);
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, true, true));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false, false));
                }
            }
            if (a % 40 == 20) {
                Fx.sound(l, c, SoundEvents.ENDER_DRAGON_FLAP, 1.5f, 0.4f);
                Fx.ring(l, SAND, c.add(0, 0.5, 0), R * 0.8, 70);
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(R, 6, R))) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz > R * R) continue;
                    Stun.apply(e, 22);
                }
            }
            if (a == dur - 1) {
                Fx.part(l, SANDB, c.add(0, 3, 0), 250, R * 0.5, 2.5, R * 0.5, 0.4);
                Fx.sound(l, c, SoundEvents.SAND_BREAK, 2f, 0.5f);
            }
            return ++t[0] >= dur;
        });
    }

    // ======================= F: Прыжок Скарабея =======================
    private static void scarab(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0, look.z);
        dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 fd = dir;
        Fx.sound(l, p.position(), SoundEvents.SAND_BREAK, 1.6f, 0.6f);
        Fx.sound(l, p.position(), SoundEvents.ENDER_DRAGON_FLAP, 1.2f, 1.3f);
        Fx.part(l, SANDB, p.position().add(0, 0.3, 0), 70, 0.4, 0.2, 0.4, 0.3);
        Fx.ring(l, GOLD, p.position().add(0, 0.2, 0), 1.6, 30);
        p.setDeltaMovement(fd.x * 1.15, 1.0, fd.z * 1.15);
        p.hurtMarked = true;
        p.fallDistance = 0;
        double[] prevY = {p.getY()};
        int[] t = {0};
        Tasks.add(() -> {
            if (!p.isAlive() || p.isRemoved()) return true;
            int a = t[0]++;
            p.fallDistance = 0;
            Vec3[] b = Fx.basis(fd);
            Vec3 center = p.position().add(0, 1.0, 0);
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 8; i++) {
                    double flap = Math.sin(a * 0.7 + i * 0.3) * 0.25;
                    Vec3 pt = center.add(b[0].scale(side * (0.3 + i * 0.3)))
                            .add(b[1].scale(0.2 + Math.sin(i * 0.3) * 0.45 + flap))
                            .subtract(fd.scale(0.4 + i * 0.12));
                    Fx.dot(l, i % 2 == 0 ? GOLD : SAND, pt);
                }
            }
            Fx.part(l, SANDB, center.subtract(fd.scale(0.8)), 6, 0.3, 0.4, 0.3, 0.05);
            Fx.part(l, Fx.SAND_FALL, center.subtract(fd.scale(1.0)), 4, 0.3, 0.3, 0.3, 0);
            boolean still = Math.abs(p.getY() - prevY[0]) < 0.01;
            prevY[0] = p.getY();
            if ((a >= 6 && still) || a >= 50) {
                Vec3 c = p.position();
                sandBlast(l, p, c.add(0, 0.3, 0), 4.8, 9f, 40, 0);
                Fx.screen(l, c, 30, 0.5f, 8, 0, 0);
                int[] rr = {0};
                Tasks.add(() -> {
                    Fx.ring(l, SANDB, c.add(0, 0.3, 0), 1.0 + rr[0] * 0.9, 40);
                    return ++rr[0] >= 6;
                });
                return true;
            }
            return false;
        });
    }

    // ======================= B: Песочные Часы Вечности (УЛЬТИМЕЙТ) =======================
    private static double hgR(double y) { return 0.35 + 3.0 * Math.pow(Math.abs(y) / 6.5, 0.65); }

    private static void drawHourglass(ServerLevel l, Vec3 c, int a, double grow, double frac) {
        if (a % 2 == 0) {
            for (int k = 0; k < 6; k++) {
                double ang = k * Math.PI / 3 + a * 0.03;
                for (int i = 0; i <= 20; i++) {
                    double y = -6.5 + i * 0.65;
                    double r = hgR(y) * grow;
                    Fx.dot(l, i % 3 == 0 ? GOLD : PALE, c.add(Math.cos(ang) * r, y * grow, Math.sin(ang) * r));
                }
            }
            Fx.ring(l, GOLD, c.add(0, 6.5 * grow, 0), (hgR(6.5) + 0.2) * grow, 34);
            Fx.ring(l, GOLD, c.add(0, -6.5 * grow, 0), (hgR(6.5) + 0.2) * grow, 34);
            Fx.ring(l, PALE, c, 0.5 * grow, 8);
        }
        for (int i = 0; i < 14; i++) {
            boolean upper = i % 2 == 0;
            double y = upper ? 0.5 + Fx.R.nextDouble() * 6.0 * frac : -6.4 + Fx.R.nextDouble() * 6.0 * (1 - frac);
            double r = hgR(y) * grow * 0.85 * Math.sqrt(Fx.R.nextDouble());
            double ang = Fx.R.nextDouble() * Math.PI * 2;
            Fx.dot(l, SAND, c.add(Math.cos(ang) * r, y * grow, Math.sin(ang) * r));
        }
    }

    private static void hourglass(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 base = p.position();
        Vec3 c = base.add(0, 13, 0);
        final double R = 20;
        final int CHARGE = 40, END = 150;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, END + 60, 3, false, false, true));
        Fx.sound(l, base, SoundEvents.ENDER_DRAGON_GROWL, 2f, 0.6f);
        Fx.sound(l, base, SoundEvents.BEACON_ACTIVATE, 2f, 0.6f);
        Fx.sound(l, base, SoundEvents.SAND_BREAK, 3f, 0.5f);
        int[] t = {0};
        Tasks.add(() -> {
            if (!p.isAlive() || p.isRemoved()) return true;
            int a = t[0];
            double grow = Math.min(1.0, a / (double) CHARGE);
            double frac = a < CHARGE ? 1.0 : Math.max(0.0, 1.0 - (a - CHARGE) / (double) (END - CHARGE));
            drawHourglass(l, c, a, grow, frac);
            // солнечная печать на земле
            if (a % 3 == 0) {
                Fx.ring(l, GOLD, base.add(0, 0.15, 0), 9 * grow, 50);
                Fx.ring(l, DUNE, base.add(0, 0.15, 0), 5 * grow, 30);
                for (int k = 0; k < 12; k++) {
                    double ang = k * Math.PI / 6 + a * 0.02;
                    Fx.dot(l, PALE, base.add(Math.cos(ang) * 10 * grow, 0.15, Math.sin(ang) * 10 * grow));
                }
            }
            // песчаные вихри
            for (int arm = 0; arm < 3; arm++) {
                for (int k = 0; k < 8; k++) {
                    double u = ((a * 0.04) + k / 8.0) % 1.0;
                    double rr = 10 * (1 - u) + 1.5;
                    double ang = arm * 2.094 + u * 4 - a * 0.1;
                    Fx.dot(l, k % 2 == 0 ? SAND : DUNE, base.add(Math.cos(ang) * rr, u * 12, Math.sin(ang) * rr));
                }
            }
            if (a % 8 == 0) Fx.screen(l, base, 40, a < CHARGE ? 0.2f : 0.35f, 12, 0, 0);
            // остановка времени
            if (a == CHARGE) {
                Fx.sound(l, base, SoundEvents.BELL_BLOCK, 4f, 0.5f);
                Fx.sound(l, base, SoundEvents.WARDEN_SONIC_BOOM, 2f, 1.2f);
                Fx.screen(l, base, 60, 1.0f, 20, 0xFFD060, 12);
                Fx.part(l, ParticleTypes.FLASH, c, 1, 0, 0, 0, 0);
                for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(R, 16, R))) {
                    double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                    if (dx * dx + dz * dz <= R * R) Stun.apply(e, 110);
                }
                int[] rr = {0};
                Tasks.add(() -> {
                    Fx.ring(l, GOLD, base.add(0, 0.3, 0), 2.5 * (rr[0] + 1), 120);
                    Fx.ring(l, SANDB, base.add(0, 0.5, 0), 2.3 * (rr[0] + 1), 80);
                    return ++rr[0] >= 8;
                });
            }
            // сыплющийся песок и барханы
            if (a >= CHARGE && a < END) {
                for (int i = 0; i <= 13; i++) {
                    Fx.dot(l, SAND, base.add((Fx.R.nextDouble() - 0.5) * 0.25, 0.1 + i * 0.5, (Fx.R.nextDouble() - 0.5) * 0.25));
                }
                Fx.part(l, SANDB, base.add(0, 0.2, 0), 8, 0.4, 0.1, 0.4, 0.1);
                double mg = (a - CHARGE) / (double) (END - CHARGE);
                for (int i = 0; i < 12; i++) {
                    double ang = Fx.R.nextDouble() * Math.PI * 2, rr = Fx.R.nextDouble() * 3.0 * (0.3 + mg);
                    Fx.dot(l, DUNE, base.add(Math.cos(ang) * rr, 0.1 + (1 - rr / (3.3 + 3 * mg)) * 1.8 * mg, Math.sin(ang) * rr));
                }
                if (a % 6 == 0) {
                    for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(R, 16, R))) {
                        double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                        if (dx * dx + dz * dz <= R * R && Stun.isStunned(e)) Fx.sphere(l, SAND, e.getBoundingBox().getCenter(), 0.9, 10, a);
                    }
                }
                if (a % 25 == 10) {
                    Fx.sound(l, base, SoundEvents.SAND_BREAK, 2f, 0.4f);
                    Tasks.add(Fx.shock(l, p, base, R, 10, 5f, 0.0, 0.0, null));
                    int[] rr = {0};
                    Tasks.add(() -> {
                        Fx.ring(l, SAND, base.add(0, 0.3, 0), 2.0 * (rr[0] + 1), 100);
                        Fx.ring(l, GOLD, base.add(0, 0.5, 0), 1.9 * (rr[0] + 1), 60);
                        return ++rr[0] >= 10;
                    });
                }
            }
            if (a == END) {
                finale(l, p, base, c);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    private static void finale(ServerLevel l, ServerPlayer p, Vec3 base, Vec3 c) {
        Fx.sound(l, base, SoundEvents.GENERIC_EXPLODE, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.GLASS_BREAK, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.GLASS_BREAK, 4f, 0.9f);
        Fx.sound(l, base, SoundEvents.BELL_BLOCK, 4f, 0.4f);
        Fx.sound(l, base, SoundEvents.SAND_BREAK, 4f, 0.4f);
        Fx.screen(l, base, 64, 1.7f, 36, 0xFFD060, 16);
        Fx.part(l, ParticleTypes.FLASH, c, 1, 0, 0, 0, 0);
        Fx.part(l, ParticleTypes.FLASH, base.add(0, 2, 0), 1, 0, 0, 0, 0);
        for (int i = 0; i < 6; i++) {
            double a = Fx.R.nextDouble() * Math.PI * 2, d = Fx.R.nextDouble() * 12;
            Fx.dot(l, ParticleTypes.EXPLOSION_EMITTER, Fx.ground(l, base.add(Math.cos(a) * d, 0, Math.sin(a) * d)).add(0, 1, 0));
        }
        Fx.part(l, GLASSB, c, 300, 3.5, 6, 3.5, 0.5);
        Fx.part(l, SANDB, c, 300, 3.5, 6, 3.5, 0.6);
        Fx.part(l, Fx.SAND_FALL, base.add(0, 4, 0), 250, 6, 4, 6, 0.3);
        Fx.part(l, GOLD, c, 120, 4, 6, 4, 0);
        Tasks.add(Fx.shock(l, p, base, 24, 10, 24f, 1.8, 0.8, e -> Stun.apply(e, 50)));
        int[] t = {0};
        Tasks.add(() -> {
            double r = 2.8 * (t[0] + 1);
            Fx.ring(l, SAND, base.add(0, 0.3, 0), r, Math.min(140, 50 + t[0] * 10));
            Fx.ring(l, GOLD, base.add(0, 0.6, 0), r * 0.93, 80);
            Fx.ring(l, SANDB, base.add(0, 0.9, 0), r * 0.85, 60);
            for (int i = 0; i < 14; i++) {
                double a = Fx.R.nextDouble() * Math.PI * 2;
                Fx.part(l, SANDB, base.add(Math.cos(a) * r, 0.5, Math.sin(a) * r), 6, 0.3, 1.2, 0.3, 0.1);
            }
            return ++t[0] >= 10;
        });
    }
}
