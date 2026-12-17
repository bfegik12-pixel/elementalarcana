package com.elementalarcana.effect;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Магия Природы: Z — лоза, X — хищный цветок, C — роща, V — споры, F — лианный крюк, B — Мировое Древо. */
public final class NatureAbilities {
    private static final DustParticleOptions LEAF = Fx.dust(0.3f, 0.8f, 0.25f, 1.4f);
    private static final DustParticleOptions DEEPLEAF = Fx.dust(0.1f, 0.45f, 0.12f, 1.8f);
    private static final DustParticleOptions PETAL = Fx.dust(1f, 0.6f, 0.8f, 1.2f);
    private static final DustParticleOptions CARNI = Fx.dust(0.95f, 0.15f, 0.3f, 1.4f);
    private static final DustParticleOptions GOLDP = Fx.dust(1f, 0.9f, 0.4f, 1.0f);
    private static final DustParticleOptions BARK = Fx.dust(0.4f, 0.26f, 0.12f, 1.6f);
    private static final DustParticleOptions WHITE = Fx.dust(1f, 1f, 1f, 0.9f);
    private static final DustParticleOptions SHROOM_R = Fx.dust(0.85f, 0.12f, 0.12f, 1.5f);
    private static final DustParticleOptions SHROOM_B = Fx.dust(0.6f, 0.4f, 0.22f, 1.5f);
    private static final DustParticleOptions SPORE = Fx.dust(0.85f, 0.9f, 0.3f, 1.0f);
    private static final BlockParticleOption LEAFB = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LEAVES.defaultBlockState());

    private NatureAbilities() {}

    public static void cast(ServerPlayer p, int slot) {
        switch (slot) {
            case 0 -> vineWhip(p);
            case 1 -> maneater(p);
            case 2 -> grove(p);
            case 3 -> spores(p);
            case 4 -> vineHook(p);
            case 5 -> worldTree(p);
            default -> { }
        }
    }

    private static void root(LivingEntity e, int ticks) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, false, false));
        if (e instanceof Player) e.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 128, false, false, false));
        if (e.level() instanceof ServerLevel sl) Fx.ring(sl, BARK, e.position().add(0, 0.1, 0), 0.7, 8);
    }

    private static void tpTo(LivingEntity e, Vec3 v) {
        if (e instanceof ServerPlayer sp) sp.connection.teleport(v.x, v.y, v.z, sp.getYRot(), sp.getXRot());
        else e.moveTo(v.x, v.y, v.z);
    }

    private static void drawVine(ServerLevel l, Vec3 a, Vec3 b, int tick) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.3) return;
        Vec3 dn = d.scale(1 / len);
        Vec3[] bs = Fx.basis(dn);
        int n = Math.max(6, (int) (len / 0.45));
        for (int i = 0; i <= n; i++) {
            double u = i / (double) n;
            double w = Math.sin(u * Math.PI) * 0.5;
            Vec3 pt = a.add(d.scale(u))
                    .add(bs[0].scale(Math.sin(i * 0.9 + tick * 0.6) * w))
                    .add(bs[1].scale(Math.cos(i * 0.9 + tick * 0.6) * w));
            Fx.dot(l, i % 2 == 0 ? DEEPLEAF : LEAF, pt);
            if (i % 4 == 0) Fx.dot(l, BARK, pt.add(bs[1].scale(0.15)));
            if (i % 5 == 2) Fx.part(l, LEAFB, pt, 1, 0.1, 0.1, 0.1, 0.02);
        }
        Fx.ring(l, PETAL, b, 0.5, 6);
        Fx.dot(l, GOLDP, b);
    }

    // ======================= Z: Лоза-хлыст =======================
    private static void vineWhip(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity first = null;
        double best = 1e9;
        for (LivingEntity e : Fx.targets(l, p, p.getBoundingBox().expandTowards(look.scale(18)).inflate(2))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            if (d > 18 || d < 0.5 || to.normalize().dot(look) < 0.95) continue;
            if (d < best) { best = d; first = e; }
        }
        LivingEntity tgt = first;
        Vec3 endPoint = Fx.aim(p, 14);
        Fx.sound(l, eye, SoundEvents.GRASS_BREAK, 1.6f, 0.7f);
        Fx.sound(l, eye, SoundEvents.BONE_MEAL_USE, 1.2f, 0.9f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            Vec3 h = p.getEyePosition().add(p.getLookAngle().scale(0.7)).add(0, -0.4, 0);
            if (tgt == null) {
                double f = a < 5 ? (a + 1) / 5.0 : 1.0 - (a - 4) / 5.0;
                drawVine(l, h, h.lerp(endPoint, Math.max(0.05, f)), a);
                return ++t[0] >= 9;
            }
            if (!tgt.isAlive()) return true;
            Vec3 tc = tgt.getBoundingBox().getCenter();
            if (a < 5) {
                drawVine(l, h, h.lerp(tc, (a + 1) / 5.0), a);
            } else if (a < 17) {
                drawVine(l, h, tc, a);
                if (a == 5) {
                    Fx.hurt(l, p, tgt, 6f);
                    Fx.sound(l, tc, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 1.5f, 0.6f);
                    Fx.part(l, LEAFB, tc, 30, 0.4, 0.5, 0.4, 0.2);
                }
                Vec3 want = p.position().add(p.getLookAngle().scale(2.2)).subtract(tgt.position());
                if (want.length() > 1.0) {
                    tgt.setDeltaMovement(want.normalize().scale(0.9));
                    tgt.hurtMarked = true;
                    tgt.fallDistance = 0;
                }
            } else {
                Stun.apply(tgt, 30);
                Fx.part(l, LEAFB, tc, 40, 0.5, 0.6, 0.5, 0.2);
                Fx.ring(l, LEAF, tgt.position().add(0, 0.2, 0), 0.9, 12);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    // ======================= X: Хищный Цветок =======================
    private static void maneater(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 base = Fx.ground(l, Fx.aim(p, 20));
        final int SNAP = 44, dur = 86;
        Fx.sound(l, base, SoundEvents.BONE_MEAL_USE, 2f, 0.6f);
        Fx.sound(l, base, SoundEvents.ROOTED_DIRT_BREAK, 2f, 0.7f);
        List<LivingEntity> held = new ArrayList<>();
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 18.0);
            double H = 5.0 * grow;
            for (int k = 0; k <= 12; k++) {
                double s = k / 12.0;
                Vec3 pt = base.add(Math.sin(s * 2.2 + a * 0.05) * 0.5 * s, H * s, Math.cos(s * 1.8) * 0.3 * s);
                Fx.dot(l, k % 2 == 0 ? LEAF : DEEPLEAF, pt);
                if (k % 4 == 2) {
                    Fx.dot(l, LEAF, pt.add(0.5, 0.1, 0));
                    Fx.dot(l, LEAF, pt.add(-0.5, 0.1, 0));
                }
            }
            Vec3 top = base.add(Math.sin(2.2 + a * 0.05) * 0.5, H, Math.cos(1.8) * 0.3);
            double open;
            if (a < SNAP) open = Math.min(1.0, Math.max(0.0, (a - 10) / 14.0));
            else if (a < dur - 6) open = Math.max(0.0, 1.0 - (a - SNAP) / 4.0);
            else open = Math.min(1.0, (a - (dur - 6)) / 5.0);
            if (a >= 6) {
                for (int i = 0; i < 8; i++) {
                    double ang = i * Math.PI / 4 + a * 0.02;
                    for (int j = 1; j <= 5; j++) {
                        double rr = j * 0.5 * (0.35 + 0.65 * open);
                        double hh = j * 0.55 * (1.15 - 0.6 * open);
                        Fx.dot(l, j >= 4 ? CARNI : (j % 2 == 0 ? PETAL : CARNI), top.add(Math.cos(ang) * rr, hh, Math.sin(ang) * rr));
                    }
                }
                Fx.dot(l, GOLDP, top.add(0, 0.3 + 0.2 * open, 0));
                if (open > 0.5) Fx.ring(l, WHITE, top.add(0, 1.2, 0), 1.1, 10);
            }
            if (a >= 14 && a < SNAP) {
                for (int i = 0; i < 3; i++) {
                    double ang = Fx.R.nextDouble() * Math.PI * 2;
                    Vec3 from = base.add(Math.cos(ang) * 4, 0.5, Math.sin(ang) * 4);
                    Fx.stream(l, ParticleTypes.HAPPY_VILLAGER, from, top.subtract(from).normalize(), 0.3);
                }
                for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(4.5, 3, 4.5))) {
                    double dx = base.x - e.getX(), dz = base.z - e.getZ();
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > 4.5 || d < 0.5) continue;
                    Vec3 m = e.getDeltaMovement();
                    e.setDeltaMovement(m.x * 0.85 + dx / d * 0.05, m.y, m.z * 0.85 + dz / d * 0.05);
                    e.hurtMarked = true;
                }
            }
            if (a == SNAP) {
                Fx.sound(l, base, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 2f, 0.6f);
                Fx.sound(l, base, SoundEvents.GRASS_BREAK, 2f, 0.5f);
                Fx.part(l, LEAFB, top, 60, 0.8, 0.8, 0.8, 0.3);
                Fx.screen(l, base, 24, 0.4f, 6, 0, 0);
                for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(3.6, 4, 3.6))) {
                    double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                    if (dx * dx + dz * dz > 3.6 * 3.6) continue;
                    Fx.hurt(l, p, e, 14f);
                    held.add(e);
                    tpTo(e, top.add(0, 0.4, 0));
                    Stun.apply(e, dur - SNAP - 4);
                }
            }
            if (a == dur - 1) {
                Fx.sound(l, base, SoundEvents.GENERIC_EXPLODE, 1.0f, 1.5f);
                Fx.part(l, LEAFB, top, 80, 1.0, 1.0, 1.0, 0.4);
                Fx.part(l, ParticleTypes.CHERRY_LEAVES, top, 60, 1.5, 1.0, 1.5, 0.2);
                for (LivingEntity e : held) {
                    if (e.isAlive()) Fx.knock(e, base, 1.3, 0.5);
                }
            }
            return ++t[0] >= dur;
        });
    }

    // ======================= C: Священная Роща =======================
    private static void grove(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = Fx.ground(l, Fx.aim(p, 18));
        final double R = 6;
        final int dur = 120;
        Fx.sound(l, c, SoundEvents.BONE_MEAL_USE, 2f, 0.5f);
        Fx.sound(l, c, SoundEvents.ROOTED_DIRT_BREAK, 2f, 0.6f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 20.0);
            for (int s = 0; s < 3; s++) {
                for (int k = 0; k < 14; k++) {
                    double h = k * 0.7 * grow;
                    double rr = 0.7 * (1 - 0.3 * h / 9.5) + (h < 1.5 ? 0.5 * (1 - h / 1.5) : 0);
                    double ang = s * 2.094 + h * 0.9;
                    Fx.dot(l, k % 2 == 0 ? BARK : DEEPLEAF, c.add(Math.cos(ang) * rr, h, Math.sin(ang) * rr));
                }
            }
            Vec3 top = c.add(0, 9.5 * grow, 0);
            Fx.sphere(l, LEAF, top, 4.2 * grow, 40, a * 0.1);
            Fx.sphere(l, DEEPLEAF, top, 3.0 * grow, 20, -a * 0.1);
            Fx.part(l, ParticleTypes.CHERRY_LEAVES, top, 3, 3.5, 1, 3.5, 0);
            if (a % 4 == 0) Fx.ring(l, PETAL, c.add(0, 0.15, 0), R, 50);
            Fx.ring(l, LEAF, c.add(0, 0.15, 0), R * (0.5 + 0.5 * Math.pow(Math.sin(a * 0.15), 2)), 30);
            Fx.part(l, ParticleTypes.HAPPY_VILLAGER, c, 3, R * 0.7, 0.3, R * 0.7, 0);
            if (a >= 20 && a % 5 == 0) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(R, 4, R))) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz <= R * R) root(e, 12);
                }
            }
            if (a >= 20 && a % 20 == 0) {
                Fx.sound(l, c, SoundEvents.COMPOSTER_FILL_SUCCESS, 1.5f, 1.0f);
                for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(R, 4, R), le -> le.isAlive())) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz > R * R) continue;
                    boolean ally = e == p || (e instanceof TamableAnimal ta && ta.isOwnedBy(p));
                    if (ally) {
                        e.heal(3f);
                        Vec3 ec = e.getBoundingBox().getCenter();
                        Fx.part(l, ParticleTypes.HAPPY_VILLAGER, ec, 10, 0.4, 0.5, 0.4, 0);
                        for (int i = 0; i <= 8; i++) Fx.dot(l, GOLDP, top.lerp(ec, i / 8.0));
                    }
                }
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(R, 4, R))) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz > R * R) continue;
                    Fx.hurt(l, p, e, 4f);
                    root(e, 30);
                    Fx.part(l, LEAFB, e.getBoundingBox().getCenter(), 10, 0.3, 0.4, 0.3, 0.1);
                }
            }
            return ++t[0] >= dur;
        });
    }

    // ======================= V: Грибное Безумие =======================
    private static void spores(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = Fx.ground(l, Fx.aim(p, 24));
        final double R = 8;
        final int dur = 110;
        Fx.sound(l, c, SoundEvents.BONE_MEAL_USE, 2f, 0.5f);
        Fx.sound(l, c, SoundEvents.MOSS_BREAK, 2f, 0.5f);
        Vec3[] mp = new Vec3[6];
        double[] mh = new double[6], mr = new double[6];
        for (int i = 0; i < 6; i++) {
            double ang = Fx.R.nextDouble() * Math.PI * 2, d = Fx.R.nextDouble() * R * 0.7;
            mp[i] = Fx.ground(l, c.add(Math.cos(ang) * d, 0, Math.sin(ang) * d));
            mh[i] = 2.0 + Fx.R.nextDouble() * 1.5;
            mr[i] = 1.3 + Fx.R.nextDouble() * 0.7;
        }
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, a / 12.0);
            if (a % 2 == 0) {
                for (int i = 0; i < 6; i++) {
                    double h = mh[i] * grow;
                    for (int k = 0; k <= 4; k++) Fx.dot(l, SPORE, mp[i].add(0, h * k / 4.0, 0));
                    Vec3 top = mp[i].add(0, h, 0);
                    double rad = mr[i] * grow;
                    for (int n = 0; n < 20; n++) {
                        double ang = n * 2.399963;
                        double ph = (n / 20.0) * (Math.PI / 2);
                        Vec3 pt = top.add(Math.cos(ang) * Math.cos(ph) * rad, Math.sin(ph) * rad * 0.7, Math.sin(ang) * Math.cos(ph) * rad);
                        Fx.dot(l, n % 5 == 0 ? WHITE : (i % 2 == 0 ? SHROOM_R : SHROOM_B), pt);
                    }
                }
            }
            Fx.part(l, ParticleTypes.SPORE_BLOSSOM_AIR, c.x, c.y + 2, c.z, 12, R * 0.6, 2, R * 0.6, 0);
            Fx.part(l, ParticleTypes.FALLING_SPORE_BLOSSOM, c.x, c.y + 4, c.z, 6, R * 0.6, 1, R * 0.6, 0);
            Fx.part(l, SPORE, c.x, c.y + 1.5, c.z, 14, R * 0.6, 1.5, R * 0.6, 0);
            Fx.part(l, ParticleTypes.MYCELIUM, c.x, c.y + 1, c.z, 6, R * 0.6, 1, R * 0.6, 0);
            if (a % 8 == 0) Fx.ring(l, SPORE, c.add(0, 0.15, 0), R, 60);
            if (a % 10 == 5) {
                List<LivingEntity> in = new ArrayList<>();
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(R, 5, R))) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz <= R * R) in.add(e);
                }
                for (LivingEntity e : in) {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0, false, true, true));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false, false));
                    if (e instanceof Player) e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false, false));
                    if (e instanceof Mob m) {
                        LivingEntity other = null;
                        double bd = 1e9;
                        for (LivingEntity o : in) {
                            if (o == e) continue;
                            double d = o.distanceToSqr(e);
                            if (d < bd) { bd = d; other = o; }
                        }
                        if (other != null) {
                            m.setTarget(other);
                            Fx.part(l, ParticleTypes.ANGRY_VILLAGER, e.getX(), e.getY() + e.getBbHeight() + 0.4, e.getZ(), 2, 0.2, 0.1, 0.2, 0);
                        }
                    }
                }
            }
            if (a % 20 == 10) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(R, 5, R))) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz <= R * R) Fx.hurt(l, p, e, 2f);
                }
            }
            if (a % 25 == 0) Fx.sound(l, c, SoundEvents.MOSS_BREAK, 1.2f, 0.6f);
            return ++t[0] >= dur;
        });
    }

    // ======================= F: Лианный Крюк =======================
    private static void vineHook(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        BlockHitResult br = l.clip(new ClipContext(eye, eye.add(look.scale(28)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        boolean hit = br.getType() != HitResult.Type.MISS;
        Vec3 anchor = hit ? br.getLocation() : eye.add(look.scale(28));
        Fx.sound(l, eye, SoundEvents.GRASS_BREAK, 1.6f, 0.6f);
        Fx.sound(l, eye, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 1.4f, 0.8f);
        if (!hit) p.displayClientMessage(net.minecraft.network.chat.Component.literal("§7Лиане не за что зацепиться"), true);
        int[] t = {0};
        Tasks.add(() -> {
            if (!p.isAlive() || p.isRemoved()) return true;
            int a = t[0]++;
            Vec3 hand = p.getEyePosition().add(0, -0.5, 0);
            if (!hit) {
                double f = a < 4 ? (a + 1) / 4.0 : 1.0 - (a - 3) / 4.0;
                drawVine(l, hand, hand.lerp(anchor, Math.max(0.05, f)), a);
                return a >= 7;
            }
            if (a < 3) {
                drawVine(l, hand, hand.lerp(anchor, (a + 1) / 3.0), a);
                return false;
            }
            drawVine(l, hand, anchor, a);
            Fx.part(l, ParticleTypes.HAPPY_VILLAGER, p.position().add(0, 1, 0), 2, 0.3, 0.4, 0.3, 0);
            double dist = hand.distanceTo(anchor);
            Vec3 dir = anchor.subtract(p.getEyePosition()).normalize();
            p.setDeltaMovement(dir.scale(1.3));
            p.hurtMarked = true;
            p.fallDistance = 0;
            if (dist < 2.5 || a > 32) {
                p.setDeltaMovement(dir.scale(0.5).add(0, 0.45, 0));
                p.hurtMarked = true;
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false, false));
                Fx.part(l, LEAFB, p.position().add(0, 1, 0), 30, 0.5, 0.6, 0.5, 0.2);
                Fx.part(l, ParticleTypes.CHERRY_LEAVES, p.position().add(0, 1, 0), 20, 0.6, 0.6, 0.6, 0.1);
                return true;
            }
            return false;
        });
    }

    // ======================= B: Мировое Древо (УЛЬТИМЕЙТ) =======================
    private static void fruitBomb(ServerLevel l, ServerPlayer p, Vec3 base, double R) {
        double ang = Fx.R.nextDouble() * Math.PI * 2, d = 3 + Math.sqrt(Fx.R.nextDouble()) * (R - 4);
        Vec3 land = Fx.ground(l, base.add(Math.cos(ang) * d, 0, Math.sin(ang) * d));
        Vec3 start = land.add(0, 22, 0);
        int dur = 12;
        int[] a = {0};
        Tasks.add(() -> {
            Vec3 pos = start.lerp(land, (a[0] + 1) / (double) dur);
            Fx.sphere(l, GOLDP, pos, 0.5, 10, a[0]);
            Fx.part(l, LEAFB, pos, 2, 0.2, 0.2, 0.2, 0.02);
            if (a[0] % 2 == 0) Fx.ring(l, PETAL, land.add(0, 0.15, 0), 3.0 * (1 - a[0] / (double) dur) + 0.6, 16);
            if (++a[0] >= dur) {
                Fx.sound(l, land, SoundEvents.COMPOSTER_FILL_SUCCESS, 1.4f, 0.7f);
                Fx.sound(l, land, SoundEvents.GENERIC_EXPLODE, 0.7f, 1.4f);
                Fx.part(l, LEAFB, land.add(0, 0.5, 0), 60, 0.5, 0.4, 0.5, 0.3);
                Fx.part(l, ParticleTypes.CHERRY_LEAVES, land.add(0, 1, 0), 25, 1.0, 0.8, 1.0, 0.1);
                Fx.part(l, GOLDP, land.add(0, 0.8, 0), 25, 1.0, 0.5, 1.0, 0);
                for (LivingEntity e : Fx.targets(l, p, new AABB(land, land).inflate(3.5))) {
                    if (e.position().distanceTo(land) > 3.5 + e.getBbWidth()) continue;
                    Fx.hurt(l, p, e, 10f);
                    root(e, 30);
                    Fx.knock(e, land, 0.5, 0.35);
                }
                return true;
            }
            return false;
        });
    }

    private static void worldTree(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 base = p.position();
        final double R = 20;
        final int CHARGE = 50, END = CHARGE + 120;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, END + 60, 3, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, END, 1, false, false, true));
        Fx.sound(l, base, SoundEvents.BONE_MEAL_USE, 2f, 0.5f);
        Fx.sound(l, base, SoundEvents.BEACON_ACTIVATE, 2f, 1.6f);
        Fx.sound(l, base, SoundEvents.ROOTED_DIRT_BREAK, 3f, 0.5f);
        double[] ra = new double[7];
        for (int i = 0; i < 7; i++) ra[i] = i * Math.PI * 2 / 7 + 0.3;
        int[] t = {0};
        Tasks.add(() -> {
            if (!p.isAlive() || p.isRemoved()) return true;
            int a = t[0];
            double grow = Math.min(1.0, a / 40.0);
            for (int s = 0; s < 5; s++) {
                for (int k = 0; k < 16; k++) {
                    double h = k * 1.7 * grow;
                    double ang = s * 1.2566 + h * 0.25;
                    double rr = 2.4 * (1 - 0.4 * h / 26) + 2.0 * Math.max(0, 1 - h / 4);
                    Fx.dot(l, (k + s) % 3 == 0 ? DEEPLEAF : BARK, base.add(Math.cos(ang) * rr, h, Math.sin(ang) * rr));
                }
            }
            Vec3 top = base.add(0, 25 * grow, 0);
            Fx.sphere(l, LEAF, top, 10 * grow, 60, a * 0.05);
            Fx.sphere(l, DEEPLEAF, top, 7 * grow, 30, -a * 0.07);
            Fx.part(l, ParticleTypes.CHERRY_LEAVES, top.add(0, -2, 0), 6, 8 * grow, 2, 8 * grow, 0);
            Fx.part(l, GOLDP, top, 4, 8 * grow, 4, 8 * grow, 0);
            double L = R * Math.min(1.0, a / 60.0);
            for (int i = 0; i < 7; i++) {
                for (int s = 1; s <= (int) L; s++) {
                    double ang = ra[i] + Math.sin(s * 0.5 + i) * 0.25;
                    Vec3 g = Fx.ground(l, base.add(Math.cos(ang) * s, 0, Math.sin(ang) * s));
                    Fx.dot(l, BARK, g.add(0, 0.1, 0));
                    if (s % 3 == 0) Fx.dot(l, LEAF, g.add(0, 0.45, 0));
                    if (s == (int) L) { Fx.dot(l, PETAL, g.add(0, 0.7, 0)); Fx.dot(l, GOLDP, g.add(0, 0.5, 0)); }
                }
            }
            if (a % 8 == 0 && a < END) Fx.screen(l, base, 40, a < CHARGE ? 0.2f : 0.4f, 12, 0, 0);
            if (a == CHARGE) {
                Fx.sound(l, base, SoundEvents.ENDER_DRAGON_GROWL, 1.5f, 1.4f);
                Fx.screen(l, base, 50, 0.9f, 20, 0xB6FF8A, 8);
            }
            if (a >= CHARGE && a < END) {
                if (a % 10 == 0) {
                    for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(R, 10, R))) {
                        double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                        if (dx * dx + dz * dz <= R * R) root(e, 22);
                    }
                }
                if (a % 20 == 10) {
                    p.heal(3f);
                    Fx.sound(l, base, SoundEvents.COMPOSTER_FILL_SUCCESS, 2f, 0.8f);
                    for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(R, 10, R))) {
                        double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                        if (dx * dx + dz * dz <= R * R) Fx.hurt(l, p, e, 4f);
                    }
                }
                if (a % 6 == 0) fruitBomb(l, p, base, R);
            }
            if (a == END) {
                finale(l, p, base);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    private static void finale(ServerLevel l, ServerPlayer p, Vec3 base) {
        Fx.sound(l, base, SoundEvents.GENERIC_EXPLODE, 4f, 0.6f);
        Fx.sound(l, base, SoundEvents.BONE_MEAL_USE, 3f, 0.4f);
        Fx.sound(l, base, SoundEvents.BEACON_POWER_SELECT, 3f, 1.4f);
        Fx.screen(l, base, 64, 1.6f, 36, 0xB6FF8A, 14);
        Fx.part(l, ParticleTypes.FLASH, base.add(0, 8, 0), 1, 0, 0, 0, 0);
        Fx.part(l, ParticleTypes.CHERRY_LEAVES, base.add(0, 10, 0), 300, 10, 8, 10, 0.12);
        Fx.part(l, LEAFB, base.add(0, 6, 0), 250, 8, 5, 8, 0.4);
        Fx.part(l, PETAL, base.add(0, 8, 0), 120, 8, 6, 8, 0);
        Fx.part(l, ParticleTypes.HAPPY_VILLAGER, base.add(0, 2, 0), 100, 8, 2, 8, 0);
        p.heal(8f);
        Tasks.add(Fx.shock(l, p, base, 24, 10, 22f, 1.6, 0.9, e -> Stun.apply(e, 40)));
        int[] t = {0};
        Tasks.add(() -> {
            double r = 2.8 * (t[0] + 1);
            Fx.ring(l, LEAF, base.add(0, 0.3, 0), r, Math.min(140, 50 + t[0] * 10));
            Fx.ring(l, PETAL, base.add(0, 0.6, 0), r * 0.93, 80);
            Fx.ring(l, GOLDP, base.add(0, 0.9, 0), r * 0.85, 60);
            return ++t[0] >= 10;
        });
    }
}
