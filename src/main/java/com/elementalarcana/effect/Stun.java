package com.elementalarcana.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Настоящее оглушение: цель не двигается, не атакует и не может колдовать. */
public final class Stun {
    private static final class Entry {
        final ServerLevel level;
        int ticks;
        Entry(ServerLevel level, int ticks) { this.level = level; this.ticks = ticks; }
    }

    private static final Map<UUID, Entry> MAP = new HashMap<>();

    private Stun() {}

    public static boolean isStunned(Entity e) { return MAP.containsKey(e.getUUID()); }

    public static void clear() { MAP.clear(); }

    public static void apply(LivingEntity e, int ticks) {
        if (!(e.level() instanceof ServerLevel sl) || !e.isAlive()) return;
        if (e.getMaxHealth() >= 100) ticks = Math.max(10, ticks / 3);
        Entry en = MAP.get(e.getUUID());
        if (en == null) MAP.put(e.getUUID(), new Entry(sl, ticks));
        else en.ticks = Math.max(en.ticks, ticks);
        Fx.part(sl, Fx.SAND_FALL, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(), 14, 0.3, 0.1, 0.3, 0.1);
        Fx.part(sl, ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 8, 0.3, 0.3, 0.3, 0.2);
    }

    public static void tick() {
        if (MAP.isEmpty()) return;
        Iterator<Map.Entry<UUID, Entry>> it = MAP.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Entry> me = it.next();
            Entry en = me.getValue();
            Entity ent = en.level.getEntity(me.getKey());
            if (!(ent instanceof LivingEntity e) || !e.isAlive() || --en.ticks <= 0) {
                it.remove();
                continue;
            }
            hold(e, en.level);
        }
    }

    private static void hold(LivingEntity e, ServerLevel l) {
        Vec3 m = e.getDeltaMovement();
        e.setDeltaMovement(0, Math.min(m.y, 0.0), 0);
        e.hurtMarked = true;
        if (e instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 7, false, false, false));
        if (e instanceof Player) {
            e.addEffect(new MobEffectInstance(MobEffects.JUMP, 10, 128, false, false, false));
            e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 10, 3, false, false, false));
        }
        // нимб из песка над головой
        double h = e.getBbHeight() + 0.35;
        double t = e.tickCount;
        for (int k = 0; k < 3; k++) {
            double ang = t * 0.35 + k * 2.094;
            Vec3 v = new Vec3(e.getX() + Math.cos(ang) * 0.45, e.getY() + h + Math.sin(t * 0.2 + k) * 0.08, e.getZ() + Math.sin(ang) * 0.45);
            Fx.dot(l, k == 0 ? Fx.GOLD_DUST : Fx.SAND_FALL, v);
        }
    }
}
