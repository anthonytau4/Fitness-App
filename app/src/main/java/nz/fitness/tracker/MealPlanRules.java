package nz.fitness.tracker;

import java.time.LocalDate;

final class MealPlanRules {
    static final int DAILY_LIMIT = 24, NAME_LIMIT = 100;
    private MealPlanRules() {}

    static boolean validName(String value) {
        if(value == null)return false;
        String name=value.trim();
        return !name.isEmpty() && name.length() <= NAME_LIMIT && name.indexOf('\n') < 0 && name.indexOf('\r') < 0;
    }

    static boolean validMinute(int minute) { return minute >= 0 && minute < 1440; }

    static boolean canLog(LocalDate planDate, LocalDate today, boolean logged) {
        return !logged && !planDate.isAfter(today);
    }
}
