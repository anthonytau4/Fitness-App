package nz.fitness.tracker;
final class WalkNudgeMathTest {
    static void ok(boolean condition) { if (!condition) throw new AssertionError(); }
    public static void main(String[] args) {
        WalkNudgeMath m = new WalkNudgeMath();
        long start = 100_000;
        for (int i = 0; i < 125; i++) ok(!m.sample(start + i * 600, start + i * 600, 1, false));
        ok(m.sample(start + 75_000, start + 75_000, 1, false));
        m.clear();
        for (int i = 0; i < 99; i++) ok(!m.sample(start + i * 1200, start + i * 1200, 1, false));
        m.clear();
        for (int i = 0; i < 100; i++) ok(!m.sample(start + i * 8000, start + i * 8000, 1, false));
        m.clear();
        for (int i = 0; i < 5; i++) ok(!m.sample(start + i * 15000, start + i * 15000, 22, true));
        ok(m.sample(start + 75000, start + 75000, 22, true));
        m.clear();
        ok(!m.sample(start, start + 30000, 600, true));
        ok(!m.sample(start + 75000, start + 75000, 850, true));
        ok(!m.sample(start + 80000, start + 80000, 850, true));
        long now = 1700000000000L;
        ok(WalkNudgeMath.available(now, 0, 0));
        ok(!WalkNudgeMath.available(now, now - 3000, 0));
        ok(!WalkNudgeMath.available(now, now - WalkNudgeMath.COOLDOWN, now - WalkNudgeMath.SNOOZE + 1));
        ok(WalkNudgeMath.available(now, now - WalkNudgeMath.COOLDOWN, now - WalkNudgeMath.SNOOZE));
        ok(WalkNudgeMath.valid(now, now - 1000, now - 1000));
        ok(!WalkNudgeMath.valid(now, now - 1000, now - 999));
        ok(!WalkNudgeMath.valid(now, now - WalkNudgeMath.EXPIRY, now - WalkNudgeMath.EXPIRY));
        System.out.println("Walking cadence, pauses, device batches, and prompt expiry passed");
    }
}
