package nz.fitness.tracker;

public final class ReadinessTest {
    static void same(Object actual, Object expected) {
        if (!expected.equals(actual)) throw new AssertionError(actual + " != " + expected);
    }
    public static void main(String[] args) {
        same(ShakeMath.protein("24", "1.5"), 36.0);
        same(ShakeMath.protein("24,5", "0,5"), 12.3);
        same(ShakeMath.protein("0", "1"), 0.0);
        for (String invalid : new String[]{"NaN","Infinity","0","-1","21",""}) {
            try { ShakeMath.protein("24",invalid); throw new AssertionError(invalid); }
            catch (IllegalArgumentException expected) {}
        }
        same(ShakeMath.elapsed(1000, 1500), 0L);
        same(ShakeMath.elapsed(2500, 1000), 1500L);
        same(ShakeMath.remaining(1500, 2500), 1000L);
        same(ShakeMath.remaining(2500, 1500), 0L);
        same(WorkoutReadiness.suggest(0, false), WorkoutReadiness.PLANNED);
        same(WorkoutReadiness.suggest(4, false), WorkoutReadiness.PLANNED);
        same(WorkoutReadiness.suggest(5, false), WorkoutReadiness.LIGHT);
        same(WorkoutReadiness.suggest(7, false), WorkoutReadiness.LIGHT);
        same(WorkoutReadiness.suggest(8, false), WorkoutReadiness.GENTLE);
        same(WorkoutReadiness.suggest(1, true), WorkoutReadiness.GENTLE);
        same(WorkoutReadiness.sets(WorkoutReadiness.LIGHT), 1);
        same(WorkoutReadiness.reps(10, WorkoutReadiness.LIGHT), 8);
        same(WorkoutReadiness.reps(1, WorkoutReadiness.LIGHT), 1);
        same(WorkoutReadiness.restSeconds(WorkoutReadiness.LIGHT), 120);
        same(WorkoutReadiness.minutes(WorkoutReadiness.GENTLE), 5);
        same(WorkoutReadiness.sets(WorkoutReadiness.PLANNED), 2);
        same(WorkoutReadiness.reps(10, WorkoutReadiness.PLANNED), 10);
        System.out.println("Shake estimates, elapsed/remaining time, and readiness tests passed.");
    }
}
