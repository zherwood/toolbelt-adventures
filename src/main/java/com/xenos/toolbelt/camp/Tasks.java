package com.xenos.toolbelt.camp;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Runs something a few ticks from now, on the server thread. */
public final class Tasks {
    private record Task(int[] ticksLeft, Runnable run) {}

    private static final List<Task> TASKS = new ArrayList<>();

    private Tasks() {}

    public static void later(int ticks, Runnable run) {
        TASKS.add(new Task(new int[]{ticks}, run));
    }

    public static void tick() {
        if (TASKS.isEmpty()) return;
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (--t.ticksLeft()[0] <= 0) {
                due.add(t.run());
                it.remove();
            }
        }
        due.forEach(Runnable::run);
    }

    public static void clear() { TASKS.clear(); }
}
