package nz.fitness.tracker;

final class SparkleGoalsTest {
    static void ok(boolean test) { if (!test) throw new AssertionError(); }
    public static void main(String[] args) {
        SparkleGoals state = new SparkleGoals();
        state.baseline("2026-12-04", 4980, 5000);
        ok(!state.steps("2026-12-04", 4999, 5000));
        ok(state.steps("2026-12-04", 5002, 5000));
        ok(!state.steps("2026-12-04", 5003, 5000));
        ok(!state.steps("2026-12-04", 5003, 4000));
        ok(!state.steps("2026-12-05", 10, 4000));
        ok(state.steps("2026-12-05", 4001, 4000));
        state.baseline("2026-12-06", 5100, 5000);
        ok(!state.steps("2026-12-06", 5101, 5000));
        ok(SparkleGoals.crossed(750, 1000, 1000));
        ok(!SparkleGoals.crossed(1000, 1250, 1000));
        ok(!SparkleGoals.crossed(0, 250, 0));
        System.out.println("Sparkle thresholds, midnight, re-entry and goal edits passed");
    }
}
