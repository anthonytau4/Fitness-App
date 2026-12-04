package nz.fitness.tracker;

import java.time.*;

public final class ProgressionTest {
    static void same(Object actual, Object expected) {
        if (!expected.equals(actual)) throw new AssertionError(actual + " != " + expected);
    }
    public static void main(String[] args) {
        same(Progression.xpForDay(249), 0);
        same(Progression.xpForDay(250), 1);
        same(Progression.xpForDay(100_000), 6);
        same(Progression.updatedXp(4, 4, 1750), 6);
        same(Progression.updatedXp(6, 6, 3000), 6);
        same(Progression.updatedXp(238, 0, 9999), 240);
        same(Progression.level(29), 1);
        same(Progression.level(30), 2);
        same(Progression.extraSteps(60), 200);
        same(Progression.repTarget(0, 59, 3), 10);
        same(Progression.repTarget(0, 60, 2), 10);
        same(Progression.repTarget(0, 60, 3), 11);
        same(Progression.repTarget(0, 180, 6), 12);
        same(Progression.observedDays(2, true, true, true), 2);
        same(Progression.observedDays(2, true, false, true), 3);
        same(Progression.observedDays(2, false, false, true), 1);
        same(Progression.observedDays(3, true, false, false), 0);
        long t = 1_100_000L;
        same(CheckInClock.recent(t, t - 30_000), true);
        same(CheckInClock.recent(t, 0), false);
        same(CheckInClock.recent(t, t + 500), false);
        ZonedDateTime nz = ZonedDateTime.of(2026, 12, 4, 15, 0, 0, 0, ZoneId.of("Pacific/Auckland"));
        same(CheckInClock.next(nz, 15*60+15), nz.plusMinutes(15));
        same(CheckInClock.next(nz, 15*60), nz.plusDays(1));
        MotionSteps detector = new MotionSteps();
        long time = 1_000_000_000L;
        int total = 0;
        for (int i=0; i<75; i++,time+=40_000_000L) total += detector.accept(time,0,0,9.8f);
        same(total, 0);
        for (int i=0; i<100; i++,time+=40_000_000L) total += detector.accept(time,0,0,i<4?14f:9.8f);
        same(total, 0);
        for (int i=0; i<150; i++,time+=40_000_000L) total += detector.accept(time,0,0,i%15<4?14f:9.8f);
        same(total, 10);
        time += 2_000_000_000L;
        same(detector.accept(time,0,0,9.8f), 0);
        System.out.println("Progression, local-time scheduling, and raw-motion signal tests passed.");
    }
}
