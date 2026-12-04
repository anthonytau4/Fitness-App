package nz.fitness.tracker;

/** Fallback for devices without Android step sensors: only accept rhythmic motion. */
final class MotionSteps {
    private static final long MIN_GAP = 280_000_000L, MAX_GAP = 1_300_000_000L;
    private long sample = -1, peak = -1;
    private double gravity, filtered, high;
    private int streak;
    private boolean rising;

    int accept(long time, float x, float y, float z) {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z) || time <= sample) return 0;
        double magnitude = Math.sqrt((double)x*x + (double)y*y + (double)z*z);
        if (sample < 0 || time - sample > 500_000_000L) {
            gravity = magnitude;
            filtered = high = 0;
            streak = 0;
            peak = -1;
            rising = false;
            sample = time;
            return 0;
        }
        double dt = (time - sample) / 1e9;
        sample = time;
        gravity += (magnitude - gravity) * (1 - Math.exp(-dt / 0.65));
        filtered += (magnitude - gravity - filtered) * (1 - Math.exp(-dt / 0.065));
        if (filtered > 0.9) {
            rising = true;
            high = Math.max(high, filtered);
            return 0;
        }
        if (!rising || filtered > 0.25) return 0;
        rising = false;
        double pulse = high;
        high = 0;
        if (pulse < 1.0 || pulse > 13.0) { streak = 0; peak = -1; return 0; }
        long gap = peak < 0 ? Long.MAX_VALUE : time - peak;
        if (gap < MIN_GAP) return 0;
        peak = time;
        streak = gap > MAX_GAP ? 1 : Math.min(4, streak + 1);
        return streak < 3 ? 0 : streak == 3 ? 3 : 1;
    }
}
