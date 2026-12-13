package com.elementalarcana.effect;

import com.elementalarcana.network.FxPacket;
import com.elementalarcana.network.Net;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Общие помощники для визуальных эффектов и урона. */
public final class Fx {
    public static final Random R = new Random();

    @FunctionalInterface
    public interface DashVisual {
        void tick(ServerLevel level, ServerPlayer player, Vec3 dir, int age);
    }

    private Fx() {}

    // ---------- частицы ----------
    public static DustParticleOptions dust(float r, float g, float b, float scale) {
        return new DustParticleOptions(new Vector3f(r, g, b), scale);
    }

    public static DustColorTransitionOptions dustT(float r1, float g1, float b1, float r2, float g2, float b2, float scale) {
        return new DustColorTransitionOptions(new Vector3f(r1, g1, b1), new Vector3f(r2, g2, b2), scale);
    }

    public static void sound(ServerLevel l, Vec3 p, SoundEvent s, float vol, float pitch) {
        l.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    public static void part(ServerLevel l, ParticleOptions t, double x, double y, double z, int n,
                            double dx, double dy, double dz, double speed) {
        l.sendParticles(t, x, y, z, n, dx, dy, dz, speed);
    }

    public static void part(ServerLevel l, ParticleOptions t, Vec3 v, int n, double dx, double dy, double dz, double speed) {
        l.sendParticles(t, v.x, v.y, v.z, n, dx, dy, dz, speed);
    }

    /** Одна частица точно в точке. */
    public static void dot(ServerLevel l, ParticleOptions t, Vec3 v) {
        l.sendParticles(t, v.x, v.y, v.z, 1, 0, 0, 0, 0);
    }

    /** Одна частица, летящая в направлении vel со скоростью speed. */
    public static void stream(ServerLevel l, ParticleOptions t, Vec3 v, Vec3 vel, double speed) {
        l.sendParticles(t, v.x, v.y, v.z, 0, vel.x, vel.y, vel.z, speed);
    }

    public static void ring(ServerLevel l, ParticleOptions t, Vec3 c, double r, int n) {
        double off = R.nextDouble() * Math.PI * 2 / n;
        for (int i = 0; i < n; i++) {
            double a = off + i * Math.PI * 2 / n;
            l.sendParticles(t, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    public static void sphere(ServerLevel l, ParticleOptions t, Vec3 c, double r, int n, double phase) {
        for (int i = 0; i < n; i++) {
            double y = 1 - 2 * (i + 0.5) / n;
            double rad = Math.sqrt(1 - y * y);
            double a = i * 2.399963 + phase;
            dot(l, t, c.add(Math.cos(a) * rad * r, y * r, Math.sin(a) * rad * r));
        }
    }

    public static Vec3 randDir() {
        double z = R.nextDouble() * 2 - 1, a = R.nextDouble() * Math.PI * 2, r = Math.sqrt(1 - z * z);
        return new Vec3(r * Math.cos(a), z, r * Math.sin(a));
    }

    public static Vec3 rotX(Vec3 v, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c);
    }

    public static Vec3 rotY(Vec3 v, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c);
    }

    /** Ортонормированный базис, перпендикулярный dir: [0] — «вправо», [1] — «вверх». */
    public static Vec3[] basis(Vec3 dir) {
        Vec3 u = dir.cross(new Vec3(0, 1, 0));
        if (u.lengthSqr() < 1.0E-4) u = dir.cross(new Vec3(1, 0, 0));
        u = u.normalize();
        Vec3 v = u.cross(dir).normalize();
        return new Vec3[]{u, v};
    }

    // ---------- мир ----------
    public static Vec3 aim(ServerPlayer p, double range) {
        Vec3 s = p.getEyePosition();
        Vec3 e = s.add(p.getLookAngle().scale(range));
        BlockHitResult r = p.level().clip(new ClipContext(s, e, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return r.getType() == HitResult.Type.MISS ? e : r.getLocation();
    }

    public static Vec3 ground(ServerLevel l, Vec3 v) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(Mth.floor(v.x), Mth.floor(v.y), Mth.floor(v.z));
        int guard = 0;
        while (l.getBlockState(m).blocksMotion() && guard++ < 10) m.move(0, 1, 0);
        guard = 0;
        while (!l.getBlockState(m.below()).blocksMotion() && m.getY() > l.getMinBuildHeight() && guard++ < 48) m.move(0, -1, 0);
        return new Vec3(v.x, m.getY(), v.z);
    }

    public static List<LivingEntity> targets(ServerLevel l, ServerPlayer owner, AABB box) {
        return l.getEntitiesOfClass(LivingEntity.class, box, e ->
                e != owner && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                        && !(e instanceof TamableAnimal t && t.isOwnedBy(owner)));
    }

    public static void hurt(ServerLevel l, ServerPlayer owner, LivingEntity target, float dmg) {
        target.invulnerableTime = 0;
        target.hurt(l.damageSources().indirectMagic(owner, owner), dmg);
    }

    public static void knock(LivingEntity e, Vec3 origin, double horiz, double up) {
        Vec3 d = e.position().subtract(origin);
        d = new Vec3(d.x, 0, d.z);
        if (d.lengthSqr() < 1.0E-4) d = new Vec3(R.nextDouble() - 0.5, 0, R.nextDouble() - 0.5);
        d = d.normalize();
        e.setDeltaMovement(e.getDeltaMovement().add(d.x * horiz, up, d.z * horiz));
        e.hurtMarked = true;
    }

    public static void freeze(LivingEntity e, int ticks, int slowAmp) {
        e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + ticks));
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, slowAmp, false, true, true));
    }

    public static void screen(ServerLevel l, Vec3 c, double radius, float shake, int ticks, int flashRgb, int flashTicks) {
        Net.near(l, c, radius, new FxPacket(shake, ticks, flashRgb, flashTicks));
    }

    public static void later(int delay, Runnable r) {
        int[] t = {0};
        Tasks.add(() -> {
            if (t[0]++ >= delay) {
                r.run();
                return true;
            }
            return false;
        });
    }

    /** Расширяющаяся ударная волна: урон и отбрасывание тем, до кого она докатилась. */
    public static Tasks.Task shock(ServerLevel l, ServerPlayer owner, Vec3 c, double maxR, int dur,
                                   float dmg, double kb, double up, Consumer<LivingEntity> onHit) {
        Set<UUID> hit = new HashSet<>();
        int[] t = {0};
        return () -> {
            double r = maxR * (t[0] + 1) / dur;
            AABB box = new AABB(c, c).inflate(maxR, 8, maxR);
            for (LivingEntity e : targets(l, owner, box)) {
                double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= r + 0.8 && hit.add(e.getUUID())) {
                    hurt(l, owner, e, dmg);
                    knock(e, c, kb, up);
                    if (onHit != null) onHit.accept(e);
                }
            }
            return ++t[0] >= dur;
        };
    }

    /** Рывок вперёд (используется Крыльями Феникса и Ледяным скольжением). */
    public static void dash(ServerPlayer p, double speed, int ticks, float dmg, Consumer<LivingEntity> onHit,
                            DashVisual vis, Runnable onEnd) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, Math.max(look.y, 0.12), look.z).normalize();
        int[] age = {0};
        Set<UUID> hit = new HashSet<>();
        Tasks.add(() -> {
            if (!p.isAlive() || p.isRemoved()) return true;
            double s = speed * (1.0 - 0.35 * age[0] / (double) ticks);
            p.setDeltaMovement(dir.scale(s));
            p.hurtMarked = true;
            p.fallDistance = 0;
            vis.tick(l, p, dir, age[0]);
            for (LivingEntity e : targets(l, p, p.getBoundingBox().inflate(1.7))) {
                if (hit.add(e.getUUID())) {
                    hurt(l, p, e, dmg);
                    knock(e, p.position(), 0.5, 0.35);
                    if (onHit != null) onHit.accept(e);
                }
            }
            if (++age[0] >= ticks) {
                p.setDeltaMovement(dir.scale(0.4));
                p.hurtMarked = true;
                p.fallDistance = 0;
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false, false));
                if (onEnd != null) onEnd.run();
                return true;
            }
            return false;
        });
    }

    // ---------- события ----------
    /** Пробуждение стихии при чтении фолианта. */
    public static void awaken(ServerPlayer p, int el) {
        ServerLevel l = p.serverLevel();
        Vec3 c0 = p.position();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(l);
        if (bolt != null) {
            bolt.moveTo(c0.x, c0.y, c0.z);
            bolt.setVisualOnly(true);
            l.addFreshEntity(bolt);
        }
        boolean fire = el == 1;
        sound(l, c0, SoundEvents.BEACON_ACTIVATE, 1.4f, fire ? 0.7f : 1.3f);
        sound(l, c0, SoundEvents.ENCHANTMENT_TABLE_USE, 1.5f, 0.8f);
        sound(l, c0, fire ? SoundEvents.BLAZE_SHOOT : SoundEvents.PLAYER_HURT_FREEZE, 1.5f, 0.6f);
        screen(l, c0, 40, 0.9f, 30, fire ? 0xFF8A2A : 0x8FE3FF, 16);
        ParticleOptions main = fire ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE;
        ParticleOptions acc = fire ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD;
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            Vec3 c = p.position();
            for (int k = 0; k < 6; k++) {
                double ang = a * 0.4 + k * Math.PI / 3;
                double rr = Math.max(0.4, 2.6 - a * 0.045);
                dot(l, k % 2 == 0 ? main : acc, c.add(Math.cos(ang) * rr, a * 0.09, Math.sin(ang) * rr));
            }
            if (a % 5 == 0) ring(l, main, c.add(0, 0.1, 0), 1.2 + a * 0.12, 36);
            if (a == 39) {
                part(l, main, c.add(0, 1, 0), 200, 0.2, 0.2, 0.2, 0.5);
                part(l, acc, c.add(0, 1, 0), 80, 0.2, 0.2, 0.2, 0.6);
                part(l, ParticleTypes.FLASH, c.add(0, 1.5, 0), 1, 0, 0, 0, 0);
                sound(l, c, SoundEvents.PLAYER_LEVELUP, 1.5f, 0.7f);
            }
            return ++t[0] >= 40;
        });
    }

    /** Эффект открытия способности в древе. */
    public static void unlockFx(ServerPlayer p, int el, boolean ultimate) {
        ServerLevel l = p.serverLevel();
        Vec3 c = p.position();
        boolean fire = el == 1;
        ParticleOptions main = fire ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE;
        ParticleOptions acc = fire ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD;
        sound(l, c, SoundEvents.PLAYER_LEVELUP, 1.2f, ultimate ? 0.6f : 1.1f);
        sound(l, c, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 1.4f);
        if (ultimate) {
            sound(l, c, SoundEvents.ENDER_DRAGON_GROWL, 0.8f, 1.2f);
            screen(l, c, 30, 0.6f, 20, fire ? 0xFFAA33 : 0xBFEFFF, 8);
        }
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2 / 24;
            stream(l, i % 2 == 0 ? main : acc, c.add(0, 0.2, 0), new Vec3(Math.cos(a), 0.8, Math.sin(a)), ultimate ? 0.55 : 0.35);
        }
        part(l, acc, c.add(0, 1, 0), ultimate ? 120 : 50, 0.3, 0.6, 0.3, 0.3);
    }
}
