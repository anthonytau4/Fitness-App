package nz.fitness.tracker;

/** Ephemeral walking evidence; no workout or daily step accounting. */
final class WalkNudgeMath {
    static final long EXPIRY = 10 * 60_000L;
    static final long COOLDOWN = 4 * 60 * 60_000L;
    static final long SNOOZE = 8 * 60 * 60_000L;
    static final long MIN_WALK = 40_000L, MAX_EVENT_AGE = 90_000L, MAX_ALERT_AGE = 20_000L;
    private long first = -1, last = -1;
    private int steps;

    void clear() { first = last = -1; steps = 0; }

    boolean sample(long timestamp, long now, int count, boolean batched) {
        if (timestamp < 0 || timestamp > now || now - timestamp > MAX_EVENT_AGE || count <= 0) return false;
        if (timestamp <= last) return false;
        long interval = timestamp - last;
        if (last < 0 || interval > (batched ? 31_000 : 8_000)) {
            clear();
            first = last = timestamp; // Don't credit the first counter batch after a pause.
            return false;
        }
        if (!batched && interval < 235) return false;
        last = timestamp;
        if (count > 3 + interval * 4 / 1000) { clear(); return false; }
        steps = Math.min(300, steps + count);
        long duration = last - first;
        if(duration < MIN_WALK)return false;
        boolean walking=steps>=30&&steps*60_000L/duration>=40&&now-timestamp<=MAX_ALERT_AGE;
        if(walking||duration>=90_000L)clear();
        return walking;
    }

    static boolean available(long now, long lastSent, long declinedAt) {
        return ready(now, lastSent, COOLDOWN) && ready(now, declinedAt, SNOOZE);
    }
    static long waitMillis(long now,long lastSent,long declinedAt) {
        return Math.max(waitFor(now,lastSent,COOLDOWN),waitFor(now,declinedAt,SNOOZE));
    }
    private static boolean ready(long now,long at,long duration){return waitFor(now,at,duration)==0;}
    private static long waitFor(long now,long at,long duration){
        return at<=0||at>now?0:Math.max(0,duration-(now-at));
    }
    static boolean valid(long now, long token, long latest) {
        return token > 0 && token == latest && now >= token && now - token < EXPIRY;
    }
}
