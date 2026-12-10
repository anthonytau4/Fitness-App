package nz.fitness.tracker;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

final class SleepRecovery {
    static final int REFERENCE_MINUTES = 420, MAX_MINUTES = 1440;
    static final int NONE = 0, CHECK_IN = 1, LIGHT = 2, REST = 3;
    private SleepRecovery() {}

    static int rest(int value) { return Math.max(0, Math.min(5, value)); }
    static int length(int value) { return Math.max(0, Math.min(MAX_MINUTES, value)); }
    static String feeling(int value) {
        return switch(rest(value)) {
            case 1 -> "Exhausted";
            case 2 -> "Tired";
            case 3 -> "Okay";
            case 4 -> "Rested";
            case 5 -> "Very rested";
            default -> "Not rated";
        };
    }
    // CDC/NHLBI adult reference; duration cannot measure sleep quality or readiness.
    static String durationLabel(int minutes) {
        if (minutes <= 0) return "No sleep";
        if (minutes < 360) return "Very short night";
        if (minutes < 420) return "Short night";
        if (minutes <= 540) return "In range";
        return "Long night";
    }
    static String durationNote(int minutes) {
        if (minutes < 360) return "You might feel low on energy or less alert today.";
        if (minutes < 420) return "You might feel less refreshed today, especially after several short nights.";
        if (minutes <= 540) return "Within the usual adult range. How refreshed you feel also depends on sleep quality.";
        return "More hours than the usual adult range. The number alone doesn’t tell you whether you overslept.";
    }
    static int advise(boolean logged, int minutes, int feeling, int otherShortNights) {
        if (!logged) return NONE;
        int how = rest(feeling), slept = length(minutes);
        if (how == 1) return REST;
        if (how == 2 || slept <= 240 || (slept < 360 && otherShortNights > 0)) return LIGHT;
        if (how == 0 || slept < REFERENCE_MINUTES) return CHECK_IN;
        return NONE;
    }
    static String advice(int level) {
        return switch(level) {
            case REST -> "You logged feeling exhausted. If you still feel that way, consider taking a rest day. You don’t have to make up the workout.";
            case LIGHT -> "Consider an easier session today. If you still feel worn out, take a rest instead.";
            case CHECK_IN -> "Check how you feel before training. It’s fine to go lighter or rest if you’re tired.";
            default -> "";
        };
    }
    static int timeInBed(LocalDate wokeOn, LocalTime bedtime, LocalTime wakeTime, ZoneId zone) {
        if (bedtime.equals(wakeTime)) return -1;
        LocalDate bedOn = bedtime.isBefore(wakeTime) ? wokeOn : wokeOn.minusDays(1);
        long mins = Duration.between(bedOn.atTime(bedtime).atZone(zone), wokeOn.atTime(wakeTime).atZone(zone)).toMinutes();
        return mins > 0 && mins <= MAX_MINUTES ? (int)mins : -1;
    }
}
