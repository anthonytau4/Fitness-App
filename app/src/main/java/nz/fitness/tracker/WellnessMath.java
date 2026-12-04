package nz.fitness.tracker;

import java.time.LocalDate;

final class WellnessMath {
    private WellnessMath() {}
    static int dayIndex(LocalDate first, LocalDate date, int size) {
        long i = date.toEpochDay() - first.toEpochDay();
        return i < 0 || i >= size ? -1 : (int)i;
    }
    static float progress(int amount, int goal) {
        return goal <= 0 ? 0f : Math.max(0f, Math.min(1f, amount / (float)goal));
    }
    static int addCapped(int current, long change, int max) {
        return (int)Math.max(0L, Math.min(max, Math.max(0, current) + change));
    }
    static long workoutSeconds(String kind, int minutes, long seconds) {
        switch (kind) {
            case "Strength": case "Cardio": case "Line dancing": case "Mobility":
                return seconds > 0 ? Math.min(86400, seconds) : 60L * Math.max(0, Math.min(1440, minutes));
            default: return 0;
        }
    }
}
