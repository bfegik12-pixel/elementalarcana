package com.elementalarcana.effect;

import com.elementalarcana.Config;
import com.elementalarcana.network.FxPacket;
import com.elementalarcana.network.Net;
import com.elementalarcana.registry.ModParticles;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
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
    public static final BlockParticleOption SAND_FALL = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
    public static final DustParticleOptions GOLD_DUST = dust(1f, 0.78f, 0.2f, 1.3f);
    public static final DustParticleOptions WATER_DUST = dust(0.3f, 0.65f, 1f, 1.3f);
    public static final DustParticleOptions LEAF_DUST = dust(0.35f, 0.85f, 0.3f, 1.3f);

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
        target.hurt(l.damageSources().indirectMagic(owner, owner), (float) (dmg * Config.DAMAGE_MULTIPLIER.get()));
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

    // ---------- новые общие эффекты ----------
    /** Ветвистая молния между двумя точками. */
    public static void bolt(ServerLevel l, Vec3 a, Vec3 b, double jitter, int segs) {
        Vec3 prev = a;
        for (int i = 1; i <= segs; i++) {
            Vec3 pt = a.lerp(b, i / (double) segs);
            if (i < segs) pt = pt.add((R.nextDouble() - 0.5) * 2 * jitter, (R.nextDouble() - 0.5) * 2 * jitter, (R.nextDouble() - 0.5) * 2 * jitter);
            int n = (int) Math.max(1, prev.distanceTo(pt) / 0.45);
            for (int k = 0; k < n; k++) dot(l, ParticleTypes.END_ROD, prev.lerp(pt, k / (double) n));
            part(l, ParticleTypes.ELECTRIC_SPARK, pt, 2, 0.15, 0.15, 0.15, 0.2);
            if (i < segs && R.nextInt(5) == 0) {
                Vec3 e = pt.add(randDir().scale(jitter * 2.5));
                for (int k = 1; k <= 3; k++) dot(l, ParticleTypes.ELECTRIC_SPARK, pt.lerp(e, k / 3.0));
            }
            prev = pt;
        }
    }

    /** Настоящая молния без урона и поджога (урон наносим сами). */
    public static void realBolt(ServerLevel l, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(l);
        if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            bolt.setVisualOnly(true);
            l.addFreshEntity(bolt);
        }
    }

    /** Оглушение током. */
    public static void stun(LivingEntity e, int ticks) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 5, false, true, true));
        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false, false));
    }

    public static double segDist(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len = ab.lengthSqr();
        if (len < 1.0E-4) return p.distanceTo(a);
        double t = Mth.clamp(p.subtract(a).dot(ab) / len, 0.0, 1.0);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    /** Зона на земле, наносящая урон со временем: kind 1 — огонь, 2 — лёд. */
    public static void patch(ServerLevel l, ServerPlayer o, Vec3 c, double r, int dur, float dmg, int kind) {
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            if (kind == 1) {
                FireFx.carpet(l, c, r);
                if (a % 6 == 0) part(l, ParticleTypes.SMOKE, c.x, c.y + 0.6, c.z, 2, r * 0.4, 0.2, r * 0.4, 0.02);
            } else {
                part(l, ParticleTypes.SNOWFLAKE, c.x, c.y + 0.3, c.z, 4, r * 0.45, 0.2, r * 0.45, 0.01);
                if (a % 4 == 0) part(l, ParticleTypes.CLOUD, c.x, c.y + 0.1, c.z, 1, r * 0.4, 0.05, r * 0.4, 0.005);
                if (a % 12 == 0) ring(l, ParticleTypes.END_ROD, c.add(0, 0.1, 0), r, 20);
            }
            if (a % 10 == 5) {
                for (LivingEntity e : targets(l, o, new AABB(c, c).inflate(r, 1.5, r))) {
                    double dx = e.getX() - c.x, dz = e.getZ() - c.z;
                    if (dx * dx + dz * dz > r * r) continue;
                    hurt(l, o, e, dmg);
                    if (kind == 1) e.setSecondsOnFire(3); else freeze(e, 40, 1);
                }
            }
            return ++t[0] >= dur;
        });
    }

    /** Расходящиеся по земле трещины: kind 1 — лава, 2 — мороз. */
    public static void cracks(ServerLevel l, Vec3 c, double r, int dur, int kind) {
        int[] t = {0};
        double rot = R.nextDouble() * Math.PI * 2;
        Tasks.add(() -> {
            int a = t[0];
            if (a % 2 == 0) {
                double reach = r * Math.min(1.0, (a + 2) / 8.0);
                for (int k = 0; k < 8; k++) {
                    double ang = rot + k * Math.PI / 4 + Math.sin(k * 3.1) * 0.2;
                    for (int d = 1; d <= (int) reach; d++) {
                        double side = Math.sin(d * 1.7 + k) * 0.35;
                        Vec3 v = ground(l, c.add(Math.cos(ang) * d - Math.sin(ang) * side, 0, Math.sin(ang) * d + Math.cos(ang) * side));
                        dot(l, kind == 1 ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE, v.add(0, 0.1, 0));
                        if (d % 3 == 0) dot(l, kind == 1 ? ParticleTypes.LAVA : ParticleTypes.END_ROD, v.add(0, 0.2, 0));
                    }
                }
            }
            return ++t[0] >= dur;
        });
    }

    // ---------- события ----------
    private static ParticleOptions mainP(int el) {
        return el == 1 ? ModParticles.FIRE_TONGUE.get() : el == 2 ? ParticleTypes.SNOWFLAKE : el == 3 ? ParticleTypes.ELECTRIC_SPARK : el == 4 ? ParticleTypes.PORTAL : el == 5 ? SAND_FALL : el == 6 ? ParticleTypes.SPLASH : ParticleTypes.HAPPY_VILLAGER;
    }

    private static ParticleOptions accP(int el) {
        return el == 1 ? ModParticles.FIRE_EMBER.get() : el == 2 ? ParticleTypes.END_ROD : el == 3 ? ParticleTypes.END_ROD : el == 4 ? ParticleTypes.SMOKE : el == 5 ? GOLD_DUST : el == 6 ? WATER_DUST : LEAF_DUST;
    }

    private static int flashRgb(int el) { return el == 1 ? 0xFF8A2A : el == 2 ? 0x8FE3FF : el == 3 ? 0xFFF08A : el == 4 ? 0x9A2BD0 : el == 5 ? 0xFFD060 : el == 6 ? 0x6FC8FF : 0xB6FF8A; }

    /** Вспышка в руке при каждом касте. */
    public static void castBurst(ServerPlayer p, int el) {
        ServerLevel l = p.serverLevel();
        Vec3 h = p.getEyePosition().add(p.getLookAngle().scale(0.9)).add(0, -0.3, 0);
        part(l, mainP(el), h, 14, 0.15, 0.15, 0.15, 0.12);
        part(l, accP(el), h, 6, 0.1, 0.1, 0.1, 0.18);
        ring(l, mainP(el), h, 0.5, 12);
    }

    /** Примерная позиция руки с фокусом. */
    public static Vec3 handPos(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        double side = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        return p.getEyePosition().add(look.scale(0.75)).add(right.scale(0.38 * side)).add(0, -0.4, 0);
    }

    /** Мерцание на кончике фокуса, пока он в руке. */
    public static void focusAura(ServerPlayer p, int el) {
        ServerLevel l = p.serverLevel();
        Vec3 h = handPos(p);
        part(l, mainP(el), h, 1, 0.12, 0.12, 0.12, 0.02);
        if (p.level().getGameTime() % 8 == 0) part(l, accP(el), h.add(0, 0.2, 0), 1, 0.1, 0.1, 0.1, 0.02);
    }

    /** Появление фокуса: частицы стягиваются в руку. */
    public static void focusFx(ServerPlayer p, int el) {
        ServerLevel l = p.serverLevel();
        ParticleOptions main = mainP(el), acc = accP(el);
        sound(l, p.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1.6f, 1.4f);
        sound(l, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 0.9f);
        int[] t = {0};
        Tasks.add(() -> {
            if (!p.isAlive() || p.isRemoved()) return true;
            int a = t[0];
            Vec3 h = handPos(p);
            for (int i = 0; i < 6; i++) {
                Vec3 from = h.add(randDir().scale(2.5 * (1 - a / 16.0) + 0.3));
                stream(l, i % 2 == 0 ? main : acc, from, h.subtract(from).normalize(), 0.25);
            }
            if (a == 15) {
                part(l, main, h, 40, 0.15, 0.15, 0.15, 0.2);
                part(l, acc, h, 20, 0.1, 0.1, 0.1, 0.25);
                ring(l, acc, h, 0.5, 16);
                sound(l, h, SoundEvents.PLAYER_LEVELUP, 1.0f, 1.6f);
            }
            return ++t[0] >= 16;
        });
    }

    /** Эффект сброса магии (Фолиант Забвения). */
    public static void resetFx(ServerPlayer p, int el) {
        ServerLevel l = p.serverLevel();
        Vec3 c0 = p.position();
        sound(l, c0, SoundEvents.BEACON_DEACTIVATE, 1.6f, 0.8f);
        sound(l, c0, SoundEvents.ENCHANTMENT_TABLE_USE, 1.5f, 0.5f);
        screen(l, c0, 30, 0.5f, 20, 0xFFFFFF, 10);
        ParticleOptions main = mainP(el);
        int[] t = {0};
        Tasks.add(() -> {
            int a = t[0];
            Vec3 c = p.position().add(0, 1, 0);
            double rr = Math.max(0.2, 3.2 * (1 - a / 30.0));
            for (int k = 0; k < 10; k++) {
                double ang = a * 0.5 + k * Math.PI / 5;
                dot(l, main, c.add(Math.cos(ang) * rr, Math.sin(a * 0.3 + k) * 0.8, Math.sin(ang) * rr));
            }
            ring(l, ParticleTypes.END_ROD, c.add(0, -0.9, 0), rr, 24);
            if (a == 29) {
                part(l, ParticleTypes.END_ROD, c, 120, 0.2, 0.4, 0.2, 0.5);
                part(l, ParticleTypes.FLASH, c, 1, 0, 0, 0, 0);
                sound(l, c, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, 0.6f);
            }
            return ++t[0] >= 30;
        });
    }

    /** Пробуждение стихии при чтении фолианта. */
    public static void awaken(ServerPlayer p, int el) {
        ServerLevel l = p.serverLevel();
        Vec3 c0 = p.position();
        realBolt(l, c0);
        sound(l, c0, SoundEvents.BEACON_ACTIVATE, 1.4f, el == 1 ? 0.7f : 1.3f);
        sound(l, c0, SoundEvents.ENCHANTMENT_TABLE_USE, 1.5f, 0.8f);
        sound(l, c0, el == 1 ? SoundEvents.BLAZE_SHOOT : el == 2 ? SoundEvents.PLAYER_HURT_FREEZE : el == 3 ? SoundEvents.TRIDENT_THUNDER : el == 4 ? SoundEvents.WARDEN_HEARTBEAT : el == 5 ? SoundEvents.SAND_BREAK : el == 6 ? SoundEvents.PLAYER_SPLASH : SoundEvents.BONE_MEAL_USE, 1.5f, 0.6f);
        screen(l, c0, 40, 0.9f, 30, flashRgb(el), 16);
        ParticleOptions main = mainP(el);
        ParticleOptions acc = accP(el);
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
            if (el == 3 && a % 8 == 0) bolt(l, c.add(0, 5, 0), c.add(0, 0.2, 0), 0.6, 8);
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
        ParticleOptions main = mainP(el);
        ParticleOptions acc = accP(el);
        sound(l, c, SoundEvents.PLAYER_LEVELUP, 1.2f, ultimate ? 0.6f : 1.1f);
        sound(l, c, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 1.4f);
        if (ultimate) {
            sound(l, c, SoundEvents.ENDER_DRAGON_GROWL, 0.8f, 1.2f);
            screen(l, c, 30, 0.6f, 20, flashRgb(el), 8);
            if (el == 3) realBolt(l, c);
        }
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2 / 24;
            stream(l, i % 2 == 0 ? main : acc, c.add(0, 0.2, 0), new Vec3(Math.cos(a), 0.8, Math.sin(a)), ultimate ? 0.55 : 0.35);
        }
        part(l, acc, c.add(0, 1, 0), ultimate ? 120 : 50, 0.3, 0.6, 0.3, 0.3);
    }
}
