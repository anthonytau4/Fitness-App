package nz.fitness.tracker;
import java.time.LocalDate;
final class WellnessMathTest {
    static void eq(long expected, long actual) { if(expected != actual) throw new AssertionError(expected + " != " + actual); }
    public static void main(String[] args) {
        LocalDate first = LocalDate.of(2026, 12, 28);
        eq(-1, WellnessMath.dayIndex(first, first.minusDays(1), 7));
        eq(0, WellnessMath.dayIndex(first, first, 7));
        eq(6, WellnessMath.dayIndex(first, first.plusDays(6), 7));
        eq(-1, WellnessMath.dayIndex(first, first.plusDays(7), 7));
        eq(0, Math.round(100*WellnessMath.progress(12, 0)));
        eq(75, Math.round(100*WellnessMath.progress(15, 20)));
        eq(100, Math.round(100*WellnessMath.progress(60, 20)));
        eq(0, Math.round(100*WellnessMath.progress(-2, 20)));
        eq(1000, WellnessMath.addCapped(750, 250, 50000));
        eq(50000, WellnessMath.addCapped(49990, 250, 50000));
        eq(0, WellnessMath.addCapped(10, -250, 50000));
        eq(90, WellnessMath.workoutSeconds("Line dancing", 1, 90));
        eq(13, WellnessMath.workoutSeconds("Cardio", 0, 13));
        eq(1200, WellnessMath.workoutSeconds("Strength", 20, 0));
        eq(0, WellnessMath.workoutSeconds("Stamina", 10, 0));
        eq(0, WellnessMath.workoutSeconds("Focus", 5, 42));
        eq(86400, WellnessMath.workoutSeconds("Cardio", 0, 999999));
        System.out.println("Wellness math passed");
    }
}
