package nz.fitness.tracker;

final class FitnessRoutes {
    static final int HOME = 0, SCHEDULE = 1, HISTORY = 2, SETTINGS = 3, DETAIL = 4, WORKOUT = 5, FOOD = 6;
    static final int PERMISSIONS = 7, TRENDS = 8, HEALTH = 9, STRENGTH = 10, STAMINA = 11, FOCUS = 12, FOOD_PROGRAM = 13, PROTEIN_LOG = 14;
    static final int[] SECTIONS = {HEALTH, STRENGTH, STAMINA, FOCUS, FOOD_PROGRAM};
    static final int[] QUICK_TABS = {HOME, SCHEDULE, FOOD};
    static final int[] DRAWER_ALERTS = {HISTORY, SETTINGS};

    private FitnessRoutes() {}
    static String title(int page) {
        return switch (page) {
            case SCHEDULE -> "Schedule";
            case HISTORY -> "History";
            case SETTINGS -> "Settings";
            case FOOD -> "Food";
            case FOOD_PROGRAM -> "Program in food";
            case PROTEIN_LOG -> "Protein log";
            case WORKOUT -> "Workout";
            case PERMISSIONS -> "Permissions";
            case TRENDS -> "Activity trends";
            case HEALTH -> "Health";
            case STRENGTH -> "Strength";
            case STAMINA -> "Stamina";
            case FOCUS -> "Focus";
            default -> "Fitness";
        };
    }
    static boolean fitnessArea(int page) {
        return page == HOME || page == DETAIL || page == WORKOUT || page == TRENDS ||
                page == HEALTH || page == STRENGTH || page == STAMINA || page == FOCUS;
    }
    static boolean foodArea(int page) {
        return page == FOOD || page == FOOD_PROGRAM || page == PROTEIN_LOG;
    }
    static int back(int page, int fromDetails) {
        if (page == TRENDS) return HEALTH;
        if (page == FOOD_PROGRAM || page == PROTEIN_LOG) return FOOD;
        if (page == DETAIL && fromDetails != DETAIL && fromDetails != PERMISSIONS) return fromDetails;
        return HOME;
    }
}
