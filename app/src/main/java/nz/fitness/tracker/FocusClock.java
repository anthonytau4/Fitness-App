package nz.fitness.tracker;

final class FocusClock {
    static final int[] MINUTES = {2, 5, 10};
    private FocusClock() {}
    static long total(int minutes) {
        for (int m : MINUTES) if (minutes == m) return m * 60_000L;
        return 5 * 60_000L;
    }
    static long remaining(long total, long left, long started, long now) {
        long safe = Math.min(total, Math.max(0, left));
        return started <= 0 || now < started ? safe : Math.max(0, safe - (now - started));
    }
    static String display(long left) {
        long s = (Math.max(0, left) + 999) / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }
}
