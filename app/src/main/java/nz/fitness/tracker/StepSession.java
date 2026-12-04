package nz.fitness.tracker;

import java.time.Instant;
import java.time.ZoneId;

/** One Android sensor per session. Detector events and counter deltas never mix. */
final class StepSession {
    private final boolean perStep;
    private final long startedAtNanos;
    private long lastEventNanos = -1;
    private long counterBaseline = -1;

    StepSession(boolean perStep, long startedAtNanos) {
        this.perStep = perStep;
        this.startedAtNanos = startedAtNanos;
    }

    int accept(long timestampNanos, float value) {
        if (!Float.isFinite(value) || timestampNanos <= lastEventNanos) return 0;
        if (perStep) {
            if (timestampNanos < startedAtNanos || value != 1f) return 0;
            lastEventNanos = timestampNanos;
            return 1;
        }
        if (value < 0) return 0;
        long now = (long) value;
        int delta = counterBaseline < 0 || now < counterBaseline
                ? 0 : (int) Math.min(Integer.MAX_VALUE, now - counterBaseline);
        lastEventNanos = timestampNanos;
        counterBaseline = now;
        return delta;
    }

    static String eventDay(long eventNanos, long elapsedNanos, long wallMillis, ZoneId zone) {
        long delayMillis = Math.max(0, elapsedNanos - eventNanos) / 1_000_000L;
        return Instant.ofEpochMilli(wallMillis - delayMillis).atZone(zone).toLocalDate().toString();
    }
}
