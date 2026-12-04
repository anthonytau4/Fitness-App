package nz.fitness.tracker;

import java.time.Instant;
import java.time.ZoneId;

public final class StepSessionTest {
    private static void same(Object actual, Object expected) {
        if (!expected.equals(actual)) throw new AssertionError(actual + " != " + expected);
    }

    public static void main(String[] args) {
        StepSession live = new StepSession(true, 100);
        same(live.accept(99, 1), 0); // don't replay old events
        same(live.accept(100, 1), 1);
        same(live.accept(100, 1), 0); // duplicate callback
        same(live.accept(101, 0), 0); // no movement value
        for (int i = 0; i < 100; i++) same(live.accept(102 + i, 1), 1);
        same(live.accept(150, 1), 0); // out-of-order sample

        StepSession counter = new StepSession(false, 100);
        same(counter.accept(90, 8000), 0); // hardware cumulative baseline isn't today's steps
        same(counter.accept(110, 8000), 0);
        same(counter.accept(120, 8007), 7);
        same(counter.accept(130, 3), 0); // reset
        same(counter.accept(140, 4), 1);
        same(new StepSession(false, 150).accept(160, 24), 0); // no gap backfill on a new session

        ZoneId nz = ZoneId.of("Pacific/Auckland");
        long wall = Instant.parse("2026-12-03T11:00:02Z").toEpochMilli();
        same(StepSession.eventDay(7_000_000_000L, 10_000_000_000L, wall, nz), "2026-12-03");
        same(StepSession.eventDay(9_000_000_000L, 10_000_000_000L, wall, nz), "2026-12-04");
        same(StepSession.eventDay(11_000_000_000L, 10_000_000_000L, wall, nz), "2026-12-04");
        System.out.println("StepSession tests passed (detector, cumulative counter, restart, midnight).");
    }
}
