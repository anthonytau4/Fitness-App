package nz.fitness.tracker;

final class TabAlertRules {
    static final int FITNESS = 0, SCHEDULE = 1, HISTORY = 2, SETTINGS = 3, FOOD = 6;
    static final long MINUTE = 60_000, HOUR = 60 * MINUTE;
    private TabAlertRules() {}
    static boolean tab(int page) {
        return page == FITNESS || page == SCHEDULE || page == HISTORY || page == SETTINGS || page == FOOD;
    }
    static int tabForNotice(int id) {
        switch (id) {
            case 11: case 811: case 960: case 964: case 970: return FITNESS;
            case 932: case 937: return SCHEDULE;
            case 961: case 962: case 977: return FOOD;
            case 919: case 938: case 963: return SETTINGS;
            default: return -1;
        }
    }
    static long lifetime(int id) {
        switch (id) {
            case 970: return 10 * MINUTE;
            case 811: case 919: case 938: case 963: return 20 * MINUTE;
            case 937: return 30 * MINUTE;
            case 932: return 2 * HOUR;
            case 964: return 4 * HOUR;
            case 11: return 72 * HOUR;
            default: return 8 * HOUR;
        }
    }
    static boolean visible(long now, long at, long duration) {
        return at > 0 && now >= at && duration > 0 && now - at < duration;
    }
}
