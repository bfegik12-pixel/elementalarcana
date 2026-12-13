package com.elementalarcana.effect;

import com.elementalarcana.ElementalArcana;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Простой серверный планировщик многотиковых эффектов. */
public final class Tasks {
    @FunctionalInterface
    public interface Task {
        /** @return true, когда задача завершена. */
        boolean tick();
    }

    private static final List<Task> ACTIVE = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();

    private Tasks() {}

    public static void add(Task t) { PENDING.add(t); }

    public static void clear() { ACTIVE.clear(); PENDING.clear(); }

    public static void tickAll() {
        if (!PENDING.isEmpty()) {
            ACTIVE.addAll(PENDING);
            PENDING.clear();
        }
        Iterator<Task> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            boolean done;
            try {
                done = t.tick();
            } catch (Throwable ex) {
                ElementalArcana.LOGGER.error("Ошибка в эффекте способности", ex);
                done = true;
            }
            if (done) it.remove();
        }
    }
}
