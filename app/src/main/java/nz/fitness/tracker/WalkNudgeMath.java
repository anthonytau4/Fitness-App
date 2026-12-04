package nz.fitness.tracker;

/** Ephemeral walking evidence; no workout or daily step accounting. */
final class WalkNudgeMath {
    static final long EXPIRY = 10 * 60_000L;
    static final long COOLDOWN = 4 * 60 * 60_000L;
    static final long SNOOZE = 8 * 60 * 60_000L;
    private long first = -1, last = -1;
    private int steps;

    void clear() { first = last = -1; steps = 0; }

    boolean sample(long timestamp, long now, int count, boolean batched) {
        if (timestamp < 0 || timestamp > now || now - timestamp > 25_000 || count <= 0) return false;
        if (timestamp <= last) return false;
        long interval = timestamp - last;
        if (last < 0 || interval > (batched ? 25_000 : 6_000)) {
            clear();
            first = last = timestamp; // Don't credit the first counter batch after a pause.
            return false;
        }
        if (!batched && interval < 235) return false;
        last = timestamp;
        if (count > 3 + interval * 4 / 1000) { clear(); return false; }
        steps = Math.min(300, steps + count);
        long duration = last - first;
        if (duration < 75_000) return false;
        boolean walking = steps >= 65 && steps * 60_000L / duration >= 48;
        clear();
        return walking;
    }

    static boolean available(long now, long lastSent, long declinedAt) {
        return ready(now, lastSent, COOLDOWN) && ready(now, declinedAt, SNOOZE);
    }
    private static boolean ready(long now, long at, long duration) {
        return at <= 0 || at > now || now - at >= duration;
    }
    static boolean valid(long now, long token, long latest) {
        return token > 0 && token == latest && now >= token && now - token < EXPIRY;
    }
}
