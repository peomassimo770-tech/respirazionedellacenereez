package it.cenere;

import java.util.*;

final class Tasks {
    private static final class Entry {
        int delay; final Runnable run;
        Entry(int delay, Runnable run) { this.delay = delay; this.run = run; }
    }
    private static final List<Entry> QUEUE = new ArrayList<>();

    static void later(int delay, Runnable run) { QUEUE.add(new Entry(delay, run)); }

    static void tick() {
        List<Entry> due = new ArrayList<>();
        for (Iterator<Entry> it = QUEUE.iterator(); it.hasNext(); ) {
            Entry e = it.next();
            if (--e.delay <= 0) { due.add(e); it.remove(); }
        }
        due.forEach(e -> e.run.run());
    }
}
