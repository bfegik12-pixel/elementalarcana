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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Магия Огня: Z — сфера, X — кольцо, C — столпы, V — метеориты, F — рывок, B — ультимейт. */
public final class FireAbilities {
    private static final DustColorTransitionOptions SUN = Fx.dustT(1f, 0.88f, 0.25f, 1f, 0.3f, 0.02f, 2.2f);
    private static final DustColorTransitionOptions EMBER = Fx.dustT(1f, 0.55f, 0.1f, 0.7f, 0.05f, 0f, 1.3f);
    private static final DustParticleOptions RED = Fx.dust(1f, 0.15f, 0.05f, 1.5f);
    private static final DustParticleOptions GOLD = Fx.dust(1f, 0.85f, 0.3f, 1.2f);

    private FireAbilities() {}

    public static void cast(ServerPlayer p, int slot) {
        switch (slot) {
            case 0 -> orb(p);
            case 1 -> firenado(p);
            case 2 -> pillars(p);
            case 3 -> meteors(p);
            case 4 -> dash(p);
            case 5 -> sunWrath(p);
            default -> { }
        }
    }

    // ======================= Z: Огненная сфера =======================
    private static void orb(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 dir = p.getLookAngle();
        Vec3[] b = Fx.basis(dir);
        Vec3[] pos = {p.getEyePosition().add(dir.scale(1.0)).add(0, -0.25, 0)};
        int[] age = {0};
        Fx.sound(l, pos[0], SoundEvents.BLAZE_SHOOT, 1.4f, 0.7f);
        Fx.sound(l, pos[0], SoundEvents.FIRECHARGE_USE, 1.2f, 0.8f);
        Tasks.add(() -> {
            for (int s = 0; s < 2; s++) {
                Vec3 next = pos[0].add(dir.scale(0.9));
                BlockHitResult br = l.clip(new ClipContext(pos[0], next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                boolean hitEntity = !Fx.targets(l, p, new AABB(pos[0], next).inflate(0.9)).isEmpty();
                if (br.getType() != HitResult.Type.MISS || hitEntity) {
                    orbBoom(l, p, br.getType() != HitResult.Type.MISS ? br.getLocation() : next);
                    return true;
                }
                pos[0] = next;
                Vec3 c = pos[0];
                double a = age[0] * 0.9 + s * 0.45;
                Fx.part(l, ParticleTypes.FLAME, c, 6, 0.22, 0.22, 0.22, 0.02);
                Fx.part(l, SUN, c, 3, 0.3, 0.3, 0.3, 0);
                if (age[0] % 2 == 0) Fx.dot(l, ParticleTypes.LAVA, c);
                for (int k = 0; k < 3; k++) {
                    double ang = a + k * 2.094;
                    Vec3 o = b[0].scale(Math.cos(ang) * 0.75).add(b[1].scale(Math.sin(ang) * 0.75));
                    Fx.dot(l, k == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, c.add(o));
                }
                Fx.part(l, ParticleTypes.LARGE_SMOKE, c.subtract(dir.scale(0.6)), 1, 0.1, 0.1, 0.1, 0.01);
            }
            if (++age[0] > 22) {
                orbBoom(l, p, pos[0]);
                return true;
            }
            return false;
        });
    }

    private static void orbBoom(ServerLevel l, ServerPlayer p, Vec3 c) {
        impact(l, p, c, 4.5, 11f, 1.6f);
        Fx.patch(l, p, Fx.ground(l, c), 3.5, 80, 2f, 1);
    }

    /** Огненный взрыв (используется сферой, метеоритами и лучами ультимейта). */
    private static void impact(ServerLevel l, ServerPlayer p, Vec3 c, double radius, float dmg, float vol) {
        Fx.sound(l, c, SoundEvents.GENERIC_EXPLODE, vol, 0.75f + Fx.R.nextFloat() * 0.35f);
        Fx.part(l, ParticleTypes.EXPLOSION, c, 3, radius * 0.3, 0.3, radius * 0.3, 0);
        Fx.part(l, ParticleTypes.FLAME, c, (int) (60 + radius * 14), 0.25, 0.25, 0.25, 0.32);
        Fx.part(l, ParticleTypes.LAVA, c, 14, 0.6, 0.4, 0.6, 0);
        Fx.part(l, SUN, c.add(0, 0.6, 0), 30, radius * 0.3, 0.5, radius * 0.3, 0);
        Fx.part(l, ParticleTypes.LARGE_SMOKE, c.add(0, 0.5, 0), 16, 0.5, 0.4, 0.5, 0.06);
        int[] t = {0};
        Tasks.add(() -> {
            double r = 0.8 + t[0] * (radius / 4.0);
            Fx.ring(l, ParticleTypes.FLAME, c.add(0, 0.15, 0), r, Math.min(60, 20 + t[0] * 8));
            return ++t[0] >= 5;
        });
        for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(radius, radius * 0.8, radius))) {
            if (e.position().distanceTo(c) > radius + e.getBbWidth()) continue;
            Fx.hurt(l, p, e, dmg);
            e.setSecondsOnFire(5);
            Fx.knock(e, c, 0.8, 0.4);
        }
        Fx.screen(l, c, 24, 0.3f + vol * 0.15f, 8, 0, 0);
    }

    // ======================= X: Кольцо Феникса =======================
    private static void phoenixRing(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 0.15, 0);
        Fx.sound(l, c, SoundEvents.FIRECHARGE_USE, 1.5f, 0.6f);
        Fx.sound(l, c, SoundEvents.BLAZE_SHOOT, 1.5f, 0.5f);
        Fx.sound(l, c, SoundEvents.GENERIC_EXPLODE, 0.8f, 1.3f);
        Fx.screen(l, c, 24, 0.4f, 10, 0, 0);
        // огненные «перья» во все стороны
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI * 2 / 28;
            Fx.stream(l, i % 3 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, c, new Vec3(Math.cos(a), 0.3, Math.sin(a)), 0.9);
        }
        Fx.part(l, ParticleTypes.FLAME, c.add(0, 0.5, 0), 60, 0.3, 0.2, 0.3, 0.4);
        phoenixBird(l, p, c, p.getLookAngle());
        Tasks.add(Fx.shock(l, p, c, 10, 12, 10f, 1.1, 0.5, e -> e.setSecondsOnFire(6)));
        int[] t = {0};
        Tasks.add(() -> {
            double r = 0.8 + t[0] * 0.8;
            Fx.ring(l, ParticleTypes.FLAME, c, r, Math.min(90, 24 + t[0] * 8));
            Fx.ring(l, EMBER, c.add(0, 0.4, 0), Math.max(0.3, r - 0.5), 50);
            Fx.ring(l, GOLD, c.add(0, 0.8 + Math.sin(t[0]) * 0.2, 0), r * 0.85, 32);
            for (int i = 0; i < 14; i++) {
                double a = Fx.R.nextDouble() * Math.PI * 2;
                Vec3 v = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                Fx.stream(l, ParticleTypes.FLAME, v, new Vec3(0, 1, 0), 0.22 + Fx.R.nextDouble() * 0.2);
            }
            return ++t[0] >= 12;
        });
    }

    // ======================= C: Столпы Преисподней =======================
    private static void pillars(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = Fx.ground(l, Fx.aim(p, 32));
        Fx.sound(l, p.position(), SoundEvents.BLAZE_AMBIENT, 1.5f, 0.5f);
        Fx.sound(l, target, SoundEvents.LAVA_POP, 1.5f, 0.6f);
        Fx.cracks(l, target.add(0, 0.1, 0), 10, 40, 1);
        // предупреждающий круг
        int[] w = {0};
        Tasks.add(() -> {
            Fx.ring(l, RED, target.add(0, 0.2, 0), 8 * (1 - w[0] / 24.0) + 1.2, 40);
            return ++w[0] >= 24;
        });
        for (int wave = 0; wave < 4; wave++) {
            final int wv = wave;
            double radius = wave == 0 ? 0 : 1.8 + wave * 2.2;
            int count = wave == 0 ? 1 : 4 + wave * 4;
            Fx.later(8 + wave * 7, () -> {
                for (int i = 0; i < count; i++) {
                    double a = i * Math.PI * 2 / count + wv * 0.5;
                    Vec3 base = Fx.ground(l, target.add(Math.cos(a) * radius, 0, Math.sin(a) * radius));
                    pillar(l, p, base, wv == 0 ? 11 : 8);
                }
                Fx.screen(l, target, 30, 0.35f, 6, 0, 0);
            });
        }
    }

    private static void pillar(ServerLevel l, ServerPlayer p, Vec3 base, double height) {
        Fx.sound(l, base, SoundEvents.FIRECHARGE_USE, 1.0f, 0.5f + Fx.R.nextFloat() * 0.3f);
        Fx.sound(l, base, SoundEvents.GENERIC_EXPLODE, 0.5f, 1.2f);
        for (LivingEntity e : Fx.targets(l, p, new AABB(base.x - 2, base.y - 1, base.z - 2, base.x + 2, base.y + height, base.z + 2))) {
            Fx.hurt(l, p, e, 9f);
            e.setSecondsOnFire(5);
            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.95, 0));
            e.hurtMarked = true;
        }
        int[] a = {0};
        Tasks.add(() -> {
            double h = Math.min(height, (a[0] + 1) * 1.6);
            Fx.part(l, ParticleTypes.FLAME, base.x, base.y + h / 2, base.z, 24, 0.45, h * 0.35, 0.45, 0.03);
            Fx.part(l, SUN, base.x, base.y + h / 2, base.z, 10, 0.5, h * 0.3, 0.5, 0);
            if (a[0] % 2 == 0) Fx.part(l, ParticleTypes.LAVA, base.x, base.y + h / 2, base.z, 2, 0.4, h * 0.3, 0.4, 0);
            for (int k = 0; k < 2; k++) {
                double ang = a[0] * 0.9 + k * Math.PI;
                Fx.dot(l, ParticleTypes.SOUL_FIRE_FLAME, base.add(Math.cos(ang) * 0.9, (a[0] * 1.1) % h, Math.sin(ang) * 0.9));
            }
            if (a[0] == 0) {
                Fx.part(l, ParticleTypes.FLAME, base.add(0, 0.3, 0), 40, 0.2, 0.2, 0.2, 0.3);
                Fx.ring(l, ParticleTypes.FLAME, base.add(0, 0.2, 0), 1.5, 24);
            }
            if (a[0] == 4) Fx.part(l, ParticleTypes.LARGE_SMOKE, base.add(0, height, 0), 8, 0.5, 0.3, 0.5, 0.05);
            return ++a[0] >= 10;
        });
    }

    // ======================= V: Метеоритный дождь =======================
    private static void meteors(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = Fx.ground(l, Fx.aim(p, 40));
        Fx.sound(l, target, SoundEvents.ENDER_DRAGON_GROWL, 1.0f, 0.7f);
        Fx.sound(l, p.position(), SoundEvents.BLAZE_SHOOT, 1.3f, 0.4f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            if (a % 2 == 0) {
                Fx.ring(l, RED, target.add(0, 0.2, 0), 9, 48);
                Fx.ring(l, RED, target.add(0, 0.2, 0), 9 * (1 - (a % 20) / 20.0), 24);
            }
            if (a >= 8 && a <= 68 && a % 3 == 0) spawnMeteor(l, p, target);
            if (a == 40) Fx.cracks(l, target.add(0, 0.1, 0), 9, 50, 1);
            if (a == 70) Fx.patch(l, p, target, 7, 80, 3f, 1);
            return ++t[0] > 85;
        });
    }

    private static void spawnMeteor(ServerLevel l, ServerPlayer p, Vec3 target) {
        double ang = Fx.R.nextDouble() * Math.PI * 2, d = Math.sqrt(Fx.R.nextDouble()) * 9;
        Vec3 land = Fx.ground(l, target.add(Math.cos(ang) * d, 0, Math.sin(ang) * d));
        Vec3 start = land.add(-11, 34, -7);
        Vec3 back = start.subtract(land).normalize();
        int dur = 13;
        int[] a = {0};
        Tasks.add(() -> {
            double f = (a[0] + 1) / (double) dur;
            Vec3 pos = start.lerp(land, f);
            Fx.part(l, ParticleTypes.FLAME, pos, 14, 0.5, 0.5, 0.5, 0.03);
            Fx.part(l, SUN, pos, 6, 0.5, 0.5, 0.5, 0);
            Fx.part(l, ParticleTypes.LAVA, pos, 2, 0.4, 0.4, 0.4, 0);
            for (int k = 1; k <= 6; k++) {
                Vec3 tp = pos.add(back.scale(k * 0.9));
                Fx.part(l, ParticleTypes.LARGE_SMOKE, tp, 1, 0.15, 0.15, 0.15, 0.01);
                if (k % 2 == 0) Fx.dot(l, ParticleTypes.FLAME, tp);
            }
            if (++a[0] >= dur) {
                impact(l, p, land, 4.3, 13f, 1.4f);
                return true;
            }
            return false;
        });
    }

    // ======================= F: Крылья Феникса =======================
    private static void dash(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Fx.sound(l, p.position(), SoundEvents.BLAZE_SHOOT, 1.5f, 0.5f);
        Fx.sound(l, p.position(), SoundEvents.ENDER_DRAGON_FLAP, 1.2f, 1.4f);
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, false, false, true));
        Fx.dash(p, 1.9, 12, 9f, e -> e.setSecondsOnFire(6), (lv, pl, dir, age) -> {
            Vec3[] b = Fx.basis(dir);
            Vec3 center = pl.position().add(0, 1.0, 0);
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 10; i++) {
                    double wing = Math.sin(age * 0.9 + i * 0.3) * 0.2;
                    Vec3 pt = center
                            .add(b[0].scale(side * (0.3 + i * 0.28)))
                            .add(b[1].scale(0.25 + Math.sin(i * 0.35) * 0.5 + i * 0.06 + wing))
                            .subtract(dir.scale(0.4 + i * 0.08));
                    Fx.dot(lv, ParticleTypes.FLAME, pt);
                    if (i % 3 == 0) Fx.dot(lv, SUN, pt);
                    Vec3 pt2 = center
                            .add(b[0].scale(side * (0.3 + i * 0.22)))
                            .add(b[1].scale(-0.1 - i * 0.02))
                            .subtract(dir.scale(0.5 + i * 0.12));
                    if (i % 2 == 0) Fx.dot(lv, EMBER, pt2);
                }
            }
            Fx.part(lv, ParticleTypes.FLAME, center.subtract(dir.scale(0.8)), 8, 0.3, 0.3, 0.3, 0.02);
            Fx.part(lv, ParticleTypes.LAVA, center.subtract(dir.scale(0.6)), 1, 0.3, 0.3, 0.3, 0);
            Fx.part(lv, ParticleTypes.SMOKE, center.subtract(dir.scale(1.2)), 4, 0.3, 0.3, 0.3, 0.02);
            if (age % 3 == 0) Fx.patch(lv, pl, pl.position(), 1.6, 40, 2f, 1);
        }, () -> {
            Vec3 c = p.position().add(0, 1, 0);
            Fx.part(l, ParticleTypes.FLAME, c, 90, 0.3, 0.3, 0.3, 0.4);
            Fx.ring(l, SUN, c, 2.5, 40);
            Fx.sound(l, c, SoundEvents.FIRECHARGE_USE, 1.2f, 0.8f);
        });
    }

    // ======================= X: Огненный вихрь (торнадо) =======================
    private static void firenado(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0, look.z);
        dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 fd = dir;
        Vec3[] pos = {Fx.ground(l, p.position().add(fd.scale(3)))};
        Fx.sound(l, pos[0], SoundEvents.BLAZE_SHOOT, 1.5f, 0.5f);
        Fx.sound(l, pos[0], SoundEvents.LAVA_AMBIENT, 1.5f, 0.6f);
        Fx.screen(l, pos[0], 24, 0.3f, 8, 0, 0);
        final int dur = 70;
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            pos[0] = Fx.ground(l, pos[0].add(fd.scale(0.4)));
            Vec3 c = pos[0];
            double grow = Math.min(1.0, a / 10.0);
            for (int arm = 0; arm < 4; arm++) {
                for (int k = 0; k < 12; k++) {
                    double h = k * 0.8 * grow;
                    double rr = 0.7 + h * 0.4;
                    double ang = a * 0.45 + h * 0.7 + arm * Math.PI / 2;
                    Vec3 v = c.add(Math.cos(ang) * rr, h, Math.sin(ang) * rr);
                    Fx.dot(l, k % 3 == 0 ? SUN : k % 3 == 1 ? ParticleTypes.FLAME : EMBER, v);
                }
            }
            Fx.part(l, ParticleTypes.FLAME, c.x, c.y + 4, c.z, 12, 0.5, 4, 0.5, 0.02);
            if (a % 3 == 0) Fx.part(l, ParticleTypes.LAVA, c.x, c.y + 3, c.z, 2, 1.0, 3, 1.0, 0);
            Fx.part(l, ParticleTypes.LARGE_SMOKE, c.x, c.y + 9.5, c.z, 4, 1.5, 0.4, 1.5, 0.02);
            for (int i = 0; i < 4; i++) {
                double ang = Fx.R.nextDouble() * Math.PI * 2;
                Vec3 v = c.add(Math.cos(ang) * 4, 0.2, Math.sin(ang) * 4);
                Fx.stream(l, ParticleTypes.FLAME, v, new Vec3(-Math.sin(ang), 0.2, Math.cos(ang)), 0.5);
            }
            for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(4.5, 9, 4.5))) {
                double dx = c.x - e.getX(), dz = c.z - e.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 4.5) continue;
                Vec3 pull = dist > 0.1 ? new Vec3(dx / dist, 0, dz / dist).scale(0.1) : Vec3.ZERO;
                Vec3 tan = dist > 0.1 ? new Vec3(-dz / dist, 0, dx / dist).scale(0.16) : Vec3.ZERO;
                double up = e.getY() < c.y + 7 ? 0.1 : -0.03;
                e.setDeltaMovement(e.getDeltaMovement().scale(0.85).add(pull).add(tan).add(0, up, 0));
                e.hurtMarked = true;
                e.fallDistance = 0;
                if (a % 8 == 0) {
                    Fx.hurt(l, p, e, 4f);
                    e.setSecondsOnFire(4);
                }
            }
            if (a % 10 == 0) Fx.sound(l, c, SoundEvents.FIRECHARGE_USE, 1.0f, 0.5f);
            if (a == dur - 1) {
                Fx.sound(l, c, SoundEvents.GENERIC_EXPLODE, 1.5f, 0.8f);
                Fx.part(l, ParticleTypes.FLAME, c.add(0, 3, 0), 160, 0.5, 2.5, 0.5, 0.5);
                Fx.ring(l, SUN, c.add(0, 0.3, 0), 4.5, 50);
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(5, 6, 5))) {
                    Fx.hurt(l, p, e, 8f);
                    e.setSecondsOnFire(6);
                    Fx.knock(e, c, 1.0, 0.5);
                }
            }
            return ++t[0] >= dur;
        });
    }

    // ----------------------- огненная птица Феникс -----------------------
    private static void phoenixBird(ServerLevel l, ServerPlayer p, Vec3 c, Vec3 look) {
        Vec3 dir = new Vec3(look.x, 0, look.z);
        dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 fd = dir;
        Vec3 right = new Vec3(-dir.z, 0, dir.x);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            Vec3 pos = c.add(fd.scale(1.5 + a * 0.6)).add(0, 1.4 + a * 0.07, 0);
            double flap = Math.sin(a * 0.55);
            for (int i = 0; i < 12; i++) {
                double f = i / 11.0;
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 pt = pos.add(right.scale(side * (0.3 + f * 3.4)))
                            .add(0, flap * f * 1.6 - f * f * 0.5, 0)
                            .subtract(fd.scale(f * 1.1 - 0.3));
                    Fx.dot(l, i % 2 == 0 ? ParticleTypes.FLAME : SUN, pt);
                    if (i == 11) Fx.dot(l, ParticleTypes.SOUL_FIRE_FLAME, pt);
                }
            }
            for (int i = -3; i <= 3; i++) Fx.dot(l, ParticleTypes.FLAME, pos.add(fd.scale(i * 0.28)));
            Fx.dot(l, GOLD, pos.add(fd.scale(1.15)).add(0, 0.15, 0));
            for (int k = 1; k <= 6; k++) {
                Vec3 tp = pos.subtract(fd.scale(0.9 + k * 0.45)).add(right.scale(Math.sin(k * 1.3 + a * 0.4) * 0.35)).add(0, -0.1 * k, 0);
                Fx.dot(l, k % 2 == 0 ? ParticleTypes.FLAME : EMBER, tp);
            }
            Fx.part(l, ParticleTypes.FLAME, pos.subtract(fd.scale(1.6)), 3, 0.25, 0.25, 0.25, 0.02);
            return ++t[0] >= 26;
        });
    }

    // ======================= B: Гнев Солнца (УЛЬТИМЕЙТ) =======================
    private static Vec3 ringPoint(Vec3 center, double r, double ang, double tilt, double yaw) {
        Vec3 v = new Vec3(Math.cos(ang) * r, 0, Math.sin(ang) * r);
        v = Fx.rotX(v, tilt);
        v = Fx.rotY(v, yaw);
        return center.add(v);
    }

    private static void sunWrath(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 base = p.position();
        Vec3 sun = base.add(0, 17, 0);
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
            if (a < CHARGE) radius = 0.8 + 5.5 * Math.pow(a / (double) CHARGE, 0.7);
            else if (a < END) radius = 6.3 + Math.sin(a * 0.4) * 0.35;
            else radius = Math.max(0.6, 6.3 * (1 - (a - END) / (double) (COLLAPSE - END)));

            // тело Солнца
            Fx.sphere(l, SUN, sun, radius, Math.min(70, 30 + (int) (radius * 8)), a * 0.13);
            Fx.part(l, ParticleTypes.FLAME, sun, 12, radius * 0.6, radius * 0.6, radius * 0.6, 0.05);
            if (a % 3 == 0) Fx.part(l, ParticleTypes.LAVA, sun, 3, radius * 0.7, radius * 0.7, radius * 0.7, 0);
            // орбитальные кольца короны
            for (int j = 0; j < 3; j++) {
                double r2 = radius + 2.2 + j * 1.4;
                double dirSign = (j % 2 == 0) ? 1 : -1;
                for (int n = 0; n < 22; n++) {
                    double ang = n * Math.PI * 2 / 22 + a * 0.12 * (j + 1) * dirSign;
                    Fx.dot(l, j == 0 ? ParticleTypes.FLAME : GOLD, ringPoint(sun, r2, ang, j * Math.PI / 3, a * 0.02));
                }
            }
            // потоки пламени, стекающиеся к Солнцу
            if (a < END) {
                for (int arm = 0; arm < 4; arm++) {
                    for (int k = 0; k < 10; k++) {
                        double u = ((a * 0.04) + k / 10.0) % 1.0;
                        double r = 13 * (1 - u) + 1.5;
                        double ang = arm * Math.PI / 2 + u * 5 - a * 0.08;
                        Fx.dot(l, ParticleTypes.FLAME, base.add(Math.cos(ang) * r, u * 17, Math.sin(ang) * r));
                    }
                }
            }
            if (a % 4 == 0 && a < END) Fx.ring(l, RED, base.add(0, 0.2, 0), 13 - (a % 20) * 0.4, 50);
            if (a % 8 == 0 && a < END) Fx.screen(l, base, 40, a < CHARGE ? 0.2f + 0.5f * a / CHARGE : 0.7f, 12, 0, 0);

            if (a == CHARGE) {
                Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.5f);
                Fx.screen(l, base, 50, 1.0f, 20, 0xFFAA33, 10);
            }
            if (a >= CHARGE && a < END) {
                if (a % 3 == 0) {
                    int n = a > CHARGE + 60 ? 2 : 1;
                    for (int i = 0; i < n; i++) strike(l, p, base, sun);
                }
                if (a % 12 == 0) Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.6f + Fx.R.nextFloat() * 0.3f);
            }
            if (a == COLLAPSE) {
                detonate(l, p, base, sun);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    private static void strike(ServerLevel l, ServerPlayer p, Vec3 base, Vec3 sun) {
        double ang = Fx.R.nextDouble() * Math.PI * 2, d = 3 + Math.sqrt(Fx.R.nextDouble()) * 17;
        Vec3 g = Fx.ground(l, base.add(Math.cos(ang) * d, 0, Math.sin(ang) * d));
        int[] age = {0};
        Tasks.add(() -> {
            if (age[0] < 8) {
                Fx.ring(l, RED, g.add(0, 0.15, 0), 3.5, 16);
                age[0]++;
                return false;
            }
            for (int i = 0; i <= 18; i++) {
                Vec3 pt = sun.lerp(g, i / 18.0);
                Fx.dot(l, i % 2 == 0 ? SUN : ParticleTypes.FLAME, pt);
            }
            Fx.part(l, ParticleTypes.FLAME, g.add(0, 3, 0), 30, 0.5, 3, 0.5, 0.05);
            impact(l, p, g, 4.2, 15f, 1.2f);
            return true;
        });
    }

    private static void detonate(ServerLevel l, ServerPlayer p, Vec3 base, Vec3 sun) {
        Fx.sound(l, base, SoundEvents.GENERIC_EXPLODE, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.ENDER_DRAGON_GROWL, 2f, 0.6f);
        Fx.screen(l, base, 64, 1.6f, 40, 0xFFCC66, 14);
        Fx.part(l, ParticleTypes.FLASH, sun, 1, 0, 0, 0, 0);
        Fx.part(l, ParticleTypes.FLASH, base.add(0, 1, 0), 1, 0, 0, 0, 0);
        for (int i = 0; i < 10; i++) {
            double a = Fx.R.nextDouble() * Math.PI * 2, d = Fx.R.nextDouble() * 12;
            Fx.dot(l, ParticleTypes.EXPLOSION_EMITTER, Fx.ground(l, base.add(Math.cos(a) * d, 0, Math.sin(a) * d)).add(0, 1, 0));
        }
        Fx.part(l, ParticleTypes.FLAME, sun, 300, 3, 3, 3, 0.9);
        Fx.part(l, ParticleTypes.LAVA, base.add(0, 1, 0), 120, 6, 1, 6, 0.3);
        for (int i = 0; i < 20; i++) {
            Fx.part(l, ParticleTypes.FLAME, base.add(0, i * 1.2, 0), 10, 0.8, 0.4, 0.8, 0.15);
            if (i % 2 == 0) Fx.part(l, SUN, base.add(0, i * 1.2, 0), 6, 0.9, 0.4, 0.9, 0);
        }
        Tasks.add(Fx.shock(l, p, base, 28, 10, 30f, 2.2, 0.9, e -> e.setSecondsOnFire(10)));
        int[] t = {0};
        Tasks.add(() -> {
            double r = 2.8 * (t[0] + 1);
            Fx.ring(l, ParticleTypes.FLAME, base.add(0, 0.2, 0), r, Math.min(140, 40 + t[0] * 12));
            Fx.ring(l, SUN, base.add(0, 0.5, 0), r * 0.93, Math.min(110, 30 + t[0] * 10));
            for (int i = 0; i < 24; i++) {
                double a = Fx.R.nextDouble() * Math.PI * 2;
                Fx.part(l, ParticleTypes.FLAME, base.add(Math.cos(a) * r, 0.5, Math.sin(a) * r), 6, 0.3, 1.5, 0.3, 0.05);
            }
            return ++t[0] >= 10;
        });
    }
}
