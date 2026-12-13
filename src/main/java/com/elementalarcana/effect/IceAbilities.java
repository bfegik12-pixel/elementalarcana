package com.elementalarcana.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Магия Льда: Z — копьё, X — вспышка, C — шипы, V — метель, F — скольжение, B — ультимейт. */
public final class IceAbilities {
    private static final DustColorTransitionOptions ICE_A = Fx.dustT(0.8f, 0.96f, 1f, 0.3f, 0.7f, 1f, 1.4f);
    private static final DustParticleOptions ICE_D = Fx.dust(0.75f, 0.93f, 1f, 1.4f);
    private static final DustColorTransitionOptions AURORA = Fx.dustT(0.3f, 1f, 0.9f, 0.7f, 0.4f, 1f, 1.8f);
    private static final BlockParticleOption ICE_BLOCK = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
    private static final BlockParticleOption BLUE_ICE_BLOCK = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState());

    private IceAbilities() {}

    public static void cast(ServerPlayer p, int slot) {
        switch (slot) {
            case 0 -> lance(p);
            case 1 -> prison(p);
            case 2 -> spikes(p);
            case 3 -> blizzard(p);
            case 4 -> glide(p);
            case 5 -> absoluteZero(p);
            default -> { }
        }
    }

    // ======================= Z: Ледяное копьё =======================
    private static void lance(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 dir = p.getLookAngle();
        Vec3[] b = Fx.basis(dir);
        Vec3[] pos = {p.getEyePosition().add(dir.scale(1.0)).add(0, -0.2, 0)};
        int[] age = {0};
        Fx.sound(l, pos[0], SoundEvents.PLAYER_HURT_FREEZE, 1.3f, 1.5f);
        Fx.sound(l, pos[0], SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 1.8f);
        Fx.sound(l, pos[0], SoundEvents.TRIDENT_THROW, 1.0f, 1.6f);
        Tasks.add(() -> {
            for (int s = 0; s < 3; s++) {
                Vec3 next = pos[0].add(dir.scale(1.1));
                BlockHitResult br = l.clip(new ClipContext(pos[0], next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                boolean hitEntity = !Fx.targets(l, p, new AABB(pos[0], next).inflate(0.8)).isEmpty();
                if (br.getType() != HitResult.Type.MISS || hitEntity) {
                    shatter(l, p, br.getType() != HitResult.Type.MISS ? br.getLocation() : next);
                    return true;
                }
                pos[0] = next;
                Vec3 c = pos[0];
                double ang = age[0] * 1.1 + s * 0.37;
                for (int k = 0; k < 2; k++) {
                    Vec3 off = b[0].scale(Math.cos(ang + k * Math.PI) * 0.55).add(b[1].scale(Math.sin(ang + k * Math.PI) * 0.55));
                    Fx.dot(l, ParticleTypes.SNOWFLAKE, c.add(off));
                }
                for (int k = 0; k < 5; k++) Fx.dot(l, ParticleTypes.END_ROD, c.subtract(dir.scale(k * 0.45 - 0.6)));
                Fx.part(l, ICE_D, c, 2, 0.12, 0.12, 0.12, 0);
                Fx.part(l, ParticleTypes.SNOWFLAKE, c.subtract(dir.scale(1.5)), 3, 0.2, 0.2, 0.2, 0.02);
            }
            if (++age[0] >= 12) {
                shatter(l, p, pos[0]);
                return true;
            }
            return false;
        });
    }

    private static void shatter(ServerLevel l, ServerPlayer p, Vec3 c) {
        Fx.sound(l, c, SoundEvents.GLASS_BREAK, 1.6f, 1.2f);
        Fx.sound(l, c, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, 0.8f);
        Fx.part(l, ParticleTypes.SNOWFLAKE, c, 120, 0.1, 0.1, 0.1, 0.35);
        Fx.part(l, ParticleTypes.END_ROD, c, 50, 0.1, 0.1, 0.1, 0.5);
        Fx.part(l, ICE_BLOCK, c, 60, 0.3, 0.3, 0.3, 0.2);
        Fx.part(l, ICE_A, c, 40, 0.6, 0.6, 0.6, 0);
        for (int i = 0; i < 20; i++) Fx.stream(l, ParticleTypes.END_ROD, c, Fx.randDir(), 0.55);
        int[] t = {0};
        Tasks.add(() -> {
            Fx.ring(l, ParticleTypes.SNOWFLAKE, c, 0.8 + t[0] * 0.9, 24 + t[0] * 6);
            return ++t[0] >= 5;
        });
        for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(4))) {
            if (e.position().distanceTo(c) > 4 + e.getBbWidth()) continue;
            Fx.hurt(l, p, e, 9f);
            Fx.freeze(e, 80, 2);
            Fx.knock(e, c, 0.4, 0.2);
        }
        Fx.screen(l, c, 20, 0.3f, 6, 0, 0);
        Fx.patch(l, p, Fx.ground(l, c), 3, 60, 1.5f, 2);
    }

    // ======================= X: Морозная вспышка =======================
    private static void snowflakeGlyph(ServerLevel l, Vec3 c, double R, double rot) {
        for (int arm = 0; arm < 6; arm++) {
            double ang = rot + arm * Math.PI / 3;
            Vec3 d = new Vec3(Math.cos(ang), 0, Math.sin(ang));
            Vec3 n = new Vec3(-d.z, 0, d.x);
            for (int i = 1; i <= 7; i++) Fx.dot(l, ParticleTypes.SNOWFLAKE, c.add(d.scale(R * i / 7.0)));
            Fx.dot(l, ParticleTypes.END_ROD, c.add(d.scale(R)));
            for (int br = 0; br < 2; br++) {
                double at = R * (0.5 + br * 0.25), len = R * (0.28 - br * 0.1);
                Vec3 o = c.add(d.scale(at));
                for (int i = 1; i <= 3; i++) {
                    Vec3 step = d.scale(i * len / 3.0).add(n.scale(i * len / 3.0));
                    Vec3 step2 = d.scale(i * len / 3.0).subtract(n.scale(i * len / 3.0));
                    Fx.dot(l, ICE_D, o.add(step));
                    Fx.dot(l, ICE_D, o.add(step2));
                }
            }
        }
    }

    private static void frostNova(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position().add(0, 0.15, 0);
        Fx.sound(l, c, SoundEvents.PLAYER_HURT_FREEZE, 1.6f, 0.8f);
        Fx.sound(l, c, SoundEvents.GLASS_BREAK, 1.2f, 0.7f);
        Fx.sound(l, c, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 1.2f);
        Fx.screen(l, c, 24, 0.35f, 10, 0, 0);
        Fx.part(l, ParticleTypes.SNOWFLAKE, c.add(0, 0.6, 0), 80, 0.3, 0.3, 0.3, 0.5);
        Tasks.add(Fx.shock(l, p, c, 10, 10, 8f, 1.0, 0.35, e -> Fx.freeze(e, 100, 2)));
        int[] t = {0};
        Tasks.add(() -> {
            double r = 1 + t[0] * 0.9;
            Fx.ring(l, ParticleTypes.SNOWFLAKE, c, r, Math.min(100, 30 + t[0] * 10));
            Fx.ring(l, ICE_A, c.add(0, 0.3, 0), Math.max(0.3, r - 0.4), 60);
            Fx.ring(l, ParticleTypes.END_ROD, c.add(0, 0.1, 0), r, 24);
            for (int i = 0; i < 14; i++) {
                double a = Fx.R.nextDouble() * Math.PI * 2;
                Fx.stream(l, ParticleTypes.CLOUD, c.add(Math.cos(a) * r, 0, Math.sin(a) * r), new Vec3(0, 1, 0), 0.15);
            }
            return ++t[0] >= 10;
        });
        int[] g = {0};
        Tasks.add(() -> {
            snowflakeGlyph(l, c.add(0, 0.1, 0), 7, g[0] * 0.04);
            return ++g[0] >= 26;
        });
    }

    // ======================= X: Ледяная темница =======================
    private static void prison(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity tgt = null;
        double best = 1e9;
        for (LivingEntity e : Fx.targets(l, p, p.getBoundingBox().expandTowards(look.scale(24)).inflate(2))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            if (d > 24 || d < 0.5 || to.normalize().dot(look) < 0.94) continue;
            if (d < best) { best = d; tgt = e; }
        }
        Vec3 base = tgt != null ? tgt.position() : Fx.ground(l, Fx.aim(p, 18));
        final double R = 2.8, H = 4.6;
        final int dur = 80;
        Fx.sound(l, base, SoundEvents.PLAYER_HURT_FREEZE, 1.6f, 0.7f);
        Fx.sound(l, base, SoundEvents.GLASS_PLACE, 1.6f, 0.6f);
        Fx.sound(l, base, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 1.0f);
        Fx.screen(l, base, 24, 0.3f, 8, 0, 0);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            double grow = Math.min(1.0, (a + 1) / 8.0);
            if (a % 2 == 0) {
                double top = H * grow;
                for (int i = 0; i < 10; i++) {
                    double ang = i * Math.PI / 5 + a * 0.01;
                    for (int k = 0; k <= 8; k++) {
                        double h = top * k / 8.0;
                        double rr = R * (1 - 0.35 * (h / H) * (h / H));
                        Fx.dot(l, k % 2 == 0 ? ParticleTypes.END_ROD : ICE_D, base.add(Math.cos(ang) * rr, h, Math.sin(ang) * rr));
                    }
                    Fx.part(l, BLUE_ICE_BLOCK, base.x + Math.cos(ang) * R, base.y + top * 0.5, base.z + Math.sin(ang) * R, 2, 0.1, top * 0.3, 0.1, 0);
                }
                for (int ring = 0; ring < 3; ring++) {
                    double h = top * (0.1 + 0.4 * ring);
                    double rr = R * (1 - 0.35 * (h / H) * (h / H));
                    Fx.ring(l, ICE_A, base.add(0, h, 0), rr, 28);
                }
                Fx.dot(l, ParticleTypes.END_ROD, base.add(0, top + 0.3, 0));
            }
            Fx.part(l, ParticleTypes.SNOWFLAKE, base.x, base.y + 2, base.z, 4, R * 0.6, 1.5, R * 0.6, 0.01);
            if (a == 2 || a % 20 == 0) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(base.x - R - 1, base.y - 1, base.z - R - 1, base.x + R + 1, base.y + H, base.z + R + 1))) {
                    double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                    if (dx * dx + dz * dz > (R + 0.4) * (R + 0.4)) continue;
                    Fx.freeze(e, dur - a + 5, 6);
                }
            }
            if (a % 20 == 10) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(base.x - R, base.y - 1, base.z - R, base.x + R, base.y + H, base.z + R))) {
                    double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                    if (dx * dx + dz * dz <= R * R) Fx.hurt(l, p, e, 3f);
                }
                Fx.sound(l, base, SoundEvents.PLAYER_HURT_FREEZE, 1.0f, 0.8f);
            }
            if (a >= dur) {
                Vec3 c = base.add(0, H / 2, 0);
                Fx.sound(l, c, SoundEvents.GLASS_BREAK, 2.5f, 0.6f);
                Fx.sound(l, c, SoundEvents.GLASS_BREAK, 2.5f, 1.0f);
                Fx.sound(l, c, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.5f, 0.7f);
                Fx.part(l, ICE_BLOCK, c, 150, 1.5, 1.5, 1.5, 0.4);
                Fx.part(l, ParticleTypes.SNOWFLAKE, c, 150, 1.5, 1.5, 1.5, 0.5);
                Fx.part(l, ParticleTypes.END_ROD, c, 80, 1.5, 1.5, 1.5, 0.5);
                Fx.part(l, ParticleTypes.FLASH, c, 1, 0, 0, 0, 0);
                for (int i = 0; i < 30; i++) Fx.stream(l, ParticleTypes.END_ROD, c, Fx.randDir(), 0.7);
                for (LivingEntity e : Fx.targets(l, p, new AABB(c, c).inflate(R + 1.5, H, R + 1.5))) {
                    Fx.hurt(l, p, e, 12f);
                    Fx.freeze(e, 40, 2);
                    Fx.knock(e, c, 0.8, 0.4);
                }
                Fx.screen(l, c, 30, 0.6f, 10, 0xCCF5FF, 4);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    // ======================= C: Ледяные шипы =======================
    private static void spikes(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0, look.z);
        dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        Vec3 start = p.position();
        Vec3 fd = dir;
        Fx.sound(l, start, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, 0.6f);
        Fx.sound(l, start, SoundEvents.PLAYER_HURT_FREEZE, 1.2f, 1.0f);
        Fx.cracks(l, start.add(0, 0.1, 0), 12, 40, 2);
        int[] t = {0};
        Tasks.add(() -> {
            double d = 2.0 + t[0] * 1.3;
            Vec3 center = Fx.ground(l, start.add(fd.scale(d)));
            spike(l, p, center, t[0] % 3 == 0 ? 5.5 : 4.2);
            spike(l, p, Fx.ground(l, center.add(side.scale(1.5))), 2.6);
            spike(l, p, Fx.ground(l, center.subtract(side.scale(1.5))), 2.6);
            return ++t[0] >= 16;
        });
    }

    private static void spike(ServerLevel l, ServerPlayer p, Vec3 base, double height) {
        Fx.sound(l, base, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.9f, 0.7f + Fx.R.nextFloat() * 0.6f);
        for (LivingEntity e : Fx.targets(l, p, new AABB(base.x - 1.7, base.y - 1, base.z - 1.7, base.x + 1.7, base.y + height, base.z + 1.7))) {
            Fx.hurt(l, p, e, 8f);
            Fx.freeze(e, 60, 1);
            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.75, 0));
            e.hurtMarked = true;
        }
        int[] a = {0};
        Tasks.add(() -> {
            double h = height * Math.min(1.0, (a[0] + 1) / 3.0);
            Fx.part(l, ICE_BLOCK, base.x, base.y + h * 0.45, base.z, 10, 0.22, h * 0.3, 0.22, 0.0);
            Fx.part(l, ICE_D, base.x, base.y + h * 0.5, base.z, 8, 0.18, h * 0.35, 0.18, 0);
            for (int k = 0; k < 3; k++) {
                double hh = h * (0.15 + 0.3 * k);
                double rr = 0.65 * (1 - hh / height);
                for (int q = 0; q < 4; q++) {
                    double ang = q * Math.PI / 2 + k * 0.5;
                    Fx.dot(l, ParticleTypes.END_ROD, base.add(Math.cos(ang) * rr, hh, Math.sin(ang) * rr));
                }
            }
            Fx.dot(l, ParticleTypes.END_ROD, base.add(0, h, 0));
            if (a[0] == 0) {
                Fx.part(l, ParticleTypes.SNOWFLAKE, base.add(0, 0.2, 0), 20, 0.4, 0.1, 0.4, 0.15);
                Fx.stream(l, ParticleTypes.END_ROD, base, new Vec3(0, 1, 0), 0.5);
            }
            return ++a[0] >= 9;
        });
    }

    // ======================= V: Метель =======================
    private static void blizzard(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 target = Fx.ground(l, Fx.aim(p, 28));
        final double R = 9;
        final int dur = 150;
        Fx.sound(l, target, SoundEvents.PLAYER_HURT_FREEZE, 2f, 0.6f);
        Fx.sound(l, target, SoundEvents.ENDER_DRAGON_FLAP, 1.5f, 0.5f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            Fx.part(l, ParticleTypes.SNOWFLAKE, target.x, target.y + 5, target.z, 70, R * 0.8, 3.5, R * 0.8, 0.03);
            Fx.part(l, ParticleTypes.CLOUD, target.x, target.y + 9, target.z, 6, R * 0.6, 0.6, R * 0.6, 0.01);
            for (int arm = 0; arm < 3; arm++) {
                for (int k = 0; k < 9; k++) {
                    double h = k * 1.15;
                    double rr = 1.2 + h * 0.62;
                    double ang = a * 0.35 + h * 0.55 + arm * 2.094;
                    Vec3 v = target.add(Math.cos(ang) * rr, h, Math.sin(ang) * rr);
                    Fx.dot(l, k % 2 == 0 ? ICE_A : ParticleTypes.SNOWFLAKE, v);
                }
            }
            for (int i = 0; i < 6; i++) {
                double ang = Fx.R.nextDouble() * Math.PI * 2, rr = 2 + Fx.R.nextDouble() * 7;
                Vec3 v = target.add(Math.cos(ang) * rr, 0.3, Math.sin(ang) * rr);
                Fx.stream(l, ParticleTypes.SNOWFLAKE, v, new Vec3(-Math.sin(ang), 0.15, Math.cos(ang)), 0.45);
            }
            if (a % 10 == 0) Fx.ring(l, ICE_A, target.add(0, 0.15, 0), R, 60);
            if (a % 10 == 5) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(target, target).inflate(R, 6, R))) {
                    double dx = e.getX() - target.x, dz = e.getZ() - target.z;
                    if (dx * dx + dz * dz > R * R) continue;
                    Fx.hurt(l, p, e, 3.5f);
                    Fx.freeze(e, 60, 2);
                    Vec3 pull = new Vec3(-dx, 0, -dz);
                    if (pull.lengthSqr() > 0.01) {
                        pull = pull.normalize().scale(0.18);
                        e.setDeltaMovement(e.getDeltaMovement().add(pull.x, 0.05, pull.z));
                        e.hurtMarked = true;
                    }
                }
            }
            if (a % 12 == 0) Fx.sound(l, target, SoundEvents.ELYTRA_FLYING, 0.5f, 0.6f);
            if (a % 30 == 0) Fx.sound(l, target, SoundEvents.PLAYER_HURT_FREEZE, 1.0f, 0.7f);
            if (a == dur - 1) {
                Fx.part(l, ParticleTypes.SNOWFLAKE, target.add(0, 3, 0), 300, 3, 2, 3, 0.4);
                Fx.part(l, ParticleTypes.END_ROD, target.add(0, 3, 0), 80, 3, 2, 3, 0.3);
                Fx.sound(l, target, SoundEvents.GLASS_BREAK, 1.5f, 0.9f);
            }
            return ++t[0] >= dur;
        });
    }

    // ======================= F: Ледяное скольжение =======================
    private static void frostWalk(ServerLevel l, ServerPlayer pl) {
        BlockPos pos = pl.blockPosition();
        for (BlockPos bp : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, -1, 2))) {
            if (!bp.closerToCenterThan(pl.position(), 2.5)) continue;
            BlockState st = l.getBlockState(bp);
            if (st.is(Blocks.WATER) && st.getValue(LiquidBlock.LEVEL) == 0 && l.getBlockState(bp.above()).isAir()) {
                l.setBlockAndUpdate(bp, Blocks.FROSTED_ICE.defaultBlockState());
                l.scheduleTick(bp.immutable(), Blocks.FROSTED_ICE, Mth.nextInt(pl.getRandom(), 60, 120));
            }
        }
    }

    private static void glide(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Fx.sound(l, p.position(), SoundEvents.PLAYER_HURT_FREEZE, 1.3f, 1.6f);
        Fx.sound(l, p.position(), SoundEvents.ENDER_DRAGON_FLAP, 1.2f, 1.8f);
        Fx.sound(l, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 1.5f);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, false, true));
        Fx.dash(p, 1.7, 14, 6f, e -> Fx.freeze(e, 80, 2), (lv, pl, dir, age) -> {
            Vec3[] b = Fx.basis(dir);
            Vec3 center = pl.position().add(0, 1.0, 0);
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 10; i++) {
                    double wing = Math.sin(age * 0.8 + i * 0.35) * 0.18;
                    Vec3 pt = center
                            .add(b[0].scale(side * (0.3 + i * 0.3)))
                            .add(b[1].scale(0.2 + Math.sin(i * 0.3) * 0.55 + i * 0.07 + wing))
                            .subtract(dir.scale(0.4 + i * 0.1));
                    Fx.dot(lv, i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.SNOWFLAKE, pt);
                    if (i % 3 == 0) Fx.dot(lv, ICE_A, pt);
                    if (i % 2 == 1) {
                        Vec3 pt2 = center.add(b[0].scale(side * (0.3 + i * 0.22)))
                                .add(b[1].scale(-0.15 - i * 0.03))
                                .subtract(dir.scale(0.5 + i * 0.13));
                        Fx.dot(lv, ICE_D, pt2);
                    }
                }
            }
            Fx.part(lv, ParticleTypes.SNOWFLAKE, center.subtract(dir.scale(1.0)), 6, 0.3, 0.3, 0.3, 0.03);
            Fx.part(lv, ParticleTypes.CLOUD, center.subtract(dir.scale(1.2)), 2, 0.25, 0.25, 0.25, 0.01);
            frostWalk(lv, pl);
            if (age % 3 == 0) Fx.patch(lv, pl, pl.position(), 1.6, 40, 2f, 2);
        }, () -> {
            Vec3 c = p.position().add(0, 1, 0);
            Fx.part(l, ParticleTypes.SNOWFLAKE, c, 100, 0.3, 0.3, 0.3, 0.4);
            Fx.part(l, ParticleTypes.END_ROD, c, 30, 0.3, 0.3, 0.3, 0.4);
            Fx.ring(l, ICE_A, c, 2.5, 40);
            Fx.sound(l, c, SoundEvents.GLASS_BREAK, 1.0f, 1.4f);
        });
    }

    // ======================= B: Абсолютный ноль (УЛЬТИМЕЙТ) =======================
    private static void absoluteZero(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 base = p.position();
        Vec3 c0 = base.add(0, 0.15, 0);
        final double R = 14;
        final int CHARGE = 50, SHATTER = 200;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, SHATTER + 60, 2, false, false, true));
        Fx.sound(l, base, SoundEvents.BEACON_ACTIVATE, 2f, 1.6f);
        Fx.sound(l, base, SoundEvents.WITHER_SPAWN, 1.0f, 1.8f);
        Fx.sound(l, base, SoundEvents.PLAYER_HURT_FREEZE, 2f, 0.5f);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            // магический круг на земле
            if (a < SHATTER && a % 2 == 0) {
                double rot = a * 0.02;
                Fx.ring(l, ICE_A, c0, R, 44);
                Fx.ring(l, ICE_D, c0, R * 0.45, 24);
                for (int tri = 0; tri < 2; tri++) {
                    for (int e = 0; e < 3; e++) {
                        double a1 = rot + tri * Math.PI / 3 + e * Math.PI * 2 / 3;
                        double a2 = rot + tri * Math.PI / 3 + (e + 1) * Math.PI * 2 / 3;
                        Vec3 v1 = c0.add(Math.cos(a1) * R * 0.9, 0, Math.sin(a1) * R * 0.9);
                        Vec3 v2 = c0.add(Math.cos(a2) * R * 0.9, 0, Math.sin(a2) * R * 0.9);
                        for (int k = 1; k <= 3; k++) Fx.dot(l, ParticleTypes.SNOWFLAKE, v1.lerp(v2, k / 4.0));
                    }
                }
            }
            // световые столпы по вершинам звезды
            if (a < SHATTER) {
                for (int i = 0; i < 6; i++) {
                    double ang = a * 0.02 + i * Math.PI / 3;
                    Vec3 v = c0.add(Math.cos(ang) * R * 0.9, 0, Math.sin(ang) * R * 0.9);
                    Fx.stream(l, ParticleTypes.END_ROD, v, new Vec3(0, 1, 0), 0.35);
                }
                // растущие кристаллы
                double h = Math.min(1.0, a / (double) CHARGE) * 7;
                for (int k = 0; k < 8; k++) {
                    double ang = k * Math.PI / 4 + 0.3;
                    Vec3 v = Fx.ground(l, base.add(Math.cos(ang) * (R - 3.5), 0, Math.sin(ang) * (R - 3.5)));
                    Fx.part(l, BLUE_ICE_BLOCK, v.x, v.y + h * 0.5, v.z, 6, 0.3, h * 0.3, 0.3, 0);
                    Fx.dot(l, ParticleTypes.END_ROD, v.add(0, h, 0));
                    Fx.stream(l, ParticleTypes.SNOWFLAKE, v.add(0, h * 0.5, 0), new Vec3(0, 1, 0), 0.2);
                }
            }
            // купол
            if (a >= 20 && a < SHATTER) {
                double maxSin = a < CHARGE ? Math.sin(Math.PI / 2 * (a - 20) / (CHARGE - 20.0)) : 1.0;
                for (int i = 0; i < 45; i++) {
                    Vec3 d = Fx.randDir();
                    if (d.y < 0) d = new Vec3(d.x, -d.y, d.z);
                    if (d.y > maxSin) continue;
                    Fx.dot(l, i % 6 == 0 ? ParticleTypes.END_ROD : i % 3 == 0 ? ParticleTypes.SNOWFLAKE : AURORA, base.add(d.scale(R)));
                }
                Fx.part(l, ParticleTypes.CLOUD, base.add(0, 0.5, 0), 8, R * 0.5, 0.3, R * 0.5, 0.01);
                Fx.part(l, ParticleTypes.SNOWFLAKE, base.add(0, 9, 0), 40, R * 0.7, 3, R * 0.7, 0.02);
            }
            if (a == CHARGE) {
                Fx.sound(l, base, SoundEvents.GLASS_PLACE, 3f, 0.5f);
                Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 1.5f);
                Fx.screen(l, base, 50, 0.9f, 20, 0xBFEFFF, 10);
            }
            if (a % 8 == 0 && a < SHATTER) Fx.screen(l, base, 40, a < CHARGE ? 0.15f : 0.3f, 12, 0, 0);
            // заморозка
            if (a >= CHARGE && a < SHATTER && a % 10 == 0) {
                for (LivingEntity e : Fx.targets(l, p, new AABB(base, base).inflate(R, R, R))) {
                    double dx = e.getX() - base.x, dz = e.getZ() - base.z;
                    if (dx * dx + dz * dz > R * R) continue;
                    Fx.hurt(l, p, e, 4f);
                    Fx.freeze(e, 60, 6);
                }
                Fx.sound(l, base, SoundEvents.PLAYER_HURT_FREEZE, 1.5f, 0.6f);
            }
            // ледяные осколки
            if (a >= CHARGE && a < SHATTER - 6 && a % 2 == 0) {
                for (int i = 0; i < 3; i++) shard(l, p, base, R - 1.5);
            }
            // разрушение купола
            if (a == SHATTER) {
                shatterDome(l, p, base, R);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    private static void shard(ServerLevel l, ServerPlayer p, Vec3 base, double radius) {
        double ang = Fx.R.nextDouble() * Math.PI * 2, d = Math.sqrt(Fx.R.nextDouble()) * radius;
        Vec3 land = Fx.ground(l, base.add(Math.cos(ang) * d, 0, Math.sin(ang) * d));
        Vec3 start = land.add(0, 17, 0);
        int dur = 9;
        int[] a = {0};
        Tasks.add(() -> {
            double f = (a[0] + 1) / (double) dur;
            Vec3 pos = start.lerp(land, f);
            Fx.part(l, ICE_A, pos, 4, 0.2, 0.2, 0.2, 0);
            Fx.dot(l, ParticleTypes.END_ROD, pos);
            for (int k = 1; k <= 5; k++) Fx.dot(l, k % 2 == 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.END_ROD, pos.add(0, k * 0.8, 0));
            if (++a[0] >= dur) {
                Fx.sound(l, land, SoundEvents.GLASS_BREAK, 0.7f, 1.2f + Fx.R.nextFloat() * 0.5f);
                Fx.part(l, ICE_BLOCK, land.add(0, 0.3, 0), 25, 0.3, 0.2, 0.3, 0.2);
                Fx.part(l, ParticleTypes.SNOWFLAKE, land.add(0, 0.3, 0), 30, 0.2, 0.2, 0.2, 0.3);
                Fx.ring(l, ParticleTypes.END_ROD, land.add(0, 0.2, 0), 1.6, 16);
                for (LivingEntity e : Fx.targets(l, p, new AABB(land, land).inflate(2.4))) {
                    if (e.position().distanceTo(land) > 2.4 + e.getBbWidth()) continue;
                    Fx.hurt(l, p, e, 6f);
                    Fx.freeze(e, 40, 3);
                }
                return true;
            }
            return false;
        });
    }

    private static void shatterDome(ServerLevel l, ServerPlayer p, Vec3 base, double R) {
        Fx.sound(l, base, SoundEvents.GLASS_BREAK, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.GLASS_BREAK, 4f, 0.8f);
        Fx.sound(l, base, SoundEvents.AMETHYST_CLUSTER_BREAK, 4f, 0.5f);
        Fx.sound(l, base, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 1.5f);
        Fx.sound(l, base, SoundEvents.ENDER_DRAGON_GROWL, 1.5f, 1.4f);
        Fx.screen(l, base, 64, 1.4f, 36, 0xCCF5FF, 14);
        Fx.part(l, ParticleTypes.FLASH, base.add(0, 3, 0), 1, 0, 0, 0, 0);
        Fx.part(l, ParticleTypes.FLASH, base.add(0, 8, 0), 1, 0, 0, 0, 0);
        Fx.part(l, ICE_BLOCK, base.add(0, 6, 0), 300, 8, 5, 8, 0.5);
        Fx.part(l, ParticleTypes.SNOWFLAKE, base.add(0, 6, 0), 400, 8, 5, 8, 0.6);
        Fx.part(l, ParticleTypes.END_ROD, base.add(0, 6, 0), 200, 8, 5, 8, 0.6);
        Tasks.add(Fx.shock(l, p, base, 26, 12, 26f, 2.0, 0.8, e -> Fx.freeze(e, 120, 3)));
        int[] t = {0};
        Tasks.add(() -> {
            double r = R + (t[0] + 1) * 2.0;
            for (int i = 0; i < 150; i++) {
                Vec3 d = Fx.randDir();
                if (d.y < 0) d = new Vec3(d.x, -d.y, d.z);
                Vec3 v = base.add(d.scale(r));
                Fx.dot(l, i % 3 == 0 ? ICE_BLOCK : i % 3 == 1 ? ICE_A : ParticleTypes.END_ROD, v);
            }
            Fx.ring(l, ParticleTypes.SNOWFLAKE, base.add(0, 0.3, 0), 3.0 * (t[0] + 1), 120);
            Fx.ring(l, ParticleTypes.END_ROD, base.add(0, 0.6, 0), 2.8 * (t[0] + 1), 60);
            return ++t[0] >= 8;
        });
    }
}
